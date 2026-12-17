package com.langclient.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.langclient.app.engine.SampEngineBridge;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ServersActivity extends Activity {

    private static final String PREF_NAME = "lc_prefs";
    private static final String KEY_SERVERS = "saved_servers";

    private LinearLayout container;
    private SharedPreferences prefs;
    private final ExecutorService executor = Executors.newFixedThreadPool(4);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_servers);
        enableImmersiveMode();

        prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        container = findViewById(R.id.container_servers);

        findViewById(R.id.btn_back_servers).setOnClickListener(v -> finish());
        findViewById(R.id.btn_refresh_servers).setOnClickListener(v -> loadServers());
        findViewById(R.id.btn_add_server).setOnClickListener(v -> showAddServerDialog());

        loadServers();
    }

    private void loadServers() {
        container.removeAllViews();
        Set<String> saved = prefs.getStringSet(KEY_SERVERS, null);
        if (saved == null || saved.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("Belum ada server. Ketuk '+ TAMBAH' lalu masukkan IP:PORT server SA-MP / open.mp.");
            empty.setTextColor(Color.parseColor("#AAB2BF"));
            empty.setTextSize(13f);
            empty.setPadding(8, 24, 8, 8);
            container.addView(empty);
            return;
        }

        LayoutInflater inflater = LayoutInflater.from(this);
        for (String entry : saved) {
            String[] parts = entry.split(":");
            String host = parts[0];
            int port = 7777;
            if (parts.length > 1) {
                try { port = Integer.parseInt(parts[1]); } catch (NumberFormatException ignored) {}
            }

            View row = inflater.inflate(R.layout.item_server, container, false);
            View dot = row.findViewById(R.id.dot_status);
            TextView tvName = row.findViewById(R.id.tv_server_name);
            TextView tvMeta = row.findViewById(R.id.tv_server_meta);
            TextView tvPlayers = row.findViewById(R.id.tv_server_players);
            TextView tvPing = row.findViewById(R.id.tv_server_ping);

            tvName.setText("Menghubungi " + host + ":" + port + "...");
            tvMeta.setText(host + ":" + port);

            final int finalPort = port;
            row.setOnClickListener(v -> confirmConnect(host, finalPort));
            row.setOnLongClickListener(v -> {
                removeServer(entry);
                return true;
            });

            container.addView(row);

            executor.execute(() -> {
                SampQuery.ServerInfo info = SampQuery.query(host, finalPort, 2500);
                runOnUiThread(() -> {
                    if (info.online) {
                        dot.setBackgroundColor(Color.parseColor("#22C55E"));
                        tvName.setText(info.hostname);
                        tvMeta.setText(info.gamemode + "  •  " + info.language + "  •  Ketuk untuk CONNECT");
                        tvPlayers.setText(info.players + " / " + info.maxPlayers);
                        tvPing.setText(info.pingMs + " ms");
                    } else {
                        dot.setBackgroundColor(Color.parseColor("#EF4444"));
                        tvName.setText("Offline / Tidak merespons");
                        tvMeta.setText(host + ":" + finalPort + "  (tahan untuk hapus)");
                        tvPlayers.setText("0 / 0");
                        tvPing.setText("timeout");
                    }
                });
            });
        }
    }

    private void confirmConnect(String host, int port) {
        if (LcConfig.REQUIRE_DATA_BEFORE_CONNECT) {
            DataIntegrityManager.Status status = DataIntegrityManager.checkStatus(this);
            if (status != DataIntegrityManager.Status.VALID_LOCKED) {
                String msg = status == DataIntegrityManager.Status.MODIFIED_TAMPERED
                        ? "Data SA-MP terdeteksi dimodifikasi/rusak! Unduh ulang dulu."
                        : "Data SA-MP belum diunduh. Wajib unduh data dulu sebelum masuk server.";
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                startActivity(new Intent(this, DataActivity.class));
                return;
            }
        }

        String nick = prefs.getString("nickname", "").trim();
        if (nick.isEmpty()) {
            Toast.makeText(this, "Isi Nickname dulu di menu SETTINGS!", Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, SettingsActivity.class));
            return;
        }

        String detected = SampEngineBridge.detectInstalledEngine(this);
        String engineLabel = detected != null ? detected : LcConfig.SAMP_ENGINE_PACKAGE + " (belum terpasang)";

        new AlertDialog.Builder(this)
                .setTitle("Connect ke Server SA-MP")
                .setMessage("Server: " + host + ":" + port
                        + "\nNickname: " + nick
                        + "\nEngine Ori: " + engineLabel
                        + "\nData: VALID & READ-ONLY")
                .setPositiveButton("CONNECT", (d, w) -> SampEngineBridge.launchAndConnect(this, host, port, nick))
                .setNegativeButton("Batal", null)
                .show();
    }

    private void showAddServerDialog() {
        EditText input = new EditText(this);
        input.setHint("Contoh: 127.0.0.1:7777");
        input.setSingleLine(true);

        new AlertDialog.Builder(this)
                .setTitle("Tambah Server SA-MP")
                .setView(input)
                .setPositiveButton("Simpan", (d, w) -> {
                    String addr = input.getText().toString().trim();
                    if (addr.isEmpty()) return;
                    if (!addr.contains(":")) addr = addr + ":7777";
                    Set<String> set = new HashSet<>(prefs.getStringSet(KEY_SERVERS, new HashSet<>()));
                    set.add(addr);
                    prefs.edit().putStringSet(KEY_SERVERS, set).apply();
                    loadServers();
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private void removeServer(String entry) {
        new AlertDialog.Builder(this)
                .setTitle("Hapus Server?")
                .setMessage(entry)
                .setPositiveButton("Hapus", (d, w) -> {
                    Set<String> set = new HashSet<>(prefs.getStringSet(KEY_SERVERS, new HashSet<>()));
                    set.remove(entry);
                    prefs.edit().putStringSet(KEY_SERVERS, set).apply();
                    Toast.makeText(this, "Server dihapus", Toast.LENGTH_SHORT).show();
                    loadServers();
                })
                .setNegativeButton("Batal", null)
                .show();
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
