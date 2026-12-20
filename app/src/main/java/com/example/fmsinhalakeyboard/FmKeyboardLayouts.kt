package com.example.fmsinhalakeyboard

import com.example.R

data class EmojiCategory(
    val icon: String,
    val label: String,
    val emojis: List<String>,
    val keywords: List<String> = emptyList()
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
        listOf("@", "#", "$", "%", "&", "*", "-", "=", "(", ")"),
        listOf("SHIFT", "!", "\"", "'", ":", ";", "/", "?", "BACK"),
        listOf("ABC", "LANG", ",", "SPACE", ".", "ENTER")
    )

    val symbolShiftRows: List<List<String>> = listOf(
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

    // Exact FMBindumathi / FM symbol glyph displayed as secondary hint on each symbol key
    val FM_SYMBOL_OUTPUT_HINTS: Map<String, String> = mapOf(
        // Primary / ?123 symbol row keys
        "@" to "?",
        "#" to "ඃ",
        "$" to "/",
        "%" to ")",
        "&" to ")",
        "*" to "©",
        "-" to "-",
        "=" to ".",
        "(" to ":",
        ")" to "*",
        "!" to "ව",
        "\"" to "ඤ",
        "'" to "´",
        ":" to "ට",
        ";" to "න",
        "/" to "ළ",
        "?" to "ඪ",
        "," to ",",
        // Secondary (shifted) symbol row keys
        "~" to "ඩ",
        "±" to "ද්‍ර",
        "×" to "ඳෙ",
        "÷" to "ඳු",
        "•" to "■",
        "°" to "කඩ",
        "`" to "(",
        "´" to "ඔ",
        "{" to "ශ්‍ර",
        "}" to "-",
        "©" to "ධ",
        "£" to "ද",
        "€" to "C",
        "^" to "(",
        "®" to "ධු",
        "¥" to "ට",
        "_" to "\"",
        "+" to "ඪ",
        "[" to "ඤ",
        "]" to "%",
        "¡" to ".",
        "<" to "C",
        ">" to "ස",
        "¢" to "ද",
        "|" to "ඤ",
        "\\" to "ට",
        "¿" to "ළ"
    )

    val FM_ENG_KEY_HINTS: Map<String, String> = mapOf(
        "z" to "‘",
        "Z" to "’"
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
            ),
            keywords = listOf("smile", "happy", "laugh", "lol", "cry", "sad", "angry", "cool", "love", "sleep", "face", "සතුට", "සිනහ", "දුක", "තරහ")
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
            ),
            keywords = listOf("hand", "ok", "yes", "no", "clap", "pray", "wave", "hi", "bye", "thanks", "dance", "run", "හරි", "ස්තූතියි", "ආයුබෝවන්")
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
            ),
            keywords = listOf("heart", "love", "kiss", "flower", "rose", "star", "fire", "sparkle", "party", "ආදර", "මල්", "හදවත")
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
            ),
            keywords = listOf("nature", "animal", "dog", "cat", "lion", "elephant", "sun", "rain", "moon", "tree", "leaf", "bird", "සත්තු", "වැස්ස", "හිරු")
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
            ),
            keywords = listOf("food", "eat", "drink", "rice", "curry", "tea", "coffee", "cake", "pizza", "burger", "fruit", "mango", "කෑම", "තේ", "බත්")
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
            ),
            keywords = listOf("party", "gift", "sport", "cricket", "music", "phone", "book", "car", "travel", "flag", "sri lanka", "check", "ක්‍රිකට්", "ලංකාව", "ගීත")
        )
    )
}
