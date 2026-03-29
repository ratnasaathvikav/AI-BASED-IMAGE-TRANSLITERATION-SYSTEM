package com.example.transliterationapp;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;

import java.io.File;
import java.util.concurrent.ExecutionException;

public class CameraManager {

    private AppCompatActivity activity;
    private PreviewView previewView;
    private ImageView resultImage;
    private ImageView galleryThumb;
    private ImageCaptureCallback captureCallback;
    private ImageCapture imageCapture;

    public static final int CAMERA_PERMISSION_CODE = 101;
    public static final int GALLERY_PERMISSION_CODE = 102;
    public static final int GALLERY_REQUEST_CODE = 201;

    public CameraManager(AppCompatActivity activity,
                         PreviewView previewView,
                         ImageView resultImage,
                         ImageView galleryThumb,
                         ImageCaptureCallback callback) {

        this.activity = activity;
        this.previewView = previewView;
        this.resultImage = resultImage;
        this.galleryThumb = galleryThumb;
        this.captureCallback = callback;
    }


    // ================= PERMISSIONS =================

    public void handlePermissions() {

        if (hasCameraPermission()) {
            startCamera();
        } else {
            ActivityCompat.requestPermissions(
                    activity,
                    new String[]{Manifest.permission.CAMERA},
                    CAMERA_PERMISSION_CODE
            );
        }

        if (hasGalleryPermission()) {
            loadLatestGalleryImage();
        } else {
            if (Build.VERSION.SDK_INT >= 33) {
                ActivityCompat.requestPermissions(
                        activity,
                        new String[]{Manifest.permission.READ_MEDIA_IMAGES},
                        GALLERY_PERMISSION_CODE
                );
            } else {
                ActivityCompat.requestPermissions(
                        activity,
                        new String[]{Manifest.permission.READ_EXTERNAL_STORAGE},
                        GALLERY_PERMISSION_CODE
                );
            }
        }
    }

    private boolean hasCameraPermission() {
        return ContextCompat.checkSelfPermission(
                activity,
                Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasGalleryPermission() {

        if (Build.VERSION.SDK_INT >= 33) {
            return ContextCompat.checkSelfPermission(
                    activity,
                    Manifest.permission.READ_MEDIA_IMAGES
            ) == PackageManager.PERMISSION_GRANTED;
        } else {
            return ContextCompat.checkSelfPermission(
                    activity,
                    Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED;
        }
    }

    // ================= CAMERA =================

    public void startCamera() {

        ListenableFuture<ProcessCameraProvider> future =
                ProcessCameraProvider.getInstance(activity);

        future.addListener(() -> {
            try {
                ProcessCameraProvider provider = future.get();

                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                imageCapture = new ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                        .build();

                provider.unbindAll();

                provider.bindToLifecycle(
                        activity,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageCapture
                );

            } catch (ExecutionException | InterruptedException e) {
                e.printStackTrace();
            }
        }, ContextCompat.getMainExecutor(activity));
    }

    public void takePhoto() {

        if (imageCapture == null) return;

        File file = new File(
                activity.getExternalFilesDir(null),
                "scan_" + System.currentTimeMillis() + ".jpg"
        );

        ImageCapture.OutputFileOptions options =
                new ImageCapture.OutputFileOptions.Builder(file).build();

        imageCapture.takePicture(
                options,
                ContextCompat.getMainExecutor(activity),
                new ImageCapture.OnImageSavedCallback() {

                    @Override
                    public void onImageSaved(
                            @NonNull ImageCapture.OutputFileResults output) {

                        Uri imageUri = Uri.fromFile(file);
                        // 🔥 DEBUG: Print exact file path
                        Log.d("IMAGE_PATH", "Captured: " + file.getAbsolutePath());
                        Log.d("IMAGE_PATH", "File exists: " + file.exists());

                        resultImage.setImageURI(imageUri);

                        resultImage.setVisibility(View.VISIBLE);
                        resultImage.setAlpha(0f);
                        resultImage.setImageURI(imageUri);

                        resultImage.animate().alpha(1f).setDuration(150);

                        previewView.setVisibility(View.GONE);

                        if (captureCallback != null) {
                            captureCallback.onImageCaptured(imageUri);
                        }
                    }


                    @Override
                    public void onError(
                            @NonNull ImageCaptureException exception) {
                        exception.printStackTrace();
                    }
                }
        );
    }

    // ================= GALLERY =================

    public void openGallery() {

        Intent intent = new Intent(
                Intent.ACTION_PICK,
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        );

        intent.setType("image/*");
        activity.startActivityForResult(intent, GALLERY_REQUEST_CODE);
    }

    public void loadLatestGalleryImage() {

        Uri uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;

        Cursor cursor = activity.getContentResolver().query(
                uri,
                new String[]{MediaStore.Images.Media._ID},
                null,
                null,
                MediaStore.Images.Media.DATE_TAKEN + " DESC"
        );

        if (cursor != null && cursor.moveToFirst()) {

            long id = cursor.getLong(0);
            Uri imageUri = Uri.withAppendedPath(uri, String.valueOf(id));
            galleryThumb.setImageURI(imageUri);

            cursor.close();
        }
    }

    public interface ImageCaptureCallback {
        void onImageCaptured(Uri imageUri);
    }

}
