package com.hana.aodclock;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.TypedValue;
import android.view.View;

/**
 * Major-stocks trends block (v5.4): one row per symbol — label, a small
 * intraday sparkline, and today's % change in green (up) or red (down).
 * Pure Canvas drawing, no libraries.
 */
public class StockTrendView extends View {
    private StockStore.Quote[] quotes = new StockStore.Quote[0];
    private int labelColor = Color.parseColor("#B3E5FC");
    private float textSizeSp = 13;

    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pctPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public StockTrendView(Context ctx) {
        super(ctx);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeJoin(Paint.Join.ROUND);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        textPaint.setTextAlign(Paint.Align.LEFT);
        pctPaint.setTextAlign(Paint.Align.RIGHT);
        pctPaint.setFakeBoldText(true);
    }

    public void setData(StockStore.Quote[] quotes, int labelColor, float textSizeSp) {
        this.quotes = quotes != null ? quotes : new StockStore.Quote[0];
        this.labelColor = labelColor;
        this.textSizeSp = textSizeSp;
        requestLayout();
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        float density = getResources().getDisplayMetrics().density;
        int rowH = Math.round(20 * density);
        int h = quotes.length == 0 ? 0 : quotes.length * rowH + Math.round(4 * density);
        setMeasuredDimension(
                MeasureSpec.getSize(widthMeasureSpec),
                MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.EXACTLY
                        ? MeasureSpec.getSize(heightMeasureSpec) : h);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (quotes.length == 0 || getWidth() == 0 || getHeight() == 0) return;
        float density = getResources().getDisplayMetrics().density;
        float rowH = 20 * density;
        float w = getWidth();
        float labelW = 78 * density;   // symbol column
        float pctW = 62 * density;     // % change column
        float sparkLeft = labelW + 4 * density;
        float sparkRight = w - pctW - 4 * density;
        float sparkTopPad = 4 * density;
        float sparkBottomPad = 4 * density;

        float textSize = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, textSizeSp,
                getResources().getDisplayMetrics());
        textPaint.setTextSize(textSize);
        pctPaint.setTextSize(textSize);
        linePaint.setStrokeWidth(1.6f * density);

        for (int i = 0; i < quotes.length; i++) {
            StockStore.Quote q = quotes[i];
            float top = i * rowH;
            float midY = top + rowH / 2f;
            boolean up = q.changePct >= 0;
            int changeColor = up
                    ? Color.parseColor("#69F0AE") : Color.parseColor("#FF8A80");

            // Symbol label
            textPaint.setColor(labelColor);
            canvas.drawText(q.display, 0, midY + textSize * 0.35f, textPaint);

            // Sparkline from the day's closes
            if (q.closes != null && q.closes.length > 1 && sparkRight > sparkLeft) {
                double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
                for (double c : q.closes) {
                    lo = Math.min(lo, c);
                    hi = Math.max(hi, c);
                }
                if (hi - lo < 1e-9) { hi = lo + 1; }
                Path path = new Path();
                for (int k = 0; k < q.closes.length; k++) {
                    float x = sparkLeft + (sparkRight - sparkLeft) * k / (q.closes.length - 1);
                    float y = top + sparkTopPad
                            + (float) ((hi - q.closes[k]) / (hi - lo))
                            * (rowH - sparkTopPad - sparkBottomPad);
                    if (k == 0) path.moveTo(x, y); else path.lineTo(x, y);
                }
                linePaint.setColor(changeColor);
                canvas.drawPath(path, linePaint);
                // Last-point dot
                float lastX = sparkRight;
                float lastY = top + sparkTopPad
                        + (float) ((hi - q.closes[q.closes.length - 1]) / (hi - lo))
                        * (rowH - sparkTopPad - sparkBottomPad);
                linePaint.setStyle(Paint.Style.FILL);
                canvas.drawCircle(lastX, lastY, 2.2f * density, linePaint);
                linePaint.setStyle(Paint.Style.STROKE);
            }

            // % change
            pctPaint.setColor(changeColor);
            String pct = String.format(java.util.Locale.US, "%+.2f%%", q.changePct);
            canvas.drawText(pct, w, midY + textSize * 0.35f, pctPaint);
        }
    }
}
