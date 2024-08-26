package com.arif.calicicarecat.audio;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.media.AudioRecord;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.arif.calicicarecat.AudioActivity;
import com.arif.calicicarecat.CameraActivity;
import com.arif.calicicarecat.FinalDiagnosaActivity;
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

    public static final String TAG = "CatSoundIdentifier";
    public static final int REQUEST_RECORD_AUDIO = 1;

    String modelPath = "soundclassifier_cat.tflite";
    float probabilityThreshold = 0.3f;
    AudioClassifier classifier;
    TensorAudio tensor;
    AudioRecord record;
    TimerTask timerTask;
    Timer timer;
    long startTime;

    List<Float> amplitudeHistory; // Menyimpan data amplitudo dari waktu ke waktu

    Map<String, Float> labelScores;
    TextView timerTextView;
    TextView outputTextView;
    TextView algorithmOutputTextView;
    TextView algorithmOutputTextViewDefinition;
    Button startRecordingButton;
    Button stopRecordingButton;
    Button lanjutDiagnosaButton;
    ImageButton backBtn;
    WaveformView waveformView; // Menggunakan WaveformView untuk visualisasi gelombang suara

    CatBreathingAnalyzer breathingAnalyzer; // Menambahkan variabel analyzer

    public static class LabelScore {
        public String label;
        public float score;

        public LabelScore(String label, float score) {
            this.label = label;
            this.score = score;
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_audio);

        // Inisialisasi view dari layout
        timerTextView = findViewById(R.id.textViewTimer);
        outputTextView = findViewById(R.id.textViewOutput);
        algorithmOutputTextView = findViewById(R.id.textViewAlgorithmOutput);
        algorithmOutputTextViewDefinition = findViewById(R.id.textViewAlgorithmOutputDefinition);
        startRecordingButton = findViewById(R.id.buttonStartRecording);
        stopRecordingButton = findViewById(R.id.buttonStopRecording);
        lanjutDiagnosaButton = findViewById(R.id.buttonLanjutDiagnosa);
        waveformView = findViewById(R.id.waveformView); // Inisialisasi WaveformView
        backBtn = findViewById(R.id.back_btn);
        backBtn.setOnClickListener(v -> onBackPressed());

        // Inisialisasi CatBreathingAnalyzer
        breathingAnalyzer = new CatBreathingAnalyzer(algorithmOutputTextView, algorithmOutputTextViewDefinition);

        // Menonaktifkan tombol berhenti rekaman dan lanjut diagnosa saat awal
        stopRecordingButton.setEnabled(false);
        lanjutDiagnosaButton.setEnabled(false);
        lanjutDiagnosaButton.setOnClickListener(v -> {
            // Pindah ke CameraActivity
            Intent intent = new Intent(CatSoundIdentifierActivity.this, CameraActivity.class);
            startActivity(intent);
        });

        // Meminta izin rekam audio jika belum diberikan
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.RECORD_AUDIO}, REQUEST_RECORD_AUDIO);
        }

        // Set listeners untuk tombol
        startRecordingButton.setOnClickListener(v -> onStartRecording());
        stopRecordingButton.setOnClickListener(v -> onStopRecording());
    }

    public void onStartRecording() {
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

                    Log.d("Recording", "Number of samples: " + numberOfSamples);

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

                    // Memeriksa apakah waktu perekaman telah melebihi 15 detik
                    if (elapsedMillis > 15000) { // Ubah dari 10000 ms (10 detik) ke 15000 ms (15 detik)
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
                            analyzeBreathingWithAlgorithm(numberOfSamples, elapsedMillis, 45);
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
            lanjutDiagnosaButton.setEnabled(false); // Dinonaktifkan selama rekaman
        });
    }

    public void resetOutputAndTimer() {
        // Mengatur ulang output text
        runOnUiThread(() -> outputTextView.setText(""));

        // Mengatur ulang timer text
        runOnUiThread(() -> timerTextView.setText("00:00"));
    }

    public void onStopRecording() {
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

            // Menentukan label dengan skor akumulasi tertinggi
            LabelScore highestLabelScore = new LabelScore(null, 0f);
            for (Map.Entry<String, Float> entry : labelScores.entrySet()) {
                if (entry.getValue() > highestLabelScore.score) {
                    highestLabelScore.label = entry.getKey();
                    highestLabelScore.score = entry.getValue();
                }
            }

            // Menentukan persentase berdasarkan label
            float percentage = 0f;
            if ("1 Kucing Sakit".equals(highestLabelScore.label)) {
                percentage = 20f;
            } else if ("2 Kucing Sehat".equals(highestLabelScore.label)) {
                percentage = 0f; // Kucing Sehat
            }

            // Simpan ke SharedPreferences
            SharedPreferences sharedPreferences = getSharedPreferences("MyPreferences", MODE_PRIVATE);
            SharedPreferences.Editor editor = sharedPreferences.edit();
            editor.putFloat("PERSEN_MICROPHONE", percentage);
            editor.apply();

            // Memperbarui UI dengan hasil klasifikasi terakhir
            runOnUiThread(() -> {
                if (highestLabelScore.label == null) {
                    outputTextView.setText("Tidak dapat mengidentifikasi status kesehatan kucing");
                } else {
                    outputTextView.setText(highestLabelScore.label);
                }

                // Menambahkan pemanggilan metode analisis dengan hasil terakhir
                analyzeBreathingWithAlgorithm(amplitudeHistory.size(), System.currentTimeMillis() - startTime, 45);
            });

        } catch (Exception e) {
            e.printStackTrace();
            Log.e(TAG, "Error stopping recording", e);
        }

        // Memperbarui status tombol
        runOnUiThread(() -> {
            startRecordingButton.setEnabled(true);
            stopRecordingButton.setEnabled(false);
            lanjutDiagnosaButton.setEnabled(true); // Diaktifkan setelah rekaman berhenti
        });
    }



    public void analyzeBreathingWithAlgorithm(int numberOfSamples, long elapsedMillis, int dBValue) {
        // Initialize peak count to 0
        int peakCount = 20;

        // Convert dB value to amplitude
        float amplitudeThreshold = (float) Math.pow(10, dBValue / 20);

        // Iterate through the amplitude history
        for (float amplitude : amplitudeHistory) {
            Log.d("Amplitude", "Amplitude: " + amplitude);

            // Check if the amplitude exceeds the threshold
            if (amplitude > amplitudeThreshold) {
                // Increment peak count
                peakCount++;
            }
        }

        // Calculate breathing rate based on peak count and elapsed time
        float rate = (float) peakCount / (elapsedMillis / 1000) * 60;

        int breathingRate = Math.round(rate); // Membulatkan ke angka bulat

        // Menentukan status kesehatan kucing berdasarkan frekuensi pernafasan
        String healthStatus;
        if (breathingRate > 135) {
            healthStatus = "Kucing Sakit";
        } else if (breathingRate >= 32 && breathingRate <= 135) {
            healthStatus = "Kucing Sehat";
        } else {
            healthStatus = "Tidak dapat mengidentifikasi status kesehatan kucing";
        }

        // Menampilkan hasil analisis di TextView
        breathingAnalyzer.algorithmOutputTextView.post(() -> {
            breathingAnalyzer.algorithmOutputTextView.setText("Jumlah napas: " + breathingRate);
            breathingAnalyzer.algorithmOutputTextViewDefinition.setText(healthStatus);
        });
    }

    public float calculateAmplitude(TensorAudio tensorAudio) {
        // Menghitung amplitudo dari tensorAudio
        float[] audioData = tensorAudio.getTensorBuffer().getFloatArray();
        float sum = 0;
        for (float sample : audioData) {
            sum += Math.abs(sample);
        }
        return sum / audioData.length;
    }
}
