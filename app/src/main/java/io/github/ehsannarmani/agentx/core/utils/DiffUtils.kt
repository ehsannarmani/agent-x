package io.github.ehsannarmani.agentx.core.utils

enum class DiffLineType {
    ADDED,      // '+' line, green highlight
    DELETED,    // '-' line, red highlight
    UNCHANGED,  // ' ' context line
    HEADER      // '@@ ... @@' hunk header
}

data class ParsedDiffLine(
    val type: DiffLineType,
    val text: String,
    val oldLineNumber: Int? = null,
    val newLineNumber: Int? = null
)

data class DiffResult(
    val linesAdded: Int,
    val linesDeleted: Int,
    val isNewFile: Boolean,
    val diffText: String,
    val parsedLines: List<ParsedDiffLine>
)

object DiffUtils {

    fun computeDiff(oldContent: String?, newContent: String, filePath: String = ""): DiffResult {
        val newLines = if (newContent.isEmpty()) emptyList() else newContent.split("\n")

        if (oldContent == null) {
            val parsed = mutableListOf<ParsedDiffLine>()
            val header = "@@ -0,0 +1,${newLines.size} @@"
            parsed.add(ParsedDiffLine(DiffLineType.HEADER, header))
            newLines.forEachIndexed { index, line ->
                parsed.add(ParsedDiffLine(DiffLineType.ADDED, line, null, index + 1))
            }
            val diffText = buildString {
                appendLine(header)
                newLines.forEach { appendLine("+$it") }
            }.trimEnd()

            return DiffResult(
                linesAdded = newLines.size,
                linesDeleted = 0,
                isNewFile = true,
                diffText = diffText,
                parsedLines = parsed
            )
        }

        val oldLines = if (oldContent.isEmpty()) emptyList() else oldContent.split("\n")
        val editScript = computeEditScript(oldLines, newLines)

        var addedCount = 0
        var deletedCount = 0
        for (item in editScript) {
            when (item.type) {
                DiffLineType.ADDED -> addedCount++
                DiffLineType.DELETED -> deletedCount++
                else -> {}
            }
        }

        if (addedCount == 0 && deletedCount == 0) {
            return DiffResult(
                linesAdded = 0,
                linesDeleted = 0,
                isNewFile = false,
                diffText = "",
                parsedLines = emptyList()
            )
        }

        val hunks = buildHunks(editScript, contextSize = 3)
        val diffText = buildString {
            for (hunk in hunks) {
                appendLine(hunk.header)
                for (line in hunk.lines) {
                    val prefix = when (line.type) {
                        DiffLineType.ADDED -> "+"
                        DiffLineType.DELETED -> "-"
                        DiffLineType.UNCHANGED -> " "
                        DiffLineType.HEADER -> ""
                    }
                    appendLine("$prefix${line.text}")
                }
            }
        }.trimEnd()

        val parsedLines = mutableListOf<ParsedDiffLine>()
        for (hunk in hunks) {
            parsedLines.add(ParsedDiffLine(DiffLineType.HEADER, hunk.header))
            parsedLines.addAll(hunk.lines)
        }

        return DiffResult(
            linesAdded = addedCount,
            linesDeleted = deletedCount,
            isNewFile = false,
            diffText = diffText,
            parsedLines = parsedLines
        )
    }

    fun parseDiffText(diffText: String): List<ParsedDiffLine> {
        if (diffText.isBlank()) return emptyList()

        val lines = diffText.lines()
        val result = mutableListOf<ParsedDiffLine>()

        var currentOldLine = 1
        var currentNewLine = 1

        for (rawLine in lines) {
            when {
                rawLine.startsWith("@@") -> {
                    val hunkHeaderRegex = Regex("""@@\s*-(\d+)(?:,\d+)?\s*\+(\d+)(?:,\d+)?\s*@@""")
                    val match = hunkHeaderRegex.find(rawLine)
                    if (match != null) {
                        currentOldLine = match.groupValues[1].toIntOrNull() ?: currentOldLine
                        currentNewLine = match.groupValues[2].toIntOrNull() ?: currentNewLine
                    }
                    result.add(ParsedDiffLine(DiffLineType.HEADER, rawLine))
                }
                rawLine.startsWith("+") -> {
                    result.add(ParsedDiffLine(DiffLineType.ADDED, rawLine.drop(1), null, currentNewLine))
                    currentNewLine++
                }
                rawLine.startsWith("-") -> {
                    result.add(ParsedDiffLine(DiffLineType.DELETED, rawLine.drop(1), currentOldLine, null))
                    currentOldLine++
                }
                rawLine.startsWith(" ") -> {
                    result.add(ParsedDiffLine(DiffLineType.UNCHANGED, rawLine.drop(1), currentOldLine, currentNewLine))
                    currentOldLine++
                    currentNewLine++
                }
                else -> {
                    result.add(ParsedDiffLine(DiffLineType.UNCHANGED, rawLine, currentOldLine, currentNewLine))
                    currentOldLine++
                    currentNewLine++
                }
            }
        }
        return result
    }

    fun extractStatsFromOutput(output: String): Pair<Int, Int> {
        if (output.isBlank()) return 0 to 0

        val statsRegex = Regex("""\+(\d+)(?:,\s*|\s+)-(\d+)""")
        val match = statsRegex.find(output)
        if (match != null) {
            val added = match.groupValues[1].toIntOrNull() ?: 0
            val deleted = match.groupValues[2].toIntOrNull() ?: 0
            return added to deleted
        }

        val addedOnlyRegex = Regex("""\+(\d+)\s*lines?""")
        val addedMatch = addedOnlyRegex.find(output)
        if (addedMatch != null) {
            val added = addedMatch.groupValues[1].toIntOrNull() ?: 0
            return added to 0
        }

        return 0 to 0
    }

    fun extractDiffFromOutput(output: String): String? {
        if (output.isBlank()) return null
        val idx = output.indexOf("@@")
        return if (idx != -1) output.substring(idx).trim() else null
    }

    private fun computeEditScript(oldLines: List<String>, newLines: List<String>): List<ParsedDiffLine> {
        var start = 0
        while (start < oldLines.size && start < newLines.size && oldLines[start] == newLines[start]) {
            start++
        }

        var oldEnd = oldLines.size - 1
        var newEnd = newLines.size - 1
        while (oldEnd >= start && newEnd >= start && oldLines[oldEnd] == newLines[newEnd]) {
            oldEnd--
            newEnd--
        }

        val result = mutableListOf<ParsedDiffLine>()
        for (k in 0 until start) {
            result.add(ParsedDiffLine(DiffLineType.UNCHANGED, oldLines[k], k + 1, k + 1))
        }

        val midOld = if (start <= oldEnd) oldLines.subList(start, oldEnd + 1) else emptyList()
        val midNew = if (start <= newEnd) newLines.subList(start, newEnd + 1) else emptyList()
        val n = midOld.size
        val m = midNew.size

        if (n == 0 && m > 0) {
            for (j in 0 until m) {
                result.add(ParsedDiffLine(DiffLineType.ADDED, midNew[j], null, start + j + 1))
            }
        } else if (m == 0 && n > 0) {
            for (i in 0 until n) {
                result.add(ParsedDiffLine(DiffLineType.DELETED, midOld[i], start + i + 1, null))
            }
        } else if (n > 0 && m > 0) {
            if (n.toLong() * m.toLong() > 250_000L) {
                for (i in 0 until n) {
                    result.add(ParsedDiffLine(DiffLineType.DELETED, midOld[i], start + i + 1, null))
                }
                for (j in 0 until m) {
                    result.add(ParsedDiffLine(DiffLineType.ADDED, midNew[j], null, start + j + 1))
                }
            } else {
                val dp = Array(n + 1) { IntArray(m + 1) }
                for (i in 1..n) {
                    for (j in 1..m) {
                        if (midOld[i - 1] == midNew[j - 1]) {
                            dp[i][j] = dp[i - 1][j - 1] + 1
                        } else {
                            dp[i][j] = maxOf(dp[i - 1][j], dp[i][j - 1])
                        }
                    }
                }
                var i = n
                var j = m
                val middle = mutableListOf<ParsedDiffLine>()
                while (i > 0 || j > 0) {
                    if (i > 0 && j > 0 && midOld[i - 1] == midNew[j - 1]) {
                        middle.add(ParsedDiffLine(DiffLineType.UNCHANGED, midOld[i - 1], start + i, start + j))
                        i--
                        j--
                    } else if (j > 0 && (i == 0 || dp[i][j - 1] >= dp[i - 1][j])) {
                        middle.add(ParsedDiffLine(DiffLineType.ADDED, midNew[j - 1], null, start + j))
                        j--
                    } else if (i > 0) {
                        middle.add(ParsedDiffLine(DiffLineType.DELETED, midOld[i - 1], start + i, null))
                        i--
                    }
                }
                middle.reverse()
                result.addAll(middle)
            }
        }

        val suffixOldStart = oldEnd + 1
        for (k in suffixOldStart until oldLines.size) {
            val oldNo = k + 1
            val newNo = newLines.size - (oldLines.size - k) + 1
            result.add(ParsedDiffLine(DiffLineType.UNCHANGED, oldLines[k], oldNo, newNo))
        }

        return result
    }

    private data class Hunk(
        val header: String,
        val lines: List<ParsedDiffLine>
    )

    private fun buildHunks(items: List<ParsedDiffLine>, contextSize: Int = 3): List<Hunk> {
        val changeIndices = items.indices.filter { items[it].type != DiffLineType.UNCHANGED }
        if (changeIndices.isEmpty()) return emptyList()

        // Cluster changes that are within 2 * contextSize of each other
        val clusters = mutableListOf<Pair<Int, Int>>()
        var clusterStart = changeIndices.first()
        var clusterEnd = clusterStart

        for (idx in changeIndices.drop(1)) {
            if (idx - clusterEnd <= (2 * contextSize + 1)) {
                clusterEnd = idx
            } else {
                clusters.add(clusterStart to clusterEnd)
                clusterStart = idx
                clusterEnd = idx
            }
        }
        clusters.add(clusterStart to clusterEnd)

        val hunks = mutableListOf<Hunk>()
        for ((startIdx, endIdx) in clusters) {
            val from = maxOf(0, startIdx - contextSize)
            val to = minOf(items.size - 1, endIdx + contextSize)
            val hunkLines = items.subList(from, to + 1)

            val oldStart = hunkLines.firstNotNullOfOrNull { it.oldLineNumber } ?: 1
            val oldCount = hunkLines.count { it.type != DiffLineType.ADDED }
            val newStart = hunkLines.firstNotNullOfOrNull { it.newLineNumber } ?: 1
            val newCount = hunkLines.count { it.type != DiffLineType.DELETED }

            val header = "@@ -$oldStart,$oldCount +$newStart,$newCount @@"
            hunks.add(Hunk(header, hunkLines))
        }

        return hunks
    }
}
