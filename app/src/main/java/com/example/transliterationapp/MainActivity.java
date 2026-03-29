package com.example.transliterationapp;

import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Spinner;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.view.PreviewView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

// okhttp
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;

// retrofit
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class MainActivity extends AppCompatActivity {

    private PreviewView previewView;
    private ImageView resultImage;
    private ImageView galleryThumb;
    private Button captureButton;
    private Spinner targetLangSpinner;
    private Button transliterateButton;
    private Uri selectedImageUri;
    private CameraManager cameraManager;
    private View bottomRow;
    private ImageView btnDiscard;
    private View loadingOverlay;
    private android.widget.ProgressBar loadingProgress;
    private android.widget.TextView loadingText;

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
        bottomRow = findViewById(R.id.bottomRow);
        btnDiscard = findViewById(R.id.btnDiscard);
        loadingOverlay = findViewById(R.id.loadingOverlay);
        loadingProgress = findViewById(R.id.loadingProgress);
        loadingText = findViewById(R.id.loadingText);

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
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        targetLangSpinner.setAdapter(adapter);
    }

    private void setupClicks() {
        captureButton.setOnClickListener(v -> {
            if (resultImage.getVisibility() == View.VISIBLE) {
                // Discard case
                resultImage.setVisibility(View.GONE);
                previewView.setVisibility(View.VISIBLE);
                bottomRow.setVisibility(View.VISIBLE);
                btnDiscard.setVisibility(View.GONE);
                cameraManager.startCamera();
            } else {
                // Capture case
                resultImage.setImageDrawable(null);
                cameraManager.takePhoto();
                previewView.setVisibility(View.GONE);
                resultImage.setVisibility(View.VISIBLE);
                bottomRow.setVisibility(View.GONE);
                btnDiscard.setVisibility(View.VISIBLE);
            }
        });

        btnDiscard.setOnClickListener(v -> {
            resultImage.setImageDrawable(null);
            resultImage.setImageURI(null);
            resultImage.setVisibility(View.GONE);
            previewView.setVisibility(View.VISIBLE);
            bottomRow.setVisibility(View.VISIBLE);
            btnDiscard.setVisibility(View.GONE);
            cameraManager.startCamera();
        });

        galleryThumb.setOnClickListener(v -> {
            cameraManager.openGallery();
        });

        transliterateButton.setOnClickListener(v -> {
            if (selectedImageUri == null) {
                Log.e("DEBUG", "Image is NULL");
                return;
            }

            // SHOW LOADING SCREEN
            showLoading(true);

            // Get target lang from spinner
            String[] codes = getResources().getStringArray(R.array.language_codes);
            int pos = targetLangSpinner.getSelectedItemPosition();
            String tgtLangCode = pos >= 0 && pos < codes.length ? codes[pos] : "hi";

            Log.d("API_CALL", "Sending target_lang: " + tgtLangCode);

            try {
                Bitmap bitmap = MediaStore.Images.Media.getBitmap(
                        this.getContentResolver(),
                        selectedImageUri
                );
                sendImageToServer(bitmap, tgtLangCode);
            } catch (Exception e) {
                e.printStackTrace();
                showLoading(false);
            }
        });
    }

    private void showLoading(boolean show) {
        if (show) {
            loadingOverlay.setVisibility(View.VISIBLE);
            loadingProgress.setVisibility(View.VISIBLE);
            loadingText.setVisibility(View.VISIBLE);
            transliterateButton.setEnabled(false);
        } else {
            loadingOverlay.setVisibility(View.GONE);
            loadingProgress.setVisibility(View.GONE);
            loadingText.setVisibility(View.GONE);
            transliterateButton.setEnabled(true);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == CameraManager.GALLERY_REQUEST_CODE && resultCode == RESULT_OK && data != null) {
            Uri imageUri = data.getData();
            Log.d("GALLERY", "Selected URI: " + imageUri);

            previewView.setVisibility(View.GONE);
            resultImage.setVisibility(View.VISIBLE);
            resultImage.setImageURI(imageUri);
            galleryThumb.setImageURI(imageUri);
            bottomRow.setVisibility(View.GONE);
            btnDiscard.setVisibility(View.VISIBLE);
            selectedImageUri = imageUri;
        }
    }

    private void sendImageToServer(Bitmap bitmap, String tgtLang) {
        try {
            File file = bitmapToFile(bitmap);
            RequestBody reqFile = RequestBody.create(MediaType.parse("image/*"), file);
            MultipartBody.Part body = MultipartBody.Part.createFormData("image", file.getName(), reqFile);
            RequestBody tgtLangBody = RequestBody.create(MediaType.parse("text/plain"), tgtLang);

            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl("http://192.168.1.2:5000/")
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();

            ApiService apiService = retrofit.create(ApiService.class);
            Call<ApiResponse> call = apiService.uploadImage(body, tgtLangBody);

            call.enqueue(new Callback<ApiResponse>() {
                @Override
                public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {
                    runOnUiThread(() -> showLoading(false));

                    Log.d("API_RESPONSE", "Status: " + response.code());
                    if (response.isSuccessful() && response.body() != null) {
                        ApiResponse res = response.body();
                        Log.d("API_RESPONSE", "Detected: " + res.detected_src_lang);
                        Log.d("API_RESPONSE", "Target: " + res.user_tgt_lang);
                        Log.d("API_RESPONSE", "OCR: '" + res.ocr_text + "'");
                        Log.d("API_RESPONSE", "OUTPUT: '" + res.output + "'");

                        Intent intent = new Intent(MainActivity.this, OutputActivity.class);
                        intent.putExtra("OCR_TEXT", res.ocr_text);
                        intent.putExtra("DETECTED_LANG", res.detected_src_lang);
                        intent.putExtra("TARGET_LANG", res.user_tgt_lang);
                        intent.putExtra("TRANSLITERATED_TEXT", res.output);
                        startActivity(intent);
                    }
                }

                @Override
                public void onFailure(Call<ApiResponse> call, Throwable t) {
                    runOnUiThread(() -> showLoading(false));
                    Log.e("API_ERROR", t.getMessage());
                }
            });
        } catch (Exception e) {
            showLoading(false);
            Log.e("SEND_ERROR", e.getMessage());
            e.printStackTrace();
        }
    }

    private File bitmapToFile(Bitmap bitmap) throws IOException {
        File file = new File(getCacheDir(), "image.jpg");
        FileOutputStream fos = new FileOutputStream(file);
        bitmap.compress(Bitmap.CompressFormat.JPEG, 100, fos);
        fos.flush();
        fos.close();
        return file;
    }
}