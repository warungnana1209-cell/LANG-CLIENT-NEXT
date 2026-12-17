package com.langclient.app;

import android.content.Context;
import android.os.Environment;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public final class AutoDataDetector {

    public static class DetectedSource {
        public final File fileOrDir;
        public final String label;
        public final long sizeBytes;

        public DetectedSource(File fileOrDir, String label, long sizeBytes) {
            this.fileOrDir = fileOrDir;
            this.label = label;
            this.sizeBytes = sizeBytes;
        }
    }

    private AutoDataDetector() {}

    public static List<DetectedSource> scanCandidates(Context ctx) {
        List<DetectedSource> results = new ArrayList<>();
        File ext = Environment.getExternalStorageDirectory();

        File[] candidates = new File[] {
                new File(DataIntegrityManager.getExtractedDir(ctx), "gta3.img"),
                new File(ext, "PROJECT CLIENT/ro.alyn_sampmobile.game.zip"),
                new File(ext, "PROJECT CLIENT/ro.alyn_sampmobile.game"),
                new File(ext, "Download/ro.alyn_sampmobile.game.zip"),
                new File(ext, "Download/Data_Sem_Mods_Alyn_-_Power-VR.zip")
        };

        for (File f : candidates) {
            if (f != null && f.exists()) {
                long sz = f.isDirectory() ? dirSize(f) : f.length();
                if (sz > 0) {
                    results.add(new DetectedSource(f, f.getName(), sz));
                }
            }
        }
        return results;
    }

    public static boolean hasRuntimeData(Context ctx) {
        File locked = DataIntegrityManager.getExtractedDir(ctx);
        if (!locked.exists()) return false;
        String[] children = locked.list();
        return children != null && children.length > 0;
    }

    private static long dirSize(File dir) {
        long total = 0;
        File[] files = dir.listFiles();
        if (files == null) return 0;
        for (File f : files) {
            total += f.isDirectory() ? dirSize(f) : f.length();
        }
        return total;
    }
}
