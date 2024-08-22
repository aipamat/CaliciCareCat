package com.arif.calicicarecat.audio;

import android.widget.TextView;

public class CatBreathingAnalyzer {
    private TextView algorithmOutputTextView;
    private int breathingRate; // Menyimpan hasil analisis frekuensi pernapasan

    public CatBreathingAnalyzer(TextView algorithmOutputTextView) {
        this.algorithmOutputTextView = algorithmOutputTextView;
        reset(); // Memastikan nilai di-reset saat instance dibuat
    }

    public void analyzeBreathing(int peakCount, int durationInSeconds) {
        // Menghitung frekuensi pernapasan dari jumlah puncak
        if (durationInSeconds > 0) {
            float rate = (float) peakCount / durationInSeconds * 60; // Menghitung napas per menit
            breathingRate = Math.round(rate); // Membulatkan ke angka bulat
        } else {
            breathingRate = 0; // Jika durasi 0 detik, set ke 0
        }

        // Menampilkan hasil analisis di TextView
        algorithmOutputTextView.post(() -> algorithmOutputTextView.setText("Jumlah napas: " + breathingRate));
    }

    public int getBreathingRate() {
        return breathingRate;
    }

    public void reset() {
        breathingRate = 0; // Reset frekuensi pernapasan
        algorithmOutputTextView.post(() -> algorithmOutputTextView.setText("Jumlah napas: 0"));
    }
}
