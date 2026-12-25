package com.traductorflotante.data.ocr

/**
 * Filtro espacial y textual para excluir metadatos de chats (como "Editado",
 * horas "17:16" y ticks "✓✓" mal leídos como "vw", "vv", "V!" o "/") sin eliminar
 * números, barras, signos de exclamación ni palabras que sí formen parte del mensaje.
 */
object ChatMetadataFilter {

    private val EDITED_TOKEN = "(?:editad[ao]|editadado|fdited[oa]|fdite[oa]|edite[do]|edited)"
    private val TIME_TOKEN = "\\d{1,2}:\\d{2}(?:\\s*(?:a\\.?m\\.?|p\\.?m\\.?))?"

    // Variantes OCR frecuentes de los ticks de lectura (✓, ✓✓, V, VV, VW, V!, /, //, \, |)
    // Exige un patrón similar a un check para no borrar "!" legítimos tras una hora sin ticks.
    private val CHECK_TOKEN = "(?:[✓√]+|[vwVW]{1,2}[!]?|\\\\/|/+|\\\\+|\\|+)"

    // Línea completa de pie de burbuja: "Editado 17:16 vw", "17:45 V!", "17:45 /", "17:45✓✓"
    private val FULL_METADATA_LINE = Regex(
        "^\\s*(?:$EDITED_TOKEN\\s+)?$TIME_TOKEN(?:\\s*$CHECK_TOKEN)?\\s*$",
        RegexOption.IGNORE_CASE
    )

    // Solo etiqueta "Editado" / "Edited" (con distorsión OCR común)
    private val FULL_EDITED_ONLY_LINE = Regex(
        "^\\s*$EDITED_TOKEN\\s*$",
        RegexOption.IGNORE_CASE
    )

    // Solo checks mal leídos por OCR en la esquina inferior derecha
    private val FULL_CHECK_ONLY_LINE = Regex(
        "^\\s*$CHECK_TOKEN\\s*$",
        RegexOption.IGNORE_CASE
    )

    // Metadato pegado al final de la última línea del mensaje (con o sin espacio antes del check)
    private val TRAILING_METADATA = Regex(
        "\\s+(?:$EDITED_TOKEN\\s+)?$TIME_TOKEN(?:\\s*$CHECK_TOKEN)?\\s*$",
        RegexOption.IGNORE_CASE
    )

    private val TRAILING_EDITED_ONLY = Regex(
        "\\s+$EDITED_TOKEN\\s*$",
        RegexOption.IGNORE_CASE
    )

    private val TERMINAL_PUNCTUATION = setOf('.', '!', '?', ':', '…')

    /**
     * Limpia un [OcrDocument] aprovechando posición (esquina inferior derecha),
     * agrupación y unión de líneas envueltas.
     */
    fun extractCleanMessage(document: OcrDocument): String {
        if (document.lines.isEmpty()) return ""

        val sorted = document.lines.sortedWith(compareBy({ it.bounds.top }, { it.bounds.left }))
        val totalHeight = document.imageHeight.coerceAtLeast(1)
        val totalWidth = document.imageWidth.coerceAtLeast(1)

        // Descartar líneas que sean claramente metadatos de interfaz / pie de burbuja
        val bodyLines = sorted.filterIndexed { index, line ->
            !isMetadataLine(
                line = line,
                isNearBottom = isNearBottomArea(index, sorted.size, line, totalHeight),
                isRightSide = isRightAligned(line, totalWidth)
            )
        }.toMutableList()

        if (bodyLines.isEmpty()) return ""

        // Quitar metadato pegado al final de la última línea (ej. "dog 17:45 V!", "dog 17:45 /")
        val lastIndex = bodyLines.lastIndex
        val lastText = stripTrailingMetadata(bodyLines[lastIndex].text)
        if (lastText.isEmpty()) {
            bodyLines.removeAt(lastIndex)
        } else {
            bodyLines[lastIndex] = bodyLines[lastIndex].copy(text = lastText)
        }

        if (bodyLines.isEmpty()) return ""

        return joinWrappedLines(bodyLines.map { it.text })
    }

    /**
     * Versión textual simple útil cuando no hay coordenadas (pruebas rápidas o fallback).
     */
    fun cleanPlainText(rawText: String): String {
        val rawLines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (rawLines.isEmpty()) return ""
        val synthetic = rawLines.mapIndexed { idx, text ->
            OcrLine(
                text = text,
                bounds = com.traductorflotante.data.capture.PixelRect(
                    left = if (idx == rawLines.lastIndex && isLikelyMetadataText(text)) 600 else 20,
                    top = idx * 40,
                    right = 980,
                    bottom = (idx + 1) * 40
                )
            )
        }
        return extractCleanMessage(
            OcrDocument(
                lines = synthetic,
                imageWidth = 1000,
                imageHeight = (rawLines.size * 40).coerceAtLeast(1)
            )
        )
    }

    private fun isMetadataLine(
        line: OcrLine,
        isNearBottom: Boolean,
        isRightSide: Boolean
    ): Boolean {
        val text = line.text.trim()
        if (text.isEmpty()) return true

        // "Editado 17:16 vw", "17:45 V!", "17:45 /", "17:45 ✓✓" al final o a la derecha
        if (FULL_METADATA_LINE.matches(text) && (isNearBottom || isRightSide)) {
            return true
        }

        // "Editado" / "Edited" / "Fditedo" suelto en zona inferior o derecha
        if (FULL_EDITED_ONLY_LINE.matches(text) && (isNearBottom || isRightSide)) {
            return true
        }

        // Checks mal leídos ("vw", "vv", "V!", "/", "✓✓") aislados en esquina inferior derecha
        if (FULL_CHECK_ONLY_LINE.matches(text) && isNearBottom && isRightSide) {
            return true
        }

        return false
    }

    private fun isLikelyMetadataText(text: String): Boolean {
        return FULL_METADATA_LINE.matches(text) ||
            FULL_EDITED_ONLY_LINE.matches(text) ||
            FULL_CHECK_ONLY_LINE.matches(text)
    }

    private fun isNearBottomArea(index: Int, totalCount: Int, line: OcrLine, totalHeight: Int): Boolean {
        val isLastLine = index == totalCount - 1
        val bottomRatio = line.bounds.bottom.toFloat() / totalHeight.toFloat()
        return isLastLine || bottomRatio >= 0.65f
    }

    private fun isRightAligned(line: OcrLine, totalWidth: Int): Boolean {
        val leftRatio = line.bounds.left.toFloat() / totalWidth.toFloat()
        val rightRatio = line.bounds.right.toFloat() / totalWidth.toFloat()
        return leftRatio >= 0.35f || rightRatio >= 0.78f
    }

    private fun stripTrailingMetadata(text: String): String {
        val withoutTime = text.replace(TRAILING_METADATA, "").trim()
        return withoutTime.replace(TRAILING_EDITED_ONLY, "").trim()
    }

    /**
     * Une líneas que pertenecen a la misma frase para que ML Kit traduzca el contexto completo
     * (p. ej. "i always support" + "you" → "i always support you").
     */
    private fun joinWrappedLines(lines: List<String>): String {
        if (lines.size == 1) return lines.first()

        val builder = StringBuilder(lines.first())
        for (i in 1 until lines.size) {
            val prev = builder.toString()
            val next = lines[i]
            val prevEndsSentence = prev.isNotEmpty() && prev.last() in TERMINAL_PUNCTUATION
            if (prevEndsSentence) {
                builder.append('\n').append(next)
            } else {
                builder.append(' ').append(next)
            }
        }
        return builder.toString().trim()
    }
}
