package com.example.transliterationapp;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Spinner;

import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.view.PreviewView;

public class MainActivity extends AppCompatActivity {

    private PreviewView previewView;
    private ImageView resultImage;
    private ImageView galleryThumb;
    private Button captureButton;
    private Spinner targetLangSpinner;
    private Button transliterateButton;
    private Uri selectedImageUri;


    private CameraManager cameraManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        previewView = findViewById(R.id.previewView);
        resultImage = findViewById(R.id.resultImage);
        galleryThumb = findViewById(R.id.galleryThumb);
        captureButton = findViewById(R.id.captureImage);
        targetLangSpinner = findViewById(R.id.languages);
        transliterateButton = findViewById(R.id.transliterate);

        cameraManager = new CameraManager(
                this,
                previewView,
                resultImage,
                galleryThumb,
                uri -> selectedImageUri = uri
        );



        setupSpinner();
        setupClicks();
        cameraManager.handlePermissions();
    }

    private void setupSpinner() {
        ArrayAdapter<CharSequence> adapter =
                ArrayAdapter.createFromResource(
                        this,
                        R.array.languages,
                        android.R.layout.simple_spinner_item
                );
        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );
        targetLangSpinner.setAdapter(adapter);
    }

    private void setupClicks() {

        captureButton.setOnClickListener(v -> {
            if (resultImage.getVisibility() == View.VISIBLE) {
                resultImage.setVisibility(View.GONE);
                previewView.setVisibility(View.VISIBLE);
                cameraManager.startCamera();
            } else {
                cameraManager.takePhoto();
            }
        });

        galleryThumb.setOnClickListener(v ->
                cameraManager.openGallery()
        );

        transliterateButton.setOnClickListener(v -> {

            if (selectedImageUri == null) {
                return;
            }

            TextExtraction.extractText(
                    MainActivity.this,
                    selectedImageUri,
                    new TextExtraction.OCRCallback() {

                        @Override
                        public void onSuccess(String extractedText) {

                            Intent intent =
                                    new Intent(MainActivity.this,
                                            OutputActivity.class);

                            intent.putExtra(
                                    "TRANSLITERATED_TEXT",
                                    extractedText
                            );

                            startActivity(intent);
                        }

                        @Override
                        public void onFailure(Exception e) {
                            e.printStackTrace();
                        }
                    }
            );
        });

    }

    @Override
    protected void onActivityResult(
            int requestCode, int resultCode, Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == CameraManager.GALLERY_REQUEST_CODE &&
                resultCode == RESULT_OK &&
                data != null) {

            selectedImageUri = data.getData();

            previewView.setVisibility(View.GONE);
            resultImage.setVisibility(View.VISIBLE);
            resultImage.setImageURI(selectedImageUri);

            galleryThumb.setImageURI(selectedImageUri);
        }
    }

}
