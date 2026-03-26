package com.example.transliterationapp;

import android.content.Context;
import android.net.Uri;


import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

public class TextExtraction {

    // ================= CALLBACK INTERFACE =================
    public interface OCRCallback {
        void onSuccess(String extractedText);
        void onFailure(Exception e);
    }

    // ================= OCR METHOD =================
    public static void extractText(Context context,
                                   Uri imageUri,
                                   OCRCallback callback) {

        try {

            // Convert URI → InputImage
            InputImage image =
                    InputImage.fromFilePath(context, imageUri);

            // Get recognizer
            TextRecognizer recognizer =
                    TextRecognition.getClient(
                            TextRecognizerOptions.DEFAULT_OPTIONS);

            // Process image
            recognizer.process(image)
                    .addOnSuccessListener(visionText -> {

                        String result =
                                visionText.getText();

                        if (result == null || result.trim().isEmpty()) {
                            result = "No text detected.";
                        }

                        callback.onSuccess(result);
                    })
                    .addOnFailureListener(callback::onFailure);

        } catch (Exception e) {
            callback.onFailure(e);
        }
    }
}
