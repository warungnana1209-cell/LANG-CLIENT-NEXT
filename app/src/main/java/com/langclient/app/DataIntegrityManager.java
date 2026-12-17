package com.langclient.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;

public class DataIntegrityManager {

    public interface DownloadCallback {
        void onProgress(int percent, String status);
        void onSuccess(File file, String sha256);
        void onError(String message);
    }

    public enum Status {
        MISSING,
        VALID_LOCKED,
        MODIFIED_TAMPERED
    }

    public static final String PREF_NAME = "lc_prefs";
    public static final String KEY_DATA_URL = "game_data_url";
    public static final String KEY_DATA_SHA256 = "game_data_sha256";
    public static final String DATA_FILENAME = "langclient_data.zip";

    public static File getDataDir(Context ctx) {
        File dir = ctx.getExternalFilesDir(null);
        if (dir == null) dir = ctx.getFilesDir();
        File dataDir = new File(dir, "game_data");
        if (!dataDir.exists()) dataDir.mkdirs();
        return dataDir;
    }

    public static File getDataFile(Context ctx) {
        return new File(getDataDir(ctx), DATA_FILENAME);
    }

    public static Status checkStatus(Context ctx) {
        File f = getDataFile(ctx);
        if (!f.exists() || f.length() == 0) {
            return Status.MISSING;
        }
        SharedPreferences p = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String expected = p.getString(KEY_DATA_SHA256, "").trim().toLowerCase();
        if (expected.isEmpty()) {
            return Status.VALID_LOCKED;
        }
        try {
            String actual = computeSha256(f).toLowerCase();
            return actual.equals(expected) ? Status.VALID_LOCKED : Status.MODIFIED_TAMPERED;
        } catch (Exception e) {
            return Status.MODIFIED_TAMPERED;
        }
    }

    public static void downloadAndLock(Context ctx, String urlStr, DownloadCallback cb) {
        File target = getDataFile(ctx);
        File temp = new File(getDataDir(ctx), DATA_FILENAME + ".part");

        HttpURLConnection conn = null;
        try {
            cb.onProgress(0, "Menghubungi server data...");
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(20000);
            conn.connect();

            int code = conn.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                cb.onError("HTTP error: " + code);
                return;
            }

            long total = conn.getContentLengthLong();
            long downloaded = 0;

            try (InputStream in = conn.getInputStream();
                 FileOutputStream out = new FileOutputStream(temp)) {
                byte[] buf = new byte[16 * 1024];
                int n;
                int lastPct = -1;
                while ((n = in.read(buf)) != -1) {
                    out.write(buf, 0, n);
                    downloaded += n;
                    if (total > 0) {
                        int pct = (int) ((downloaded * 100L) / total);
                        if (pct != lastPct) {
                            lastPct = pct;
                            cb.onProgress(pct, "Mengunduh data... " + pct + "%");
                        }
                    } else {
                        cb.onProgress(50, "Mengunduh " + (downloaded / 1024) + " KB...");
                    }
                }
                out.flush();
            }

            cb.onProgress(100, "Memverifikasi integritas SHA-256...");
            String hash = computeSha256(temp);

            if (target.exists()) {
                target.setWritable(true);
                target.delete();
            }
            if (!temp.renameTo(target)) {
                cb.onError("Gagal memindahkan file data.");
                return;
            }

            target.setReadOnly();

            ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_DATA_URL, urlStr)
                    .putString(KEY_DATA_SHA256, hash)
                    .apply();

            cb.onSuccess(target, hash);
        } catch (Exception e) {
            if (temp.exists()) temp.delete();
            cb.onError("Download gagal: " + e.getMessage());
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    public static String computeSha256(File file) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        try (FileInputStream in = new FileInputStream(file)) {
            byte[] buf = new byte[16 * 1024];
            int n;
            while ((n = in.read(buf)) != -1) {
                md.update(buf, 0, n);
            }
        }
        byte[] digest = md.digest();
        StringBuilder sb = new StringBuilder(digest.length * 2);
        for (byte b : digest) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
