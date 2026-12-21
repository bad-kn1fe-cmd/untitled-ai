package com.example.ai.engine

import com.example.data.local.entity.LorebookEntity
import com.example.data.local.entity.LorebookEntryEntity
import kotlin.random.Random

data class CompiledLorebookContext(
    val topSection: String = "",
    val beforeCharSection: String = "",
    val afterCharSection: String = "",
    val bottomSection: String = ""
) {
    val isEmpty: Boolean
        get() = topSection.isBlank() && beforeCharSection.isBlank() && afterCharSection.isBlank() && bottomSection.isBlank()
}

object LorebookEngine {

    private const val MAX_RECURSION_DEPTH = 3
    private const val CHARS_PER_TOKEN = 3.5

    fun evaluate(
        lorebooks: List<Pair<LorebookEntity, List<LorebookEntryEntity>>>,
        recentMessages: List<String>,
        charName: String,
        userName: String
    ): CompiledLorebookContext {
        if (lorebooks.isEmpty()) return CompiledLorebookContext()

        val topParts = mutableListOf<String>()
        val beforeCharParts = mutableListOf<String>()
        val afterCharParts = mutableListOf<String>()
        val bottomParts = mutableListOf<String>()

        for ((book, entries) in lorebooks) {
            if (!book.isEnabled || entries.isEmpty()) continue

            val scanMessages = recentMessages.takeLast(book.scanDepth.coerceIn(1, 50))
            val baseCorpus = scanMessages.joinToString("\n")

            val activated = evaluateSingleBook(book, entries, baseCorpus)
            if (activated.isEmpty()) continue

            // Respect token budget (0 = unlimited)
            val charLimit = if (book.tokenBudget > 0) (book.tokenBudget * CHARS_PER_TOKEN).toInt() else Int.MAX_VALUE
            var usedChars = 0

            val sorted = activated.sortedWith(
                compareByDescending<LorebookEntryEntity> { it.isConstant }
                    .thenBy { it.insertionOrder }
                    .thenBy { it.id }
            )

            for (entry in sorted) {
                val formattedContent = RoleplayPromptBuilder.formatText(entry.content.trim(), charName, userName)
                if (formattedContent.isBlank()) continue
                if (usedChars + formattedContent.length > charLimit && usedChars > 0) continue

                usedChars += formattedContent.length
                val line = if (entry.name.isNotBlank()) {
                    "[${entry.name.trim()}]: $formattedContent"
                } else {
                    formattedContent
                }

                when (entry.position) {
                    "top" -> topParts.add(line)
                    "after_char" -> afterCharParts.add(line)
                    "bottom" -> bottomParts.add(line)
                    else -> beforeCharParts.add(line)
                }
            }
        }

        return CompiledLorebookContext(
            topSection = topParts.joinToString("\n"),
            beforeCharSection = beforeCharParts.joinToString("\n"),
            afterCharSection = afterCharParts.joinToString("\n"),
            bottomSection = bottomParts.joinToString("\n")
        )
    }

    private fun evaluateSingleBook(
        book: LorebookEntity,
        entries: List<LorebookEntryEntity>,
        baseCorpus: String
    ): List<LorebookEntryEntity> {
        val enabledEntries = entries.filter { it.isEnabled && it.content.isNotBlank() }
        if (enabledEntries.isEmpty()) return emptyList()

        val activatedIds = linkedSetOf<Long>()
        val activatedList = mutableListOf<LorebookEntryEntity>()
        var currentCorpus = baseCorpus

        val passes = if (book.recursiveScanning) MAX_RECURSION_DEPTH else 1

        for (pass in 0 until passes) {
            var addedInPass = false
            val newlyActivatedTexts = StringBuilder()

            for (entry in enabledEntries) {
                val entryKey = if (entry.id != 0L) entry.id else entry.hashCode().toLong()
                if (entryKey in activatedIds) continue

                if (entry.probability < 100) {
                    if (entry.probability <= 0) continue
                    if (Random.nextInt(1, 101) > entry.probability) continue
                }

                val isMatched = if (entry.isConstant) {
                    true
                } else {
                    matchesEntry(book, entry, currentCorpus)
                }

                if (isMatched) {
                    activatedIds.add(entryKey)
                    activatedList.add(entry)
                    newlyActivatedTexts.append("\n").append(entry.content)
                    addedInPass = true
                }
            }

            if (!addedInPass) break
            currentCorpus = "$currentCorpus\n$newlyActivatedTexts"
        }

        return activatedList
    }

    private fun matchesEntry(
        book: LorebookEntity,
        entry: LorebookEntryEntity,
        corpus: String
    ): Boolean {
        if (corpus.isBlank()) return false

        val primaryKeys = splitKeys(entry.keys)
        if (primaryKeys.isEmpty()) return false

        val caseSensitive = entry.caseSensitive ?: book.caseSensitive
        val wholeWords = entry.matchWholeWords ?: book.matchWholeWords

        val primaryMatched = primaryKeys.any { key ->
            matchSingleKey(key, corpus, entry.useRegex, caseSensitive, wholeWords)
        }
        if (!primaryMatched) return false

        if (!entry.isSelective) return true

        val secondaryKeys = splitKeys(entry.secondaryKeys)
        if (secondaryKeys.isEmpty()) return true

        val secMatches = secondaryKeys.map { key ->
            matchSingleKey(key, corpus, entry.useRegex, caseSensitive, wholeWords)
        }

        return when (entry.selectiveLogic) {
            0 -> secMatches.any { it }       // AND ANY
            1 -> !secMatches.all { it }      // NOT ALL
            2 -> secMatches.none { it }      // NOT ANY
            3 -> secMatches.all { it }       // AND ALL
            else -> secMatches.any { it }
        }
    }

    private fun splitKeys(raw: String): List<String> {
        return raw.split(",").map { it.trim() }.filter { it.isNotBlank() }
    }

    private fun matchSingleKey(
        key: String,
        corpus: String,
        useRegex: Boolean,
        caseSensitive: Boolean,
        wholeWords: Boolean
    ): Boolean {
        // Support SillyTavern inline /regex/flags syntax even if useRegex is false
        if (key.startsWith("/") && key.lastIndexOf("/") > 1) {
            val lastSlash = key.lastIndexOf("/")
            val patternStr = key.substring(1, lastSlash)
            val flagsStr = key.substring(lastSlash + 1)
            val options = mutableSetOf<RegexOption>()
            if (flagsStr.contains("i") || !caseSensitive) options.add(RegexOption.IGNORE_CASE)
            if (flagsStr.contains("m")) options.add(RegexOption.MULTILINE)
            if (flagsStr.contains("s")) options.add(RegexOption.DOT_MATCHES_ALL)
            return try {
                Regex(patternStr, options).containsMatchIn(corpus)
            } catch (_: Exception) {
                false
            }
        }

        if (useRegex) {
            val options = if (caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
            return try {
                Regex(key, options).containsMatchIn(corpus)
            } catch (_: Exception) {
                false
            }
        }

        if (wholeWords) {
            val escaped = Regex.escape(key)
            val options = if (caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
            return try {
                Regex("""(?<!\p{L})$escaped(?!\p{L})""", options).containsMatchIn(corpus)
            } catch (_: Exception) {
                corpus.contains(key, ignoreCase = !caseSensitive)
            }
        }

        return corpus.contains(key, ignoreCase = !caseSensitive)
    }
}
