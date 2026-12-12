package com.hana.aodclock;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Typeface;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.Random;

/**
 * Shared clock-face renderer used by MainActivity, ClockDreamService
 * and (in scaled form) the settings preview. The root view must contain
 * the ids from activity_main.xml.
 */
public class ClockFace {
    private final Context ctx;
    private final View root;
    private final LinearLayout clockContainer;
    private final LinearLayout clockBlock;
    private final LinearLayout digitalRow;
    private final AnalogClockView analogView;
    private final TextView timeText;
    private final TextView amPmText;
    private final TextView dateText;
    private final TextView batteryText;
    private final LinearLayout weatherContainer;
    private final LinearLayout chartColumn; // vertical: chart + stocks (v5.4)
    private final WeatherChartView chartView;
    private final StockTrendView stocksView;
    private final LinearLayout tickerContainer; // bottom strip: news tickers (v5.5)
    private final NewsTickerView faTicker;
    private final NewsTickerView enTicker;
    private final View gear; // settings button; sits opposite the tickers (v5.6)
    private int lastOrientation = -1; // Configuration.ORIENTATION_* last laid out for
    private boolean clockFlipped = false; // clock swapped to the other end (v5.2)

    private Window window; // optional: host window for scheduled brightness
    private int lastAppliedBrightnessPct = -1;
    private boolean offNow = false;
    private int lastSchedMinute = -1;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();
    private long lastShiftMs = 0;
    private int lastSecond = -1;
    private long lastBatteryCheckMs = 0;
    private long lastWeatherRenderAt = -1;
    private long lastStockRenderAt = -1;
    private long lastNewsFaRenderAt = -1;
    private long lastNewsEnRenderAt = -1;
    private boolean running = false;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            update();
            handler.postDelayed(this, 200);
        }
    };

    public ClockFace(Context ctx, View root) {
        this.ctx = ctx;
        this.root = root;
        clockContainer = root.findViewById(R.id.clockContainer);
        clockBlock = root.findViewById(R.id.clockBlock);
        digitalRow = root.findViewById(R.id.digitalRow);
        analogView = root.findViewById(R.id.analogView);
        timeText = root.findViewById(R.id.timeText);
        amPmText = root.findViewById(R.id.amPmText);
        dateText = root.findViewById(R.id.dateText);
        batteryText = root.findViewById(R.id.batteryText);
        weatherContainer = root.findViewById(R.id.weatherContainer);
        chartColumn = new LinearLayout(ctx);
        chartColumn.setOrientation(LinearLayout.VERTICAL);
        chartColumn.setGravity(Gravity.CENTER_HORIZONTAL);
        chartColumn.setVisibility(View.GONE);
        chartView = new WeatherChartView(ctx);
        chartView.setVisibility(View.GONE);
        stocksView = new StockTrendView(ctx);
        stocksView.setVisibility(View.GONE);
        chartColumn.addView(chartView);
        chartColumn.addView(stocksView);
        // News tickers (v5.5): a full-width strip pinned to the bottom of
        // the screen, Farsi on top, English below. It lives outside the
        // drifting clock container so the scrolling text never burns in.
        tickerContainer = new LinearLayout(ctx);
        tickerContainer.setOrientation(LinearLayout.VERTICAL);
        tickerContainer.setVisibility(View.GONE);
        faTicker = new NewsTickerView(ctx);
        faTicker.setVisibility(View.GONE);
        enTicker = new NewsTickerView(ctx);
        enTicker.setVisibility(View.GONE);
        tickerContainer.addView(faTicker);
        tickerContainer.addView(enTicker);
        android.widget.FrameLayout.LayoutParams tp =
                new android.widget.FrameLayout.LayoutParams(
                        android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                        android.widget.FrameLayout.LayoutParams.WRAP_CONTENT,
                        Gravity.BOTTOM);
        ((android.view.ViewGroup) root).addView(tickerContainer, tp);
        gear = root.findViewById(R.id.settingsBtn);
    }

    public static boolean isCharging(Context ctx) {
        Intent intent = ctx.registerReceiver(null,
                new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (intent == null) return false;
        int status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        return status == BatteryManager.BATTERY_STATUS_CHARGING
                || status == BatteryManager.BATTERY_STATUS_FULL;
    }

    public void applyPrefs() {
        root.setBackgroundColor(Prefs.bgColor(ctx));

        int color = Prefs.color(ctx);
        boolean analog = Prefs.STYLE_ANALOG.equals(Prefs.style(ctx));

        digitalRow.setVisibility(analog ? View.GONE : View.VISIBLE);
        analogView.setVisibility(analog ? View.VISIBLE : View.GONE);
        analogView.setClockColor(color);
        analogView.setShowSeconds(Prefs.showSeconds(ctx));

        if (analog) {
            int size = (int) (Math.min(
                    ctx.getResources().getDisplayMetrics().widthPixels,
                    ctx.getResources().getDisplayMetrics().heightPixels) * 0.62f);
            analogView.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        }

        Typeface tf = typeface();
        timeText.setTypeface(tf);
        timeText.setTextColor(color);
        timeText.setTextSize(TypedValue.COMPLEX_UNIT_SP, Prefs.fontSize(ctx));
        amPmText.setTypeface(tf);
        amPmText.setTextColor(color);
        dateText.setTypeface(tf);
        dateText.setTextColor(color);
        batteryText.setTypeface(tf);
        batteryText.setTextColor(color);

        dateText.setVisibility(Prefs.showDate(ctx) ? View.VISIBLE : View.GONE);
        batteryText.setVisibility(Prefs.showBattery(ctx) ? View.VISIBLE : View.GONE);

        if (!Prefs.burnIn(ctx)) {
            clockContainer.setTranslationX(0);
            clockContainer.setTranslationY(0);
        }
        lastShiftMs = System.currentTimeMillis();
        lastSecond = -1;
        lastWeatherRenderAt = -1;
        lastStockRenderAt = -1;
        lastNewsFaRenderAt = -1;
        lastNewsEnRenderAt = -1;
        lastSchedMinute = -1;
        lastAppliedBrightnessPct = -1;
        clockFlipped = false;
        applyLayoutPosition();
        renderWeather();
        renderStocks();
        renderTickers();
    }

    /** Give the face the host window so schedules can drive its brightness. */
    public void setWindow(Window w) {
        window = w;
        lastAppliedBrightnessPct = -1;
    }

    private boolean isLandscape() {
        int o = ctx.getResources().getConfiguration().orientation;
        if (o == android.content.res.Configuration.ORIENTATION_LANDSCAPE) return true;
        if (o == android.content.res.Configuration.ORIENTATION_PORTRAIT) return false;
        return ctx.getResources().getDisplayMetrics().widthPixels
                > ctx.getResources().getDisplayMetrics().heightPixels;
    }

    /**
     * Automatic layout (v5.1) — no manual position option:
     * portrait: clock on top, weather in the middle, chart/stocks at the
     * bottom; landscape: clock on the left, weather in the middle,
     * chart/stocks on the right. The chart column is only in the order
     * when the chart or the stocks block is visible.
     */
    private void applyLayoutPosition() {
        boolean landscape = isLandscape();
        lastOrientation = landscape
                ? android.content.res.Configuration.ORIENTATION_LANDSCAPE
                : android.content.res.Configuration.ORIENTATION_PORTRAIT;
        clockContainer.removeView(clockBlock);
        clockContainer.removeView(weatherContainer);
        clockContainer.removeView(chartColumn);
        float density = ctx.getResources().getDisplayMetrics().density;
        int screenW = ctx.getResources().getDisplayMetrics().widthPixels;

        LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        LinearLayout.LayoutParams cp;
        int chartH;
        if (landscape) {
            clockContainer.setOrientation(LinearLayout.HORIZONTAL);
            wp.leftMargin = Math.round(28 * density);
            wp.topMargin = 0;
            int chartW = Math.min(Math.round(300 * density),
                    Math.round(screenW * 0.30f));
            cp = new LinearLayout.LayoutParams(chartW,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            cp.leftMargin = Math.round(28 * density);
            cp.topMargin = 0;
            chartH = Math.round(170 * density);
        } else {
            clockContainer.setOrientation(LinearLayout.VERTICAL);
            wp.leftMargin = 0;
            wp.topMargin = Math.round(16 * density);
            int chartW = Math.min(Math.round(340 * density),
                    Math.round(screenW * 0.92f));
            cp = new LinearLayout.LayoutParams(chartW,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            cp.leftMargin = 0;
            cp.topMargin = Math.round(10 * density);
            chartH = Math.round(132 * density);
        }
        weatherContainer.setLayoutParams(wp);
        chartColumn.setLayoutParams(cp);
        chartView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, chartH));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        sp.topMargin = Math.round(6 * density);
        stocksView.setLayoutParams(sp);
        // Weather always stays in the middle. Normally the clock leads
        // (top in portrait, left in landscape); when flipped (burn-in move
        // option) the clock trades ends with the chart column.
        if (clockFlipped) {
            clockContainer.addView(chartColumn);
            clockContainer.addView(weatherContainer);
            clockContainer.addView(clockBlock);
        } else {
            clockContainer.addView(clockBlock);
            clockContainer.addView(weatherContainer);
            clockContainer.addView(chartColumn);
        }
    }

    /** Re-lay out if the screen rotated since the last frame. */
    private void checkOrientationChange() {
        int o = isLandscape()
                ? android.content.res.Configuration.ORIENTATION_LANDSCAPE
                : android.content.res.Configuration.ORIENTATION_PORTRAIT;
        if (lastOrientation != -1 && o != lastOrientation) {
            // A drift that was safe in the old orientation may push the
            // face off screen in the new one — start centred again.
            clockContainer.animate().cancel();
            clockContainer.setTranslationX(0);
            clockContainer.setTranslationY(0);
            applyLayoutPosition();
            lastWeatherRenderAt = -1;
            renderWeather();
        }
    }

    /**
     * Once a minute: honour the daily off-schedule (blank the face) and
     * apply the effective (possibly night-scheduled) brightness.
     */
    private void applySchedule() {
        int minute = Prefs.nowMinutes();
        if (minute == lastSchedMinute) return;
        lastSchedMinute = minute;

        boolean off = Prefs.isOffNow(ctx);
        if (off != offNow) {
            offNow = off;
            clockContainer.setVisibility(off ? View.INVISIBLE : View.VISIBLE);
            root.setBackgroundColor(off
                    ? android.graphics.Color.BLACK : Prefs.bgColor(ctx));
        }
        if (window != null) {
            int pct = off ? 1 : Prefs.effectiveBrightness(ctx);
            if (pct != lastAppliedBrightnessPct) {
                lastAppliedBrightnessPct = pct;
                android.view.WindowManager.LayoutParams lp = window.getAttributes();
                lp.screenBrightness = pct / 100f;
                window.setAttributes(lp);
            }
        }
    }

    private Typeface typeface() {
        return Typeface.create(
                Prefs.FONT_FAMILIES[Prefs.font(ctx)],
                Prefs.bold(ctx) ? Typeface.BOLD : Typeface.NORMAL);
    }

    public void start() {
        if (running) return;
        running = true;
        handler.removeCallbacks(tick);
        handler.post(tick);
        faTicker.start();
        enTicker.start();
    }

    public void stop() {
        running = false;
        handler.removeCallbacks(tick);
        faTicker.stop();
        enTicker.stop();
    }

    public void update() {
        applySchedule();
        checkOrientationChange();
        enforceInsideBounds();
        Calendar now = Calendar.getInstance();
        int second = now.get(Calendar.SECOND);
        boolean analog = Prefs.STYLE_ANALOG.equals(Prefs.style(ctx));

        if (analog) {
            analogView.invalidate();
        } else if (second == lastSecond) {
            maybeShift();
            checkWeatherCache();
            checkStockCache();
            checkNewsCache();
            return;
        }
        lastSecond = second;

        Locale locale = Locale.getDefault();
        if (!analog) {
            boolean f24 = Prefs.format24(ctx);
            boolean secs = Prefs.showSeconds(ctx);
            String pattern;
            if (f24) {
                pattern = secs ? "HH:mm:ss" : "HH:mm";
            } else {
                pattern = secs ? "h:mm:ss" : "h:mm";
            }
            timeText.setText(new SimpleDateFormat(pattern, locale).format(now.getTime()));
            if (f24) {
                amPmText.setVisibility(View.GONE);
            } else {
                amPmText.setVisibility(View.VISIBLE);
                amPmText.setText(new SimpleDateFormat("a", locale).format(now.getTime()));
            }
        }

        if (Prefs.showDate(ctx)) {
            dateText.setText(new SimpleDateFormat("EEEE, MMMM d", locale).format(now.getTime()));
        }

        long nowMs = System.currentTimeMillis();
        if (Prefs.showBattery(ctx) && nowMs - lastBatteryCheckMs > 5000) {
            lastBatteryCheckMs = nowMs;
            updateBattery();
        }

        checkWeatherCache();
        checkStockCache();
        checkNewsCache();
        maybeShift();
    }

    private void checkWeatherCache() {
        if (Prefs.wxEnabled(ctx)
                && WeatherStore.cacheTime(ctx) != lastWeatherRenderAt) {
            renderWeather();
        }
    }

    /** Re-render the stocks block when its cache changed (service refresh). */
    private void checkStockCache() {
        if (Prefs.stockShow(ctx)
                && StockStore.cacheTime(ctx) != lastStockRenderAt) {
            renderStocks();
        }
    }

    /** Re-render the news tickers when either cache changed (service refresh). */
    private void checkNewsCache() {
        if ((Prefs.newsFaShow(ctx)
                && NewsStore.cacheTime(ctx, true) != lastNewsFaRenderAt)
                || (Prefs.newsEnShow(ctx)
                && NewsStore.cacheTime(ctx, false) != lastNewsEnRenderAt)) {
            renderTickers();
        }
    }

    /**
     * News tickers (v5.5): Farsi on top rolling left to right, English
     * below rolling right to left. Each shows only with its toggle on and
     * headlines cached; the face is lifted above the strip so nothing
     * overlaps.
     */
    public void renderTickers() {
        lastNewsFaRenderAt = NewsStore.cacheTime(ctx, true);
        lastNewsEnRenderAt = NewsStore.cacheTime(ctx, false);
        int color = Prefs.newsColor(ctx);
        boolean any = false;

        if (Prefs.newsFaShow(ctx)) {
            String text = NewsStore.tickerText(ctx, true);
            if (text != null) {
                faTicker.setText(text, Prefs.newsFaSize(ctx), color, true);
                faTicker.setVisibility(View.VISIBLE);
                if (running) faTicker.start();
                any = true;
            } else {
                faTicker.setVisibility(View.GONE);
            }
        } else {
            faTicker.setVisibility(View.GONE);
        }

        if (Prefs.newsEnShow(ctx)) {
            String text = NewsStore.tickerText(ctx, false);
            if (text != null) {
                enTicker.setText(text, Prefs.newsEnSize(ctx), color, false);
                enTicker.setVisibility(View.VISIBLE);
                if (running) enTicker.start();
                any = true;
            } else {
                enTicker.setVisibility(View.GONE);
            }
        } else {
            enTicker.setVisibility(View.GONE);
        }

        tickerContainer.setVisibility(any ? View.VISIBLE : View.GONE);
        updateTickerPosition();
        updateFaceMargins();
    }

    /**
     * Ticker position (v5.6): the strip sits at the top or the bottom of
     * the screen, as picked in Settings; the settings gear moves to the
     * opposite edge so the strip never covers it.
     */
    private void updateTickerPosition() {
        boolean top = Prefs.newsPositionTop(ctx);
        android.view.ViewGroup.LayoutParams lp = tickerContainer.getLayoutParams();
        if (lp instanceof android.widget.FrameLayout.LayoutParams) {
            android.widget.FrameLayout.LayoutParams flp =
                    (android.widget.FrameLayout.LayoutParams) lp;
            int gravity = top ? (Gravity.TOP) : Gravity.BOTTOM;
            if (flp.gravity != gravity) {
                flp.gravity = gravity;
                tickerContainer.setLayoutParams(flp);
            }
        }
        if (gear != null) {
            android.view.ViewGroup.LayoutParams glp = gear.getLayoutParams();
            if (glp instanceof android.widget.FrameLayout.LayoutParams) {
                android.widget.FrameLayout.LayoutParams gflp =
                        (android.widget.FrameLayout.LayoutParams) glp;
                int gravity = top
                        ? (Gravity.BOTTOM | Gravity.END)
                        : (Gravity.TOP | Gravity.END);
                if (gflp.gravity != gravity) {
                    gflp.gravity = gravity;
                    gear.setLayoutParams(gflp);
                }
            }
        }
    }

    /**
     * Keep the clock face vertically centred in the space beside the
     * ticker strip. FrameLayout's centre-vertical formula shifts the
     * child by the full margin, so the margin is half the strip height:
     * that centres the face in the remaining space with equal gaps on
     * both sides (no empty band between the face and the ticker).
     */
    private void updateFaceMargins() {
        float density = ctx.getResources().getDisplayMetrics().density;
        int stripH = 0;
        if (faTicker.getVisibility() == View.VISIBLE) {
            stripH += Math.round(Prefs.newsFaSize(ctx) * density) + Math.round(10 * density);
        }
        if (enTicker.getVisibility() == View.VISIBLE) {
            stripH += Math.round(Prefs.newsEnSize(ctx) * density) + Math.round(10 * density);
        }
        boolean top = Prefs.newsPositionTop(ctx);
        int topMargin = top ? stripH / 2 : 0;
        int bottomMargin = top ? 0 : stripH / 2;
        android.view.ViewGroup.LayoutParams lp = clockContainer.getLayoutParams();
        if (lp instanceof android.widget.FrameLayout.LayoutParams) {
            android.widget.FrameLayout.LayoutParams flp =
                    (android.widget.FrameLayout.LayoutParams) lp;
            if (flp.topMargin != topMargin || flp.bottomMargin != bottomMargin) {
                flp.topMargin = topMargin;
                flp.bottomMargin = bottomMargin;
                clockContainer.setLayoutParams(flp);
            }
        }
    }

    private void updateBattery() {
        Intent intent = ctx.registerReceiver(null,
                new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (intent == null) return;
        int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
        int status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        if (level < 0 || scale <= 0) return;
        int pct = Math.round(level * 100f / scale);
        boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING
                || status == BatteryManager.BATTERY_STATUS_FULL;
        batteryText.setText(charging ? pct + "% ⚡ charging" : pct + "%");
    }

    public void renderWeather() {
        weatherContainer.removeAllViews();
        if (!Prefs.wxEnabled(ctx)) {
            weatherContainer.setVisibility(View.GONE);
            chartView.setVisibility(View.GONE);
            updateChartColumnVisibility();
            return;
        }
        WeatherStore.Model m = WeatherStore.load(ctx);
        lastWeatherRenderAt = WeatherStore.cacheTime(ctx);
        if (m == null) {
            weatherContainer.setVisibility(View.GONE);
            chartView.setVisibility(View.GONE);
            updateChartColumnVisibility();
            return;
        }
        weatherContainer.setVisibility(View.VISIBLE);

        int wxColor = Prefs.wxColor(ctx);
        float wxSize = Prefs.wxSize(ctx);
        float wxCurrentSize = Prefs.wxCurrentSize(ctx);
        Typeface tf = typeface();
        String deg = m.unit.equals("f") ? "°F" : "°C";
        boolean useIcons = !Prefs.ICON_NONE.equals(Prefs.wxIconStyle(ctx));

        if (m.hasCurrent && Prefs.wxShowCurrent(ctx)) {
            // Current temperature on its own line, at the current size
            weatherContainer.addView(wxText(
                    Math.round(m.currentTemp) + deg, wxColor, wxCurrentSize, tf, 0));
        }
        if (m.hasCurrent && Prefs.wxShowCondition(ctx)) {
            // Condition on its own line (v5.3), at the forecast (days) size
            String cond = WeatherStore.kindLabel(m.currentKind);
            if (useIcons) {
                String icon = WeatherStore.kindIcon(ctx, m.currentKind);
                if (!icon.isEmpty()) cond = icon + " " + cond;
            }
            weatherContainer.addView(wxText(cond, wxColor, wxSize, tf, 2));
        }

        // Location name on its own line (v5), toggleable
        if (Prefs.wxShowLocation(ctx)) {
            String place = Prefs.wxPlaceName(ctx);
            if (place != null && !place.trim().isEmpty()) {
                weatherContainer.addView(wxText(place.trim(), wxColor, wxSize, tf, 2));
            }
        }

        int days = Math.min(Prefs.wxDays(ctx), m.names.length);
        boolean showCond = Prefs.wxShowCondition(ctx);
        boolean showMax = Prefs.wxShowMax(ctx);
        boolean showMin = Prefs.wxShowMin(ctx);
        boolean showPrecip = Prefs.wxShowPrecip(ctx);
        for (int i = 0; i < days; i++) {
            StringBuilder sb = new StringBuilder();
            sb.append(i == 0 ? "Today" : m.names[i]);
            if (showCond && useIcons) {
                sb.append("  ").append(WeatherStore.kindIcon(ctx, m.kinds[i]));
            }
            if (showMax && showMin) {
                sb.append("  ").append(Math.round(m.max[i])).append("° / ")
                        .append(Math.round(m.min[i])).append("°");
            } else if (showMax) {
                sb.append("  ").append(Math.round(m.max[i])).append("°");
            } else if (showMin) {
                sb.append("  ").append(Math.round(m.min[i])).append("°");
            }
            if (showPrecip && m.pop[i] >= 0) {
                sb.append("  💧").append(m.pop[i]).append("%");
            }
            weatherContainer.addView(wxText(sb.toString(), wxColor, wxSize, tf, 4));
        }

        // Chart (v5.4): one point every 6 hours for the same forecast
        // days shown above. Position comes from applyLayoutPosition():
        // below the weather in portrait, to the right of it in landscape.
        if (Prefs.wxShowChart(ctx) && days > 0 && m.slots.length > 0) {
            chartView.setData(m.slots, days, wxColor);
            chartView.setVisibility(View.VISIBLE);
        } else {
            chartView.setVisibility(View.GONE);
        }
        updateChartColumnVisibility();
    }

    /** Major-stocks trends block (v5.4), under the chart in the same column. */
    public void renderStocks() {
        lastStockRenderAt = StockStore.cacheTime(ctx);
        if (!Prefs.stockShow(ctx)) {
            stocksView.setVisibility(View.GONE);
            updateChartColumnVisibility();
            return;
        }
        StockStore.Quote[] quotes = StockStore.load(ctx);
        if (quotes.length == 0) {
            stocksView.setVisibility(View.GONE);
            updateChartColumnVisibility();
            return;
        }
        stocksView.setData(quotes, Prefs.wxColor(ctx), Prefs.wxSize(ctx));
        stocksView.setVisibility(View.VISIBLE);
        updateChartColumnVisibility();
    }

    /** The chart column shows only when the chart or the stocks block does. */
    private void updateChartColumnVisibility() {
        boolean show = chartView.getVisibility() == View.VISIBLE
                || stocksView.getVisibility() == View.VISIBLE;
        chartColumn.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private TextView wxText(String text, int color, float sizeSp, Typeface tf, int topDp) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(color);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        tv.setTypeface(tf);
        tv.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = Math.round(topDp * ctx.getResources().getDisplayMetrics().density);
        tv.setLayoutParams(params);
        return tv;
    }

    /**
     * Largest safe drift on each axis: the face is centred, so it can move
     * at most half the slack between its own size and the screen size,
     * minus a small safety margin. Zero when the face fills the screen.
     */
    private float maxShiftX() {
        int rw = root.getWidth();
        int cw = clockContainer.getWidth();
        if (rw <= 0 || cw <= 0) return 0;
        float margin = 8 * ctx.getResources().getDisplayMetrics().density;
        return Math.max(0, (rw - cw) / 2f - margin);
    }

    private float maxShiftY() {
        int rh = root.getHeight();
        int ch = clockContainer.getHeight();
        if (rh <= 0 || ch <= 0) return 0;
        float margin = 8 * ctx.getResources().getDisplayMetrics().density;
        return Math.max(0, (rh - ch) / 2f - margin);
    }

    private static float clamp(float v, float max) {
        return Math.max(-max, Math.min(max, v));
    }

    /**
     * Guarantee the whole face stays on screen: if the current drift is
     * outside the safe range (content grew, rotation, bigger chart, ...),
     * pull it back inside immediately.
     */
    private void enforceInsideBounds() {
        if (clockContainer.getWidth() <= 0 || root.getWidth() <= 0) return;
        float tx = clockContainer.getTranslationX();
        float ty = clockContainer.getTranslationY();
        float cx = clamp(tx, maxShiftX());
        float cy = clamp(ty, maxShiftY());
        if (cx != tx || cy != ty) {
            clockContainer.animate().cancel();
            clockContainer.setTranslationX(cx);
            clockContainer.setTranslationY(cy);
        }
    }

    private void maybeShift() {
        boolean drift = Prefs.burnIn(ctx);
        boolean flip = Prefs.flipClockOnMove(ctx);
        if (!drift && !flip) return;
        long nowMs = System.currentTimeMillis();
        if (nowMs - lastShiftMs < Prefs.burnInterval(ctx) * 1000L) return;
        lastShiftMs = nowMs;

        if (flip) {
            clockFlipped = !clockFlipped;
            applyLayoutPosition();
        }
        if (!drift) {
            clockContainer.setTranslationX(0);
            clockContainer.setTranslationY(0);
            return;
        }
        int dist = Prefs.burnDistance(ctx);
        if (dist <= 0) return;
        float density = ctx.getResources().getDisplayMetrics().density;
        // Random drift, clamped to the safe on-screen range on each axis —
        // on a full screen (e.g. landscape with clock + weather + chart)
        // there may be no slack at all, and the face simply stays centred.
        float dx = clamp((random.nextInt(dist * 2 + 1) - dist) * density, maxShiftX());
        float dy = clamp((random.nextInt(dist * 2 + 1) - dist) * density, maxShiftY());
        clockContainer.animate().translationX(dx).translationY(dy)
                .setDuration(1200).start();
    }
}
