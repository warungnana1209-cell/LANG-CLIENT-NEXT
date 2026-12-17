package com.langclient.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Iterator;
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

    public static final String PREF_NAME = ClientConfig.PREF_NAME;
    public static final String KEY_DATA_URL = "game_data_url";
    public static final String KEY_DATA_SHA256 = "game_data_sha256";
    public static final String KEY_EXTRACTED_OK = "game_data_extracted_ok";
    public static final String DATA_FILENAME = "langclient_data.zip";
    private static final String MANIFEST_FILE = ".lc_files_sha256.json";

    public static File getDataDir(Context ctx) {
        File dataDir = new File(ctx.getFilesDir(), "game_data");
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
        SharedPreferences p = ctx.getSharedPreferences(ClientConfig.PREF_NAME, Context.MODE_PRIVATE);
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
                File extractRoot = getExtractedDir(ctx);
                File manifest = new File(extractRoot, MANIFEST_FILE);
                if (!manifest.exists()) {
                    return Status.MODIFIED_TAMPERED;
                }
                JSONObject map = new JSONObject(readTextFile(manifest));
                Iterator<String> keys = map.keys();
                while (keys.hasNext()) {
                    String relPath = keys.next();
                    String expectedFileHash = map.optString(relPath, "").toLowerCase();
                    File targetFile = new File(extractRoot, relPath);
                    if (!targetFile.exists() || !targetFile.isFile()) {
                        return Status.MODIFIED_TAMPERED;
                    }
                    String actualFileHash = computeSha256(targetFile).toLowerCase();
                    if (!actualFileHash.equals(expectedFileHash)) {
                        return Status.MODIFIED_TAMPERED;
                    }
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

            cb.onProgress(90, "Verifikasi SHA-256 & ekstraksi terkunci...");
            String hash = computeSha256(temp);

            File extractRoot = getExtractedDir(ctx);
            deleteRecursive(extractRoot);
            extractRoot.mkdirs();

            JSONObject fileHashes = new JSONObject();
            boolean extracted = extractZipLocked(temp, extractRoot, fileHashes);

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
                File manifest = new File(extractRoot, MANIFEST_FILE);
                try (FileOutputStream mOut = new FileOutputStream(manifest)) {
                    mOut.write(fileHashes.toString(2).getBytes(StandardCharsets.UTF_8));
                }
                manifest.setReadOnly();
            }

            ctx.getSharedPreferences(ClientConfig.PREF_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_DATA_URL, urlStr)
                    .putString(KEY_DATA_SHA256, hash)
                    .putBoolean(KEY_EXTRACTED_OK, extracted)
                    .apply();

            cb.onProgress(100, extracted ? "Terkunci & manifest SHA-256 tersimpan." : "Terkunci (arsip non-zip).");
            cb.onSuccess(target, hash);
        } catch (Exception e) {
            if (temp.exists()) temp.delete();
            cb.onError("Download gagal: " + e.getMessage());
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static boolean extractZipLocked(File zipFile, File destDir, JSONObject outHashes) {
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
                String cleanName = entry.getName().replace('\\', '/');
                File outFile = new File(destDir, cleanName);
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
                    outHashes.put(cleanName, computeSha256(outFile));
                }
                zis.closeEntry();
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static String readTextFile(File file) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (FileInputStream in = new FileInputStream(file)) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) != -1) {
                sb.append(new String(buf, 0, n, StandardCharsets.UTF_8));
            }
        }
        return sb.toString();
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

    public static void importAndLockFromUri(Context ctx, Uri sourceUri, DownloadCallback cb) {
        File target = getDataFile(ctx);
        File temp = new File(getDataDir(ctx), DATA_FILENAME + ".part");

        try {
            cb.onProgress(5, "Membaca file data dari penyimpanan...");
            try (InputStream in = ctx.getContentResolver().openInputStream(sourceUri);
                 FileOutputStream out = new FileOutputStream(temp)) {
                if (in == null) {
                    cb.onError("Gagal membuka file yang dipilih.");
                    return;
                }
                byte[] buf = new byte[16 * 1024];
                int n;
                long copied = 0;
                while ((n = in.read(buf)) != -1) {
                    out.write(buf, 0, n);
                    copied += n;
                    int pct = Math.min(85, 5 + (int) ((copied / (1024L * 1024L)) % 80));
                    cb.onProgress(pct, "Mengimpor data... " + (copied / 1024) + " KB");
                }
                out.flush();
            }

            cb.onProgress(90, "Verifikasi SHA-256 & ekstraksi terkunci...");
            String hash = computeSha256(temp);

            File extractRoot = getExtractedDir(ctx);
            deleteRecursive(extractRoot);
            extractRoot.mkdirs();

            JSONObject fileHashes = new JSONObject();
            boolean extracted = extractZipLocked(temp, extractRoot, fileHashes);

            if (target.exists()) {
                target.setWritable(true);
                target.delete();
            }
            if (!temp.renameTo(target)) {
                cb.onError("Gagal menyimpan file data.");
                return;
            }
            target.setReadOnly();

            if (extracted) {
                File manifest = new File(extractRoot, MANIFEST_FILE);
                try (FileOutputStream mOut = new FileOutputStream(manifest)) {
                    mOut.write(fileHashes.toString(2).getBytes(StandardCharsets.UTF_8));
                }
                manifest.setReadOnly();
            }

            ctx.getSharedPreferences(ClientConfig.PREF_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_DATA_URL, sourceUri.toString())
                    .putString(KEY_DATA_SHA256, hash)
                    .putBoolean(KEY_EXTRACTED_OK, extracted)
                    .apply();

            cb.onProgress(100, extracted ? "Diimpor & manifest SHA-256 terkunci." : "Diimpor & terkunci.");
            cb.onSuccess(target, hash);
        } catch (Exception e) {
            if (temp.exists()) temp.delete();
            cb.onError("Import gagal: " + e.getMessage());
        }
    }
}
