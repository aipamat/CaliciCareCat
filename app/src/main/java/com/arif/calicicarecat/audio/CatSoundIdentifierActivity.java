package com.arif.calicicarecat.audio;

import android.Manifest;
import android.content.pm.PackageManager;
import android.media.AudioRecord;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.arif.calicicarecat.AudioActivity;
import com.arif.calicicarecat.R;

import org.tensorflow.lite.support.audio.TensorAudio;
import org.tensorflow.lite.support.label.Category;
import org.tensorflow.lite.task.audio.classifier.AudioClassifier;
import org.tensorflow.lite.task.audio.classifier.Classifications;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Timer;
import java.util.TimerTask;

public class CatSoundIdentifierActivity extends AudioActivity {

    private static final String TAG = "CatSoundIdentifier";
    private static final int REQUEST_RECORD_AUDIO = 1;

    String modelPath = "soundclassifier_cat.tflite";
    float probabilityThreshold = 0.3f;
    AudioClassifier classifier;
    private TensorAudio tensor;
    private AudioRecord record;
    private TimerTask timerTask;
    private Timer timer;
    private long startTime;

    private List<Float> amplitudeHistory; // Menyimpan data amplitudo dari waktu ke waktu

    private Map<String, Float> labelScores;
    private TextView timerTextView;
    private TextView outputTextView;
    private TextView algorithmOutputTextView;
    private Button startRecordingButton;
    private Button stopRecordingButton;
    private WaveformView waveformView; // Menggunakan WaveformView untuk visualisasi gelombang suara

    private CatBreathingAnalyzer breathingAnalyzer; // Menambahkan variabel analyzer

    private static class LabelScore {
        String label;
        float score;

        LabelScore(String label, float score) {
            this.label = label;
            this.score = score;
        }
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_audio);

        // Inisialisasi view dari layout
        timerTextView = findViewById(R.id.textViewTimer);
        outputTextView = findViewById(R.id.textViewOutput);
        algorithmOutputTextView = findViewById(R.id.textViewAlgorithmOutput);
        startRecordingButton = findViewById(R.id.buttonStartRecording);
        stopRecordingButton = findViewById(R.id.buttonStopRecording);
        waveformView = findViewById(R.id.waveformView); // Inisialisasi WaveformView

        // Inisialisasi CatBreathingAnalyzer
        breathingAnalyzer = new CatBreathingAnalyzer(algorithmOutputTextView);

        // Menonaktifkan tombol berhenti rekaman saat awal
        stopRecordingButton.setEnabled(false);

        // Meminta izin rekam audio jika belum diberikan
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.RECORD_AUDIO}, REQUEST_RECORD_AUDIO);
        }

        // Set listeners untuk tombol
        startRecordingButton.setOnClickListener(v -> onStartRecording());
        stopRecordingButton.setOnClickListener(v -> onStopRecording());
    }

    private void onStartRecording() {
        // Mengatur ulang output dan timer
        resetOutputAndTimer();

        // Inisialisasi peta skor label
        labelScores = new HashMap<>();

        // Memuat model dari folder aset
        try {
            classifier = AudioClassifier.createFromFile(this, modelPath);
            Log.d(TAG, "Model loaded successfully");
        } catch (IOException e) {
            e.printStackTrace();
            Log.e(TAG, "Error loading model", e);
            return;
        }

        // Membuat perekam audio
        tensor = classifier.createInputTensorAudio();
        amplitudeHistory = new ArrayList<>(); // Inisialisasi list untuk menyimpan data amplitudo

        // Membuat dan memulai perekaman
        try {
            record = classifier.createAudioRecord();
            record.startRecording();
            Log.d(TAG, "Recording started");
        } catch (Exception e) {
            e.printStackTrace();
            Log.e(TAG, "Error starting recording", e);
            return;
        }
        startTime = System.currentTimeMillis();

        // Inisialisasi analyzer dan mereset hasil analisis
        CatBreathingAnalyzer breathingAnalyzer = new CatBreathingAnalyzer(algorithmOutputTextView);
        breathingAnalyzer.reset();

        // Membuat tugas timer untuk klasifikasi audio
        timerTask = new TimerTask() {
            @Override
            public void run() {
                Log.d(TAG, "Timer task triggered");

                // Mengklasifikasikan data audio
                try {
                    int numberOfSamples = tensor.load(record);
                    List<Classifications> output = classifier.classify(tensor);

                    // Mengakumulasi hasil klasifikasi
                    for (Category category : output.get(0).getCategories()) {
                        if (category.getScore() > probabilityThreshold) {
                            String label = category.getLabel();
                            float score = category.getScore();
                            labelScores.put(label, labelScores.getOrDefault(label, 0f) + score);
                        }
                    }

                    // Memperbarui timer di UI
                    long elapsedMillis = System.currentTimeMillis() - startTime;
                    long seconds = (elapsedMillis / 1000) % 60;
                    long minutes = (elapsedMillis / (1000 * 60)) % 60;
                    runOnUiThread(() -> timerTextView.setText(String.format("%02d:%02d", minutes, seconds)));

                    // Memperbarui visualisasi gelombang suara
                    float amplitude = calculateAmplitude(tensor);
                    amplitudeHistory.add(amplitude); // Menyimpan data amplitudo
                    runOnUiThread(() -> waveformView.updateAmplitudes(amplitudeHistory)); // Memperbarui visualisasi dengan data historis

                    // Memeriksa apakah waktu perekaman telah melebihi 10 detik
                    if (elapsedMillis > 10000) {
                        // Menentukan label dengan skor akumulasi tertinggi
                        LabelScore highestLabelScore = new LabelScore(null, 0f);
                        for (Map.Entry<String, Float> entry : labelScores.entrySet()) {
                            if (entry.getValue() > highestLabelScore.score) {
                                highestLabelScore.label = entry.getKey();
                                highestLabelScore.score = entry.getValue();
                            }
                        }

                        // Memperbarui UI di thread utama
                        runOnUiThread(() -> {
                            if (highestLabelScore.label == null) {
                                outputTextView.setText("Tidak dapat mengidentifikasi status kesehatan kucing");
                            } else {
                                outputTextView.setText(highestLabelScore.label);
                            }

                            // Menggunakan metode algoritma untuk hasil tambahan
                            analyzeBreathingWithAlgorithm(numberOfSamples, (int) (elapsedMillis / 1000));
                        });

                        // Menghentikan perekaman dan timer
                        runOnUiThread(() -> onStopRecording());
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    Log.e(TAG, "Error during classification", e);
                    runOnUiThread(() -> onStopRecording());
                }
            }
        };

        timer = new Timer();
        timer.scheduleAtFixedRate(timerTask, 1, 50); // Perbarui interval ke 50ms untuk pembaruan yang lebih sering

        // Memperbarui status tombol
        runOnUiThread(() -> {
            startRecordingButton.setEnabled(false);
            stopRecordingButton.setEnabled(true);
        });
    }


    private void resetOutputAndTimer() {
        // Mengatur ulang output text
        runOnUiThread(() -> outputTextView.setText(""));

        // Mengatur ulang timer text
        runOnUiThread(() -> timerTextView.setText("00:00"));
    }

    private void onStopRecording() {
        // Menghentikan tugas timer dan perekaman
        try {
            if (timerTask != null) {
                timerTask.cancel();
            }
            if (record != null) {
                record.stop();
                record.release(); // Membebaskan resource
            }
            if (timer != null) {
                timer.cancel();
            }

            // Menampilkan hasil klasifikasi terakhir
            LabelScore highestLabelScore = new LabelScore(null, 0f);
            for (Map.Entry<String, Float> entry : labelScores.entrySet()) {
                if (entry.getValue() > highestLabelScore.score) {
                    highestLabelScore.label = entry.getKey();
                    highestLabelScore.score = entry.getValue();
                }
            }

            // Memperbarui UI dengan hasil klasifikasi terakhir
            runOnUiThread(() -> {
                if (highestLabelScore.label == null) {
                    outputTextView.setText("Tidak dapat mengidentifikasi status kesehatan kucing");
                } else {
                    outputTextView.setText(highestLabelScore.label);
                }

                // Menambahkan pemanggilan metode analisis dengan hasil terakhir
                analyzeBreathingWithAlgorithm(amplitudeHistory.size(), System.currentTimeMillis() - startTime); // Contoh, Anda mungkin harus menghitung jumlah puncak dan durasi yang sesuai
            });

        } catch (Exception e) {
            e.printStackTrace();
            Log.e(TAG, "Error stopping recording", e);
        }

        // Memperbarui status tombol
        runOnUiThread(() -> {
            startRecordingButton.setEnabled(true);
            stopRecordingButton.setEnabled(false);
        });
    }


    private void analyzeBreathingWithAlgorithm(int numberOfSamples, long elapsedMillis) {
        // Menghitung puncak dan durasi dalam detik
        int peakCount = numberOfSamples; // Contoh, Anda mungkin harus menghitung ini
        int durationInSeconds = (int) (elapsedMillis / 100); // Menghitung durasi dalam detik

        // Menggunakan kelas baru untuk analisis
        breathingAnalyzer.analyzeBreathing(peakCount, durationInSeconds);
    }

    // Metode untuk menghitung amplitudo dari TensorAudio
    private float calculateAmplitude(TensorAudio tensor) {
        float sum = 0f;
        float[] buffer = tensor.getTensorBuffer().getFloatArray();
        for (float f : buffer) {
            sum += Math.abs(f);
        }
        return sum / buffer.length;
    }

}
