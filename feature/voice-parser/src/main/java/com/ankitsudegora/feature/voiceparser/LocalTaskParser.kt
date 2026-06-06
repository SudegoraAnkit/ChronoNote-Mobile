package com.ankitsudegora.feature.voiceparser

data class ParseResult(
    val title: String,
    val isHabit: Boolean,
    val isGoodHabit: Boolean = true,
    val extractedHour: Int? = null,
    val extractedMinute: Int? = null
)

object LocalTaskParser {
    // Habit triggers across English, Hinglish, and Arabic
    private val habitKeywords = listOf(
        "every day", "daily", "everyday", "always",
        "roz", "har din", "harkoi din", "daily check", "hamesha", "रोज", "हर दिन", "रोजाना",
        "kull yawm", "yawmiyan", "yawm", "كل يوم", "يوميا"
    )

    // Bad habits keywords targeting avoidance/reduction
    private val badHabitKeywords = listOf(
        "stop", "avoid", "quit", "resist", "no more", "don't", "dont",
        "smoke", "smoking", "drink", "drinking", "alcohol", "junk", "sugar", "bad", "angry", "anger",
        "band karo", "roko", "mat karo", "parhez", "bando", "tark",
        "تجنب", "إقلاع", "لا تدخن"
    )

    fun parse(input: String): ParseResult {
        val lowercaseInput = input.lowercase()
        
        // Determine if it is a habit
        val isHabit = habitKeywords.any { lowercaseInput.contains(it) }
        
        // Determine if it is a bad habit
        val isGoodHabit = !badHabitKeywords.any { lowercaseInput.contains(it) }

        var hour: Int? = null
        var minute: Int? = null

        // 1. Match English pattern: "at 5 pm", "at 9 am", "at 14:30"
        val timeRegexEn = Regex("at\\s+(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?")
        val matchEn = timeRegexEn.find(lowercaseInput)
        if (matchEn != null) {
            var h = matchEn.groupValues[1].toInt()
            val mStr = matchEn.groupValues[2]
            val ampm = matchEn.groupValues[3]
            val m = if (mStr.isNotEmpty()) mStr.toInt() else 0

            if (ampm == "pm" && h < 12) h += 12
            if (ampm == "am" && h == 12) h = 0

            hour = h
            minute = m
        } else {
            // 2. Match Hindi/Hinglish pattern: "5 baje", "बजे", "9:30 baje"
            val timeRegexHi = Regex("(\\d{1,2})(?::(\\d{2}))?\\s*(?:baje|बजे)")
            val matchHi = timeRegexHi.find(lowercaseInput)
            if (matchHi != null) {
                val h = matchHi.groupValues[1].toInt()
                val mStr = matchHi.groupValues[2]
                val m = if (mStr.isNotEmpty()) mStr.toInt() else 0
                
                var finalHour = h
                if (lowercaseInput.contains("shaam") || lowercaseInput.contains("raat") || 
                    lowercaseInput.contains("evening") || lowercaseInput.contains("night")) {
                    if (h < 12) finalHour += 12
                }
                hour = finalHour
                minute = m
            } else if (lowercaseInput.contains("subah") || lowercaseInput.contains("morning")) {
                hour = 8
                minute = 0
            } else if (lowercaseInput.contains("shaam") || lowercaseInput.contains("evening")) {
                hour = 18
                minute = 0
            }
        }

        // Clean up title from parsing triggers for display
        var cleanTitle = input
        val removePatterns = listOf(
            Regex("(?i)\\bat\\s+\\d{1,2}(?::\\d{2})?\\s*(?:am|pm)?\\b"),
            Regex("(?i)\\b\\d{1,2}(?::\\d{2})?\\s*(?:baje|बजे)\\b"),
            Regex("(?i)\\b(?:every day|daily|everyday|roz|har din|kull yawm|كل يوم|يوميا|रोज)\\b")
        )
        
        for (pattern in removePatterns) {
            cleanTitle = pattern.replace(cleanTitle, "")
        }
        
        cleanTitle = cleanTitle.replace(Regex("\\s+"), " ").trim()
        if (cleanTitle.isEmpty()) {
            cleanTitle = input.trim()
        }

        return ParseResult(
            title = cleanTitle,
            isHabit = isHabit,
            isGoodHabit = isGoodHabit,
            extractedHour = hour,
            extractedMinute = minute
        )
    }
}
