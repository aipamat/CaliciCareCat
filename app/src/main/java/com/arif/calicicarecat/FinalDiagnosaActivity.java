package com.arif.calicicarecat;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.arif.calicicarecat.fragment.ChatFragment;

public class FinalDiagnosaActivity extends AppCompatActivity {

    private TextView persenMicrophone;
    private BroadcastReceiver receiver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_final_diagnosa);

        persenMicrophone = findViewById(R.id.persenMicrophone);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Ambil data dari SharedPreferences
        SharedPreferences sharedPreferences = getSharedPreferences("MyPreferences", MODE_PRIVATE);
        float persen = sharedPreferences.getFloat("PERSEN_MICROPHONE", 0f);
        persenMicrophone.setText(String.format("%.0f%%", persen));


        Button btnKonsultasiDokter = findViewById(R.id.btnKonsultasiDokter);
        btnKonsultasiDokter.setOnClickListener(v -> {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.main_frame_layout, new ChatFragment())
                    .addToBackStack(null)
                    .commit();
        });

        Button btnSimpanData = findViewById(R.id.btnSimpanData);
        btnSimpanData.setOnClickListener(v -> showSaveConfirmationDialog());
    }


    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Unregister receiver
        unregisterReceiver(receiver);
    }

    private void showSaveConfirmationDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Konfirmasi")
                .setMessage("Apakah Anda yakin ingin menyimpan data?")
                .setPositiveButton("Ya", (dialog, which) -> {
                    // Show success message
                    Toast.makeText(FinalDiagnosaActivity.this, "Data berhasil disimpan", Toast.LENGTH_SHORT).show();
                    // Here you can add logic to save the data if needed
                })
                .setNegativeButton("Tidak", (dialog, which) -> dialog.dismiss())
                .show();
    }
}
