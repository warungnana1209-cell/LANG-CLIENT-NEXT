package com.langclient.app;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    private View layerLoading;
    private View layerMenu;
    private ProgressBar pbLoading;
    private TextView tvStatus, tvPercent, tvCoins, tvDataBadge, tvTargetServer;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private int progress = 0;

    private final Runnable loadTick = new Runnable() {
        @Override
        public void run() {
            progress += 5;
            if (progress > 100) progress = 100;
            pbLoading.setProgress(progress);
            tvPercent.setText(progress + "%");

            if (progress < 50) {
                tvStatus.setText("Memeriksa integritas data SA-MP...");
            } else if (progress < 100) {
                tvStatus.setText("Mengunci engine SA-MP ori...");
            } else {
                tvStatus.setText("Siap!");
            }

            if (progress < 100) {
                handler.postDelayed(this, 25);
            } else {
                handler.postDelayed(() -> showMainMenu(), 180);
            }
        }
    };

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
        handler.postDelayed(loadTick, 120);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshHudInfo();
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
        layerLoading.animate().alpha(0f).setDuration(280).withEndAction(() -> layerLoading.setVisibility(View.GONE));
        layerMenu.setVisibility(View.VISIBLE);
        layerMenu.setAlpha(0f);
        layerMenu.animate().alpha(1f).setDuration(350);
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
    }
}
