package com.langclient.app;

public final class LcConfig {
    private LcConfig() {}

    // Package engine SA-MP ori (dikunci permanen, tidak bisa diubah user)
    public static final String SAMP_ENGINE_PACKAGE = "ru.unisamp_mobile.game";

    // Wajib cek integritas data SA-MP sebelum masuk server
    public static final boolean REQUIRE_DATA_BEFORE_CONNECT = true;

    // Nama file arsip data SA-MP
    public static final String DATA_FILENAME = "langclient_data.zip";
}
