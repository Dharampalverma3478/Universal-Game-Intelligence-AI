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
