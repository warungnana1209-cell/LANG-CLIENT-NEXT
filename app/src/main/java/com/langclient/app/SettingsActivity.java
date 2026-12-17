package com.langclient.app;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.EditText;
import android.widget.Toast;

public class SettingsActivity extends Activity {

    private static final String PREF_NAME = "lc_prefs";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        enableImmersiveMode();

        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        EditText etNick = findViewById(R.id.et_nickname);
        EditText etFps = findViewById(R.id.et_fps);

        etNick.setText(prefs.getString("nickname", ""));
        etFps.setText(String.valueOf(prefs.getInt("fps_limit", 60)));

        findViewById(R.id.btn_back_settings).setOnClickListener(v -> finish());
        findViewById(R.id.btn_save_settings).setOnClickListener(v -> {
            String nick = etNick.getText().toString().trim();
            int fps = 60;
            try { fps = Integer.parseInt(etFps.getText().toString().trim()); } catch (NumberFormatException ignored) {}
            if (fps < 30) fps = 30;
            if (fps > 120) fps = 120;

            prefs.edit()
                    .putString("nickname", nick)
                    .putInt("fps_limit", fps)
                    .apply();

            Toast.makeText(this, "Pengaturan disimpan!", Toast.LENGTH_SHORT).show();
            finish();
        });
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
}
