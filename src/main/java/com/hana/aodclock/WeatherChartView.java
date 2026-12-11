package com.hana.aodclock;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.TypedValue;
import android.view.View;

/**
 * Forecast chart (v5.4): one point every 6 hours (00/06/12/18) for the
 * forecast days shown, with a single temperature line and precipitation
 * bars showing the millimetres in each 6-hour block. Open-Meteo supplies
 * true 6-hourly points; OpenWeatherMap falls back to one point per day
 * (noon, daily high). Pure Canvas drawing, no libraries.
 */
public class WeatherChartView extends View {
    private WeatherStore.Slot[] points = new WeatherStore.Slot[0];
    private int labelColor = Color.parseColor("#B3E5FC");

    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tempPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sepPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public WeatherChartView(Context ctx) {
        super(ctx);
        float density = ctx.getResources().getDisplayMetrics().density;
        barPaint.setColor(Color.parseColor("#3D7AB8"));
        barPaint.setStyle(Paint.Style.FILL);
        tempPaint.setColor(Color.parseColor("#FF9100"));
        tempPaint.setStyle(Paint.Style.STROKE);
        tempPaint.setStrokeWidth(2.2f * density);
        tempPaint.setStrokeJoin(Paint.Join.ROUND);
        tempPaint.setStrokeCap(Paint.Cap.ROUND);
        dotPaint.setStyle(Paint.Style.FILL);
        axisPaint.setColor(Color.argb(90, 255, 255, 255));
        axisPaint.setStrokeWidth(1f * density);
        sepPaint.setColor(Color.argb(45, 255, 255, 255));
        sepPaint.setStrokeWidth(1f * density);
        textPaint.setTextAlign(Paint.Align.CENTER);
    }

    /**
     * Supply the 6-hourly slots, already covering the forecast days.
     * Only the first {@code days} days (counted by day-start slots) are kept.
     */
    public void setData(WeatherStore.Slot[] slots, int days, int labelColor) {
        java.util.List<WeatherStore.Slot> kept = new java.util.ArrayList<WeatherStore.Slot>();
        int dayCount = 0;
        if (slots != null) {
            for (WeatherStore.Slot s : slots) {
                if (s == null) continue;
                if (s.dayStart) {
                    if (dayCount >= days) break;
                    dayCount++;
                }
                // Slots before the first day-start belong to day 1.
                if (dayCount == 0) dayCount = 1;
                kept.add(s);
            }
        }
        this.points = kept.toArray(new WeatherStore.Slot[0]);
        this.labelColor = labelColor;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int n = points.length;
        if (n == 0 || getWidth() == 0 || getHeight() == 0) return;

        float w = getWidth();
        float h = getHeight();
        float density = getResources().getDisplayMetrics().density;
        float legendH = 16 * density;
        float labelH = 15 * density;      // day/hour names under the plot
        float topPad = 14 * density;      // room for temp labels
        float plotTop = legendH + topPad;
        float plotBottom = h - labelH - 2 * density;
        float plotH = Math.max(10 * density, plotBottom - plotTop);
        float left = 6 * density;
        float right = w - 6 * density;
        float slot = (right - left) / n;
        boolean roomy = n <= 14; // label every point only when uncrowded

        // Legend
        textPaint.setColor(labelColor);
        textPaint.setTextSize(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, 10, getResources().getDisplayMetrics()));
        textPaint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText("— Temp   ■ Precip mm (6h)", left, legendH - 4 * density, textPaint);
        textPaint.setTextAlign(Paint.Align.CENTER);

        // Temperature scale
        double tMin = Double.MAX_VALUE, tMax = -Double.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            tMin = Math.min(tMin, points[i].temp);
            tMax = Math.max(tMax, points[i].temp);
        }
        if (tMax - tMin < 4) { tMax += 2; tMin -= 2; }
        double pad = (tMax - tMin) * 0.12;
        tMax += pad;
        tMin -= pad;

        // Precipitation bars in mm per 6h block (behind the temp line),
        // scaled to the wettest block shown, with a 2 mm minimum scale so
        // a mostly dry stretch doesn't turn one shower into a full bar.
        double mmMax = 0;
        for (int i = 0; i < n; i++) mmMax = Math.max(mmMax, points[i].precipMm);
        double mmScale = Math.max(2.0, mmMax);
        float barW = Math.min(slot * 0.52f, 30 * density);
        for (int i = 0; i < n; i++) {
            if (points[i].precipMm < 0) continue;
            float cx = left + slot * (i + 0.5f);
            float barH = (float) (plotH * points[i].precipMm / mmScale);
            if (barH > 0.5f) {
                canvas.drawRect(cx - barW / 2f, plotBottom - barH,
                        cx + barW / 2f, plotBottom, barPaint);
            }
            if (roomy && points[i].precipMm > 0) {
                textPaint.setColor(Color.parseColor("#90CAF9"));
                textPaint.setTextSize(TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_SP, 9,
                        getResources().getDisplayMetrics()));
                canvas.drawText(formatMm(points[i].precipMm), cx,
                        plotBottom - barH - 2 * density, textPaint);
            }
        }

        // Day separators (light vertical line at each new day)
        for (int i = 1; i < n; i++) {
            if (points[i].dayStart) {
                float x = left + slot * i;
                canvas.drawLine(x, plotTop, x, plotBottom, sepPaint);
            }
        }

        // Baseline
        canvas.drawLine(left, plotBottom, right, plotBottom, axisPaint);

        // Temperature line + points + value labels
        Path path = new Path();
        for (int i = 0; i < n; i++) {
            float x = left + slot * (i + 0.5f);
            float y = plotTop + (float) ((tMax - points[i].temp) / (tMax - tMin)) * plotH;
            if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        canvas.drawPath(path, tempPaint);
        textPaint.setTextSize(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, 10, getResources().getDisplayMetrics()));
        for (int i = 0; i < n; i++) {
            float x = left + slot * (i + 0.5f);
            float y = plotTop + (float) ((tMax - points[i].temp) / (tMax - tMin)) * plotH;
            dotPaint.setColor(Color.parseColor("#FF9100"));
            canvas.drawCircle(x, y, 2.6f * density, dotPaint);
            // Value labels: every point when uncrowded, else at noon only.
            if (roomy || points[i].hour == 12) {
                textPaint.setColor(Color.parseColor("#FFB74D"));
                canvas.drawText(Math.round(points[i].temp) + "°", x, y - 5 * density, textPaint);
            }
        }

        // X labels: day name at each day start, hour at the other points
        // (only when there is room for them).
        textPaint.setColor(labelColor);
        textPaint.setTextSize(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, 10, getResources().getDisplayMetrics()));
        boolean showHours = slot >= 26 * density;
        for (int i = 0; i < n; i++) {
            float cx = left + slot * (i + 0.5f);
            if (points[i].dayStart) {
                String name = (i == 0) ? "Today" : points[i].dayName;
                canvas.drawText(name, cx, h - 3 * density, textPaint);
            } else if (showHours) {
                canvas.drawText(String.format(java.util.Locale.US, "%02d", points[i].hour),
                        cx, h - 3 * density, textPaint);
            }
        }
    }

    /** 2.4 under 10 mm, whole numbers at/above 10 mm. */
    private static String formatMm(double mm) {
        if (mm >= 10) return String.valueOf(Math.round(mm));
        double r = Math.round(mm * 10) / 10.0;
        return (r == Math.floor(r)) ? String.valueOf((long) r) : String.valueOf(r);
    }
}
