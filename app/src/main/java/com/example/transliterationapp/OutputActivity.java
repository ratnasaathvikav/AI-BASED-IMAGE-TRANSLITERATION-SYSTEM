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
    private Button goBackButton;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_output);

        setupToolbar();
        initViews();
        displayTransliteratedText();
        setupClickListeners();
    }

    // ================= Toolbar Setup =================
    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolBar);
        setSupportActionBar(toolbar);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Output");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    // ================= Initialize Views =================
    private void initViews() {
        resultText = findViewById(R.id.resultText);
        goBackButton = findViewById(R.id.goBackButton);
    }

    // ================= Display Text =================
    private void displayTransliteratedText() {
        Intent intent = getIntent();
        String transliteratedText = intent.getStringExtra("TRANSLITERATED_TEXT");

        if (transliteratedText != null && !transliteratedText.isEmpty()) {
            resultText.setText(transliteratedText);
        } else {
            resultText.setText("No transliterated text available.");
        }
    }

    // ================= Click Listeners =================
    private void setupClickListeners() {

        // Go Back button
        goBackButton.setOnClickListener(v -> finish());
    }

    // ================= Toolbar Back Arrow =================
    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
