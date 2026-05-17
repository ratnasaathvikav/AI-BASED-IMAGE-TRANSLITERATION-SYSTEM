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
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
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
    private Spinner srcLangSpinner;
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
        srcLangSpinner = findViewById(R.id.srclanguages);
        targetLangSpinner = findViewById(R.id.tarlanguages);
        transliterateButton = findViewById(R.id.transliterate);
        bottomRow = findViewById(R.id.bottomRow);
        btnDiscard = findViewById(R.id.btnDiscard);
        loadingOverlay = findViewById(R.id.loadingOverlay);
        loadingProgress = findViewById(R.id.loadingProgress);
        loadingText = findViewById(R.id.loadingText);

        cameraManager = new CameraManager(
                this, previewView, resultImage, galleryThumb,
                uri -> selectedImageUri = uri
        );

        setupToolbar();
        setupSpinners();
        setupClicks();
        cameraManager.handlePermissions();
    }

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolBar);
        setSupportActionBar(toolbar);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("ScriptLens");
        }
    }

    private void setupSpinners() {
        // Source Spinner
        ArrayAdapter<CharSequence> srcAdapter =
                ArrayAdapter.createFromResource(
                        this,
                        R.array.srclanguages,
                        android.R.layout.simple_spinner_item
                );

        srcAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        srcLangSpinner.setAdapter(srcAdapter);

        // Set placeholder selected
        srcLangSpinner.setSelection(0);


        // Target Spinner
        ArrayAdapter<CharSequence> tgtAdapter =
                ArrayAdapter.createFromResource(
                        this,
                        R.array.tarlanguages,
                        android.R.layout.simple_spinner_item
                );

        tgtAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        targetLangSpinner.setAdapter(tgtAdapter);

        // Set placeholder selected
        targetLangSpinner.setSelection(0);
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
            // FIXED: Check position > 0 (skip placeholder)
            if (srcLangSpinner.getSelectedItemPosition() <= 0 ||
                    targetLangSpinner.getSelectedItemPosition() <= 0) {
                Toast.makeText(this, "Please select both source and target languages", Toast.LENGTH_SHORT).show();
                return;
            }

            if (selectedImageUri == null) {
                Toast.makeText(this, "Please capture or select an image", Toast.LENGTH_SHORT).show();
                return;
            }

            showLoading(true);

            // FIXED: Subtract 1 from spinner position to match language_codes
            String[] codes = getResources().getStringArray(R.array.language_codes);
            int srcIndex = srcLangSpinner.getSelectedItemPosition() - 1;  // Skip placeholder
            int tgtIndex = targetLangSpinner.getSelectedItemPosition() - 1;  // Skip placeholder

            String srcLangCode = codes[srcIndex];
            String tgtLangCode = codes[tgtIndex];

            Log.d("API_CALL", "Source: " + srcLangCode + " → Target: " + tgtLangCode);

            try {
                Bitmap bitmap = MediaStore.Images.Media.getBitmap(
                        this.getContentResolver(), selectedImageUri);
                sendImageToServer(bitmap, srcLangCode, tgtLangCode);
            } catch (Exception e) {
                e.printStackTrace();
                showLoading(false);
                Toast.makeText(this, "Error processing image", Toast.LENGTH_SHORT).show();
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

    private void sendImageToServer(Bitmap bitmap, String srcLang, String tgtLang) {
        try {
            File file = bitmapToFile(bitmap);
            RequestBody reqFile = RequestBody.create(MediaType.parse("image/*"), file);
            MultipartBody.Part body = MultipartBody.Part.createFormData("image", file.getName(), reqFile);
            RequestBody srcLangBody = RequestBody.create(MediaType.parse("text/plain"), srcLang);
            RequestBody tgtLangBody = RequestBody.create(MediaType.parse("text/plain"), tgtLang);

            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl("http://10.10.8.206:5000")
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();

            ApiService apiService = retrofit.create(ApiService.class);
            Call<ApiResponse> call = apiService.uploadImage(body, srcLangBody, tgtLangBody);

            call.enqueue(new Callback<ApiResponse>() {
                @Override
                public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {
                    runOnUiThread(() -> showLoading(false));
                    if (response.isSuccessful() && response.body() != null) {
                        ApiResponse res = response.body();
                        Intent intent = new Intent(MainActivity.this, OutputActivity.class);
                        intent.putExtra("OCR_TEXT", res.ocr_text);
                        intent.putExtra("SOURCE_LANG", res.user_src_lang);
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