package com.example.domain.diff

import org.json.JSONArray
import org.json.JSONObject

sealed class DiffOp {
    abstract val text: String

    data class Keep(override val text: String) : DiffOp()
    data class Add(override val text: String) : DiffOp()
    data class Delete(override val text: String) : DiffOp()
}

object DiffEngine {

    /**
     * Computes the difference between oldText and newText using a word-level LCS algorithm.
     */
    fun computeDiff(oldText: String, newText: String): List<DiffOp> {
        val oldTokens = tokenize(oldText)
        val newTokens = tokenize(newText)

        val n = oldTokens.size
        val m = newTokens.size

        // DP table for LCS
        val dp = Array(n + 1) { IntArray(m + 1) }

        for (i in 1..n) {
            for (j in 1..m) {
                if (oldTokens[i - 1] == newTokens[j - 1]) {
                    dp[i][j] = dp[i - 1][j - 1] + 1
                } else {
                    dp[i][j] = maxOf(dp[i - 1][j], dp[i][j - 1])
                }
            }
        }

        // Backtrack to build the diff operations
        val result = mutableListOf<DiffOp>()
        var i = n
        var j = m

        while (i > 0 || j > 0) {
            if (i > 0 && j > 0 && oldTokens[i - 1] == newTokens[j - 1]) {
                result.add(DiffOp.Keep(oldTokens[i - 1]))
                i--
                j--
            } else if (j > 0 && (i == 0 || dp[i][j - 1] >= dp[i - 1][j])) {
                result.add(DiffOp.Add(newTokens[j - 1]))
                j--
            } else {
                result.add(DiffOp.Delete(oldTokens[i - 1]))
                i--
            }
        }

        result.reverse()
        return compressDiffOps(result)
    }

    /**
     * Tokenizes text into words, spaces, and punctuation to preserve exact formatting in diffs.
     */
    private fun tokenize(text: String): List<String> {
        val tokens = mutableListOf<String>()
        val currentToken = StringBuilder()
        var lastCharType: CharType? = null

        for (char in text) {
            val charType = when {
                char.isLetterOrDigit() -> CharType.ALPHANUM
                char.isWhitespace() -> CharType.WHITESPACE
                else -> CharType.PUNCTUATION
            }

            if (lastCharType != null && charType != lastCharType) {
                tokens.add(currentToken.toString())
                currentToken.clear()
            }
            currentToken.append(char)
            lastCharType = charType
        }
        if (currentToken.isNotEmpty()) {
            tokens.add(currentToken.toString())
        }
        return tokens
    }

    private enum class CharType { ALPHANUM, WHITESPACE, PUNCTUATION }

    /**
     * Compresses consecutive operations of the same type to make rendering more efficient.
     */
    private fun compressDiffOps(ops: List<DiffOp>): List<DiffOp> {
        if (ops.isEmpty()) return emptyList()

        val compressed = mutableListOf<DiffOp>()
        var currentOp = ops[0]

        for (k in 1 until ops.size) {
            val nextOp = ops[k]
            if (currentOp::class == nextOp::class) {
                currentOp = when (currentOp) {
                    is DiffOp.Keep -> DiffOp.Keep(currentOp.text + nextOp.text)
                    is DiffOp.Add -> DiffOp.Add(currentOp.text + nextOp.text)
                    is DiffOp.Delete -> DiffOp.Delete(currentOp.text + nextOp.text)
                }
            } else {
                compressed.add(currentOp)
                currentOp = nextOp
            }
        }
        compressed.add(currentOp)
        return compressed
    }

    /**
     * Serializes a list of DiffOps to a JSON String.
     */
    fun serializeDiff(ops: List<DiffOp>): String {
        val array = JSONArray()
        for (op in ops) {
            val obj = JSONObject()
            val type = when (op) {
                is DiffOp.Keep -> "keep"
                is DiffOp.Add -> "add"
                is DiffOp.Delete -> "del"
            }
            obj.put("t", type)
            obj.put("v", op.text)
            array.put(obj)
        }
        return array.toString()
    }

    /**
     * Deserializes a list of DiffOps from a JSON String.
     */
    fun deserializeDiff(jsonStr: String): List<DiffOp> {
        val ops = mutableListOf<DiffOp>()
        try {
            val array = JSONArray(jsonStr)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val type = obj.getString("t")
                val value = obj.getString("v")
                val op = when (type) {
                    "keep" -> DiffOp.Keep(value)
                    "add" -> DiffOp.Add(value)
                    "del" -> DiffOp.Delete(value)
                    else -> null
                }
                if (op != null) ops.add(op)
            }
        } catch (e: Exception) {
            // Fallback to plain text keep if error
            ops.add(DiffOp.Keep(jsonStr))
        }
        return ops
    }
}
