package com.subtkr.collector.domain.srt

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import kotlin.math.abs

object SrtParser {

    private val TIME_LINE_REGEX = Regex(
        """(\d{1,2}):(\d{2}):(\d{2})[,.](\d{1,3})\s*-->\s*(\d{1,2}):(\d{2}):(\d{2})[,.](\d{1,3})"""
    )
    private val TIMESTAMP_SEPARATOR_REGEX = Regex("""[:.\-\s]+""")
    private val HTML_TAG_REGEX = Regex("<[^>]+>")
    private val ASS_TAG_REGEX = Regex("""\{\\[^}]+\}""")

    fun copyUriToInternalCache(
        context: Context,
        uri: Uri,
        cacheFileName: String
    ): Pair<String, String> {
        val cacheDir = File(context.filesDir, "srt_cache").apply {
            if (!exists()) mkdirs()
        }
        val destFile = File(cacheDir, cacheFileName)

        context.contentResolver.openInputStream(uri)?.use { input ->
            destFile.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: throw IllegalStateException("Cannot read selected SRT file.")

        val displayName = resolveDisplayName(context, uri) ?: cacheFileName
        return destFile.absolutePath to displayName
    }

    fun parseFile(filePath: String): List<SrtLine> {
        if (filePath.isBlank()) return emptyList()
        val file = File(filePath)
        if (!file.exists() || !file.canRead()) return emptyList()

        val bytes = file.readBytes()
        val content = decodeSafely(bytes)
        return parseContent(content)
    }

    fun parseContent(rawContent: String): List<SrtLine> {
        val normalized = rawContent
            .removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .trim()

        if (normalized.isEmpty()) return emptyList()

        val lines = normalized.split("\n")
        val result = mutableListOf<SrtLine>()

        var i = 0
        var fallbackSeq = 1

        while (i < lines.size) {
            val current = lines[i].trim()
            if (current.isEmpty()) {
                i++
                continue
            }

            var seqNum = fallbackSeq
            var timeLineIndex = i

            if (current.toIntOrNull() != null && i + 1 < lines.size && TIME_LINE_REGEX.containsMatchIn(lines[i + 1])) {
                seqNum = current.toInt()
                timeLineIndex = i + 1
            }

            val timeMatch = TIME_LINE_REGEX.find(lines[timeLineIndex])
            if (timeMatch == null) {
                i++
                continue
            }

            val startMs = toMillis(
                timeMatch.groupValues[1],
                timeMatch.groupValues[2],
                timeMatch.groupValues[3],
                timeMatch.groupValues[4]
            )
            val endMs = toMillis(
                timeMatch.groupValues[5],
                timeMatch.groupValues[6],
                timeMatch.groupValues[7],
                timeMatch.groupValues[8]
            )

            val textBuilder = StringBuilder()
            var textIndex = timeLineIndex + 1
            while (textIndex < lines.size && lines[textIndex].trim().isNotEmpty()) {
                val cleanLine = cleanSubtitleLine(lines[textIndex])
                if (cleanLine.isNotEmpty()) {
                    if (textBuilder.isNotEmpty()) textBuilder.append("\n")
                    textBuilder.append(cleanLine)
                }
                textIndex++
            }

            val finalText = textBuilder.toString().trim()
            if (finalText.isNotEmpty()) {
                result.add(
                    SrtLine(
                        sequenceNumber = seqNum,
                        startMs = startMs,
                        endMs = endMs,
                        text = finalText
                    )
                )
                fallbackSeq = seqNum + 1
            }

            i = textIndex + 1
        }

        return result
    }

    fun findAlignedMmIndex(
        mmLines: List<SrtLine>,
        targetStartMs: Long,
        nudgeOffset: Int
    ): Int {
        if (mmLines.isEmpty()) return -1
        val baseIndex = findClosestIndexByTimestamp(mmLines, targetStartMs)
        return (baseIndex + nudgeOffset).coerceIn(0, mmLines.lastIndex)
    }

    fun findClosestIndexByTimestamp(lines: List<SrtLine>, targetMs: Long): Int {
        if (lines.isEmpty()) return -1

        var low = 0
        var high = lines.lastIndex
        while (low <= high) {
            val mid = (low + high) ushr 1
            val midVal = lines[mid].startMs
            when {
                midVal < targetMs -> low = mid + 1
                midVal > targetMs -> high = mid - 1
                else -> return mid
            }
        }

        val left = high.coerceIn(0, lines.lastIndex)
        val right = low.coerceIn(0, lines.lastIndex)
        return if (abs(lines[left].startMs - targetMs) <= abs(lines[right].startMs - targetMs)) {
            left
        } else {
            right
        }
    }

    /**
     * Number Pad friendly search:
     * - Timestamp using `:`, `.`, `-`, or space (e.g. "12.05", "1.12.05", "01:12:05", "12 05")
     * - Plain digits for Line Number (e.g. "42" or "#42")
     */
    fun resolveSearchQuery(lines: List<SrtLine>, rawQuery: String): Int? {
        if (lines.isEmpty()) return null
        val query = rawQuery.trim().removePrefix("#")
        if (query.isEmpty()) return null

        if (TIMESTAMP_SEPARATOR_REGEX.containsMatchIn(query)) {
            val parts = query
                .split(TIMESTAMP_SEPARATOR_REGEX)
                .filter { it.isNotBlank() }
                .mapNotNull { it.toLongOrNull() }

            val targetMs = when (parts.size) {
                2 -> ((parts[0] * 60L) + parts[1]) * 1000L
                3 -> ((parts[0] * 3600L) + (parts[1] * 60L) + parts[2]) * 1000L
                else -> return null
            }
            return findClosestIndexByTimestamp(lines, targetMs)
        }

        val number = query.toIntOrNull() ?: return null
        val exactSeqIndex = lines.indexOfFirst { it.sequenceNumber == number }
        if (exactSeqIndex >= 0) return exactSeqIndex

        val oneBasedIndex = number - 1
        return oneBasedIndex.coerceIn(0, lines.lastIndex)
    }

    private fun toMillis(h: String, m: String, s: String, ms: String): Long {
        val hours = h.toLongOrNull() ?: 0L
        val minutes = m.toLongOrNull() ?: 0L
        val seconds = s.toLongOrNull() ?: 0L
        val millis = ms.padEnd(3, '0').take(3).toLongOrNull() ?: 0L
        return (((hours * 3600L) + (minutes * 60L) + seconds) * 1000L) + millis
    }

    private fun cleanSubtitleLine(line: String): String {
        return line
            .replace(HTML_TAG_REGEX, "")
            .replace(ASS_TAG_REGEX, "")
            .trim()
    }

    private fun decodeSafely(bytes: ByteArray): String {
        if (bytes.size >= 2) {
            val b0 = bytes[0].toInt() and 0xFF
            val b1 = bytes[1].toInt() and 0xFF
            if (b0 == 0xFF && b1 == 0xFE) return String(bytes, Charsets.UTF_16LE)
            if (b0 == 0xFE && b1 == 0xFF) return String(bytes, Charsets.UTF_16BE)
        }
        return String(bytes, Charsets.UTF_8)
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
        }.getOrNull()
    }
}
