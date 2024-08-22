package com.arif.calicicarecat.audio;

import android.widget.TextView;

public class CatBreathingAnalyzer {
    private TextView algorithmOutputTextView;

    public CatBreathingAnalyzer(TextView algorithmOutputTextView) {
        this.algorithmOutputTextView = algorithmOutputTextView;
    }

    public void analyzeBreathing(int peakCount, int durationInSeconds) {
        float breathingRate = (peakCount / (float) durationInSeconds) * 60;
        String result = "Frekuensi Pernapasan: " + breathingRate + " napas per menit";

        if (breathingRate < 32) {
            result += "\nPernapasan di bawah normal";
        } else if (breathingRate > 135) {
            result += "\nPernapasan di atas normal, kemungkinan ada masalah kesehatan.";
        } else {
            result += "\nPernapasan normal.";
        }

        algorithmOutputTextView.setText(result);
    }
}
