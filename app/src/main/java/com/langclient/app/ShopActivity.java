package com.langclient.app;

import android.app.Activity;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class ShopActivity extends Activity {

    private LinearLayout container;
    private TextView tvCoins;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop);
        enableImmersiveMode();

        container = findViewById(R.id.container_shop_items);
        tvCoins = findViewById(R.id.tv_shop_coins);

        findViewById(R.id.btn_back_shop).setOnClickListener(v -> finish());
        findViewById(R.id.btn_claim_coin).setOnClickListener(v -> {
            ShopManager.addCoins(this, 100);
            Toast.makeText(this, "+100 Coin ditambahkan", Toast.LENGTH_SHORT).show();
            renderShop();
        });

        renderShop();
    }

    private void renderShop() {
        container.removeAllViews();
        int coins = ShopManager.getCoins(this);
        String equipped = ShopManager.getEquippedId(this);
        tvCoins.setText("Coin: " + coins);

        for (ShopManager.ShopItem item : ShopManager.getCatalog()) {
            boolean owned = ShopManager.isOwned(this, item.id);
            boolean isEquipped = item.id.equals(equipped);

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBackgroundResource(R.drawable.bg_glass_panel);
            card.setPadding(16, 14, 16, 14);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = 10;
            card.setLayoutParams(lp);

            LinearLayout textCol = new LinearLayout(this);
            textCol.setOrientation(LinearLayout.VERTICAL);
            textCol.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvTitle = new TextView(this);
            tvTitle.setText(item.title + "  •  " + item.price + " Coin");
            tvTitle.setTextColor(Color.parseColor("#F3F4F6"));
            tvTitle.setTextSize(14f);
            tvTitle.setTypeface(tvTitle.getTypeface(), android.graphics.Typeface.BOLD);

            TextView tvDesc = new TextView(this);
            tvDesc.setText(item.desc);
            tvDesc.setTextColor(Color.parseColor("#AAB2BF"));
            tvDesc.setTextSize(12f);

            textCol.addView(tvTitle);
            textCol.addView(tvDesc);

            Button btn = new Button(this);
            btn.setTextSize(11f);
            btn.setPadding(24, 0, 24, 0);
            btn.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, 96));

            if (isEquipped) {
                btn.setText("DIPAKAI");
                btn.setBackgroundResource(R.drawable.bg_btn_secondary);
                btn.setTextColor(Color.parseColor("#22C55E"));
                btn.setEnabled(false);
            } else if (owned) {
                btn.setText("PAKAI");
                btn.setBackgroundResource(R.drawable.bg_btn_secondary);
                btn.setTextColor(Color.parseColor("#38BDF8"));
                btn.setOnClickListener(v -> {
                    ShopManager.equipItem(this, item.id);
                    renderShop();
                });
            } else {
                btn.setText("BELI");
                btn.setBackgroundResource(R.drawable.bg_btn_primary);
                btn.setTextColor(Color.WHITE);
                btn.setOnClickListener(v -> {
                    if (ShopManager.buyItem(this, item)) {
                        Toast.makeText(this, "Berhasil membeli " + item.title, Toast.LENGTH_SHORT).show();
                        renderShop();
                    } else {
                        Toast.makeText(this, "Coin tidak cukup!", Toast.LENGTH_SHORT).show();
                    }
                });
            }

            card.addView(textCol);
            card.addView(btn);
            container.addView(card);
        }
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
}
