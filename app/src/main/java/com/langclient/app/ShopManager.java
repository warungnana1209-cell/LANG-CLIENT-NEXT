package com.langclient.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ShopManager {

    public static class ShopItem {
        public final String id;
        public final String title;
        public final String desc;
        public final int price;

        public ShopItem(String id, String title, String desc, int price) {
            this.id = id;
            this.title = title;
            this.desc = desc;
            this.price = price;
        }
    }

    public static List<ShopItem> getCatalog() {
        List<ShopItem> list = new ArrayList<>();
        list.add(new ShopItem("hud_glass_blue", "HUD Glass Cobalt", "Tema panel HUD biru navy transparan", 150));
        list.add(new ShopItem("hud_silver_pro", "HUD Silver Carbon", "Border metalik silver grey untuk HUD", 250));
        list.add(new ShopItem("badge_vip_lc", "Badge LC Beta Supporter", "Tag eksklusif di profil launcher", 400));
        list.add(new ShopItem("crosshair_dot", "Crosshair Precision Pack", "Preset crosshair minimalis untuk FPS", 200));
        return list;
    }

    public static int getCoins(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences(ClientConfig.PREF_NAME, Context.MODE_PRIVATE);
        if (!p.contains(ClientConfig.KEY_COINS)) {
            p.edit().putInt(ClientConfig.KEY_COINS, 500).apply();
            return 500;
        }
        return p.getInt(ClientConfig.KEY_COINS, 0);
    }

    public static void addCoins(Context ctx, int delta) {
        SharedPreferences p = ctx.getSharedPreferences(ClientConfig.PREF_NAME, Context.MODE_PRIVATE);
        int next = Math.max(0, getCoins(ctx) + delta);
        p.edit().putInt(ClientConfig.KEY_COINS, next).apply();
    }

    public static Set<String> getOwnedIds(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences(ClientConfig.PREF_NAME, Context.MODE_PRIVATE);
        return new HashSet<>(p.getStringSet(ClientConfig.KEY_OWNED_ITEMS, new HashSet<>()));
    }

    public static boolean isOwned(Context ctx, String itemId) {
        return getOwnedIds(ctx).contains(itemId);
    }

    public static boolean buyItem(Context ctx, ShopItem item) {
        if (isOwned(ctx, item.id)) return true;
        int coins = getCoins(ctx);
        if (coins < item.price) return false;

        SharedPreferences p = ctx.getSharedPreferences(ClientConfig.PREF_NAME, Context.MODE_PRIVATE);
        Set<String> owned = new HashSet<>(p.getStringSet(ClientConfig.KEY_OWNED_ITEMS, new HashSet<>()));
        owned.add(item.id);
        p.edit()
                .putInt(ClientConfig.KEY_COINS, coins - item.price)
                .putStringSet(ClientConfig.KEY_OWNED_ITEMS, owned)
                .putString(ClientConfig.KEY_EQUIPPED_HUD_SKIN, item.id)
                .apply();
        return true;
    }

    public static void equipItem(Context ctx, String itemId) {
        SharedPreferences p = ctx.getSharedPreferences(ClientConfig.PREF_NAME, Context.MODE_PRIVATE);
        p.edit().putString(ClientConfig.KEY_EQUIPPED_HUD_SKIN, itemId).apply();
    }

    public static String getEquippedId(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences(ClientConfig.PREF_NAME, Context.MODE_PRIVATE);
        return p.getString(ClientConfig.KEY_EQUIPPED_HUD_SKIN, "none");
    }
}
