package com.ugi.gameintelligence.ocr

import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.Closeable

/**
 * Performs on-device text recognition. The caller supplies an image obtained
 * through an explicitly user-authorized flow and decides what to do with the text.
 */
class OnDeviceTextRecognizer : Closeable {
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    fun recognize(
        image: InputImage,
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        recognizer.process(image)
            .addOnSuccessListener { result -> onSuccess(result.text) }
            .addOnFailureListener { error -> onFailure(error) }
    }

    override fun close() {
        recognizer.close()
    }
}
