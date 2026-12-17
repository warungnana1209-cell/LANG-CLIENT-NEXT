package com.langclient.app;

public final class ClientConfig {
    private ClientConfig() {}

    // Package engine SA-MP ori dikunci permanen (tidak bisa diubah dari UI)
    public static final String LOCKED_SAMP_ENGINE_PACKAGE = "ro.alyn_sampmobile.game";

    // Default server ketika user langsung klik START tanpa memilih server
    public static final String DEFAULT_SERVER_HOST = "127.0.0.1";
    public static final int DEFAULT_SERVER_PORT = 7777;

    // Default URL arsip data SA-MP (kosongkan "" jika ingin isi manual di layar DATA)
    public static final String DEFAULT_DATA_URL = "";

    // SharedPreferences keys
    public static final String PREF_NAME = "lc_prefs";
    public static final String KEY_COINS = "player_coins";
    public static final String KEY_SELECTED_HOST = "selected_host";
    public static final String KEY_SELECTED_PORT = "selected_port";
    public static final String KEY_OWNED_ITEMS = "owned_shop_items";
    public static final String KEY_EQUIPPED_HUD_SKIN = "equipped_hud_skin";
}
