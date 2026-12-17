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
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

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
    public static final String KEY_EXTRACTED_OK = "game_data_extracted_ok";
    public static final String DATA_FILENAME = "langclient_data.zip";

    public static File getDataDir(Context ctx) {
        File dir = ctx.getExternalFilesDir(null);
        if (dir == null) dir = ctx.getFilesDir();
        File dataDir = new File(dir, "game_data");
        if (!dataDir.exists()) dataDir.mkdirs();
        return dataDir;
    }

    public static File getExtractedDir(Context ctx) {
        File out = new File(getDataDir(ctx), "runtime_locked");
        if (!out.exists()) out.mkdirs();
        return out;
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
            if (!actual.equals(expected)) {
                return Status.MODIFIED_TAMPERED;
            }
            if (p.getBoolean(KEY_EXTRACTED_OK, false)) {
                File marker = new File(getExtractedDir(ctx), ".lc_manifest_ok");
                if (!marker.exists()) {
                    return Status.MODIFIED_TAMPERED;
                }
            }
            return Status.VALID_LOCKED;
        } catch (Exception e) {
            return Status.MODIFIED_TAMPERED;
        }
    }

    public static void downloadAndLock(Context ctx, String urlStr, DownloadCallback cb) {
        File target = getDataFile(ctx);
        File temp = new File(getDataDir(ctx), DATA_FILENAME + ".part");

        HttpURLConnection conn = null;
        try {
            cb.onProgress(0, "Menghubungi manifest server...");
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(25000);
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
                            cb.onProgress(pct, "Mengunduh paket data... " + pct + "%");
                        }
                    } else {
                        cb.onProgress(50, "Mengunduh " + (downloaded / 1024) + " KB...");
                    }
                }
                out.flush();
            }

            cb.onProgress(92, "Verifikasi SHA-256 & ekstraksi terkunci...");
            String hash = computeSha256(temp);

            File extractRoot = getExtractedDir(ctx);
            deleteRecursive(extractRoot);
            extractRoot.mkdirs();

            boolean extracted = extractZipLocked(temp, extractRoot);

            if (target.exists()) {
                target.setWritable(true);
                target.delete();
            }
            if (!temp.renameTo(target)) {
                cb.onError("Gagal memindahkan file data.");
                return;
            }
            target.setReadOnly();

            if (extracted) {
                File marker = new File(extractRoot, ".lc_manifest_ok");
                try (FileOutputStream mOut = new FileOutputStream(marker)) {
                    mOut.write(hash.getBytes("UTF-8"));
                }
                marker.setReadOnly();
            }

            ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_DATA_URL, urlStr)
                    .putString(KEY_DATA_SHA256, hash)
                    .putBoolean(KEY_EXTRACTED_OK, extracted)
                    .apply();

            cb.onProgress(100, extracted ? "Terkunci & terekstrak." : "Terkunci (arsip non-zip).");
            cb.onSuccess(target, hash);
        } catch (Exception e) {
            if (temp.exists()) temp.delete();
            cb.onError("Download gagal: " + e.getMessage());
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static boolean extractZipLocked(File zipFile, File destDir) {
        String canonDest;
        try {
            canonDest = destDir.getCanonicalPath();
        } catch (Exception e) {
            return false;
        }

        byte[] buf = new byte[16 * 1024];
        try (ZipInputStream zis = new ZipInputStream(new FileInputStream(zipFile))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                File outFile = new File(destDir, entry.getName());
                String canonOut = outFile.getCanonicalPath();
                if (!canonOut.startsWith(canonDest + File.separator)) {
                    throw new SecurityException("Zip Slip diblokir");
                }
                if (entry.isDirectory()) {
                    outFile.mkdirs();
                } else {
                    File parent = outFile.getParentFile();
                    if (parent != null && !parent.exists()) parent.mkdirs();
                    try (FileOutputStream fos = new FileOutputStream(outFile)) {
                        int n;
                        while ((n = zis.read(buf)) != -1) {
                            fos.write(buf, 0, n);
                        }
                    }
                    outFile.setReadOnly();
                }
                zis.closeEntry();
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static void deleteRecursive(File f) {
        if (!f.exists()) return;
        if (f.isDirectory()) {
            File[] children = f.listFiles();
            if (children != null) {
                for (File c : children) deleteRecursive(c);
            }
        }
        f.setWritable(true);
        f.delete();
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
