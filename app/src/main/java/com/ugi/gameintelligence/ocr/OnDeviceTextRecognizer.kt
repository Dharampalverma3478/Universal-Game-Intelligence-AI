package com.ugi.gameintelligence.ocr

import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import java.io.Closeable

/**
 * Performs on-device Latin and Devanagari text recognition. The caller supplies an image obtained
 * through an explicitly user-authorized flow and decides what to do with the text.
 */
class OnDeviceTextRecognizer : Closeable {
    private val recognizer = TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build())

    /** Compatibility API for callers that only need the recognized text. */
    fun recognize(
        image: InputImage,
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        recognizeStructured(
            image = image,
            onSuccess = { result -> onSuccess(result.text) },
            onFailure = onFailure
        )
    }

    /**
     * Returns each recognized line with its ML Kit bounding rectangle.
     * Geometry stays in captured-image pixel coordinates for later normalization.
     */
    fun recognizeStructured(
        image: InputImage,
        onSuccess: (RecognizedScreenText) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        recognizer.process(image)
            .addOnSuccessListener { result ->
                val lines = result.textBlocks.flatMap { block ->
                    block.lines.map { line ->
                        val bounds = line.boundingBox
                        RecognizedTextLine(
                            text = line.text,
                            left = bounds?.left,
                            top = bounds?.top,
                            right = bounds?.right,
                            bottom = bounds?.bottom
                        )
                    }
                }
                onSuccess(
                    RecognizedScreenText(
                        text = result.text,
                        imageWidth = image.width,
                        imageHeight = image.height,
                        lines = lines
                    )
                )
            }
            .addOnFailureListener { error -> onFailure(error) }
    }

    override fun close() {
        recognizer.close()
    }
}
