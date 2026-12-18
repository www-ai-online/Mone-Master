package com.example.fmsinhalakeyboard

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.inputmethod.InputConnection

object StreamingSpeechDiff {

    data class DiffPatch(
        val deleteBeforeCursor: Int,
        val commitText: String,
        val updatedCommittedText: String
    )

    fun computePatch(
        previouslyCommitted: String,
        rawSpokenText: String,
        convertToFm: Boolean,
        appendTrailingSpace: Boolean
    ): DiffPatch? {
        val cleaned = rawSpokenText.trimStart()
        if (cleaned.isEmpty()) return null

        val rawTarget = if (appendTrailingSpace) "$cleaned " else cleaned
        val targetOutput = if (convertToFm) {
            FmConverter.convertUniToFm(rawTarget)
        } else {
            rawTarget
        }

        val maxCommon = minOf(previouslyCommitted.length, targetOutput.length)
        var common = 0
        while (common < maxCommon && previouslyCommitted[common] == targetOutput[common]) {
            common++
        }

        return DiffPatch(
            deleteBeforeCursor = previouslyCommitted.length - common,
            commitText = targetOutput.substring(common),
            updatedCommittedText = targetOutput
        )
    }
}

class VoiceDictationController(
    private val context: Context,
    private val inputConnectionProvider: () -> InputConnection?,
    private val isFmOutputActive: () -> Boolean,
    private val languageTagProvider: () -> String,
    private val onListeningStateChanged: (Boolean) -> Unit,
    private val onRmsChanged: (Float) -> Unit = {},
    private val onStatusMessage: (String) -> Unit
) {
    private var speechRecognizer: SpeechRecognizer? = null
    private var committedSpeechText: String = ""
    var isListening: Boolean = false
        private set

    fun start(): Boolean {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onStatusMessage("Voice typing is not available on this device")
            return false
        }

        stopInternal(notify = false)
        committedSpeechText = ""

        return try {
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    setListening(true)
                }

                override fun onBeginningOfSpeech() {}

                override fun onRmsChanged(rmsdB: Float) {
                    onRmsChanged.invoke(rmsdB)
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {}

                override fun onError(error: Int) {
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error"
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network error during voice typing"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer busy"
                        else -> null
                    }
                    stopInternal(notify = true)
                    if (msg != null) {
                        onStatusMessage(msg)
                    }
                }

                override fun onResults(results: Bundle?) {
                    val text = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (text.isNotEmpty()) {
                        applySpeechText(text, appendTrailingSpace = true)
                    }
                    committedSpeechText = ""
                    stopInternal(notify = true)
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    if (partial.isNotBlank()) {
                        applySpeechText(partial, appendTrailingSpace = false)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val languageTag = languageTagProvider()
            val intent = buildSpeechIntent(context.packageName, languageTag)

            setListening(true)
            recognizer.startListening(intent)
            true
        } catch (_: Exception) {
            stopInternal(notify = true)
            onStatusMessage("Could not start voice recognition")
            false
        }
    }

    fun stop() {
        if (!isListening && speechRecognizer == null) return
        try {
            speechRecognizer?.stopListening()
        } catch (_: Exception) {
        }
        stopInternal(notify = true)
    }

    fun destroy() {
        stopInternal(notify = false)
    }

    companion object {
        const val COMPLETE_SILENCE_LENGTH_MS = 5000L
        const val POSSIBLY_COMPLETE_SILENCE_LENGTH_MS = 5000L
        const val MINIMUM_SPEECH_LENGTH_MS = 1500L

        fun buildSpeechIntent(packageName: String, languageTag: String): Intent =
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
                putExtra(
                    RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,
                    COMPLETE_SILENCE_LENGTH_MS
                )
                putExtra(
                    RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS,
                    POSSIBLY_COMPLETE_SILENCE_LENGTH_MS
                )
                putExtra(
                    RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS,
                    MINIMUM_SPEECH_LENGTH_MS
                )
            }
    }

    private fun applySpeechText(spoken: String, appendTrailingSpace: Boolean) {
        val ic = inputConnectionProvider() ?: return
        val patch = StreamingSpeechDiff.computePatch(
            previouslyCommitted = committedSpeechText,
            rawSpokenText = spoken,
            convertToFm = isFmOutputActive(),
            appendTrailingSpace = appendTrailingSpace
        ) ?: return

        if (patch.deleteBeforeCursor > 0 || patch.commitText.isNotEmpty()) {
            ic.beginBatchEdit()
            if (patch.deleteBeforeCursor > 0) {
                ic.deleteSurroundingText(patch.deleteBeforeCursor, 0)
            }
            if (patch.commitText.isNotEmpty()) {
                ic.commitText(patch.commitText, 1)
            }
            ic.endBatchEdit()
        }
        committedSpeechText = patch.updatedCommittedText
    }

    private fun setListening(active: Boolean) {
        if (isListening != active) {
            isListening = active
            onListeningStateChanged(active)
        }
    }

    private fun stopInternal(notify: Boolean) {
        val rec = speechRecognizer
        speechRecognizer = null
        if (rec != null) {
            try {
                rec.cancel()
            } catch (_: Exception) {
            }
            try {
                rec.destroy()
            } catch (_: Exception) {
            }
        }
        committedSpeechText = ""
        if (isListening) {
            isListening = false
            if (notify) {
                onListeningStateChanged(false)
            }
        } else if (notify) {
            onListeningStateChanged(false)
        }
    }
}
