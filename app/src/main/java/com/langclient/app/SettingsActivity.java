package com.langclient.app;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class SettingsActivity extends Activity {

    private static final int REQ_EXPORT_HUD = 101;
    private static final int REQ_IMPORT_HUD = 102;

    private SharedPreferences prefs;
    private EditText etNick, etFps, etEnginePkg;
    private Switch swVoice, swAutoReconnect, swRadar, swSpeedo;
    private SeekBar sbScale, sbOpacity, sbChatSize;
    private TextView tvPresetName, tvScale, tvOpacity, tvChatSize;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        enableImmersiveMode();

        prefs = getSharedPreferences(HudPresetManager.PREF_NAME, MODE_PRIVATE);

        etNick = findViewById(R.id.et_nickname);
        etFps = findViewById(R.id.et_fps);
        etEnginePkg = findViewById(R.id.et_engine_pkg);
        swVoice = findViewById(R.id.sw_voice);
        swAutoReconnect = findViewById(R.id.sw_autoreconnect);
        swRadar = findViewById(R.id.sw_radar);
        swSpeedo = findViewById(R.id.sw_speedo);
        sbScale = findViewById(R.id.sb_hud_scale);
        sbOpacity = findViewById(R.id.sb_hud_opacity);
        sbChatSize = findViewById(R.id.sb_chat_size);
        tvPresetName = findViewById(R.id.tv_hud_preset_name);
        tvScale = findViewById(R.id.tv_hud_scale);
        tvOpacity = findViewById(R.id.tv_hud_opacity);
        tvChatSize = findViewById(R.id.tv_chat_size);

        // Kunci permanen package engine SA-MP
        etEnginePkg.setText(LcConfig.SAMP_ENGINE_PACKAGE + " (Terkunci)");
        etEnginePkg.setEnabled(false);
        etEnginePkg.setFocusable(false);

        loadValues();
        setupSeekBars();

        findViewById(R.id.btn_back_settings).setOnClickListener(v -> finish());
        findViewById(R.id.btn_save_settings).setOnClickListener(v -> {
            saveValues();
            Toast.makeText(this, "Semua pengaturan & HUD disimpan!", Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.btn_export_hud).setOnClickListener(v -> {
            saveValues();
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/json");
            intent.putExtra(Intent.EXTRA_TITLE, "langclient_hud.lchud");
            startActivityForResult(intent, REQ_EXPORT_HUD);
        });

        findViewById(R.id.btn_import_hud).setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            startActivityForResult(intent, REQ_IMPORT_HUD);
        });

        findViewById(R.id.btn_share_hud).setOnClickListener(v -> {
            try {
                saveValues();
                String json = HudPresetManager.exportFromPrefs(this).toString(2);
                Intent share = new Intent(Intent.ACTION_SEND);
                share.setType("text/plain");
                share.putExtra(Intent.EXTRA_SUBJECT, "LANG CLIENT HUD Preset");
                share.putExtra(Intent.EXTRA_TEXT, json);
                startActivity(Intent.createChooser(share, "Bagikan Preset HUD"));
            } catch (Exception e) {
                Toast.makeText(this, "Gagal share HUD: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });

        findViewById(R.id.btn_reset_hud).setOnClickListener(v -> {
            HudPresetManager.resetDefaults(this);
            loadValues();
            Toast.makeText(this, "HUD dikembalikan ke default", Toast.LENGTH_SHORT).show();
        });
    }

    private void loadValues() {
        etNick.setText(prefs.getString("nickname", ""));
        etFps.setText(String.valueOf(prefs.getInt("fps_limit", 60)));
        swVoice.setChecked(prefs.getBoolean("voice_enabled", true));
        swAutoReconnect.setChecked(prefs.getBoolean("auto_reconnect", true));
        swRadar.setChecked(prefs.getBoolean("show_radar", true));
        swSpeedo.setChecked(prefs.getBoolean("show_speedo", true));

        int scale = prefs.getInt("hud_scale", 100);
        int opacity = prefs.getInt("hud_opacity", 85);
        int chat = prefs.getInt("chat_size", 14);

        sbScale.setProgress(Math.max(0, Math.min(80, scale - 60)));
        sbOpacity.setProgress(Math.max(0, Math.min(80, opacity - 20)));
        sbChatSize.setProgress(Math.max(0, Math.min(12, chat - 10)));

        tvPresetName.setText("Preset aktif: " + prefs.getString("hud_preset_name", "Default LC"));
        tvScale.setText("Skala HUD: " + scale + "%");
        tvOpacity.setText("Opasitas HUD: " + opacity + "%");
        tvChatSize.setText("Ukuran Teks Chat: " + chat + " sp");
    }

    private void setupSeekBars() {
        sbScale.setOnSeekBarChangeListener(simpleListener(p -> tvScale.setText("Skala HUD: " + (60 + p) + "%")));
        sbOpacity.setOnSeekBarChangeListener(simpleListener(p -> tvOpacity.setText("Opasitas HUD: " + (20 + p) + "%")));
        sbChatSize.setOnSeekBarChangeListener(simpleListener(p -> tvChatSize.setText("Ukuran Teks Chat: " + (10 + p) + " sp")));
    }

    private void saveValues() {
        int fps = 60;
        try { fps = Integer.parseInt(etFps.getText().toString().trim()); } catch (NumberFormatException ignored) {}
        fps = Math.max(30, Math.min(120, fps));

        prefs.edit()
                .putString("nickname", etNick.getText().toString().trim())
                .putInt("fps_limit", fps)
                .putBoolean("voice_enabled", swVoice.isChecked())
                .putBoolean("auto_reconnect", swAutoReconnect.isChecked())
                .putBoolean("show_radar", swRadar.isChecked())
                .putBoolean("show_speedo", swSpeedo.isChecked())
                .putInt("hud_scale", 60 + sbScale.getProgress())
                .putInt("hud_opacity", 20 + sbOpacity.getProgress())
                .putInt("chat_size", 10 + sbChatSize.getProgress())
                .apply();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try {
            if (requestCode == REQ_EXPORT_HUD) {
                HudPresetManager.writeToUri(this, uri);
                Toast.makeText(this, "Preset HUD berhasil disimpan ke file!", Toast.LENGTH_SHORT).show();
            } else if (requestCode == REQ_IMPORT_HUD) {
                String name = HudPresetManager.importFromUri(this, uri);
                loadValues();
                Toast.makeText(this, "HUD di-import: " + name, Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "Error file HUD: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private interface OnProg { void onChange(int p); }
    private SeekBar.OnSeekBarChangeListener simpleListener(OnProg cb) {
        return new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean u) { cb.onChange(p); }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        };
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
