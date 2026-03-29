package com.example.transliterationapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

public class OutputActivity extends AppCompatActivity {

    private TextView resultText;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_output);

        setupToolbar();
        initViews();
        displayTransliteratedText();
    }

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolBar);
        setSupportActionBar(toolbar);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Output");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    private void initViews() {
        resultText = findViewById(R.id.resultText);
    }

    private void displayTransliteratedText() {
        Intent intent = getIntent();
        String ocrText = intent.getStringExtra("OCR_TEXT");
        String detectedLang = intent.getStringExtra("DETECTED_LANG");
        String targetLang = intent.getStringExtra("TARGET_LANG");
        String transliteratedText = intent.getStringExtra("TRANSLITERATED_TEXT");

        StringBuilder sb = new StringBuilder();

        if (detectedLang != null) {
            sb.append("Detected: ").append(detectedLang).append(" → ").append(targetLang).append("\n\n");
        }
        if (ocrText != null && !ocrText.trim().isEmpty()) {
            sb.append("OCR: ").append(ocrText).append("\n\n");
        }
        if (transliteratedText != null && !transliteratedText.trim().isEmpty()) {
            sb.append("✅ ").append(transliteratedText);
        } else {
            sb.append("No transliteration result");
        }

        resultText.setText(sb.toString());
    }
    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}