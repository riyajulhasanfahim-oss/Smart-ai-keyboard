package com.example.keyboard

/**
 * Lightweight, 100% offline Avro-style Bangla phonetic transliteration engine.
 * Converts Romanized Bangla strings (e.g., "ami", "bangla", "kemon", "acho") into Unicode Bangla.
 */
object BanglaPhoneticEngine {

    private val independentVowels = mapOf(
        "o" to "অ",
        "a" to "আ",
        "i" to "ই",
        "I" to "ঈ",
        "ee" to "ঈ",
        "u" to "উ",
        "U" to "ঊ",
        "oo" to "ঊ",
        "rri" to "ঋ",
        "e" to "এ",
        "OI" to "ঐ",
        "oi" to "ঐ",
        "O" to "ও",
        "OU" to "ঔ",
        "ou" to "ঔ"
    )

    private val vowelSigns = mapOf(
        "o" to "", // inherent vowel
        "a" to "া",
        "i" to "ি",
        "I" to "ী",
        "ee" to "ী",
        "u" to "ু",
        "U" to "ূ",
        "oo" to "ূ",
        "rri" to "ৃ",
        "e" to "ে",
        "OI" to "ৈ",
        "oi" to "ৈ",
        "O" to "ো",
        "OU" to "ৌ",
        "ou" to "ৌ"
    )

    private val consonants = linkedMapOf(
        // Multi-char consonants first for greedy match
        "khl" to "খ্ল",
        "sh" to "শ",
        "Sh" to "ষ",
        "S" to "ষ",
        "kh" to "খ",
        "gh" to "ঘ",
        "ng" to "ং",
        "Ng" to "ঙ",
        "ch" to "চ",
        "Ch" to "ছ",
        "jh" to "ঝ",
        "Th" to "ঠ",
        "th" to "থ",
        "Dh" to "ঢ",
        "dh" to "ধ",
        "ph" to "ফ",
        "bh" to "ভ",
        "Rh" to "ঢ়",
        "rh" to "ঢ়",
        "k" to "ক",
        "K" to "ক",
        "g" to "গ",
        "G" to "গ",
        "c" to "চ",
        "C" to "ছ",
        "j" to "জ",
        "J" to "ঝ",
        "T" to "ট",
        "D" to "ড",
        "N" to "ণ",
        "t" to "ত",
        "d" to "দ",
        "n" to "ন",
        "p" to "প",
        "P" to "ফ",
        "f" to "ফ",
        "F" to "ফ",
        "b" to "ব",
        "B" to "ভ",
        "v" to "ভ",
        "V" to "ভ",
        "m" to "ম",
        "M" to "ম",
        "z" to "য",
        "Z" to "য",
        "y" to "য়",
        "Y" to "য",
        "r" to "র",
        "R" to "ড়",
        "l" to "ল",
        "L" to "ল",
        "s" to "স",
        "h" to "হ",
        "H" to "ঃ",
        "^" to "ঁ",
        "w" to "ও",
        "W" to "য়",
        "x" to "ক্স",
        "q" to "ক",
        "." to "।",
        ":" to "ঃ"
    )

    private val commonWords = mapOf(
        "ami" to listOf("আমি", "আমিই"),
        "tumi" to listOf("তুমি", "তুমিই"),
        "apni" to listOf("আপনি", "আপনাকে"),
        "amra" to listOf("আমরা", "আমাদের"),
        "bangla" to listOf("বাংলা", "বাংলায়", "বাংলাদেশ"),
        "bangladesh" to listOf("বাংলাদেশ", "বাংলাদেশের"),
        "kemon" to listOf("কেমন", "কেমন আছো"),
        "acho" to listOf("আছো", "আছেন"),
        "achen" to listOf("আছেন", "আছো"),
        "bhalo" to listOf("ভালো", "ভালোবাসা"),
        "valo" to listOf("ভালো", "ভালবাসি", "ভালোবাসা"),
        "achhi" to listOf("আছি", "আছে"),
        "achi" to listOf("আছি", "আছে"),
        "dhonnobad" to listOf("ধন্যবাদ", "ধন্যবাদ আপনাকে"),
        "thanks" to listOf("ধন্যবাদ", "থ্যাংকস"),
        "assalamu" to listOf("আসসালামু", "আসসালামু আলাইকুম"),
        "alaikum" to listOf("আলাইকুম", "ওয়ালাইকুমুস সালাম"),
        "salam" to listOf("সালাম", "আসসালামু আলাইকুম"),
        "amar" to listOf("আমার", "আমারে"),
        "tomar" to listOf("তোমার", "তোমাকে"),
        "apnar" to listOf("আপনার", "আপনাকে"),
        "naam" to listOf("নাম", "নামটা"),
        "nam" to listOf("নাম", "নামটা"),
        "kaj" to listOf("কাজ", "কাজের"),
        "korbo" to listOf("করব", "করবো"),
        "korchi" to listOf("করছি", "করতেছি"),
        "kortesi" to listOf("করতেছি", "করছি"),
        "thik" to listOf("ঠিক", "ঠিক আছে"),
        "ache" to listOf("আছে", "আছো"),
        "bhai" to listOf("ভাই", "ভাইয়া"),
        "vai" to listOf("ভাই", "ভাইয়া"),
        "vaiya" to listOf("ভাইয়া", "ভাই"),
        "apu" to listOf("আপু", "আপুকে"),
        "hobe" to listOf("হবে", "হবেনা"),
        "na" to listOf("না", "নাই"),
        "nai" to listOf("নাই", "নেই"),
        "ki" to listOf("কি", "কী"),
        "keno" to listOf("কেন", "কেনো"),
        "kothay" to listOf("কোথায়", "কই"),
        "ajke" to listOf("আজকে", "আজ"),
        "kalke" to listOf("কালকে", "কাল"),
        "shokal" to listOf("সকাল", "সুপ্রভাত"),
        "ratri" to listOf("রাত্রি", "শুভরাত্রি"),
        "sundor" to listOf("সুন্দর", "খুব সুন্দর"),
        "shundor" to listOf("সুন্দর", "খুব সুন্দর"),
        "khub" to listOf("খুব", "অনেক"),
        "onek" to listOf("অনেক", "খুব"),
        "gaan" to listOf("গান", "গানের"),
        "boi" to listOf("বই", "বইটি"),
        "desh" to listOf("দেশ", "বাংলাদেশ"),
        "manush" to listOf("মানুষ", "মানুষের"),
        "somoy" to listOf("সময়", "সময়ে"),
        "shomoy" to listOf("সময়", "সময়ের"),
        "bujhlam" to listOf("বুঝলাম", "বুঝেছি"),
        "parbo" to listOf("পারবো", "পারব"),
        "chai" to listOf("চাই", "চাইছে"),
        "jabo" to listOf("যাবো", "যাব"),
        "khabo" to listOf("খাবো", "খাব"),
        "dekho" to listOf("দেখো", "দেখুন"),
        "shuno" to listOf("শোনো", "শুনুন"),
        "ekhon" to listOf("এখন", "এখনই"),
        "pore" to listOf("পরে", "পড়ে"),
        "age" to listOf("আগে", "আগের"),
        "sob" to listOf("সব", "সবাই"),
        "sobai" to listOf("সবাই", "সবাইকে"),
        "inshallah" to listOf("ইনশাআল্লাহ", "মাশাআল্লাহ"),
        "mashallah" to listOf("মাশাআল্লাহ", "আলহামদুলিল্লাহ"),
        "alhamdulillah" to listOf("আলহামদুলিল্লাহ", "মাশাআল্লাহ")
    )

    private val banglaDigits = mapOf(
        '0' to '০', '1' to '১', '2' to '২', '3' to '৩', '4' to '৪',
        '5' to '৫', '6' to '৬', '7' to '৭', '8' to '৮', '9' to '৯'
    )

    private val vowelKeys = listOf("rri", "ee", "oo", "OI", "oi", "OU", "ou", "a", "i", "I", "u", "U", "e", "o", "O")
    private val consonantKeys = consonants.keys.toList()

    fun transliterate(input: String): String {
        if (input.isEmpty()) return ""
        val lower = input.lowercase()
        commonWords[lower]?.firstOrNull()?.let { return it }

        val result = StringBuilder()
        var i = 0
        var afterConsonant = false

        while (i < input.length) {
            val ch = input[i]
            val digit = banglaDigits[ch]
            if (digit != null) {
                result.append(digit)
                afterConsonant = false
                i++
                continue
            }

            if (ch == ' ') {
                result.append(' ')
                afterConsonant = false
                i++
                continue
            }

            // Try matching a vowel
            val matchedVowel = vowelKeys.firstOrNull { key ->
                input.regionMatches(i, key, 0, key.length, ignoreCase = false)
            }
            if (matchedVowel != null) {
                if (afterConsonant) {
                    result.append(vowelSigns[matchedVowel] ?: "")
                } else {
                    result.append(independentVowels[matchedVowel] ?: "")
                }
                afterConsonant = false
                i += matchedVowel.length
                continue
            }

            // Try matching a consonant
            val matchedConsonant = consonantKeys.firstOrNull { key ->
                input.regionMatches(i, key, 0, key.length, ignoreCase = false)
            }
            if (matchedConsonant != null) {
                val bn = consonants[matchedConsonant] ?: matchedConsonant
                // If previous token was a consonant (no vowel in between) and user explicitly typed same or r/y conjunct
                if (afterConsonant && matchedConsonant == "r" && i + 1 < input.length && input[i + 1] != ' ') {
                    result.append("্র")
                    afterConsonant = true
                    i += matchedConsonant.length
                    continue
                }
                result.append(bn)
                afterConsonant = matchedConsonant !in listOf("ng", "H", "^", ".", ":")
                i += matchedConsonant.length
                continue
            }

            // Lowercase fallback for single letters
            val lowerChar = ch.lowercaseChar().toString()
            val fbVowel = vowelKeys.firstOrNull { it == lowerChar }
            if (fbVowel != null) {
                result.append(if (afterConsonant) vowelSigns[fbVowel] else independentVowels[fbVowel])
                afterConsonant = false
            } else {
                result.append(ch)
                afterConsonant = false
            }
            i++
        }

        return result.toString()
    }

    fun suggestionsFor(buffer: String): List<String> {
        if (buffer.isBlank()) return emptyList()
        val lower = buffer.lowercase()
        val out = linkedSetOf<String>()
        commonWords[lower]?.let { out.addAll(it) }
        out.add(transliterate(buffer))
        // Prefix dictionary matches
        commonWords.entries
            .filter { it.key.startsWith(lower) && it.key != lower }
            .take(3)
            .forEach { entry -> out.add(entry.value.first()) }
        out.add(buffer) // Let user keep raw English word if desired
        return out.toList().take(5)
    }

    val quickBanglaPhrases = listOf(
        "আসসালামু আলাইকুম",
        "কেমন আছেন?",
        "আমি ভালো আছি",
        "ধন্যবাদ",
        "ঠিক আছে ভাইয়া",
        "একটু পরে জানাচ্ছি",
        "ইনশাআল্লাহ"
    )

    val quickEnglishPhrases = listOf(
        "Assalamu Alaikum",
        "How are you?",
        "Sounds good!",
        "Thank you so much",
        "I'll get back to you soon",
        "Please check this",
        "On my way"
    )
}
