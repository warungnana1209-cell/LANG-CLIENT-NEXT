package com.langclient.app;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private View layerLoading;
    private View layerMenu;
    private ProgressBar pbLoading;
    private TextView tvPercent;
    private TextView tvStatus;
    private TextView tvHint;
    private TextView tvBadge;
    private TextView tvCoins;
    private TextView tvTarget;

    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        layerLoading = findViewById(R.id.layer_loading);
        layerMenu = findViewById(R.id.layer_menu);
        pbLoading = findViewById(R.id.pb_loading);
        tvPercent = findViewById(R.id.tv_loading_percent);
        tvStatus = findViewById(R.id.tv_loading_status);
        tvHint = findViewById(R.id.tv_gate_hint);
        tvBadge = findViewById(R.id.tv_data_badge);
        tvCoins = findViewById(R.id.tv_home_coins);
        tvTarget = findViewById(R.id.tv_target_server);

        View gateBtn = findViewById(R.id.btn_gate_download);
        View gateVaultBtn = findViewById(R.id.btn_gate_open_data);
        if (gateBtn != null) gateBtn.setVisibility(View.GONE);
        if (gateVaultBtn != null) gateVaultBtn.setVisibility(View.GONE);

        bindMenuActions();
        runSplashAndAutoDetect();
    }

    private void bindMenuActions() {
        Button btnPlay = findViewById(R.id.btn_play);
        Button btnServers = findViewById(R.id.btn_servers);
        Button btnSettings = findViewById(R.id.btn_settings);
        Button btnShop = findViewById(R.id.btn_shop);
        Button btnData = findViewById(R.id.btn_data);

        if (btnPlay != null) {
            btnPlay.setOnClickListener(v -> startActivity(new Intent(this, ServersActivity.class)));
        }
        if (btnServers != null) {
            btnServers.setOnClickListener(v -> startActivity(new Intent(this, ServersActivity.class)));
        }
        if (btnSettings != null) {
            btnSettings.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        }
        if (btnData != null) {
            btnData.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        }
        if (btnShop != null) {
            btnShop.setOnClickListener(v -> Toast.makeText(this, "Shop & Cosmetics siap di Main Menu", Toast.LENGTH_SHORT).show());
        }
    }

    private void runSplashAndAutoDetect() {
        layerLoading.setVisibility(View.VISIBLE);
        layerMenu.setVisibility(View.GONE);
        setProgress(15, "Splash • LANG CLIENT BETA");

        mainHandler.postDelayed(() -> {
            setProgress(45, "Auto-detect data & engine...");
            io.execute(() -> {
                boolean hasRuntime = AutoDataDetector.hasRuntimeData(this);
                List<AutoDataDetector.DetectedSource> sources = AutoDataDetector.scanCandidates(this);
                boolean engineInstalled = getPackageManager().getLaunchIntentForPackage(ClientConfig.LOCKED_SAMP_ENGINE_PACKAGE) != null;

                String badgeText = hasRuntime ? "DATA: READY"
                        : (!sources.isEmpty() ? "DATA: FOUND (" + sources.size() + ")" : "DATA: AUTO-SKIP");

                mainHandler.post(() -> {
                    setProgress(100, engineInstalled ? "Engine siap" : "Siap (Engine belum terpasang)");
                    if (tvHint != null) {
                        tvHint.setText(sources.isEmpty()
                                ? "Auto-detect selesai • Langsung ke Main Menu"
                                : "Terdeteksi: " + sources.get(0).label);
                    }
                    if (tvBadge != null) tvBadge.setText(badgeText);
                    refreshProfileSummary();
                    openMainMenu();
                });
            });
        }, 650);
    }

    private void refreshProfileSummary() {
        SharedPreferences prefs = getSharedPreferences(ClientConfig.PREF_NAME, MODE_PRIVATE);
        String host = prefs.getString("last_host", "127.0.0.1");
        int port = prefs.getInt("last_port", 7777);
        int coins = prefs.getInt("lc_coins", 500);
        if (tvTarget != null) tvTarget.setText(host + ":" + port);
        if (tvCoins != null) tvCoins.setText(String.valueOf(coins));
    }

    private void openMainMenu() {
        layerLoading.setVisibility(View.GONE);
        layerMenu.setVisibility(View.VISIBLE);
        layerMenu.setAlpha(1f);
    }

    private void setProgress(int pct, String status) {
        if (pbLoading != null) pbLoading.setProgress(pct);
        if (tvPercent != null) tvPercent.setText(pct + "%");
        if (tvStatus != null) tvStatus.setText(status);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshProfileSummary();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        io.shutdownNow();
    }
}
