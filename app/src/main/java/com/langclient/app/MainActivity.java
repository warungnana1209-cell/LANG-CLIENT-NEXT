package com.langclient.app;

import android.app.Activity;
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
    private TextView tvStatus;
    private TextView tvPercent;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private int progress = 0;

    private final Runnable loadTick = new Runnable() {
        @Override
        public void run() {
            progress += 2;
            if (progress > 100) progress = 100;

            pbLoading.setProgress(progress);
            tvPercent.setText(progress + "%");

            if (progress < 30) {
                tvStatus.setText("Memuat aset visual LANG CLIENT...");
            } else if (progress < 65) {
                tvStatus.setText("Memeriksa lingkungan runtime Android...");
            } else if (progress < 95) {
                tvStatus.setText("Menyiapkan antarmuka launcher...");
            } else {
                tvStatus.setText("Siap!");
            }

            if (progress < 100) {
                handler.postDelayed(this, 45);
            } else {
                handler.postDelayed(() -> showMainMenu(), 300);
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

        findViewById(R.id.btn_play).setOnClickListener(v ->
                Toast.makeText(this, "Tahap berikutnya: Server Browser UDP & Native Bridge", Toast.LENGTH_SHORT).show());
        findViewById(R.id.btn_servers).setOnClickListener(v ->
                Toast.makeText(this, "Membuka Server Browser (segera hadir di v0.3.0)", Toast.LENGTH_SHORT).show());
        findViewById(R.id.btn_settings).setOnClickListener(v ->
                Toast.makeText(this, "Pengaturan Nickname & FPS (segera hadir di v0.3.0)", Toast.LENGTH_SHORT).show());

        handler.postDelayed(loadTick, 250);
    }

    private void showMainMenu() {
        layerLoading.animate().alpha(0f).setDuration(350).withEndAction(() ->
                layerLoading.setVisibility(View.GONE));

        layerMenu.setVisibility(View.VISIBLE);
        layerMenu.setAlpha(0f);
        layerMenu.animate().alpha(1f).setDuration(450);
    }

    private void enableImmersiveMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.systemBars());
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) enableImmersiveMode();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
    }
}
