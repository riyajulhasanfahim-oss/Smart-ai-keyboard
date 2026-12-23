package com.example.keyboard

object KeyboardLayouts {

    val englishRow1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
    val englishRow2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
    val englishRow3 = listOf("z", "x", "c", "v", "b", "n", "m")

    val numberRowEn = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    val numberRowBn = listOf("১", "২", "৩", "৪", "৫", "৬", "৭", "৮", "৯", "০")

    // Exact crisp Bangla alphabetical grid inspired by standard Bangladesh layouts
    val banglaAlphaRow1 = listOf("অ", "আ", "ই", "ঈ", "উ", "ঊ", "এ", "ঐ", "ও", "ঔ")
    val banglaAlphaRow2 = listOf("ক", "খ", "গ", "ঘ", "ঙ", "চ", "ছ", "জ", "ঝ", "ঞ")
    val banglaAlphaRow3 = listOf("ট", "ঠ", "ড", "ঢ", "ণ", "ত", "থ", "দ", "ধ", "ন")
    val banglaAlphaRow4 = listOf("প", "ফ", "ব", "ভ", "ম", "য", "র", "ল", "শ", "ষ")
    val banglaAlphaRow5 = listOf("স", "হ", "ড়", "ঢ়", "য়", "ৎ", "ং", "ঃ", "ঁ")

    // Vowel signs (কার) shown directly in the quick bar for effortless Bangla word building
    val banglaKarBar = listOf("া", "ি", "ী", "ু", "ূ", "ৃ", "ে", "ৈ", "ো", "ৌ", "্", "ঁ")

    // Probhat layout (classic fast 4-row Bangla)
    val probhatRow1 = listOf("দ", "ূ", "ী", "র", "ট", "এ", "ু", "ি", "ও", "প")
    val probhatRow2 = listOf("া", "স", "ড", "ত", "গ", "হ", "জ", "ক", "ল")
    val probhatRow3 = listOf("য়", "শ", "চ", "ভ", "ব", "ন", "ম")
    val probhatShiftRow1 = listOf("ধ", "ঊ", "ঈ", "ড়", "ঠ", "ঐ", "ঊ", "ই", "ঔ", "ফ")
    val probhatShiftRow2 = listOf("অ", "ষ", "ঢ", "থ", "ঘ", "ঃ", "ঝ", "খ", "ং")
    val probhatShiftRow3 = listOf("য", "ছ", "ণ", "ঞ", "ঋ", "্", "ঁ")

    // Symbols page 1
    val sym1Row2En = listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/")
    val sym1Row2Bn = listOf("@", "#", "৳", "_", "&", "-", "+", "(", ")", "/")
    val sym1Row3 = listOf("*", "\"", "'", ":", ";", "!", "?", "।", ",")

    // Symbols page 2
    val sym2Row1 = listOf("~", "`", "|", "•", "√", "π", "÷", "×", "¶", "△")
    val sym2Row2 = listOf("£", "¢", "€", "¥", "^", "°", "=", "{", "}", "\\")
    val sym2Row3 = listOf("%", "©", "®", "™", "✓", "[", "]", "<", ">")

    val emojiCategories: List<Pair<String, List<String>>> = listOf(
        "😀" to listOf(
            "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂",
            "🙂", "😉", "😊", "😇", "🥰", "😍", "🤩", "😘",
            "😋", "😜", "🤪", "🤔", "🤗", "🤫", "😎", "🥳",
            "🥺", "😢", "😭", "😤", "😡", "🤯", "😴", "🤒"
        ),
        "👍" to listOf(
            "👍", "👎", "👌", "✌️", "🤞", "🤟", "🤙", "👏",
            "🙌", "🙏", "🤝", "💪", "🫶", "☝️", "👋", "✍️",
            "❤️", "🧡", "💛", "💚", "💙", "💜", "🤍", "🖤",
            "💔", "💯", "🔥", "✨", "⭐", "🎉", "💐", "🌹"
        ),
        "🇧🇩" to listOf(
            "🇧🇩", "🕌", "🌙", "☪️", "☀️", "🌧️", "🌸", "🌺",
            "🍵", "☕", "🍚", "🍛", "🥭", "🍌", "🏏", "⚽",
            "📱", "💻", "⌨️", "🎤", "📸", "📄", "✅", "❌",
            "🚀", "💡", "📌", "🔔", "⏰", "💰", "🏠", "❤️‍🔥"
        )
    )
}
