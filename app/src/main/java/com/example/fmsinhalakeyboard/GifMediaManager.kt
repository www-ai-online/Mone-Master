package com.example.fmsinhalakeyboard

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

/**
 * Handles online animated GIF discovery (keyless HTTPS Wikimedia Commons GIF search),
 * bounded local disk caching, header validation, live animated preview decoding,
 * and automatic animated GIF89a fallback generation when offline.
 */
object GifMediaManager {

    private const val CACHE_SUBDIR = "gifs"
    private const val MAX_DOWNLOAD_BYTES = 5 * 1024 * 1024 // 5 MB safety limit
    private const val MAX_CACHE_BYTES = 48L * 1024L * 1024L // 48 MB total cache cap
    private const val CONNECT_TIMEOUT_MS = 6_000
    private const val READ_TIMEOUT_MS = 8_000

    private val onlineCategoryCache = ConcurrentHashMap<String, List<String>>()

    data class ResolvedGif(
        val file: File,
        val fromOnline: Boolean,
        val fromCache: Boolean
    )

    fun cacheDir(context: Context): File {
        val dir = File(context.cacheDir, CACHE_SUBDIR)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    fun sanitizeFileKey(rawId: String): String =
        rawId.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(64).ifEmpty { "gif_item" }

    fun cachedFileFor(context: Context, itemId: String): File =
        File(cacheDir(context), "${sanitizeFileKey(itemId)}.gif")

    fun isValidCachedGif(file: File): Boolean {
        if (!file.exists() || file.length() < 16L) return false
        return try {
            val header = ByteArray(6)
            FileInputStream(file).use { fis ->
                if (fis.read(header) != 6) return false
            }
            AnimatedGifEncoder.isValidGifHeader(header)
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Fetches up to 20 real animated HTTPS .gif URLs for a category query from
     * Wikimedia Commons' public keyless JSON API (no API key required).
     */
    suspend fun fetchOnlineUrlsForCategory(categoryId: String, query: String): List<String> =
        withContext(Dispatchers.IO) {
            onlineCategoryCache[categoryId]?.let { return@withContext it }
            val fetched = try {
                val encodedQuery = URLEncoder.encode("$query filetype:gif", "UTF-8")
                val apiUrl =
                    "https://commons.wikimedia.org/w/api.php?action=query&generator=search" +
                        "&gsrnamespace=6&gsrsearch=$encodedQuery&gsrlimit=20" +
                        "&prop=imageinfo&iiprop=url|mime|size&format=json"
                val jsonText = downloadTextHttps(apiUrl) ?: return@withContext emptyList()
                parseWikimediaGifUrls(jsonText)
            } catch (_: Exception) {
                emptyList()
            }
            if (fetched.isNotEmpty()) {
                onlineCategoryCache[categoryId] = fetched
            }
            fetched
        }

    internal fun parseWikimediaGifUrls(jsonText: String): List<String> {
        val result = mutableListOf<String>()
        return try {
            val root = JSONObject(jsonText)
            val pages = root.optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()
            val keys = pages.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val page = pages.optJSONObject(key) ?: continue
                val infoArr = page.optJSONArray("imageinfo") ?: continue
                val info = infoArr.optJSONObject(0) ?: continue
                val mime = info.optString("mime").lowercase()
                val url = info.optString("url")
                val size = info.optLong("size", 0L)
                if (mime == GifContentSender.MIME_GIF &&
                    url.startsWith("https://") &&
                    size in 1L..MAX_DOWNLOAD_BYTES.toLong()
                ) {
                    result.add(url)
                }
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * Resolves a real cached .gif file for [item]:
     * 1. Returns existing valid cached file immediately if present.
     * 2. Downloads online .gif URL over HTTPS if available and validates GIF magic bytes.
     * 3. Falls back to generating a real looping animated GIF89a locally if offline / unavailable.
     */
    suspend fun resolveGifFile(
        context: Context,
        item: GifItem,
        onlineUrlOverride: String? = null
    ): ResolvedGif = withContext(Dispatchers.IO) {
        val target = cachedFileFor(context, item.id)
        if (isValidCachedGif(target)) {
            return@withContext ResolvedGif(target, fromOnline = false, fromCache = true)
        }

        val candidateUrl = (onlineUrlOverride ?: item.gifUrl)?.takeIf { it.startsWith("https://") }
        if (candidateUrl != null) {
            val downloaded = downloadGifToFile(candidateUrl, target)
            if (downloaded) {
                pruneCacheIfNeeded(context)
                return@withContext ResolvedGif(target, fromOnline = true, fromCache = false)
            }
        }

        // Offline / network error fallback: produce a real animated looping GIF89a
        AnimatedGifGenerator.generateFallbackGif(item, target)
        pruneCacheIfNeeded(context)
        ResolvedGif(target, fromOnline = false, fromCache = false)
    }

    /**
     * Decodes a cached GIF file into an animated Drawable (API 28+) or static BitmapDrawable
     * fallback (API 24-27) for live preview inside the keyboard GIF grid.
     */
    fun loadPreviewDrawable(context: Context, file: File): Drawable? {
        if (!isValidCachedGif(file)) return null
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(file)
                val drawable = ImageDecoder.decodeDrawable(source)
                if (drawable is AnimatedImageDrawable) {
                    drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                }
                drawable
            } else {
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                val bmp = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
                BitmapDrawable(context.resources, bmp)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun downloadTextHttps(urlString: String): String? {
        if (!urlString.startsWith("https://")) return null
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty("User-Agent", "LankaTypeKeyboard/1.9 (Android IME)")
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return null
            conn.inputStream.buffered().use { input ->
                val baos = ByteArrayOutputStream()
                val buf = ByteArray(4096)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > 512 * 1024) return null
                    baos.write(buf, 0, read)
                }
                baos.toString("UTF-8")
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun downloadGifToFile(urlString: String, target: File): Boolean {
        if (!urlString.startsWith("https://")) return false
        var conn: HttpURLConnection? = null
        val tmpFile = File(target.parentFile, "${target.name}.tmp")
        return try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty("User-Agent", "LankaTypeKeyboard/1.9 (Android IME)")
                setRequestProperty("Accept", "image/gif")
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return false
            val declaredLen = conn.contentLengthLong
            if (declaredLen > MAX_DOWNLOAD_BYTES.toLong()) return false

            var total = 0L
            conn.inputStream.buffered().use { input ->
                FileOutputStream(tmpFile).use { fos ->
                    val buf = ByteArray(8192)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_DOWNLOAD_BYTES.toLong()) {
                            tmpFile.delete()
                            return false
                        }
                        fos.write(buf, 0, read)
                    }
                }
            }
            if (!isValidCachedGif(tmpFile)) {
                tmpFile.delete()
                return false
            }
            if (target.exists()) target.delete()
            if (!tmpFile.renameTo(target)) {
                tmpFile.copyTo(target, overwrite = true)
                tmpFile.delete()
            }
            true
        } catch (_: Exception) {
            tmpFile.delete()
            false
        } finally {
            conn?.disconnect()
        }
    }

    private fun pruneCacheIfNeeded(context: Context) {
        try {
            val dir = cacheDir(context)
            val files = dir.listFiles()?.filter { it.isFile && it.extension == "gif" } ?: return
            var totalBytes = files.sumOf { it.length() }
            if (totalBytes <= MAX_CACHE_BYTES) return
            val oldestFirst = files.sortedBy { it.lastModified() }
            for (f in oldestFirst) {
                if (totalBytes <= MAX_CACHE_BYTES * 3 / 4) break
                val len = f.length()
                if (f.delete()) {
                    totalBytes -= len
                }
            }
        } catch (_: Exception) {
            // Non-critical cache cleanup
        }
    }
}
