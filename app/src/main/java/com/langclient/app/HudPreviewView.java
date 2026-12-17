package com.langclient.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

public class HudPreviewView extends View {

    private final Paint framePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint radarPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hpPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint armorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private String hudLabel = "DEFAULT.LCHUD";
    private float hudScale = 1.0f;
    private boolean voiceEnabled = true;

    public HudPreviewView(Context context) {
        super(context);
        init();
    }

    public HudPreviewView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        framePaint.setStyle(Paint.Style.STROKE);
        framePaint.setStrokeWidth(2.5f);
        framePaint.setColor(Color.parseColor("#4C8BF5"));

        radarPaint.setStyle(Paint.Style.FILL);
        radarPaint.setColor(Color.parseColor("#26344D"));

        hpPaint.setStyle(Paint.Style.FILL);
        hpPaint.setColor(Color.parseColor("#22C55E"));

        armorPaint.setStyle(Paint.Style.FILL);
        armorPaint.setColor(Color.parseColor("#38BDF8"));

        textPaint.setColor(Color.parseColor("#E5ECF6"));
        textPaint.setTextSize(28f);
    }

    public void setHudConfig(String label, float scale, boolean voiceOn) {
        this.hudLabel = (label == null || label.isEmpty()) ? "DEFAULT.LCHUD" : label;
        this.hudScale = Math.max(0.75f, Math.min(1.35f, scale));
        this.voiceEnabled = voiceOn;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();

        canvas.drawColor(Color.parseColor("#0B101B"));

        float pad = 18f * hudScale;
        float radarSize = Math.min(h - pad * 2, w * 0.28f);
        RectF radarRect = new RectF(pad, h - radarSize - pad, pad + radarSize, h - pad);
        canvas.drawRoundRect(radarRect, 14f, 14f, radarPaint);
        canvas.drawRoundRect(radarRect, 14f, 14f, framePaint);

        float barX = radarRect.right + 18f;
        float barW = Math.min(220f, w - barX - 24f);
        canvas.drawRoundRect(new RectF(barX, pad + 8f, barX + barW, pad + 26f), 8f, 8f, hpPaint);
        canvas.drawRoundRect(new RectF(barX, pad + 36f, barX + barW * 0.72f, pad + 52f), 8f, 8f, armorPaint);

        textPaint.setTextSize(26f);
        canvas.drawText("HUD: " + hudLabel, barX, pad + 92f, textPaint);
        canvas.drawText(voiceEnabled ? "VOICE: ON (PTT)" : "VOICE: OFF", barX, pad + 128f, textPaint);

        RectF speedBox = new RectF(w - 190f, h - 92f, w - 18f, h - 18f);
        canvas.drawRoundRect(speedBox, 12f, 12f, radarPaint);
        canvas.drawRoundRect(speedBox, 12f, 12f, framePaint);
        canvas.drawText("118 KM/H", speedBox.left + 22f, speedBox.top + 46f, textPaint);
    }
}
