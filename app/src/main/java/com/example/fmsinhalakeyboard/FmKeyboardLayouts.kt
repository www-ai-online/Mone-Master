package com.example.fmsinhalakeyboard

import com.example.R

data class EmojiCategory(
    val icon: String,
    val label: String,
    val emojis: List<String>
)

object FmKeyboardLayouts {

    val sinNormalRows: List<List<String>> = listOf(
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        listOf("ු", "අ", "ැ", "ර", "එ", "හ", "ම", "ස", "ද", "ච"),
        listOf("්", "ි", "ා", "ෙ", "ට", "ය", "ව", "න", "ක", "ත"),
        listOf("SHIFT", "ං", "ජ", "ඩ", "ඉ", "බ", "ප", "ල", "ග", "BACK"),
        listOf("?123", "LANG", ",", "SPACE", ".", "ENTER")
    )

    val sinShiftRows: List<List<String>> = listOf(
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        listOf("ූ", "උ", "ෑ", "ඍ", "ඔ", "ශ", "ඹ", "ෂ", "ධ", "ඡ"),
        listOf("ෟ", "ී", "ෘ", "ෆ", "ඨ", "්‍ය", "ළු", "ණ", "ඛ", "ථ"),
        listOf("SHIFT", "ඝ", "ඣ", "ඪ", "ඊ", "භ", "ඵ", "ළ", "ඟ", "BACK"),
        listOf("?123", "LANG", ",", "SPACE", ".", "ENTER")
    )

    val symbolRows: List<List<String>> = listOf(
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/"),
        listOf("*", "\"", "'", ":", ";", "!", "?", "%", "=", "~"),
        listOf("SHIFT", "<", ">", "{", "}", "[", "]", "|", "BACK"),
        listOf("ABC", "LANG", ",", "SPACE", ".", "ENTER")
    )

    val symbolShiftRows: List<List<String>> = listOf(
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        listOf("~", "±", "×", "÷", "•", "°", "`", "´", "{", "}"),
        listOf("©", "£", "€", "^", "®", "¥", "_", "+", "[", "]"),
        listOf("SHIFT", "¡", "<", ">", "¢", "|", "\\", "¿", "BACK"),
        listOf("ABC", "LANG", ",", "SPACE", ".", "ENTER")
    )

    val engRows: List<List<String>> = listOf(
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("SHIFT", "z", "x", "c", "v", "b", "n", "m", "BACK"),
        listOf("?123", "LANG", ",", "SPACE", ".", "ENTER")
    )

    val PILLA_OR_SIGNS: Set<String> = setOf(
        "්", "ා", "ැ", "ෑ", "ි", "ී", "ු", "ූ",
        "ෘ", "ෲ", "ෙ", "ේ", "ෛ", "ො", "ෝ", "ෞ",
        "ෟ", "ං", "ඃ", "්‍ර", "්‍ය"
    )

    val SINHALA_LONG_PRESS_MAP: Map<String, String> = mapOf(
        "ු" to "්‍ර",
        "ජ" to "ඦ",
        "ඩ" to "ඬ",
        "ද" to "ඳ",
        "හ" to "ඥ",
        "ග" to "ඟ",
        "ක" to "ඤ"
    )

    val SINHALA_SHIFT_LONG_PRESS_MAP: Map<String, String> = mapOf(
        "ෟ" to "ඃ"
    )

    // Vector glyphs without Unicode dotted circles (◌) for standalone signs & hints
    val SIGN_DRAWABLE_MAP: Map<String, Int> = mapOf(
        "ු" to R.drawable.ic_sign_u,
        "ූ" to R.drawable.ic_sign_uu,
        "ැ" to R.drawable.ic_sign_ae,
        "ෑ" to R.drawable.ic_sign_aae,
        "්" to R.drawable.ic_sign_hal,
        "ි" to R.drawable.ic_sign_i,
        "ී" to R.drawable.ic_sign_ii,
        "ා" to R.drawable.ic_sign_aa,
        "ෙ" to R.drawable.ic_sign_e,
        "ෘ" to R.drawable.ic_sign_ru,
        "ෟ" to R.drawable.ic_sign_au,
        "ං" to R.drawable.ic_sign_ang,
        "ඃ" to R.drawable.ic_sign_ah,
        "්‍ර" to R.drawable.ic_sign_rakar,
        "්‍ය" to R.drawable.ic_sign_yansa
    )

    val emojiCategories: List<EmojiCategory> = listOf(
        EmojiCategory(
            icon = "😊",
            label = "Smileys",
            emojis = listOf(
                "😀", "😃", "😄", "😁", "😆", "😅", "😂", "🤣",
                "🥲", "🥹", "😊", "😇", "🙂", "🙃", "😉", "😌",
                "😍", "🥰", "😘", "😗", "😙", "😚", "😋", "😛",
                "😝", "😜", "🤪", "🤨", "🧐", "🤓", "😎", "🥸",
                "🤩", "🥳", "😏", "😒", "😞", "😔", "😟", "😕",
                "🙁", "☹️", "😣", "😖", "😫", "😩", "🥺", "😢",
                "😭", "😤", "😠", "😡", "🤬", "🤯", "😳", "🥵",
                "🥶", "😱", "😨", "😰", "😥", "😓", "🫣", "🤗",
                "🫡", "🤔", "🫢", "🤭", "🤫", "🤥", "😶", "😐",
                "😑", "😬", "🫠", "🙄", "😯", "😦", "😧", "😮",
                "😲", "🥱", "😴", "🤤", "😪", "😵", "🫥", "🤐",
                "🥴", "🤢", "🤮", "🤧", "😷", "🤒", "🤕", "🤑"
            )
        ),
        EmojiCategory(
            icon = "👍",
            label = "Gestures",
            emojis = listOf(
                "👍", "👎", "👊", "✊", "🤛", "🤜", "👏", "🙌",
                "🫶", "👐", "🤲", "🤝", "🙏", "✍️", "💅", "🤳",
                "💪", "👌", "🤌", "🤏", "✌️", "🤞", "🫰", "🤟",
                "🤘", "🤙", "👈", "👉", "👆", "👇", "☝️", "🫵",
                "👋", "🤚", "🖐️", "✋", "🖖", "🫡", "👀", "👁️",
                "🫂", "🙋", "🙇", "🤷", "🤦", "💃", "🕺", "🏃"
            )
        ),
        EmojiCategory(
            icon = "❤️",
            label = "Hearts",
            emojis = listOf(
                "❤️", "🩷", "🧡", "💛", "💚", "💙", "🩵", "💜",
                "🤎", "🖤", "🩶", "🤍", "💔", "❤️‍🔥", "❤️‍🩹", "❣️",
                "💕", "💞", "💓", "💗", "💖", "💘", "💝", "💟",
                "💋", "💌", "💐", "🌹", "🥀", "🌺", "🌸", "🌼",
                "✨", "🌟", "⭐", "💫", "🔥", "💥", "💯", "🎉"
            )
        ),
        EmojiCategory(
            icon = "🌿",
            label = "Nature",
            emojis = listOf(
                "🌷", "🪷", "🌻", "🍀", "🌿", "☘️", "🌱", "🌴",
                "🌳", "🍁", "🍂", "🍃", "☀️", "🌤️", "⛅", "🌧️",
                "⛈️", "🌩️", "🌈", "❄️", "💧", "🌊", "🌙", "🌏",
                "🐶", "🐱", "🐭", "🐰", "🦊", "🐻", "🐼", "🦁",
                "🐘", "🦚", "🦜", "🕊️", "🦋", "🐝", "🐞", "🐢"
            )
        ),
        EmojiCategory(
            icon = "🍔",
            label = "Food",
            emojis = listOf(
                "🍎", "🥭", "🍌", "🍉", "🍇", "🍓", "🍍", "🥥",
                "🥑", "🌶️", "🍞", "🥐", "🍕", "🍔", "🍟", "🌭",
                "🥪", "🌮", "🍜", "🍝", "🍛", "🍚", "🍱", "🍤",
                "🍰", "🎂", "🧁", "🍩", "🍪", "🍫", "🍬", "🍨",
                "☕", "🍵", "🧋", "🥤", "🧃", "🥛", "🍻", "🥂"
            )
        ),
        EmojiCategory(
            icon = "🎉",
            label = "Objects",
            emojis = listOf(
                "🎊", "🎈", "🎁", "🏆", "🥇", "🥈", "🥉", "⚽",
                "🏏", "🎮", "🎵", "🎶", "🎤", "🎧", "📸", "🎬",
                "📱", "💻", "⌨️", "🖨️", "📝", "📖", "📚", "📌",
                "📍", "📎", "🔔", "🔒", "🔑", "💡", "⚡", "🚗",
                "🚌", "✈️", "🚀", "🏠", "🏫", "🏥", "🇱🇰", "✅",
                "❌", "⭕", "❗", "❓", "➕", "➖", "⚠️", "♻️"
            )
        )
    )
}
