package com.langclient.app;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DataActivity extends Activity {

    private static final int REQ_IMPORT_DATA = 301;

    private TextView tvStatus, tvHash, tvInfo;
    private EditText etUrl;
    private ProgressBar pb;
    private Button btnImport;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_data);
        enableImmersiveMode();

        tvStatus = findViewById(R.id.tv_data_status);
        tvHash = findViewById(R.id.tv_data_hash);
        tvInfo = findViewById(R.id.tv_download_info);
        etUrl = findViewById(R.id.et_data_url);
        pb = findViewById(R.id.pb_data_download);
        btnImport = findViewById(R.id.btn_import_data);

        SharedPreferences prefs = getSharedPreferences(DataIntegrityManager.PREF_NAME, MODE_PRIVATE);
        etUrl.setText(prefs.getString(DataIntegrityManager.KEY_DATA_URL, ClientConfig.DEFAULT_DATA_URL));

        findViewById(R.id.btn_back_data).setOnClickListener(v -> finish());
        findViewById(R.id.btn_verify_data).setOnClickListener(v -> refreshStatus());
        btnImport.setOnClickListener(v -> openFilePicker());

        refreshStatus();
    }

    private void openFilePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        startActivityForResult(intent, REQ_IMPORT_DATA);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_IMPORT_DATA || resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        Uri uri = data.getData();
        etUrl.setText(uri.toString());
        btnImport.setEnabled(false);

        executor.execute(() -> DataIntegrityManager.importAndLockFromUri(this, uri, new DataIntegrityManager.DownloadCallback() {
            @Override
            public void onProgress(int percent, String status) {
                runOnUiThread(() -> {
                    pb.setProgress(percent);
                    tvInfo.setText(status);
                });
            }

            @Override
            public void onSuccess(File file, String sha256) {
                runOnUiThread(() -> {
                    btnImport.setEnabled(true);
                    tvInfo.setText("Selesai! File diimpor & dikunci read-only.");
                    refreshStatus();
                    Toast.makeText(DataActivity.this, "Data berhasil diimpor & dikunci!", Toast.LENGTH_LONG).show();
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    btnImport.setEnabled(true);
                    tvInfo.setText(message);
                    Toast.makeText(DataActivity.this, message, Toast.LENGTH_LONG).show();
                });
            }
        }));
    }

    private void refreshStatus() {
        DataIntegrityManager.Status status = DataIntegrityManager.checkStatus(this);
        SharedPreferences prefs = getSharedPreferences(DataIntegrityManager.PREF_NAME, MODE_PRIVATE);
        String savedHash = prefs.getString(DataIntegrityManager.KEY_DATA_SHA256, "-");

        if (status == DataIntegrityManager.Status.VALID_LOCKED) {
            tvStatus.setText("Status Data: VALID & TERKUNCI (Read-Only)");
            tvStatus.setTextColor(Color.parseColor("#22C55E"));
        } else if (status == DataIntegrityManager.Status.MODIFIED_TAMPERED) {
            tvStatus.setText("Status Data: DIMODIFIKASI / RUSAK! (Akses Dikunci)");
            tvStatus.setTextColor(Color.parseColor("#EF4444"));
        } else {
            tvStatus.setText("Status Data: BELUM DIIMPOR");
            tvStatus.setTextColor(Color.parseColor("#F59E0B"));
        }
        tvHash.setText("SHA-256: " + savedHash);
    }

    private void enableImmersiveMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController c = getWindow().getInsetsController();
            if (c != null) {
                c.hide(WindowInsets.Type.systemBars());
                c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
