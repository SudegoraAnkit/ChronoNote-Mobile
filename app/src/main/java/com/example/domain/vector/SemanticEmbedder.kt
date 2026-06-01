package com.example.domain.vector

import kotlin.math.sqrt

object SemanticEmbedder {
    const val DIMENSIONS = 16

    // Precompiled concept indices:
    // 0: WORK / MANAGEMENT, 1: PERSONAL / HOME, 2: TECHNICAL / DEV, 3: FINANCE / YC
    // 4: AUTOMOTIVE / REPAIR, 5: HEALTH / FITNESS, 6: SOCIAL / FRIENDS, 7: CREATIVE / DESIGN
    // 8: URGENT / FOCUS, 9: LEARNING / STUDY, 10: TRAVEL / EXPEDITION, 11: MUSIC / AUDIO
    // 12: TRASH / ARCHIVE, 13: SHOPPING / UTILITIES, 14: NATURE / OUTDOORS, 15: RELAX / MEDITATION

    private val CONCEPT_MAP: Map<String, FloatArray> = mapOf(
        // Work
        "work" to floatArray(0, 1.0f), "job" to floatArray(0, 0.9f), "office" to floatArray(0, 0.9f),
        "task" to floatArray(0, 0.8f), "project" to floatArray(0, 0.8f), "manager" to floatArray(0, 0.8f),
        "client" to floatArray(0, 0.8f), "meeting" to floatArray(0, 0.9f), "schedule" to floatArray(0, 0.7f),
        "productivity" to floatArray(0, 1.0f), "pitch" to floatArray(0, 0.7f, 3, 0.8f),

        // Personal
        "home" to floatArray(1, 1.0f), "house" to floatArray(1, 0.9f), "family" to floatArray(1, 0.9f),
        "personal" to floatArray(1, 0.8f), "clean" to floatArray(1, 0.7f), "laundry" to floatArray(1, 0.8f),

        // Technical / Dev
        "app" to floatArray(2, 1.0f), "code" to floatArray(2, 1.0f), "bug" to floatArray(2, 0.9f),
        "dev" to floatArray(2, 0.9f), "git" to floatArray(2, 0.8f), "compile" to floatArray(2, 0.8f),
        "build" to floatArray(2, 0.7f), "database" to floatArray(2, 0.9f), "software" to floatArray(2, 0.9f),
        "programming" to floatArray(2, 1.0f), "crash" to floatArray(2, 0.8f), "server" to floatArray(2, 0.9f),

        // Finance / YC
        "yc" to floatArray(3, 1.0f), "ycombinator" to floatArray(3, 1.0f), "financial" to floatArray(3, 0.9f),
        "money" to floatArray(3, 0.9f), "funding" to floatArray(3, 0.8f), "investor" to floatArray(3, 0.8f),
        "demo" to floatArray(3, 0.7f), "tax" to floatArray(3, 0.9f), "cost" to floatArray(3, 0.7f),
        "budget" to floatArray(3, 0.8f), "revenue" to floatArray(3, 0.9f),

        // Automotive / Repair
        "vehicle" to floatArray(4, 1.0f), "car" to floatArray(4, 1.0f), "mechanic" to floatArray(4, 0.9f),
        "repair" to floatArray(4, 1.0f), "fix" to floatArray(4, 0.9f), "tire" to floatArray(4, 0.8f),
        "engine" to floatArray(4, 0.9f), "garage" to floatArray(4, 0.8f), "motorcycle" to floatArray(4, 1.0f),
        "auto" to floatArray(4, 0.8f),

        // Fitness / Health
        "gym" to floatArray(5, 1.0f), "workout" to floatArray(5, 1.0f), "run" to floatArray(5, 0.8f),
        "health" to floatArray(5, 0.9f), "fitness" to floatArray(5, 0.9f), "diet" to floatArray(5, 0.8f),
        "food" to floatArray(5, 0.7f), "exercise" to floatArray(5, 1.0f), "training" to floatArray(5, 0.8f),

        // Social
        "friends" to floatArray(6, 1.0f), "social" to floatArray(6, 0.9f), "call" to floatArray(6, 0.7f),
        "meet" to floatArray(6, 0.8f), "dinner" to floatArray(6, 0.7f), "party" to floatArray(6, 0.8f),
        "relationship" to floatArray(6, 0.8f),

        // Creative / Design
        "design" to floatArray(7, 1.0f), "art" to floatArray(7, 0.9f), "ui" to floatArray(7, 0.9f),
        "layout" to floatArray(7, 0.8f), "color" to floatArray(7, 0.7f), "creative" to floatArray(7, 0.8f),
        "style" to floatArray(7, 0.7f), "beauty" to floatArray(7, 0.8f),

        // Urgent
        "urgent" to floatArray(8, 1.0f), "quick" to floatArray(8, 0.6f), "important" to floatArray(8, 0.8f),
        "critical" to floatArray(8, 0.9f), "prioritize" to floatArray(8, 0.8f), "now" to floatArray(8, 0.7f),

        // Learning
        "learn" to floatArray(9, 1.0f), "book" to floatArray(9, 0.8f), "read" to floatArray(9, 0.8f),
        "research" to floatArray(9, 0.9f), "study" to floatArray(9, 1.0f), "class" to floatArray(9, 0.7f),

        // Travel
        "travel" to floatArray(10, 1.0f), "flight" to floatArray(10, 0.9f), "trip" to floatArray(10, 0.9f),
        "ticket" to floatArray(10, 0.8f), "hotel" to floatArray(10, 0.8f), "vacation" to floatArray(10, 1.0f),

        // Music / Audio
        "music" to floatArray(11, 1.0f), "sound" to floatArray(11, 0.9f), "audio" to floatArray(11, 1.0f),
        "binaural" to floatArray(11, 1.0f), "beats" to floatArray(11, 0.8f), "noise" to floatArray(11, 0.9f),
        "focus" to floatArray(11, 0.6f, 8, 0.8f),

        // Trash
        "trash" to floatArray(12, 1.0f), "delete" to floatArray(12, 0.8f), "purge" to floatArray(12, 0.9f),
        "recover" to floatArray(12, 0.7f),

        // Shopping
        "shop" to floatArray(13, 0.9f), "groceries" to floatArray(13, 1.0f), "buy" to floatArray(13, 0.8f),
        "order" to floatArray(13, 0.7f), "store" to floatArray(13, 0.8f),

        // Nature
        "garden" to floatArray(14, 0.9f), "park" to floatArray(14, 0.8f), "walk" to floatArray(14, 0.7f),
        "nature" to floatArray(14, 1.0f), "tree" to floatArray(14, 0.8f),

        // Relax / Meditation
        "zen" to floatArray(15, 1.0f), "relax" to floatArray(15, 0.9f), "breathe" to floatArray(15, 1.0f),
        "calm" to floatArray(15, 0.9f), "sleep" to floatArray(15, 0.8f), "meditation" to floatArray(15, 1.0f),
        "peace" to floatArray(15, 0.8f)
    )

    private fun floatArray(vararg pairs: Any): FloatArray {
        val arr = FloatArray(DIMENSIONS)
        var i = 0
        while (i < pairs.size) {
            val idx = pairs[i] as Int
            val weight = pairs[i + 1] as Float
            arr[idx] = weight
            i += 2
        }
        return arr
    }

    /**
     * Embeds the text into a 16-dimensional unit vector representing semantic weights.
     */
    fun embedText(text: String): List<Float> {
        val sum = FloatArray(DIMENSIONS)
        val tokens = text.lowercase()
            .split(Regex("[^a-zA-Z]+"))
            .filter { it.isNotBlank() }

        var matchedCount = 0
        for (token in tokens) {
            val weights = CONCEPT_MAP[token]
            if (weights != null) {
                matchedCount++
                for (d in 0 until DIMENSIONS) {
                    sum[d] += weights[d]
                }
            } else {
                // Fuzzy/Substring prefix search to map variants (e.g. "repaired" -> "repair")
                val matchedEntry = CONCEPT_MAP.entries.firstOrNull { entry ->
                    token.startsWith(entry.key) && entry.key.length >= 3
                }
                if (matchedEntry != null) {
                    matchedCount++
                    for (d in 0 until DIMENSIONS) {
                        sum[d] += matchedEntry.value[d]
                    }
                }
            }
        }

        if (matchedCount == 0) {
            // Return an equal-weight baseline vector for fallback
            val baseline = List(DIMENSIONS) { 1.0f / sqrt(DIMENSIONS.toFloat()) }
            return baseline
        }

        // Normalize the vector (to unit length 1.0) so Cosine Similarity is just the dot product
        var magnitudeSquared = 0.0f
        for (d in 0 until DIMENSIONS) {
            magnitudeSquared += sum[d] * sum[d]
        }
        val magnitude = sqrt(magnitudeSquared)
        if (magnitude == 0.0f) {
            return List(DIMENSIONS) { 0.0f }
        }

        return List(DIMENSIONS) { d -> sum[d] / magnitude }
    }

    /**
     * Calculates the Cosine Similarity between two unit vectors.
     * Since the vectors are normalized, it is simply their dot product.
     */
    fun cosineSimilarity(v1: List<Float>, v2: List<Float>): Float {
        if (v1.size != DIMENSIONS || v2.size != DIMENSIONS) return 0.0f
        var dotProduct = 0.0f
        for (d in 0 until DIMENSIONS) {
            dotProduct += v1[d] * v2[d]
        }
        return dotProduct
    }
}
