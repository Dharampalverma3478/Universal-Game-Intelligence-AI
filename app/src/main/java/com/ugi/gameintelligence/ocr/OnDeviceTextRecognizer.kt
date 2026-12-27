package com.ugi.gameintelligence.ocr

import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.Closeable

/**
 * Runs bundled Latin and Devanagari OCR over the same user-authorized frame.
 * Either script engine may contribute results if the other one fails.
 */
class OnDeviceTextRecognizer : Closeable {
    private val latinRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private val devanagariRecognizer = TextRecognition.getClient(
        DevanagariTextRecognizerOptions.Builder().build()
    )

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
     * Returns merged lines with ML Kit bounding rectangles in captured-frame pixels.
     * The same InputImage is passed to both recognizers; no frame copy is persisted.
     */
    fun recognizeStructured(
        image: InputImage,
        onSuccess: (RecognizedScreenText) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val latinTask = latinRecognizer.process(image)
        val devanagariTask = devanagariRecognizer.process(image)

        Tasks.whenAllComplete(latinTask, devanagariTask)
            .addOnSuccessListener { completedTasks ->
                val successfulResults = completedTasks.mapNotNull { task ->
                    if (task.isSuccessful) task.result as? Text else null
                }
                if (successfulResults.isEmpty()) {
                    val error = completedTasks.firstNotNullOfOrNull { it.exception }
                        ?: IllegalStateException("Both on-device text recognizers failed.")
                    onFailure(error)
                    return@addOnSuccessListener
                }

                val structuredResults = successfulResults.map { result ->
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
                    RecognizedScreenText(
                        text = result.text,
                        imageWidth = image.width,
                        imageHeight = image.height,
                        lines = lines
                    )
                }
                onSuccess(mergeRecognizedScreenText(structuredResults, image.width, image.height))
            }
            .addOnFailureListener { error ->
                onFailure(error)
            }
    }

    override fun close() {
        latinRecognizer.close()
        devanagariRecognizer.close()
    }
}
