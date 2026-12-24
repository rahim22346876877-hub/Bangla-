package com.example.data.provider

/**
 * Lightweight Avro-style English-to-Bangla phonetic transliteration engine.
 * Handles common vocabulary shortcuts, multi-character aspirates/conjuncts,
 * independent vowels, dependent vowel signs (kar), and Bengali digits.
 */
object PhoneticEngine {

    private val commonWords = mapOf(
        "ami" to listOf("আমি"),
        "tumi" to listOf("তুমি"),
        "apni" to listOf("আপনি"),
        "tui" to listOf("তুই"),
        "amra" to listOf("আমরা"),
        "tomra" to listOf("তোমরা"),
        "apnara" to listOf("আপনারা"),
        "tara" to listOf("তারা"),
        "bhalo" to listOf("ভালো", "ভাল"),
        "valo" to listOf("ভালো", "ভাল"),
        "kemon" to listOf("কেমন"),
        "achen" to listOf("আছেন"),
        "achi" to listOf("আছি"),
        "acho" to listOf("আছো"),
        "ace" to listOf("আছে"),
        "ache" to listOf("আছে"),
        "amar" to listOf("আমার"),
        "tomar" to listOf("তোমার"),
        "apnar" to listOf("আপনার"),
        "bangla" to listOf("বাংলা"),
        "bangladesh" to listOf("বাংলাদেশ"),
        "dhaka" to listOf("ঢাকা"),
        "dhonnobad" to listOf("ধন্যবাদ"),
        "dhonyobad" to listOf("ধন্যবাদ"),
        "shuvo" to listOf("শুভ"),
        "shuprobhat" to listOf("সুপ্রভাত"),
        "khabar" to listOf("খাবার"),
        "pani" to listOf("পানি"),
        "jol" to listOf("জল"),
        "bondhu" to listOf("বন্ধু"),
        "bhalobashi" to listOf("ভালোবাসি"),
        "valobashi" to listOf("ভালোবাসি"),
        "kothay" to listOf("কোথায়"),
        "kotha" to listOf("কথা"),
        "ki" to listOf("কি", "কী"),
        "keno" to listOf("কেন"),
        "kobe" to listOf("কবে"),
        "akhon" to listOf("এখন"),
        "ekhon" to listOf("এখন"),
        "aj" to listOf("আজ"),
        "ajke" to listOf("আজকে"),
        "kal" to listOf("কাল"),
        "kalk" to listOf("কালকে"),
        "naam" to listOf("নাম"),
        "nam" to listOf("নাম"),
        "bari" to listOf("বাড়ি"),
        "desh" to listOf("দেশ"),
        "bhasha" to listOf("ভাষা"),
        "bhasa" to listOf("ভাষা"),
        "kaj" to listOf("কাজ"),
        "somoy" to listOf("সময়"),
        "shomoy" to listOf("সময়"),
        "mon" to listOf("মন"),
        "din" to listOf("দিন"),
        "raat" to listOf("রাত"),
        "rat" to listOf("রাত"),
        "ek" to listOf("এক"),
        "dui" to listOf("দুই"),
        "tin" to listOf("তিন"),
        "char" to listOf("চার"),
        "pach" to listOf("পাঁচ"),
        "ha" to listOf("হ্যাঁ"),
        "hya" to listOf("হ্যাঁ"),
        "na" to listOf("না"),
        "khub" to listOf("খুব"),
        "onek" to listOf("অনেক"),
        "besh" to listOf("বেশ"),
        "sundor" to listOf("সুন্দর"),
        "shundor" to listOf("সুন্দর"),
        "manush" to listOf("মানুষ"),
        "porishrom" to listOf("পরিশ্রম"),
        "dhoirjo" to listOf("ধৈর্য"),
        "probad" to listOf("প্রবাদ"),
        "kobi" to listOf("কবি"),
        "boi" to listOf("বই"),
        "school" to listOf("স্কুল"),
        "kolom" to listOf("কলম")
    )

    private val consonants = listOf(
        "chh" to "ছ",
        "ksh" to "ক্ষ",
        "kh" to "খ",
        "gh" to "ঘ",
        "ng" to "ঙ",
        "ch" to "চ",
        "jh" to "ঝ",
        "th" to "থ",
        "dh" to "ধ",
        "ph" to "ফ",
        "bh" to "ভ",
        "sh" to "শ",
        "Sh" to "ষ",
        "Th" to "ঠ",
        "Dh" to "ঢ",
        "Ng" to "ং",
        "rr" to "ড়",
        "Rh" to "ঢ়",
        "k" to "ক",
        "g" to "গ",
        "c" to "চ",
        "j" to "জ",
        "J" to "ঝ",
        "T" to "ট",
        "D" to "ড",
        "N" to "ণ",
        "t" to "ত",
        "d" to "দ",
        "n" to "ন",
        "p" to "প",
        "f" to "ফ",
        "b" to "ব",
        "v" to "ভ",
        "m" to "ম",
        "z" to "য",
        "r" to "র",
        "l" to "ল",
        "S" to "শ",
        "s" to "স",
        "h" to "হ",
        "R" to "ড়",
        "y" to "য়",
        "w" to "ও",
        "q" to "ক",
        "x" to "ক্স"
    )

    private val independentVowels = listOf(
        "oi" to "ঐ",
        "ou" to "ঔ",
        "aa" to "আ",
        "ee" to "ঈ",
        "ii" to "ঈ",
        "oo" to "ঊ",
        "uu" to "ঊ",
        "a" to "আ",
        "i" to "ই",
        "I" to "ঈ",
        "u" to "উ",
        "U" to "ঊ",
        "e" to "এ",
        "E" to "এ",
        "O" to "ও",
        "o" to "অ"
    )

    private val vowelSigns = listOf(
        "oi" to "ৈ",
        "ou" to "ৌ",
        "aa" to "া",
        "ee" to "ী",
        "ii" to "ী",
        "oo" to "ূ",
        "uu" to "ূ",
        "a" to "া",
        "i" to "ি",
        "I" to "ী",
        "u" to "ু",
        "U" to "ূ",
        "e" to "ে",
        "E" to "ে",
        "O" to "ো",
        "o" to "ো"
    )

    private val digits = mapOf(
        '0' to '০', '1' to '১', '2' to '২', '3' to '৩', '4' to '৪',
        '5' to '৫', '6' to '৬', '7' to '৭', '8' to '৮', '9' to '৯'
    )

    fun candidatesFor(word: String): List<String> {
        val cleaned = word.trim()
        if (cleaned.isEmpty()) return emptyList()
        val lower = cleaned.lowercase()

        val result = LinkedHashSet<String>()
        commonWords[lower]?.forEach { result.add(it) }
        result.add(transliterateWord(cleaned))

        // Add subtle alternate spellings for quick picking
        if (lower.endsWith("o") && lower.length > 2) {
            result.add(transliterateWord(cleaned.dropLast(1)))
        }
        if (lower.contains("sh")) {
            result.add(transliterateWord(cleaned.replace("sh", "s")))
        }
        if (result.size < 3) {
            result.add(cleaned)
        }
        return result.toList().take(4)
    }

    fun transliterate(input: String): String {
        if (input.isEmpty()) return ""
        return input.split(Regex("(\\s+)")).joinToString(" ") { token ->
            val lower = token.lowercase()
            commonWords[lower]?.firstOrNull() ?: transliterateWord(token)
        }
    }

    private fun transliterateWord(word: String): String {
        val sb = StringBuilder()
        var i = 0
        var prevWasConsonant = false

        while (i < word.length) {
            val ch = word[i]
            if (digits.containsKey(ch)) {
                sb.append(digits[ch])
                prevWasConsonant = false
                i++
                continue
            }
            if (ch == '.') {
                sb.append('।')
                prevWasConsonant = false
                i++
                continue
            }
            if (ch == '^') {
                sb.append('ঁ')
                prevWasConsonant = false
                i++
                continue
            }
            if (ch == ':') {
                sb.append('ঃ')
                prevWasConsonant = false
                i++
                continue
            }

            // Try matching consonant
            val consMatch = consonants.firstOrNull { (roman, _) ->
                word.startsWith(roman, startIndex = i)
            }
            if (consMatch != null) {
                val (roman, bn) = consMatch
                // Handle inherent conjunct for 'r' after consonant as ro-phola or 'y' as jo-phola
                if (prevWasConsonant && (roman == "r" || roman == "y") && i + roman.length < word.length) {
                    sb.append('্').append(if (roman == "y") "য" else bn)
                } else {
                    sb.append(bn)
                }
                prevWasConsonant = true
                i += roman.length
                continue
            }

            // Try matching vowel
            val vowelList = if (prevWasConsonant) vowelSigns else independentVowels
            val vowelMatch = vowelList.firstOrNull { (roman, _) ->
                word.startsWith(roman, startIndex = i)
            }
            if (vowelMatch != null) {
                val (roman, bn) = vowelMatch
                // At end of word, standalone single 'o' after consonant often stays silent or soft kar
                if (prevWasConsonant && roman == "o" && i + 1 == word.length) {
                    sb.append("ো")
                } else {
                    sb.append(bn)
                }
                prevWasConsonant = false
                i += roman.length
                continue
            }

            sb.append(ch)
            prevWasConsonant = false
            i++
        }

        return sb.toString()
    }
}
