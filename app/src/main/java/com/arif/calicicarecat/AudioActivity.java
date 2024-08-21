package com.arif.calicicarecat;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class AudioActivity extends AppCompatActivity {

    public final static int REQUEST_RECORD_AUDIO = 2033;

    protected TextView outputTextView;
    protected Button startRecordingButton;
    protected Button stopRecordingButton;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_audio);

        // Menginisialisasi view dari layout
        outputTextView = findViewById(R.id.textViewOutput);
        startRecordingButton = findViewById(R.id.buttonStartRecording);
        stopRecordingButton = findViewById(R.id.buttonStopRecording);

        // Menonaktifkan tombol berhenti rekaman saat awal
        stopRecordingButton.setEnabled(false);

        // Meminta izin rekam audio jika belum diberikan
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQUEST_RECORD_AUDIO);
        }
    }

    // Fungsi yang dipanggil saat tombol mulai rekaman ditekan
    public void onStartRecording(View view) {
        // Menonaktifkan tombol mulai rekaman dan mengaktifkan tombol berhenti rekaman
        startRecordingButton.setEnabled(false);
        stopRecordingButton.setEnabled(true);
    }

    // Fungsi yang dipanggil saat tombol berhenti rekaman ditekan
    public void onStopRecording(View view) {
        // Mengaktifkan tombol mulai rekaman dan menonaktifkan tombol berhenti rekaman
        startRecordingButton.setEnabled(true);
        stopRecordingButton.setEnabled(false);
    }
}