package com.langclient.app.engine;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.widget.Toast;

import com.langclient.app.DataIntegrityManager;
import com.langclient.app.LcConfig;

/**
 * Jembatan ke mesin SA-MP Original (tanpa membuat ulang engine 3D GTA/SA-MP).
 * Semua koneksi server, nickname, FPS, dan data ori diteruskan langsung dari sini.
 */
public final class SampEngineBridge {

    private static final String[] KNOWN_SAMP_ENGINES = {
            LcConfig.SAMP_ENGINE_PACKAGE,
            "ro.alyn_sampmobile.game",
            "com.sampmobile.game",
            "com.arizona.game",
            "com.rockstargames.gtasa"
    };

    private SampEngineBridge() {}

    /** Cari package engine SA-MP ori yang terpasang di HP. */
    public static String detectInstalledEngine(Context ctx) {
        PackageManager pm = ctx.getPackageManager();
        for (String pkg : KNOWN_SAMP_ENGINES) {
            if (pkg != null && !pkg.isEmpty() && pm.getLaunchIntentForPackage(pkg) != null) {
                return pkg;
            }
        }
        return null;
    }

    /** Cek apakah mesin SA-MP ori sudah siap dipakai. */
    public static boolean isEngineReady(Context ctx) {
        return detectInstalledEngine(ctx) != null;
    }

    /** Jalankan mesin SA-MP ori dan langsung hubungkan ke server. */
    public static boolean launchAndConnect(Context ctx, String host, int port, String nickname) {
        if (LcConfig.REQUIRE_DATA_BEFORE_CONNECT) {
            DataIntegrityManager.Status status = DataIntegrityManager.checkStatus(ctx);
            if (status != DataIntegrityManager.Status.VALID_LOCKED) {
                Toast.makeText(ctx,
                        "Data SA-MP belum valid/terkunci! Unduh di menu Data dulu.",
                        Toast.LENGTH_LONG).show();
                return false;
            }
        }

        String enginePkg = detectInstalledEngine(ctx);
        if (enginePkg == null) {
            Toast.makeText(ctx,
                    "Mesin SA-MP ori belum terpasang di HP (" + LcConfig.SAMP_ENGINE_PACKAGE + ").",
                    Toast.LENGTH_LONG).show();
            return false;
        }

        SharedPreferences prefs = ctx.getSharedPreferences(DataIntegrityManager.PREF_NAME, Context.MODE_PRIVATE);
        int fpsLimit = prefs.getInt("fps_limit", 60);
        boolean voice = prefs.getBoolean("voice_enabled", true);

        Intent intent = ctx.getPackageManager().getLaunchIntentForPackage(enginePkg);
        if (intent == null) return false;

        intent.putExtra("host", host);
        intent.putExtra("port", port);
        intent.putExtra("nickname", nickname);
        intent.putExtra("fps_limit", fpsLimit);
        intent.putExtra("voice_enabled", voice);
        intent.putExtra("launcher_source", "LANG_CLIENT");
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        ctx.startActivity(intent);
        return true;
    }
}
