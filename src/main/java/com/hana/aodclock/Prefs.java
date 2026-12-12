package com.hana.aodclock;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

public class Prefs {
    private static final String NAME = "aod_prefs";

    public static final String KEY_STYLE = "style";
    public static final String KEY_FORMAT24 = "format24";
    public static final String KEY_SECONDS = "show_seconds";
    public static final String KEY_DATE = "show_date";
    public static final String KEY_BATTERY = "show_battery";
    public static final String KEY_BOLD = "bold";
    public static final String KEY_COLOR = "color";
    public static final String KEY_BG = "bg_color";
    public static final String KEY_SIZE = "font_size";
    public static final String KEY_FONT = "font";
    public static final String KEY_BRIGHTNESS = "brightness";
    public static final String KEY_KEEP_ON = "keep_on";
    public static final String KEY_BURN_IN = "burn_in";

    // Weather
    public static final String KEY_WX_ENABLED = "wx_enabled";
    public static final String KEY_WX_SOURCE = "wx_source"; // openmeteo | openweather
    public static final String KEY_WX_API_KEY = "wx_api_key";
    public static final String KEY_WX_CITY = "wx_city";
    public static final String KEY_WX_PLACE_NAME = "wx_place_name";
    public static final String KEY_WX_LAT = "wx_lat";
    public static final String KEY_WX_LON = "wx_lon";
    public static final String KEY_WX_USE_DEVICE_LOC = "wx_use_device_loc";
    public static final String KEY_WX_DAYS = "wx_days";
    public static final String KEY_WX_SHOW_CURRENT = "wx_show_current";
    public static final String KEY_WX_SHOW_CONDITION = "wx_show_condition";
    public static final String KEY_WX_SHOW_MAX = "wx_show_max";
    public static final String KEY_WX_SHOW_MIN = "wx_show_min";
    public static final String KEY_WX_SHOW_PRECIP = "wx_show_precip";
    public static final String KEY_WX_FAHRENHEIT = "wx_fahrenheit";
    public static final String KEY_WX_REFRESH_MIN = "wx_refresh_min";
    public static final String KEY_WX_SIZE = "wx_size";
    public static final String KEY_WX_COLOR = "wx_color";
    // Weather display (v5)
    public static final String KEY_WX_SHOW_LOCATION = "wx_show_location";
    public static final String KEY_WX_CURRENT_SIZE = "wx_current_size";
    public static final String KEY_WX_SHOW_CHART = "wx_show_chart";
    // Stocks (v5.4)
    public static final String KEY_STOCK_SHOW = "stock_show";
    public static final String KEY_STOCK_SYMBOLS = "stock_symbols";
    public static final String KEY_STOCK_CACHE = "stock_cache";
    public static final String KEY_STOCK_CACHE_AT = "stock_cache_at";
    public static final String DEFAULT_STOCK_SYMBOLS = "^GSPC,^IXIC,^DJI,AAPL,MSFT,NVDA,TSLA";
    // News tickers (v5.5)
    public static final String KEY_NEWS_FA_SHOW = "news_fa_show";
    public static final String KEY_NEWS_FA_SOURCE = "news_fa_source";
    public static final String KEY_NEWS_FA_SIZE = "news_fa_size";
    public static final String KEY_NEWS_EN_SHOW = "news_en_show";
    public static final String KEY_NEWS_EN_SOURCE = "news_en_source";
    public static final String KEY_NEWS_EN_SIZE = "news_en_size";
    public static final String KEY_NEWS_FA_CACHE = "news_fa_cache";
    public static final String KEY_NEWS_FA_CACHE_AT = "news_fa_cache_at";
    public static final String KEY_NEWS_EN_CACHE = "news_en_cache";
    public static final String KEY_NEWS_EN_CACHE_AT = "news_en_cache_at";
    public static final String KEY_NEWS_POSITION = "news_position";
    public static final String KEY_NEWS_FA_SOURCES = "news_fa_sources";
    public static final String KEY_NEWS_EN_SOURCES = "news_en_sources";
    public static final String KEY_NEWS_COLOR = "news_color";
    public static final String NEWS_SRC_BBC_PERSIAN = "bbc_persian";
    public static final String NEWS_SRC_IRAN_INTL = "iran_intl";
    public static final String NEWS_SRC_EURONEWS = "euronews";
    public static final String NEWS_SRC_BBC = "bbc";
    public static final String NEWS_SRC_CNN = "cnn";
    public static final String NEWS_SRC_CBC = "cbc";
    public static final String NEWS_SRC_ALJAZEERA = "aljazeera";
    public static final String NEWS_SRC_GUARDIAN = "guardian";
    public static final String NEWS_SRC_NYT = "nyt";
    public static final String NEWS_SRC_SKY = "sky";
    public static final String NEWS_SRC_NPR = "npr";
    public static final String KEY_SERVICE = "service_enabled";
    public static final String KEY_WX_CACHE = "wx_cache";
    public static final String KEY_WX_CACHE_AT = "wx_cache_at";

    public static final String SOURCE_OPENMETEO = "openmeteo";
    public static final String SOURCE_OPENWEATHER = "openweather";

    // Display & behaviour (v3)
    public static final String KEY_ORIENTATION = "orientation"; // auto | portrait | landscape
    public static final String KEY_ONLY_CHARGING = "only_charging";
    public static final String KEY_BURN_DISTANCE = "burn_distance"; // dp, 0..60
    public static final String KEY_BURN_INTERVAL = "burn_interval"; // seconds
    public static final String KEY_FLIP_CLOCK = "flip_clock_on_move"; // v5.2
    public static final String KEY_WX_ICON_STYLE = "wx_icon_style"; // emoji | symbol | none

    // Schedule (v4)
    public static final String KEY_SCHED_OFF = "sched_off_enabled";
    public static final String KEY_SCHED_OFF_FROM = "sched_off_from"; // minutes of day
    public static final String KEY_SCHED_OFF_TO = "sched_off_to";     // minutes of day
    public static final String KEY_NIGHT = "night_bright_enabled";
    public static final String KEY_NIGHT_FROM = "night_from";         // minutes of day
    public static final String KEY_NIGHT_TO = "night_to";             // minutes of day
    public static final String KEY_NIGHT_BRIGHTNESS = "night_brightness"; // percent 1..100
    // Layout is automatic since v5.1 (portrait: clock / weather / chart stacked;
    // landscape: clock / weather / chart side by side) — the old clock_pos
    // preference from v4-v5.0 is no longer read.

    public static final String ORIENT_AUTO = "auto";
    public static final String ORIENT_PORTRAIT = "portrait";
    public static final String ORIENT_LANDSCAPE = "landscape";

    public static final String ICON_EMOJI = "emoji";
    public static final String ICON_SYMBOL = "symbol";
    public static final String ICON_NONE = "none";

    public static final double DEFAULT_LAT = 45.4215; // Ottawa
    public static final double DEFAULT_LON = -75.6972;

    public static final String STYLE_DIGITAL = "digital";
    public static final String STYLE_ANALOG = "analog";

    public static final int[] CLOCK_COLORS = {
            Color.parseColor("#FFFFFF"), Color.parseColor("#E8E8E8"),
            Color.parseColor("#00E676"), Color.parseColor("#40C4FF"),
            Color.parseColor("#448AFF"), Color.parseColor("#B388FF"),
            Color.parseColor("#FF4081"), Color.parseColor("#FF5252"),
            Color.parseColor("#FF9100"), Color.parseColor("#FFD740"),
            Color.parseColor("#C6FF00"), Color.parseColor("#64FFDA")
    };

    public static final int[] BG_COLORS = {
            Color.parseColor("#000000"), Color.parseColor("#0D0D0D"),
            Color.parseColor("#0A0F1E"), Color.parseColor("#07130C"),
            Color.parseColor("#140A18"), Color.parseColor("#120C07")
    };

    public static final String[] FONT_NAMES = {
            "Default", "Monospace", "Serif", "Light", "Thin", "Condensed"
    };

    public static final String[] FONT_FAMILIES = {
            "sans-serif", "monospace", "serif",
            "sans-serif-light", "sans-serif-thin", "sans-serif-condensed"
    };

    public static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public static String style(Context c) {
        return sp(c).getString(KEY_STYLE, STYLE_DIGITAL);
    }

    public static boolean format24(Context c) {
        return sp(c).getBoolean(KEY_FORMAT24, false);
    }

    public static boolean showSeconds(Context c) {
        return sp(c).getBoolean(KEY_SECONDS, false);
    }

    public static boolean showDate(Context c) {
        return sp(c).getBoolean(KEY_DATE, true);
    }

    public static boolean showBattery(Context c) {
        return sp(c).getBoolean(KEY_BATTERY, true);
    }

    public static boolean bold(Context c) {
        return sp(c).getBoolean(KEY_BOLD, false);
    }

    public static int color(Context c) {
        return sp(c).getInt(KEY_COLOR, Color.WHITE);
    }

    public static int bgColor(Context c) {
        return sp(c).getInt(KEY_BG, Color.BLACK);
    }

    public static int fontSize(Context c) {
        return sp(c).getInt(KEY_SIZE, 96);
    }

    public static int font(Context c) {
        return sp(c).getInt(KEY_FONT, 0);
    }

    public static int brightness(Context c) {
        return sp(c).getInt(KEY_BRIGHTNESS, 45);
    }

    public static boolean keepOn(Context c) {
        return sp(c).getBoolean(KEY_KEEP_ON, true);
    }

    public static boolean burnIn(Context c) {
        return sp(c).getBoolean(KEY_BURN_IN, true);
    }

    // --- Weather accessors ---

    public static boolean wxEnabled(Context c) {
        return sp(c).getBoolean(KEY_WX_ENABLED, true);
    }

    public static String wxSource(Context c) {
        return sp(c).getString(KEY_WX_SOURCE, SOURCE_OPENMETEO);
    }

    public static String wxApiKey(Context c) {
        return sp(c).getString(KEY_WX_API_KEY, "");
    }

    public static String wxCity(Context c) {
        return sp(c).getString(KEY_WX_CITY, "Ottawa");
    }

    public static String wxPlaceName(Context c) {
        return sp(c).getString(KEY_WX_PLACE_NAME, "Ottawa, Canada");
    }

    public static double wxLat(Context c) {
        return Double.longBitsToDouble(sp(c).getLong(KEY_WX_LAT,
                Double.doubleToLongBits(DEFAULT_LAT)));
    }

    public static double wxLon(Context c) {
        return Double.longBitsToDouble(sp(c).getLong(KEY_WX_LON,
                Double.doubleToLongBits(DEFAULT_LON)));
    }

    public static void setWxCoords(Context c, double lat, double lon, String placeName) {
        sp(c).edit()
                .putLong(KEY_WX_LAT, Double.doubleToLongBits(lat))
                .putLong(KEY_WX_LON, Double.doubleToLongBits(lon))
                .putString(KEY_WX_PLACE_NAME, placeName)
                .putLong(KEY_WX_CACHE_AT, 0)
                .apply();
    }

    public static boolean wxUseDeviceLoc(Context c) {
        return sp(c).getBoolean(KEY_WX_USE_DEVICE_LOC, false);
    }

    public static int wxDays(Context c) {
        return sp(c).getInt(KEY_WX_DAYS, 3);
    }

    public static boolean wxShowCurrent(Context c) {
        return sp(c).getBoolean(KEY_WX_SHOW_CURRENT, true);
    }

    public static boolean wxShowCondition(Context c) {
        return sp(c).getBoolean(KEY_WX_SHOW_CONDITION, true);
    }

    public static boolean wxShowMax(Context c) {
        return sp(c).getBoolean(KEY_WX_SHOW_MAX, true);
    }

    public static boolean wxShowMin(Context c) {
        return sp(c).getBoolean(KEY_WX_SHOW_MIN, true);
    }

    public static boolean wxShowPrecip(Context c) {
        return sp(c).getBoolean(KEY_WX_SHOW_PRECIP, true);
    }

    public static boolean wxFahrenheit(Context c) {
        return sp(c).getBoolean(KEY_WX_FAHRENHEIT, false);
    }

    public static int wxRefreshMin(Context c) {
        return sp(c).getInt(KEY_WX_REFRESH_MIN, 30);
    }

    public static int wxSize(Context c) {
        return sp(c).getInt(KEY_WX_SIZE, 17);
    }

    public static int wxColor(Context c) {
        return sp(c).getInt(KEY_WX_COLOR, Color.parseColor("#B3E5FC"));
    }

    // --- Weather display accessors (v5) ---

    /** Location name shown on its own line in the weather block. */
    public static boolean wxShowLocation(Context c) {
        return sp(c).getBoolean(KEY_WX_SHOW_LOCATION, true);
    }

    /**
     * Font size (sp) for the current-weather line only. Falls back to the
     * forecast text size until the user sets it explicitly, so upgrading
     * does not change the existing look.
     */
    public static int wxCurrentSize(Context c) {
        if (sp(c).contains(KEY_WX_CURRENT_SIZE)) {
            return sp(c).getInt(KEY_WX_CURRENT_SIZE, wxSize(c));
        }
        return wxSize(c);
    }

    /** Simple temp + precipitation chart for the forecast period. */
    public static boolean wxShowChart(Context c) {
        return sp(c).getBoolean(KEY_WX_SHOW_CHART, false);
    }

    // --- Stocks accessors (v5.4) ---

    /** Show the major-stocks trends block under the chart. Default off. */
    public static boolean stockShow(Context c) {
        return sp(c).getBoolean(KEY_STOCK_SHOW, false);
    }

    /** Comma-separated symbols to show, e.g. "^GSPC,^IXIC,^DJI,AAPL". */
    public static String stockSymbolsRaw(Context c) {
        return sp(c).getString(KEY_STOCK_SYMBOLS, DEFAULT_STOCK_SYMBOLS);
    }

    /** Parsed symbol list (upper-cased, blanks dropped, at most 10). */
    public static java.util.List<String> stockSymbols(Context c) {
        java.util.List<String> out = new java.util.ArrayList<String>();
        for (String s : stockSymbolsRaw(c).split(",")) {
            String t = s.trim().toUpperCase(java.util.Locale.US);
            if (!t.isEmpty() && !out.contains(t) && out.size() < 10) out.add(t);
        }
        if (out.isEmpty()) out.add("^GSPC");
        return out;
    }

    public static void setStockSymbols(Context c, String raw) {
        sp(c).edit().putString(KEY_STOCK_SYMBOLS, raw).apply();
    }

    // --- News ticker accessors (v5.5) ---

    /** Farsi (Persian) headlines ticker, rolling left to right. Default off. */
    public static boolean newsFaShow(Context c) {
        return sp(c).getBoolean(KEY_NEWS_FA_SHOW, false);
    }

    /** Farsi source key: bbc_persian | iran_intl. */
    public static String newsFaSource(Context c) {
        return sp(c).getString(KEY_NEWS_FA_SOURCE, NEWS_SRC_BBC_PERSIAN);
    }

    /** Farsi ticker text size in sp (10..40). */
    public static int newsFaSize(Context c) {
        return sp(c).getInt(KEY_NEWS_FA_SIZE, 16);
    }

    /** English headlines ticker, rolling right to left. Default off. */
    public static boolean newsEnShow(Context c) {
        return sp(c).getBoolean(KEY_NEWS_EN_SHOW, false);
    }

    /** English source key: bbc | cnn | cbc. */
    public static String newsEnSource(Context c) {
        return sp(c).getString(KEY_NEWS_EN_SOURCE, NEWS_SRC_BBC);
    }

    /** English ticker text size in sp (10..40). */
    public static int newsEnSize(Context c) {
        return sp(c).getInt(KEY_NEWS_EN_SIZE, 16);
    }

    /** True when both tickers sit at the top of the screen (default: bottom). */
    public static boolean newsPositionTop(Context c) {
        return "top".equals(sp(c).getString(KEY_NEWS_POSITION, "bottom"));
    }

    /** Canonical Farsi source order (also the order headlines run in). */
    public static final String[] NEWS_FA_SOURCE_KEYS = {
            NEWS_SRC_BBC_PERSIAN, NEWS_SRC_IRAN_INTL, NEWS_SRC_EURONEWS};

    /** Canonical English source order (also the order headlines run in). */
    public static final String[] NEWS_EN_SOURCE_KEYS = {
            NEWS_SRC_BBC, NEWS_SRC_CNN, NEWS_SRC_CBC, NEWS_SRC_ALJAZEERA,
            NEWS_SRC_GUARDIAN, NEWS_SRC_NYT, NEWS_SRC_SKY, NEWS_SRC_NPR};

    /**
     * Selected Farsi sources (v5.7 multi-select). Falls back to the old
     * single-source choice until the checkboxes are used once.
     */
    public static java.util.List<String> newsFaSources(Context c) {
        return selectedSources(c, KEY_NEWS_FA_SOURCES, newsFaSource(c));
    }

    /** Selected English sources (v5.7 multi-select). */
    public static java.util.List<String> newsEnSources(Context c) {
        return selectedSources(c, KEY_NEWS_EN_SOURCES, newsEnSource(c));
    }

    private static java.util.List<String> selectedSources(
            Context c, String key, String fallbackSingle) {
        String raw = sp(c).getString(key, null);
        java.util.List<String> out = new java.util.ArrayList<String>();
        if (raw == null) {
            out.add(fallbackSingle);
            return out;
        }
        for (String s : raw.split(",")) {
            String t = s.trim();
            if (!t.isEmpty()) out.add(t);
        }
        return out;
    }

    /** Ticker text colour (both tickers). Default light blue. */
    public static int newsColor(Context c) {
        return sp(c).getInt(KEY_NEWS_COLOR, Color.parseColor("#B3E5FC"));
    }

    public static boolean serviceEnabled(Context c) {
        return sp(c).getBoolean(KEY_SERVICE, true);
    }

    public static String orientation(Context c) {
        return sp(c).getString(KEY_ORIENTATION, ORIENT_AUTO);
    }

    public static boolean onlyCharging(Context c) {
        return sp(c).getBoolean(KEY_ONLY_CHARGING, false);
    }

    public static int burnDistance(Context c) {
        return sp(c).getInt(KEY_BURN_DISTANCE, 24);
    }

    public static int burnInterval(Context c) {
        return sp(c).getInt(KEY_BURN_INTERVAL, 60);
    }

    /**
     * At each burn-in move, swap the clock to the other end: top ↔ bottom
     * in portrait, left ↔ right in landscape (weather stays in the middle).
     */
    public static boolean flipClockOnMove(Context c) {
        return sp(c).getBoolean(KEY_FLIP_CLOCK, false);
    }

    public static String wxIconStyle(Context c) {
        return sp(c).getString(KEY_WX_ICON_STYLE, ICON_EMOJI);
    }

    // --- Schedule & layout accessors (v4) ---

    public static boolean schedOffEnabled(Context c) {
        return sp(c).getBoolean(KEY_SCHED_OFF, false);
    }

    public static int schedOffFrom(Context c) {
        return sp(c).getInt(KEY_SCHED_OFF_FROM, 0); // 00:00
    }

    public static int schedOffTo(Context c) {
        return sp(c).getInt(KEY_SCHED_OFF_TO, 360); // 06:00
    }

    public static boolean nightEnabled(Context c) {
        return sp(c).getBoolean(KEY_NIGHT, false);
    }

    public static int nightFrom(Context c) {
        return sp(c).getInt(KEY_NIGHT_FROM, 1320); // 22:00
    }

    public static int nightTo(Context c) {
        return sp(c).getInt(KEY_NIGHT_TO, 360); // 06:00
    }

    public static int nightBrightness(Context c) {
        return sp(c).getInt(KEY_NIGHT_BRIGHTNESS, 10);
    }

    /** True if minute-of-day `now` falls inside [from, to); wraps past midnight. */
    public static boolean inWindow(int from, int to, int now) {
        if (from == to) return false;
        if (from < to) return now >= from && now < to;
        return now >= from || now < to;
    }

    public static int nowMinutes() {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        return cal.get(java.util.Calendar.HOUR_OF_DAY) * 60
                + cal.get(java.util.Calendar.MINUTE);
    }

    /** True when the daily off-schedule is enabled and active right now. */
    public static boolean isOffNow(Context c) {
        return schedOffEnabled(c)
                && inWindow(schedOffFrom(c), schedOffTo(c), nowMinutes());
    }

    /** True when the nightly brightness schedule is enabled and active. */
    public static boolean isNightNow(Context c) {
        return nightEnabled(c)
                && inWindow(nightFrom(c), nightTo(c), nowMinutes());
    }

    /** Brightness percent to actually use right now (night schedule wins). */
    public static int effectiveBrightness(Context c) {
        if (isNightNow(c)) return nightBrightness(c);
        return brightness(c);
    }

    public static void reset(Context c) {
        sp(c).edit().clear().apply();
    }
}
