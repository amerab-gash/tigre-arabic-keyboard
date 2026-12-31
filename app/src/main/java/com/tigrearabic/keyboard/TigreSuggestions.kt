package com.tigrearabic.keyboard

import android.content.Context
import kotlin.math.min

object TigreSuggestions {

    private const val PREFS_NAME = "tigre_kb_prefs"
    private const val KEY_LEARNED = "learned_words"

    // Built-in Tigre Arabic + everyday Arabic vocabulary for suggestions & typo correction
    val defaultDictionary: List<String> = listOf(
        // Greetings & common Tigre phrases
        "سَلَامْ", "سلام", "مَرْحَبَا", "مرحبا", "كَفُوْ", "هَلَيْكَا", "هَلَيْكِ",
        "حَمْدْ", "الحمد", "شُكْرَنْ", "شكراً", "مرحباً", "اهلاً", "أهلاً", "وعليكم",
        "السلام", "عليكم", "صباح", "الخير", "مساء", "النور", "الله", "إنشاء", "ماشاء",
        "بخير", "الحمدلله", "تمام", "كويس", "شديد", "يا", "أخوي", "أختي",
        // Family & people
        "أَبْ", "أب", "أُمْ", "أم", "وَلَدْ", "ولد", "وَلَتْ", "بنت", "أَنَاسْ", "رجل",
        "أْسِيتْ", "امرأة", "أهل", "بيت", "بَيْتْ", "عائلة", "صديق", "أطفال",
        // Nature & everyday Tigre
        "مَايْ", "ماء", "موية", "بَاحِرْ", "بحر", "وَرْحْ", "قمر", "شهر",
        "صَحَيْ", "شمس", "كَلْبْ", "فَرَسْ", "حصان", "تْگْرَ", "تْݣْرَ", "التقري",
        "تقري", "إريتريا", "اريتريا", "السودان", "كسلا", "كرن", "مصوع", "أغوردات",
        "بارنتو", "بورتسودان", "طوكر", "القضارف", "قاش", "بركة",
        // Question words & pronouns
        "مَنْ", "من", "مِ", "ماذا", "أَيَ", "أين", "وين", "متى", "كيف", "ليش",
        "أنا", "إنت", "انت", "نحن", "هم", "هو", "هي", "دا", "ده", "نعم", "لا", "ايوا",
        // Numbers 1-10 in Tigre
        "حَتَيْ", "حَدَ", "كْلْأُوْتْ", "سَلَسْ", "أَرْبَعْ", "حَمْسْ",
        "سِدْسْ", "سَبْعْ", "سَمُوْنْ", "تِسْعْ", "عَاسَرْ",
        // Everyday verbs & nouns
        "اليوم", "بكرة", "أمس", "شغل", "دراسة", "كتاب", "قلم", "رسالة", "تلفون",
        "وقت", "ساعة", "طريق", "سفر", "سوق", "أكل", "شرب", "قهوة", "شاي", "خبز"
    ).distinct()

    val quickStarters: List<String> = listOf(
        "سَلَامْ", "مَرْحَبَا", "كَفُوْ", "شُكْرَنْ", "حَمْدْ", "بَيْتْ", "مَايْ", "التقري"
    )

    fun normalize(word: String): String {
        val sb = StringBuilder()
        for (ch in word) {
            when (ch) {
                '\u064E', '\u064F', '\u0650', '\u0651', '\u0652',
                '\u064B', '\u064C', '\u064D', '\u0670' -> continue
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ى', 'ێ' -> sb.append('ي')
                'ة' -> sb.append('ه')
                'ۉ' -> sb.append('و')
                'ݣ' -> sb.append('گ')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun editDistance(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(
                    min(curr[j - 1] + 1, prev[j] + 1),
                    prev[j - 1] + cost
                )
            }
            for (j in 0..b.length) prev[j] = curr[j]
        }
        return prev[b.length]
    }

    fun getLearnedWords(context: Context): List<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_LEARNED, "") ?: ""
        return if (raw.isBlank()) emptyList() else raw.split("|").filter { it.isNotBlank() }
    }

    fun learnWord(context: Context, word: String) {
        val clean = word.trim()
        if (clean.length < 2 || clean.length > 24) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = getLearnedWords(context).toMutableList()
        existing.remove(clean)
        existing.add(0, clean)
        val trimmed = existing.take(250)
        prefs.edit().putString(KEY_LEARNED, trimmed.joinToString("|")).apply()
    }

    fun clearLearnedWords(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove(KEY_LEARNED).apply()
    }

    fun suggest(context: Context, rawPrefix: String, maxResults: Int = 5): List<String> {
        val prefix = rawPrefix.trim()
        if (prefix.isEmpty()) {
            return (getLearnedWords(context).take(2) + quickStarters).distinct().take(maxResults)
        }

        val normPrefix = normalize(prefix)
        if (normPrefix.isEmpty()) return quickStarters.take(maxResults)

        val candidates = (getLearnedWords(context) + defaultDictionary).distinct()

        val exactPrefix = mutableListOf<String>()
        val fuzzy = mutableListOf<Pair<String, Int>>()

        for (word in candidates) {
            val normWord = normalize(word)
            if (normWord.startsWith(normPrefix)) {
                if (word != prefix) exactPrefix.add(word)
            } else if (normPrefix.length >= 2) {
                val dist = editDistance(normPrefix, normWord)
                val maxAllowed = if (normPrefix.length <= 3) 1 else 2
                if (dist <= maxAllowed) {
                    fuzzy.add(word to dist)
                }
            }
        }

        val rankedFuzzy = fuzzy.sortedBy { it.second }.map { it.first }
        return (exactPrefix + rankedFuzzy).distinct().take(maxResults)
    }
}
