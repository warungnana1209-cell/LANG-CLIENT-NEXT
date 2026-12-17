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
    private ProgressBar pbLoading;
    private TextView tvStatus, tvPercent, tvCoins, tvDataBadge, tvTargetServer;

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
        pbLoading = findViewById(R.id.pb_loading);
        tvStatus = findViewById(R.id.tv_loading_status);
        tvPercent = findViewById(R.id.tv_loading_percent);
        tvCoins = findViewById(R.id.tv_home_coins);
        tvDataBadge = findViewById(R.id.tv_data_badge);
        tvTargetServer = findViewById(R.id.tv_target_server);

        findViewById(R.id.btn_data).setOnClickListener(v -> startActivity(new Intent(this, DataActivity.class)));
        findViewById(R.id.btn_shop).setOnClickListener(v -> startActivity(new Intent(this, ShopActivity.class)));
        findViewById(R.id.btn_settings).setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        findViewById(R.id.btn_servers).setOnClickListener(v -> startActivity(new Intent(this, ServersActivity.class)));
        findViewById(R.id.btn_play).setOnClickListener(v -> startDefaultOrSelectedServer());

        refreshHudInfo();
        requestRequiredPermissionsThenCheckData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshHudInfo();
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
            tvStatus.setText("Meminta izin notifikasi & akses folder...");
            requestPermissions(needed.toArray(new String[0]), REQ_PERMISSIONS);
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()) {
            tvStatus.setText("Membuka izin akses folder penyimpanan...");
            try {
                Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                intent.setData(Uri.parse("package:" + getPackageName()));
                startActivity(intent);
                return;
            } catch (Exception ignored) {}
        }

        checkDataAndAutoDownload();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_PERMISSIONS) {
            requestRequiredPermissionsThenCheckData();
        }
    }

    private void checkDataAndAutoDownload() {
        DataIntegrityManager.Status status = DataIntegrityManager.checkStatus(this);
        if (status == DataIntegrityManager.Status.VALID_LOCKED) {
            pbLoading.setProgress(100);
            tvPercent.setText("100%");
            tvStatus.setText("Data terkunci & terverifikasi!");
            handler.postDelayed(this::showMainMenu, 250);
            return;
        }

        SharedPreferences prefs = getSharedPreferences(ClientConfig.PREF_NAME, MODE_PRIVATE);
        String url = prefs.getString(DataIntegrityManager.KEY_DATA_URL, ClientConfig.DEFAULT_DATA_URL).trim();

        if (url.isEmpty()) {
            tvStatus.setText("File data belum ada. Atur URL di menu DATA.");
            tvPercent.setText("0%");
            handler.postDelayed(this::showMainMenu, 450);
            return;
        }

        if (autoDownloadStarted) return;
        autoDownloadStarted = true;

        executor.execute(() -> DataIntegrityManager.downloadAndLock(this, url, new DataIntegrityManager.DownloadCallback() {
            @Override
            public void onProgress(int percent, String statusText) {
                runOnUiThread(() -> {
                    pbLoading.setProgress(percent);
                    tvPercent.setText(percent + "%");
                    tvStatus.setText(statusText);
                });
            }

            @Override
            public void onSuccess(File file, String sha256) {
                runOnUiThread(() -> {
                    refreshHudInfo();
                    Toast.makeText(MainActivity.this, "Data berhasil diunduh & dikunci!", Toast.LENGTH_SHORT).show();
                    showMainMenu();
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    tvStatus.setText(message);
                    refreshHudInfo();
                    showMainMenu();
                });
            }
        }));
    }

    private void refreshHudInfo() {
        tvCoins.setText("Coin: " + ShopManager.getCoins(this));

        DataIntegrityManager.Status st = DataIntegrityManager.checkStatus(this);
        if (st == DataIntegrityManager.Status.VALID_LOCKED) {
            tvDataBadge.setText("DATA: LOCKED");
            tvDataBadge.setTextColor(Color.parseColor("#22C55E"));
        } else if (st == DataIntegrityManager.Status.MODIFIED_TAMPERED) {
            tvDataBadge.setText("DATA: TAMPERED");
            tvDataBadge.setTextColor(Color.parseColor("#EF4444"));
        } else {
            tvDataBadge.setText("DATA: MISSING");
            tvDataBadge.setTextColor(Color.parseColor("#F59E0B"));
        }

        SharedPreferences prefs = getSharedPreferences(ClientConfig.PREF_NAME, MODE_PRIVATE);
        String host = prefs.getString(ClientConfig.KEY_SELECTED_HOST, ClientConfig.DEFAULT_SERVER_HOST);
        int port = prefs.getInt(ClientConfig.KEY_SELECTED_PORT, ClientConfig.DEFAULT_SERVER_PORT);
        boolean isDefault = ClientConfig.DEFAULT_SERVER_HOST.equals(host) && port == ClientConfig.DEFAULT_SERVER_PORT;
        tvTargetServer.setText((isDefault ? "Default Server: " : "Selected Server: ") + host + ":" + port);
    }

    private void startDefaultOrSelectedServer() {
        DataIntegrityManager.Status st = DataIntegrityManager.checkStatus(this);
        if (st != DataIntegrityManager.Status.VALID_LOCKED) {
            Toast.makeText(this, "Data SA-MP wajib terunduh & valid dulu di menu DATA!", Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, DataActivity.class));
            return;
        }

        SharedPreferences prefs = getSharedPreferences(ClientConfig.PREF_NAME, MODE_PRIVATE);
        String nick = prefs.getString("nickname", "").trim();
        if (nick.isEmpty()) {
            Toast.makeText(this, "Isi Nickname dulu di SETTINGS!", Toast.LENGTH_LONG).show();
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
        if (layerMenu.getVisibility() == View.VISIBLE) return;
        layerLoading.animate().alpha(0f).setDuration(260).withEndAction(() -> layerLoading.setVisibility(View.GONE));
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
