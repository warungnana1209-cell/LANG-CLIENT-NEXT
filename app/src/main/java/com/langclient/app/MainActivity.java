package com.langclient.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private static final int REQ_PERMISSIONS = 201;

    private View layerLoading;
    private View layerMenu;
    private View gateActions;
    private Button btnGateDownload;
    private ProgressBar pbLoading;
    private TextView tvStatus, tvPercent, tvGateHint, tvCoins, tvDataBadge, tvTargetServer;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private boolean autoDownloadStarted = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        enableImmersiveMode();

        layerLoading = findViewById(R.id.layer_loading);
        layerMenu = findViewById(R.id.layer_menu);
        gateActions = findViewById(R.id.gate_actions);
        btnGateDownload = findViewById(R.id.btn_gate_download);
        pbLoading = findViewById(R.id.pb_loading);
        tvStatus = findViewById(R.id.tv_loading_status);
        tvPercent = findViewById(R.id.tv_loading_percent);
        tvGateHint = findViewById(R.id.tv_gate_hint);
        tvCoins = findViewById(R.id.tv_home_coins);
        tvDataBadge = findViewById(R.id.tv_data_badge);
        tvTargetServer = findViewById(R.id.tv_target_server);

        findViewById(R.id.btn_data).setOnClickListener(v -> startActivity(new Intent(this, DataActivity.class)));
        findViewById(R.id.btn_shop).setOnClickListener(v -> startActivity(new Intent(this, ShopActivity.class)));
        findViewById(R.id.btn_settings).setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        findViewById(R.id.btn_servers).setOnClickListener(v -> startActivity(new Intent(this, ServersActivity.class)));
        findViewById(R.id.btn_play).setOnClickListener(v -> startDefaultOrSelectedServer());

        findViewById(R.id.btn_gate_open_data).setOnClickListener(v ->
                startActivity(new Intent(this, DataActivity.class)));
        btnGateDownload.setOnClickListener(v -> triggerDownloadGate(true));

        refreshHudInfo();
        requestRequiredPermissionsThenCheckData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshHudInfo();
        if (layerMenu.getVisibility() != View.VISIBLE) {
            enforceDataGate(false);
        } else if (DataIntegrityManager.checkStatus(this) != DataIntegrityManager.Status.VALID_LOCKED) {
            lockBackToGate();
        }
    }

    private void requestRequiredPermissionsThenCheckData() {
        List<String> needed = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                needed.add(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                needed.add(Manifest.permission.READ_EXTERNAL_STORAGE);
            }
            if (checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                needed.add(Manifest.permission.WRITE_EXTERNAL_STORAGE);
            }
        }

        if (!needed.isEmpty()) {
            tvStatus.setText("REQUESTING NOTIFICATION & STORAGE PERMISSIONS...");
            requestPermissions(needed.toArray(new String[0]), REQ_PERMISSIONS);
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()) {
            tvStatus.setText("ALL FILES ACCESS REQUIRED...");
            try {
                Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                intent.setData(Uri.parse("package:" + getPackageName()));
                startActivity(intent);
                return;
            } catch (Exception ignored) {}
        }

        enforceDataGate(true);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_PERMISSIONS) {
            requestRequiredPermissionsThenCheckData();
        }
    }

    private void enforceDataGate(boolean allowAutoDownload) {
        DataIntegrityManager.Status status = DataIntegrityManager.checkStatus(this);
        if (status == DataIntegrityManager.Status.VALID_LOCKED) {
            gateActions.setVisibility(View.GONE);
            pbLoading.setProgress(100);
            tvPercent.setText("100%");
            tvStatus.setText("VAULT VERIFIED • ENTERING MAIN MENU");
            tvGateHint.setText("Integritas SHA-256 valid & terkunci read-only.");
            handler.postDelayed(this::showMainMenu, 220);
            return;
        }

        // HARD LOCK: jangan pernah buka Main Menu kalau data belum ada atau rusak
        layerMenu.setVisibility(View.GONE);
        layerLoading.setVisibility(View.VISIBLE);
        layerLoading.setAlpha(1f);
        gateActions.setVisibility(View.VISIBLE);

        if (status == DataIntegrityManager.Status.MODIFIED_TAMPERED) {
            tvStatus.setText("INTEGRITY BREACH • MAIN MENU LOCKED");
            tvStatus.setTextColor(Color.parseColor("#EF4444"));
            tvGateHint.setText("File data terdeteksi berubah. Unduh ulang paket resmi untuk membuka akses.");
        } else {
            tvStatus.setText("GAME DATA MISSING • DOWNLOAD REQUIRED");
            tvStatus.setTextColor(Color.parseColor("#F59E0B"));
            tvGateHint.setText("Paket data SA-MP belum ditemukan. Masukkan URL di ATUR URL / CEK atau unduh otomatis.");
        }

        SharedPreferences prefs = getSharedPreferences(ClientConfig.PREF_NAME, MODE_PRIVATE);
        String url = prefs.getString(DataIntegrityManager.KEY_DATA_URL, ClientConfig.DEFAULT_DATA_URL).trim();

        if (!url.isEmpty() && allowAutoDownload && !autoDownloadStarted) {
            triggerDownloadGate(false);
        }
    }

    private void triggerDownloadGate(boolean manual) {
        SharedPreferences prefs = getSharedPreferences(ClientConfig.PREF_NAME, MODE_PRIVATE);
        String url = prefs.getString(DataIntegrityManager.KEY_DATA_URL, ClientConfig.DEFAULT_DATA_URL).trim();
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            Toast.makeText(this, "URL arsip data belum diatur. Buka ATUR URL / CEK.", Toast.LENGTH_LONG).show();
            return;
        }
        if (!manual && autoDownloadStarted) return;
        autoDownloadStarted = true;

        btnGateDownload.setEnabled(false);
        btnGateDownload.setBackgroundResource(R.drawable.bg_btn_locked);
        tvStatus.setTextColor(Color.parseColor("#38BDF8"));

        executor.execute(() -> DataIntegrityManager.downloadAndLock(this, url, new DataIntegrityManager.DownloadCallback() {
            @Override
            public void onProgress(int percent, String statusText) {
                runOnUiThread(() -> {
                    pbLoading.setProgress(percent);
                    tvPercent.setText(percent + "%");
                    tvStatus.setText(statusText.toUpperCase());
                });
            }

            @Override
            public void onSuccess(File file, String sha256) {
                runOnUiThread(() -> {
                    btnGateDownload.setEnabled(true);
                    btnGateDownload.setBackgroundResource(R.drawable.bg_btn_primary);
                    refreshHudInfo();
                    Toast.makeText(MainActivity.this, "Data terkunci & siap! Membuka Main Menu...", Toast.LENGTH_SHORT).show();
                    enforceDataGate(false);
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    btnGateDownload.setEnabled(true);
                    btnGateDownload.setBackgroundResource(R.drawable.bg_btn_primary);
                    tvStatus.setText("DOWNLOAD FAILED • GATE LOCKED");
                    tvStatus.setTextColor(Color.parseColor("#EF4444"));
                    tvGateHint.setText(message);
                    refreshHudInfo();
                });
            }
        }));
    }

    private void lockBackToGate() {
        layerMenu.setVisibility(View.GONE);
        layerLoading.setVisibility(View.VISIBLE);
        layerLoading.setAlpha(1f);
        enforceDataGate(false);
    }

    private void refreshHudInfo() {
        tvCoins.setText(ShopManager.getCoins(this) + " LC COINS");

        DataIntegrityManager.Status st = DataIntegrityManager.checkStatus(this);
        if (st == DataIntegrityManager.Status.VALID_LOCKED) {
            tvDataBadge.setText("VAULT: LOCKED");
            tvDataBadge.setTextColor(Color.parseColor("#22C55E"));
        } else if (st == DataIntegrityManager.Status.MODIFIED_TAMPERED) {
            tvDataBadge.setText("VAULT: TAMPERED");
            tvDataBadge.setTextColor(Color.parseColor("#EF4444"));
        } else {
            tvDataBadge.setText("VAULT: MISSING");
            tvDataBadge.setTextColor(Color.parseColor("#F59E0B"));
        }

        SharedPreferences prefs = getSharedPreferences(ClientConfig.PREF_NAME, MODE_PRIVATE);
        String host = prefs.getString(ClientConfig.KEY_SELECTED_HOST, ClientConfig.DEFAULT_SERVER_HOST);
        int port = prefs.getInt(ClientConfig.KEY_SELECTED_PORT, ClientConfig.DEFAULT_SERVER_PORT);
        boolean isDefault = ClientConfig.DEFAULT_SERVER_HOST.equals(host) && port == ClientConfig.DEFAULT_SERVER_PORT;
        tvTargetServer.setText((isDefault ? "DEFAULT NODE • " : "ACTIVE NODE • ") + host + ":" + port);
    }

    private void startDefaultOrSelectedServer() {
        if (DataIntegrityManager.checkStatus(this) != DataIntegrityManager.Status.VALID_LOCKED) {
            lockBackToGate();
            Toast.makeText(this, "Akses ditolak: data SA-MP wajib valid & terkunci.", Toast.LENGTH_LONG).show();
            return;
        }

        SharedPreferences prefs = getSharedPreferences(ClientConfig.PREF_NAME, MODE_PRIVATE);
        String nick = prefs.getString("nickname", "").trim();
        if (nick.isEmpty()) {
            Toast.makeText(this, "Isi Nickname dulu di CONFIG & HUD!", Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, SettingsActivity.class));
            return;
        }

        String host = prefs.getString(ClientConfig.KEY_SELECTED_HOST, ClientConfig.DEFAULT_SERVER_HOST);
        int port = prefs.getInt(ClientConfig.KEY_SELECTED_PORT, ClientConfig.DEFAULT_SERVER_PORT);

        Intent launch = getPackageManager().getLaunchIntentForPackage(ClientConfig.LOCKED_SAMP_ENGINE_PACKAGE);
        if (launch == null) {
            Toast.makeText(this, "Engine SA-MP ori (" + ClientConfig.LOCKED_SAMP_ENGINE_PACKAGE + ") belum terpasang.", Toast.LENGTH_LONG).show();
            return;
        }
        launch.putExtra("host", host);
        launch.putExtra("port", port);
        launch.putExtra("nickname", nick);
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(launch);
    }

    private void showMainMenu() {
        if (DataIntegrityManager.checkStatus(this) != DataIntegrityManager.Status.VALID_LOCKED) {
            lockBackToGate();
            return;
        }
        if (layerMenu.getVisibility() == View.VISIBLE) return;
        gateActions.setVisibility(View.GONE);
        layerLoading.animate().alpha(0f).setDuration(240).withEndAction(() -> layerLoading.setVisibility(View.GONE));
        layerMenu.setVisibility(View.VISIBLE);
        layerMenu.setAlpha(0f);
        layerMenu.animate().alpha(1f).setDuration(320);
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
        handler.removeCallbacksAndMessages(null);
        executor.shutdownNow();
    }
}
