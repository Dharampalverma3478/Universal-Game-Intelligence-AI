package com.ugi.gameintelligence.ocr

/**
 * Platform-neutral OCR geometry. Coordinates are pixels in the captured frame;
 * nullable bounds mean ML Kit did not provide a reliable rectangle.
 */
data class RecognizedTextLine(
    val text: String,
    val left: Int?,
    val top: Int?,
    val right: Int?,
    val bottom: Int?
)

data class RecognizedScreenText(
    val text: String,
    val imageWidth: Int,
    val imageHeight: Int,
    val lines: List<RecognizedTextLine>
)

/**
 * Combines independent script recognizers while preserving geometry.
 * Exact duplicate line observations are removed; repeated values at different
 * screen positions remain separate candidates.
 */
internal fun mergeRecognizedScreenText(
    results: List<RecognizedScreenText>,
    imageWidth: Int,
    imageHeight: Int
): RecognizedScreenText {
    val mergedLines = results
        .flatMap { it.lines }
        .distinct()
        .sortedWith(
            compareBy<RecognizedTextLine> { it.top ?: Int.MAX_VALUE }
                .thenBy { it.left ?: Int.MAX_VALUE }
        )
    return RecognizedScreenText(
        text = mergedLines.joinToString("\n") { it.text },
        imageWidth = imageWidth,
        imageHeight = imageHeight,
        lines = mergedLines
    )
}
