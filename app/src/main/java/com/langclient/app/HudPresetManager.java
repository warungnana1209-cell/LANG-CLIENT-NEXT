package com.langclient.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class HudPresetManager {

    public static final String PREF_NAME = "lc_prefs";

    public static JSONObject exportFromPrefs(Context ctx) throws Exception {
        SharedPreferences p = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        JSONObject obj = new JSONObject();
        obj.put("format", "LANG_CLIENT_HUD");
        obj.put("version", 1);
        obj.put("preset_name", p.getString("hud_preset_name", "Custom LC HUD"));
        obj.put("hud_scale", p.getInt("hud_scale", 100));
        obj.put("hud_opacity", p.getInt("hud_opacity", 85));
        obj.put("chat_size", p.getInt("chat_size", 14));
        obj.put("show_radar", p.getBoolean("show_radar", true));
        obj.put("show_speedo", p.getBoolean("show_speedo", true));
        obj.put("voice_enabled", p.getBoolean("voice_enabled", true));
        obj.put("btn_x_offset", p.getInt("btn_x_offset", 0));
        obj.put("btn_y_offset", p.getInt("btn_y_offset", 0));
        return obj;
    }

    public static void writeToUri(Context ctx, Uri uri) throws Exception {
        String json = exportFromPrefs(ctx).toString(2);
        try (OutputStream out = ctx.getContentResolver().openOutputStream(uri)) {
            if (out == null) throw new IllegalStateException("Gagal membuka file tujuan");
            out.write(json.getBytes(StandardCharsets.UTF_8));
            out.flush();
        }
    }

    public static String importFromUri(Context ctx, Uri uri) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IllegalStateException("Gagal membaca file HUD");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
        }
        JSONObject obj = new JSONObject(sb.toString());
        if (!"LANG_CLIENT_HUD".equals(obj.optString("format"))) {
            throw new IllegalArgumentException("Format file bukan preset .lchud LANG CLIENT");
        }

        String name = obj.optString("preset_name", "Imported HUD");
        SharedPreferences p = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        p.edit()
                .putString("hud_preset_name", name)
                .putInt("hud_scale", clamp(obj.optInt("hud_scale", 100), 60, 140))
                .putInt("hud_opacity", clamp(obj.optInt("hud_opacity", 85), 20, 100))
                .putInt("chat_size", clamp(obj.optInt("chat_size", 14), 10, 22))
                .putBoolean("show_radar", obj.optBoolean("show_radar", true))
                .putBoolean("show_speedo", obj.optBoolean("show_speedo", true))
                .putBoolean("voice_enabled", obj.optBoolean("voice_enabled", true))
                .putInt("btn_x_offset", obj.optInt("btn_x_offset", 0))
                .putInt("btn_y_offset", obj.optInt("btn_y_offset", 0))
                .apply();
        return name;
    }

    public static void resetDefaults(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        p.edit()
                .putString("hud_preset_name", "Default LC")
                .putInt("hud_scale", 100)
                .putInt("hud_opacity", 85)
                .putInt("chat_size", 14)
                .putBoolean("show_radar", true)
                .putBoolean("show_speedo", true)
                .putBoolean("voice_enabled", true)
                .putInt("btn_x_offset", 0)
                .putInt("btn_y_offset", 0)
                .apply();
    }

    private static int clamp(int val, int min, int max) {
        return Math.max(min, Math.min(max, val));
    }
}
