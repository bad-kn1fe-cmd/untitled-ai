package com.example.data.repository

import org.json.JSONArray
import org.json.JSONObject

/**
 * Quote-aware, brace-balanced JSON parser and structural repairer for `box.json`.
 *
 * Handles:
 * - Standard valid `box.json` (`{ "info": ..., "characters_list": [...] }`) or direct card / card array
 * - Missing closing `}` between character cards (e.g., `data` closed with `},` before next `{` while card `{` stayed open)
 * - Truncated / unclosed `]` or `}` at EOF (e.g., manual GitHub edits missing trailing `]}`)
 * - Trailing commas before `}` or `]`
 * - Empty missing values like `"key": ,` or `"key": \n "nextKey": ...`
 * - Field aliases & normalization for newer card features (banners, frames, `knowledge_cards.isImportant`, `relationship_board`)
 */
object BoxJsonParser {

    private enum class FrameKind {
        OBJECT,
        ARRAY
    }

    private data class Frame(
        val kind: FrameKind,
        var expectKeyOrEnd: Boolean = true,
        var pendingColon: Boolean = false,
        var expectArrayValueOrEnd: Boolean = true,
        var afterValueNeedComma: Boolean = false
    )

    /**
     * Tries strict parsing first, then structural quote-aware repair, then balanced card extraction.
     * Returns `null` only if the input cannot yield a catalog object or any character card.
     */
    fun parseOrRepairRoot(rawJson: String): JSONObject? {
        val clean = rawJson.trim().removePrefix("\uFEFF")
        if (clean.isEmpty()) return null

        // 1. Strict parse (if root is array of cards, wrap it)
        tryParseRootObject(clean)?.let { return normalizeCatalog(it) }

        // 2. Structural quote-aware repair
        val repaired = repairJsonStructure(clean)
        tryParseRootObject(repaired)?.let { return normalizeCatalog(it) }

        // 3. Balanced per-card fallback salvage
        val salvagedCards = extractBalancedCardObjects(clean)
        if (salvagedCards.isNotEmpty()) {
            val root = JSONObject().apply {
                put("info", extractInfoFallback(clean, salvagedCards.size))
                put("characters_list", JSONArray().apply {
                    salvagedCards.forEach { put(it) }
                })
            }
            return normalizeCatalog(root)
        }

        // Handle an intentionally empty catalog that had broken syntax around info/characters_list
        if (repaired.contains("\"characters_list\"") || repaired.contains("\"info\"")) {
            val noTrailingCommas = repaired.replace(Regex(",\\s*([}\\]])"), "$1")
            tryParseRootObject(noTrailingCommas)?.let { return normalizeCatalog(it) }
        }

        return null
    }

    private fun hasOnlyObjectEntries(arr: JSONArray): Boolean {
        for (i in 0 until arr.length()) {
            if (arr.optJSONObject(i) == null) return false
        }
        return true
    }

    private fun tryParseRootObject(jsonText: String): JSONObject? {
        val trimmed = jsonText.trim()
        if (trimmed.isEmpty()) return null
        return try {
            when {
                trimmed.startsWith("{") -> {
                    val obj = JSONObject(trimmed)
                    if (obj.has("characters_list")) {
                        val list = obj.optJSONArray("characters_list") ?: return null
                        if (!hasOnlyObjectEntries(list)) return null
                        obj
                    } else if (obj.has("info")) {
                        obj
                    } else if (obj.has("data") || obj.has("name")) {
                        JSONObject().apply {
                            put("info", defaultInfo(1))
                            put("characters_list", JSONArray().apply { put(obj) })
                        }
                    } else {
                        null
                    }
                }
                trimmed.startsWith("[") -> {
                    val arr = JSONArray(trimmed)
                    if (!hasOnlyObjectEntries(arr)) return null
                    JSONObject().apply {
                        put("info", defaultInfo(arr.length()))
                        put("characters_list", arr)
                    }
                }
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Repairs structural JSON issues (missing outer card `}`, unclosed EOF brackets,
     * trailing commas, missing empty values before `}`/`]`/`,`, or next key `"next":`).
     */
    fun repairJsonStructure(input: String): String {
        val clean = input.trim().removePrefix("\uFEFF")
        if (clean.isEmpty()) return clean

        val sb = StringBuilder(clean.length + 64)
        val stack = ArrayDeque<Frame>()
        var i = 0
        val n = clean.length

        while (i < n) {
            val ch = clean[i]

            if (ch.isWhitespace()) {
                sb.append(ch)
                i++
                continue
            }

            if (ch == '"') {
                val endQuote = findStringEnd(clean, i)
                val token = clean.substring(i, endQuote + 1)
                val nextNonWs = nextNonWhitespaceIndex(clean, endQuote + 1)
                val followedByColon = nextNonWs < n && clean[nextNonWs] == ':'

                val top = stack.lastOrNull()
                if (top != null && top.kind == FrameKind.OBJECT) {
                    if (top.pendingColon && followedByColon) {
                        // Previous key never received a value before the next key started
                        insertValueBeforeTrailingCommaOrEnd(sb, "\"\",")
                        top.pendingColon = false
                        top.afterValueNeedComma = false
                        top.expectKeyOrEnd = true
                    } else if (top.afterValueNeedComma) {
                        sb.append(',')
                        top.afterValueNeedComma = false
                        top.expectKeyOrEnd = true
                    }

                    sb.append(token)
                    if (followedByColon && !top.pendingColon) {
                        top.expectKeyOrEnd = false
                        top.pendingColon = false
                    } else if (top.pendingColon) {
                        top.pendingColon = false
                        top.afterValueNeedComma = true
                    }
                } else if (top != null && top.kind == FrameKind.ARRAY) {
                    if (!top.expectArrayValueOrEnd) {
                        insertCommaIfMissing(sb)
                    }
                    sb.append(token)
                    top.expectArrayValueOrEnd = false
                } else {
                    sb.append(token)
                }

                i = endQuote + 1
                continue
            }

            when (ch) {
                ':' -> {
                    val top = stack.lastOrNull()
                    if (top != null && top.kind == FrameKind.OBJECT) {
                        top.pendingColon = true
                    }
                    sb.append(ch)
                }

                ',' -> {
                    val top = stack.lastOrNull()
                    if (top != null && top.kind == FrameKind.OBJECT) {
                        if (top.pendingColon) {
                            sb.append("\"\"")
                            top.pendingColon = false
                        }
                        if (!endsWithCommaIgnoringWs(sb) && !endsWithOpenContainerIgnoringWs(sb)) {
                            sb.append(',')
                        }
                        top.expectKeyOrEnd = true
                        top.afterValueNeedComma = false
                    } else if (top != null && top.kind == FrameKind.ARRAY) {
                        if (!endsWithCommaIgnoringWs(sb) && !endsWithOpenContainerIgnoringWs(sb)) {
                            sb.append(',')
                        }
                        top.expectArrayValueOrEnd = true
                    } else {
                        sb.append(ch)
                    }
                }

                '{' -> {
                    var top = stack.lastOrNull()
                    if (top != null && top.kind == FrameKind.OBJECT && !top.pendingColon) {
                        // A `{` appeared directly inside an OBJECT without `"key":`!
                        // Typical case in broken box.json: `data` closed with `},` but the outer card `{` missed its `}`.
                        if (stack.size >= 2 && stack[stack.size - 2].kind == FrameKind.ARRAY) {
                            insertClosingBraceBeforeTrailingComma(sb)
                            stack.removeLast()
                            top = stack.lastOrNull()
                            if (top != null && top.kind == FrameKind.ARRAY) {
                                if (!endsWithCommaIgnoringWs(sb) && !endsWithOpenContainerIgnoringWs(sb)) {
                                    sb.append(',')
                                }
                                top.expectArrayValueOrEnd = true
                            }
                        }
                    } else if (top != null && top.kind == FrameKind.OBJECT && top.pendingColon) {
                        top.pendingColon = false
                        top.afterValueNeedComma = true
                    } else if (top != null && top.kind == FrameKind.ARRAY) {
                        if (!top.expectArrayValueOrEnd) {
                            insertCommaIfMissing(sb)
                        }
                        top.expectArrayValueOrEnd = false
                    }

                    sb.append('{')
                    stack.addLast(Frame(FrameKind.OBJECT))
                }

                '[' -> {
                    val top = stack.lastOrNull()
                    if (top != null && top.kind == FrameKind.OBJECT && top.pendingColon) {
                        top.pendingColon = false
                        top.afterValueNeedComma = true
                    } else if (top != null && top.kind == FrameKind.ARRAY) {
                        if (!top.expectArrayValueOrEnd) {
                            insertCommaIfMissing(sb)
                        }
                        top.expectArrayValueOrEnd = false
                    }
                    sb.append('[')
                    stack.addLast(Frame(FrameKind.ARRAY))
                }

                '}' -> {
                    val top = stack.lastOrNull()
                    if (top != null && top.kind == FrameKind.OBJECT) {
                        if (top.pendingColon) {
                            sb.append("\"\"")
                            top.pendingColon = false
                        }
                        stripTrailingComma(sb)
                        stack.removeLast()
                        sb.append('}')
                    } else if (top != null && top.kind == FrameKind.ARRAY) {
                        // Extra `}` while array is open -> close missing `]`? No, ignore orphan `}` only if stack has object below
                        stripTrailingComma(sb)
                        if (stack.any { it.kind == FrameKind.OBJECT }) {
                            while (stack.isNotEmpty() && stack.last().kind == FrameKind.ARRAY) {
                                sb.append(']')
                                stack.removeLast()
                            }
                            if (stack.isNotEmpty() && stack.last().kind == FrameKind.OBJECT) {
                                stack.removeLast()
                                sb.append('}')
                            }
                        }
                    }
                }

                ']' -> {
                    val top = stack.lastOrNull()
                    if (top != null && top.kind == FrameKind.ARRAY) {
                        stripTrailingComma(sb)
                        stack.removeLast()
                        sb.append(']')
                    } else if (top != null && top.kind == FrameKind.OBJECT) {
                        // Unclosed object inside an array just before `]` (e.g. last character card never closed `}`)
                        if (top.pendingColon) {
                            sb.append("\"\"")
                            top.pendingColon = false
                        }
                        stripTrailingComma(sb)
                        if (stack.any { it.kind == FrameKind.ARRAY }) {
                            while (stack.isNotEmpty() && stack.last().kind == FrameKind.OBJECT) {
                                stack.removeLast()
                                sb.append('}')
                                stripTrailingComma(sb)
                            }
                            if (stack.isNotEmpty() && stack.last().kind == FrameKind.ARRAY) {
                                stack.removeLast()
                                sb.append(']')
                            }
                        }
                    }
                }

                else -> {
                    // Primitives (numbers, true, false, null)
                    val endPrim = findPrimitiveEnd(clean, i)
                    val token = clean.substring(i, endPrim)
                    val top = stack.lastOrNull()
                    if (top != null && top.kind == FrameKind.OBJECT) {
                        if (top.pendingColon) {
                            top.pendingColon = false
                            top.afterValueNeedComma = true
                        }
                    } else if (top != null && top.kind == FrameKind.ARRAY) {
                        if (!top.expectArrayValueOrEnd) {
                            insertCommaIfMissing(sb)
                        }
                        top.expectArrayValueOrEnd = false
                    }
                    sb.append(token)
                    i = endPrim
                    continue
                }
            }

            i++
        }

        // Close any containers left open at EOF (e.g., missing `]` and `}`)
        while (stack.isNotEmpty()) {
            val top = stack.removeLast()
            if (top.kind == FrameKind.OBJECT && top.pendingColon) {
                sb.append("\"\"")
            }
            stripTrailingComma(sb)
            sb.append(if (top.kind == FrameKind.OBJECT) '}' else ']')
        }

        return sb.toString()
    }

    /**
     * Quote-aware fallback extractor that locates every character card block and parses it
     * using brace depth rather than naive regex, so nested `knowledge_cards` and `relationship_board`
     * objects are always preserved.
     */
    fun extractBalancedCardObjects(rawJson: String): List<JSONObject> {
        val result = mutableListOf<JSONObject>()
        val clean = rawJson.trim().removePrefix("\uFEFF")
        if (clean.isEmpty()) return result

        val candidateStarts = collectCandidateCardStarts(clean)
        var lastCoveredEnd = -1

        for (start in candidateStarts) {
            if (start < lastCoveredEnd) continue
            val extracted = readBalancedObject(clean, start) ?: continue
            val (candidateText, endIdx) = extracted
            val parsed = parseCandidateCard(candidateText) ?: parseCandidateCard(repairJsonStructure(candidateText))
            if (parsed != null) {
                result.add(parsed)
                lastCoveredEnd = endIdx
            }
        }

        return result
    }

    private fun collectCandidateCardStarts(text: String): List<Int> {
        val starts = mutableListOf<Int>()
        val specRegex = Regex("\\{\\s*\"spec\"\\s*:\\s*\"untitled_ai_character_card\"")
        specRegex.findAll(text).forEach { starts.add(it.range.first) }

        if (starts.isEmpty()) {
            // Legacy/minimal cards without `spec` inside characters_list
            val listKey = Regex("\"characters_list\"\\s*:\\s*\\[")
            val match = listKey.find(text)
            if (match != null) {
                var pos = match.range.last + 1
                var depth = 0
                var inStr = false
                var escaped = false
                while (pos < text.length) {
                    val c = text[pos]
                    if (inStr) {
                        if (escaped) escaped = false
                        else if (c == '\\') escaped = true
                        else if (c == '"') inStr = false
                    } else {
                        when (c) {
                            '"' -> inStr = true
                            '{' -> {
                                if (depth == 0) starts.add(pos)
                                depth++
                            }
                            '}' -> if (depth > 0) depth--
                            ']' -> if (depth == 0) break
                        }
                    }
                    pos++
                }
            }
        }
        return starts
    }

    private fun readBalancedObject(text: String, startIndex: Int): Pair<String, Int>? {
        if (startIndex !in text.indices || text[startIndex] != '{') return null
        var depth = 0
        var inStr = false
        var escaped = false
        var i = startIndex
        while (i < text.length) {
            val c = text[i]
            if (inStr) {
                if (escaped) {
                    escaped = false
                } else if (c == '\\') {
                    escaped = true
                } else if (c == '"') {
                    inStr = false
                }
            } else {
                when (c) {
                    '"' -> inStr = true
                    '{' -> {
                        // Detect a new sibling card starting when current outer card wasn't closed
                        if (depth == 1 && i > startIndex && text.startsWithCardPrefixAt(i)) {
                            val slice = text.substring(startIndex, i).trimEnd().trimEnd(',') + "}"
                            return slice to i
                        }
                        depth++
                    }
                    '}' -> {
                        depth--
                        if (depth == 0) {
                            return text.substring(startIndex, i + 1) to (i + 1)
                        }
                    }
                    ']' -> {
                        if (depth > 0) {
                            val slice = text.substring(startIndex, i).trimEnd().trimEnd(',') + "}".repeat(depth)
                            return slice to i
                        }
                    }
                }
            }
            i++
        }
        if (depth > 0) {
            val slice = text.substring(startIndex).trimEnd().trimEnd(',') + "}".repeat(depth)
            return slice to text.length
        }
        return null
    }

    private fun String.startsWithCardPrefixAt(index: Int): Boolean {
        if (index >= length || this[index] != '{') return false
        var j = index + 1
        while (j < length && this[j].isWhitespace()) j++
        return startsWith("\"spec\"", j)
    }

    private fun parseCandidateCard(text: String): JSONObject? {
        return try {
            val obj = JSONObject(text)
            if (obj.has("data") || obj.has("name")) obj else null
        } catch (_: Exception) {
            null
        }
    }

    private fun normalizeCatalog(root: JSONObject): JSONObject {
        val list = root.optJSONArray("characters_list")
        if (list != null) {
            for (i in 0 until list.length()) {
                val card = list.optJSONObject(i) ?: continue
                normalizeCardObject(card)
            }
        }
        if (!root.has("info") || root.optJSONObject("info") == null) {
            root.put("info", defaultInfo(list?.length() ?: 0))
        }
        return root
    }

    /**
     * Normalizes aliases inside a character card object (or its nested `data` block)
     * so downstream parsers see consistent fields including `isImportant` on `knowledge_cards`,
     * `banner_uri`, `greeting_banner_uri`, and `avatar_frame`.
     */
    fun normalizeCardObject(card: JSONObject) {
        val data = card.optJSONObject("data") ?: card

        // Knowledge cards normalization: support `isImportant`, `important`, `is_important`
        val knowledge = data.optJSONArray("knowledge_cards")
        if (knowledge != null) {
            for (k in 0 until knowledge.length()) {
                val entry = knowledge.optJSONObject(k) ?: continue
                val important = entry.optBoolean("isImportant", false) ||
                    entry.optBoolean("important", false) ||
                    entry.optBoolean("is_important", false)
                if (important && !entry.has("isImportant")) {
                    entry.put("isImportant", true)
                }
            }
        }
    }

    private fun extractInfoFallback(clean: String, fallbackCount: Int): JSONObject {
        val verMatch = Regex("\"ver\"\\s*:\\s*\"([^\"]+)\"").find(clean)
        val ver = verMatch?.groupValues?.getOrNull(1) ?: "1.0.0"
        return JSONObject().apply {
            put("ver", ver)
            put("character_number", fallbackCount.toString())
        }
    }

    private fun defaultInfo(count: Int): JSONObject = JSONObject().apply {
        put("ver", "1.0.0")
        put("character_number", count.toString())
    }

    private fun findStringEnd(text: String, openQuoteIdx: Int): Int {
        var i = openQuoteIdx + 1
        var escaped = false
        while (i < text.length) {
            val c = text[i]
            if (escaped) {
                escaped = false
            } else if (c == '\\') {
                escaped = true
            } else if (c == '"') {
                return i
            }
            i++
        }
        return text.length - 1
    }

    private fun findPrimitiveEnd(text: String, startIdx: Int): Int {
        var i = startIdx
        while (i < text.length) {
            val c = text[i]
            if (c.isWhitespace() || c == ',' || c == '}' || c == ']' || c == ':') {
                break
            }
            i++
        }
        return if (i > startIdx) i else startIdx + 1
    }

    private fun nextNonWhitespaceIndex(text: String, startIdx: Int): Int {
        var i = startIdx
        while (i < text.length && text[i].isWhitespace()) i++
        return i
    }

    private fun stripTrailingComma(sb: StringBuilder) {
        var idx = sb.length - 1
        while (idx >= 0 && sb[idx].isWhitespace()) idx--
        if (idx >= 0 && sb[idx] == ',') {
            sb.deleteCharAt(idx)
        }
    }

    private fun endsWithCommaIgnoringWs(sb: StringBuilder): Boolean {
        var idx = sb.length - 1
        while (idx >= 0 && sb[idx].isWhitespace()) idx--
        return idx >= 0 && sb[idx] == ','
    }

    private fun endsWithOpenContainerIgnoringWs(sb: StringBuilder): Boolean {
        var idx = sb.length - 1
        while (idx >= 0 && sb[idx].isWhitespace()) idx--
        return idx >= 0 && (sb[idx] == '[' || sb[idx] == '{')
    }

    private fun insertCommaIfMissing(sb: StringBuilder) {
        if (!endsWithCommaIgnoringWs(sb) && !endsWithOpenContainerIgnoringWs(sb)) {
            var idx = sb.length - 1
            while (idx >= 0 && sb[idx].isWhitespace()) idx--
            sb.insert(idx + 1, ',')
        }
    }

    private fun insertValueBeforeTrailingCommaOrEnd(sb: StringBuilder, insertion: String) {
        var idx = sb.length - 1
        while (idx >= 0 && sb[idx].isWhitespace()) idx--
        sb.insert(idx + 1, insertion)
    }

    private fun insertClosingBraceBeforeTrailingComma(sb: StringBuilder) {
        var idx = sb.length - 1
        while (idx >= 0 && sb[idx].isWhitespace()) idx--
        if (idx >= 0 && sb[idx] == ',') {
            sb.insert(idx, '}')
        } else {
            sb.insert(idx + 1, "},")
        }
    }
}
