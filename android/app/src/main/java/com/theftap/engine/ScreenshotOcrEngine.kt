package com.theftap.engine

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

/**
 * 100% On-Device OCR for shared or uploaded screenshots.
 * Extracts text strictly in transient RAM with zero cloud network calls.
 */
object ScreenshotOcrEngine {

    fun extractTextFromUri(
        context: Context,
        imageUri: Uri,
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val image = runCatching { InputImage.fromFilePath(context, imageUri) }
            .getOrElse {
                onError("Couldn't read that screenshot image.")
                return
            }

        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        recognizer.process(image)
            .addOnSuccessListener { visionText ->
                val extracted = visionText.text.trim()
                recognizer.close()
                if (extracted.isBlank()) {
                    onError("No readable text spotted in that screenshot.")
                } else {
                    onResult(extracted)
                }
            }
            .addOnFailureListener { err ->
                recognizer.close()
                onError(err.localizedMessage ?: "On-device OCR failed.")
            }
    }
}
