package com.hana.aodclock;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.View;

/**
 * Rolling news ticker (v5.5): one scrolling line of headlines.
 * Farsi rolls left to right, English rolls right to left (as requested).
 * The text repeats seamlessly; speed is fixed at 40 dp/s. Animation runs
 * on a 16 ms loop while the view is attached and started.
 */
public class NewsTickerView extends View {
    private static final float SPEED_DP_PER_SEC = 40f;
    private static final long FRAME_MS = 16;

    private String text = "";
    private float textWidth = 0;
    private float offset = 0; // x of the first copy's left edge
    private boolean leftToRight = false;
    private float textSizeSp = 16;
    private int textColor = Color.parseColor("#B3E5FC");
    private Typeface typeface;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Handler handler = new Handler(Looper.getMainLooper());
    private long lastFrameMs = 0;
    private boolean running = false;

    private final Runnable frame = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            long now = System.currentTimeMillis();
            if (lastFrameMs == 0) lastFrameMs = now;
            float dtSec = (now - lastFrameMs) / 1000f;
            lastFrameMs = now;
            step(dtSec);
            invalidate();
            handler.postDelayed(this, FRAME_MS);
        }
    };

    public NewsTickerView(Context ctx) {
        super(ctx);
        paint.setTextAlign(Paint.Align.LEFT);
        try {
            typeface = ctx.getResources().getFont(R.font.vazirmatn);
        } catch (Exception ignored) {
            typeface = Typeface.DEFAULT;
        }
    }

    /**
     * Supply the scrolling line. {@code leftToRight} true scrolls the text
     * from the left edge towards the right (Farsi ticker); false scrolls
     * it from the right edge towards the left (English ticker).
     */
    public void setText(String text, float textSizeSp, int color, boolean leftToRight) {
        this.text = text != null ? text : "";
        this.textSizeSp = textSizeSp;
        this.textColor = color;
        this.leftToRight = leftToRight;
        applyPaint();
        measureText();
        resetOffset();
        requestLayout();
        invalidate();
    }

    private void applyPaint() {
        paint.setTypeface(typeface);
        paint.setColor(textColor);
        paint.setTextSize(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, textSizeSp,
                getResources().getDisplayMetrics()));
    }

    private void measureText() {
        textWidth = text.isEmpty() ? 0 : paint.measureText(text);
    }

    /** Start position: just off-screen on the side the text enters from. */
    private void resetOffset() {
        if (leftToRight) {
            offset = -textWidth;
        } else {
            offset = getWidth() > 0 ? getWidth() : 0;
        }
    }

    /** Advance the scroll by one frame. Package-private for testing. */
    void step(float dtSec) {
        if (text.isEmpty() || textWidth <= 0) return;
        float density = getResources().getDisplayMetrics().density;
        float dx = SPEED_DP_PER_SEC * density * dtSec;
        float gap = 120 * density;
        float cycle = textWidth + gap;
        if (leftToRight) {
            offset += dx;
            if (offset > getWidth()) offset -= cycle;
        } else {
            offset -= dx;
            if (offset + textWidth < 0) offset += cycle;
        }
    }

    public void start() {
        if (running) return;
        running = true;
        lastFrameMs = 0;
        handler.removeCallbacks(frame);
        handler.post(frame);
    }

    public void stop() {
        running = false;
        handler.removeCallbacks(frame);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (getVisibility() == View.VISIBLE) start();
    }

    @Override
    protected void onDetachedFromWindow() {
        stop();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        // Keep the entry side correct after a rotation/resize.
        if (textWidth > 0) resetOffset();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        float density = getResources().getDisplayMetrics().density;
        int h = Math.round(textSizeSp * density) + Math.round(10 * density);
        setMeasuredDimension(
                MeasureSpec.getSize(widthMeasureSpec),
                MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.EXACTLY
                        ? MeasureSpec.getSize(heightMeasureSpec) : h);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (text.isEmpty() || textWidth <= 0 || getWidth() == 0) return;
        applyPaint();
        float density = getResources().getDisplayMetrics().density;
        float gap = 120 * density;
        float cycle = textWidth + gap;
        float baseline = getHeight() / 2f
                - (paint.ascent() + paint.descent()) / 2f;
        // Draw enough copies to cover the view, one before the first so
        // the left edge is never empty mid-scroll.
        float start = offset - cycle;
        while (start < getWidth()) {
            canvas.drawText(text, start, baseline, paint);
            start += cycle;
        }
    }
}
