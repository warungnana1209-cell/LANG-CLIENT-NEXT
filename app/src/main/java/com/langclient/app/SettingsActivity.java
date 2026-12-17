package com.langclient.app;

import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Locale;

public class SettingsActivity extends AppCompatActivity {

    private static final String[] LANGUAGES = {"Indonesia (id)", "English (en)", "Jawa (jv)"};

    private Spinner spLanguage;
    private EditText etNick;
    private EditText etEnginePkg;
    private SeekBar sbHudScale;
    private Switch swVoice;
    private SeekBar sbVoiceGain;
    private Switch swAutoDetect;
    private TextView tvHudFile;
    private HudPreviewView hudPreview;

    private String importedHudName = "DEFAULT.LCHUD";

    private final ActivityResultLauncher<String[]> pickHudLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::onHudPicked);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        SharedPreferences prefs = getSharedPreferences(ClientConfig.PREF_NAME, MODE_PRIVATE);

        Button btnBack = findViewById(R.id.btn_back_settings);
        Button btnSave = findViewById(R.id.btn_save_settings);
        Button btnImportHud = findViewById(R.id.btn_import_hud);

        spLanguage = findViewById(R.id.sp_language);
        etNick = findViewById(R.id.et_nickname);
        etEnginePkg = findViewById(R.id.et_engine_package);
        sbHudScale = findViewById(R.id.sb_hud_scale);
        swVoice = findViewById(R.id.sw_voice_enabled);
        sbVoiceGain = findViewById(R.id.sb_voice_gain);
        swAutoDetect = findViewById(R.id.sw_auto_detect);
        tvHudFile = findViewById(R.id.tv_hud_file);
        hudPreview = findViewById(R.id.hud_preview_view);

        ArrayAdapter<String> langAdapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_dropdown_item, LANGUAGES);
        spLanguage.setAdapter(langAdapter);

        String savedLang = prefs.getString("lang_code", "id");
        if ("en".equals(savedLang)) spLanguage.setSelection(1);
        else if ("jv".equals(savedLang)) spLanguage.setSelection(2);
        else spLanguage.setSelection(0);

        etNick.setText(prefs.getString("nickname", "LangPlayer"));
        etEnginePkg.setText(prefs.getString("engine_package", ClientConfig.LOCKED_SAMP_ENGINE_PACKAGE));

        int scalePct = prefs.getInt("hud_scale_pct", 100);
        sbHudScale.setProgress(Math.max(0, Math.min(60, scalePct - 75)));

        boolean voiceOn = prefs.getBoolean("voice_enabled", true);
        swVoice.setChecked(voiceOn);
        sbVoiceGain.setProgress(prefs.getInt("voice_gain_pct", 80));
        swAutoDetect.setChecked(prefs.getBoolean("auto_detect_enabled", true));

        importedHudName = prefs.getString("hud_file_name", "DEFAULT.LCHUD");
        tvHudFile.setText("HUD Aktif: " + importedHudName);
        refreshPreview();

        btnImportHud.setOnClickListener(v -> pickHudLauncher.launch(new String[]{"*/*"}));

        SeekBar.OnSeekBarChangeListener previewListener = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                refreshPreview();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        };
        sbHudScale.setOnSeekBarChangeListener(previewListener);
        swVoice.setOnCheckedChangeListener((b, isChecked) -> refreshPreview());

        btnBack.setOnClickListener(v -> finish());
        btnSave.setOnClickListener(v -> saveSettings(prefs));
    }

    private void onHudPicked(Uri uri) {
        if (uri == null) return;
        try {
            String rawName = uri.getLastPathSegment();
            String safeName = (rawName == null
                    ? "custom_hud.lchud"
                    : rawName.replaceAll("[^A-Za-z0-9._-]", "_"));
            File hudDir = new File(getFilesDir(), "hud_presets");
            if (!hudDir.exists()) hudDir.mkdirs();
            File outFile = new File(hudDir, safeName);

            try (InputStream in = getContentResolver().openInputStream(uri);
                 FileOutputStream out = new FileOutputStream(outFile)) {
                if (in == null) {
                    Toast.makeText(this, "Gagal membaca file HUD", Toast.LENGTH_SHORT).show();
                    return;
                }
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) != -1) {
                    out.write(buf, 0, n);
                }
            }

            importedHudName = safeName.toUpperCase(Locale.ROOT);
            tvHudFile.setText("HUD Aktif: " + importedHudName);
            refreshPreview();
            Toast.makeText(this, "HUD diimpor: " + importedHudName, Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Import HUD gagal: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void refreshPreview() {
        float scale = (75 + sbHudScale.getProgress()) / 100f;
        hudPreview.setHudConfig(importedHudName, scale, swVoice.isChecked());
    }

    private void saveSettings(SharedPreferences prefs) {
        int idx = spLanguage.getSelectedItemPosition();
        String langCode = (idx == 1) ? "en" : (idx == 2 ? "jv" : "id");
        int hudScalePct = 75 + sbHudScale.getProgress();
        String nick = etNick.getText().toString().trim();
        if (nick.isEmpty()) nick = "LangPlayer";

        prefs.edit()
                .putString("lang_code", langCode)
                .putString("nickname", nick)
                .putString("hud_file_name", importedHudName)
                .putInt("hud_scale_pct", hudScalePct)
                .putBoolean("voice_enabled", swVoice.isChecked())
                .putInt("voice_gain_pct", sbVoiceGain.getProgress())
                .putBoolean("auto_detect_enabled", swAutoDetect.isChecked())
                .apply();

        Toast.makeText(this, "Pengaturan tersimpan", Toast.LENGTH_SHORT).show();
        finish();
    }
}
