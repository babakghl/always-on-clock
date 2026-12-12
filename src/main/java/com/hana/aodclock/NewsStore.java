package com.hana.aodclock;

import android.content.Context;
import android.util.Xml;

import org.json.JSONArray;
import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Rolling news tickers (v5.5): top headlines from free RSS feeds.
 * Farsi ticker: BBC Persian or Iran International, rolling left to right.
 * English ticker: BBC, CNN or CBC, rolling right to left.
 * Headlines are cached and refreshed on the same schedule as the weather.
 * Note: CNN's public RSS feeds stopped updating in 2024, so the CNN
 * option shows old headlines until CNN fixes its feeds.
 */
public class NewsStore {

    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor();
    private static final int MAX_TITLES = 10;

    /** Source key -> RSS feed URL. Verified live Dec 11, 2026, except
     * Euronews Persian: parsi.euronews.com would not connect from this
     * machine at all, so its standard /rss address is used unverified. */
    public static String feedUrl(String sourceKey) {
        if (Prefs.NEWS_SRC_BBC_PERSIAN.equals(sourceKey)) {
            return "https://www.bbc.com/persian/index.xml";
        }
        if (Prefs.NEWS_SRC_IRAN_INTL.equals(sourceKey)) {
            return "https://www.iranintl.com/feed";
        }
        if (Prefs.NEWS_SRC_EURONEWS.equals(sourceKey)) {
            return "https://parsi.euronews.com/rss";
        }
        if (Prefs.NEWS_SRC_CNN.equals(sourceKey)) {
            return "http://rss.cnn.com/rss/cnn_latest.rss";
        }
        if (Prefs.NEWS_SRC_CBC.equals(sourceKey)) {
            return "https://www.cbc.ca/webfeed/rss/rss-topstories";
        }
        if (Prefs.NEWS_SRC_ALJAZEERA.equals(sourceKey)) {
            return "https://www.aljazeera.com/xml/rss/all.xml";
        }
        if (Prefs.NEWS_SRC_GUARDIAN.equals(sourceKey)) {
            return "https://www.theguardian.com/world/rss";
        }
        if (Prefs.NEWS_SRC_NYT.equals(sourceKey)) {
            return "https://rss.nytimes.com/services/xml/rss/nyt/HomePage.xml";
        }
        if (Prefs.NEWS_SRC_SKY.equals(sourceKey)) {
            return "https://feeds.skynews.com/feeds/rss/home.xml";
        }
        if (Prefs.NEWS_SRC_NPR.equals(sourceKey)) {
            return "https://feeds.npr.org/1001/rss.xml";
        }
        return "https://feeds.bbci.co.uk/news/rss.xml"; // BBC (default)
    }

    // ---------- cache ----------

    private static String cacheKey(boolean farsi) {
        return farsi ? Prefs.KEY_NEWS_FA_CACHE : Prefs.KEY_NEWS_EN_CACHE;
    }

    private static String cacheAtKey(boolean farsi) {
        return farsi ? Prefs.KEY_NEWS_FA_CACHE_AT : Prefs.KEY_NEWS_EN_CACHE_AT;
    }

    /** Cached headlines, oldest first as the feed listed them. */
    public static List<String> load(Context ctx, boolean farsi) {
        String raw = Prefs.sp(ctx).getString(cacheKey(farsi), null);
        List<String> out = new ArrayList<String>();
        if (raw == null) return out;
        try {
            JSONArray arr = new JSONObject(raw).optJSONArray("titles");
            if (arr == null) return out;
            for (int i = 0; i < arr.length(); i++) {
                String t = arr.optString(i, "").trim();
                if (!t.isEmpty()) out.add(t);
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    /** The single scrolling line: headlines joined with a bullet; a ◆
     * marks where one source's headlines end and the next one's begin.
     * Null if none. */
    public static String tickerText(Context ctx, boolean farsi) {
        List<String> titles = load(ctx, farsi);
        if (titles.isEmpty()) return null;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < titles.size(); i++) {
            if (i > 0) {
                sb.append("◆".equals(titles.get(i)) || "◆".equals(titles.get(i - 1))
                        ? "   " : "   •   ");
            }
            sb.append(titles.get(i));
        }
        return sb.toString();
    }

    public static long cacheTime(Context ctx, boolean farsi) {
        return Prefs.sp(ctx).getLong(cacheAtKey(farsi), 0);
    }

    /** Stale when there is no cache, or older than the weather refresh interval. */
    public static boolean isStale(Context ctx, boolean farsi) {
        long at = cacheTime(ctx, farsi);
        if (at == 0) return true;
        return System.currentTimeMillis() - at > Prefs.wxRefreshMin(ctx) * 60000L;
    }

    // ---------- fetching ----------

    public static void refreshAsync(Context ctx, final boolean farsi, Runnable onDone) {
        final Context app = ctx.getApplicationContext();
        EXEC.execute(() -> {
            refresh(app, farsi);
            if (onDone != null) onDone.run();
        });
    }

    /**
     * Synchronous; call from a background thread only. Fetches every
     * selected source in order and joins their headlines one source
     * after another (v5.7); a source that fails is skipped so the
     * others still show. Returns true on success.
     */
    public static boolean refresh(Context ctx, boolean farsi) {
        try {
            List<String> sources = farsi
                    ? Prefs.newsFaSources(ctx) : Prefs.newsEnSources(ctx);
            if (sources.isEmpty()) return false;
            List<String> titles = new ArrayList<String>();
            for (String source : sources) {
                try {
                    List<String> t = fetchHeadlines(feedUrl(source));
                    if (!t.isEmpty()) {
                        if (!titles.isEmpty()) titles.add("◆");
                        titles.addAll(t);
                    }
                } catch (Exception ignored) {
                    // one source down; the rest still show
                }
            }
            if (titles.isEmpty()) return false;
            JSONObject out = new JSONObject();
            JSONArray arr = new JSONArray();
            for (String t : titles) arr.put(t);
            out.put("titles", arr);
            Prefs.sp(ctx).edit()
                    .putString(cacheKey(farsi), out.toString())
                    .putLong(cacheAtKey(farsi), System.currentTimeMillis())
                    .apply();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** Fetches an RSS feed and returns up to 10 item titles. */
    static List<String> fetchHeadlines(String urlStr) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(10000);
        conn.setRequestProperty("User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
                        + "(KHTML, like Gecko) Chrome/120.0 Safari/537.36");
        conn.setRequestProperty("Accept",
                "application/rss+xml, application/xml, text/xml, */*");
        int code = conn.getResponseCode();
        if (code != 200) throw new Exception("HTTP " + code);
        try {
            return parseTitles(conn.getInputStream());
        } finally {
            conn.disconnect();
        }
    }

    /**
     * Parses RSS item titles from a stream: only <title> elements inside
     * <item> (the channel title is skipped). Whitespace is collapsed.
     * Package-private for testing.
     */
    static List<String> parseTitles(InputStream in) throws Exception {
        List<String> out = new ArrayList<String>();
        XmlPullParser parser = Xml.newPullParser();
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false);
        parser.setInput(new BufferedReader(
                new InputStreamReader(in, StandardCharsets.UTF_8)));
        boolean inItem = false;
        int event = parser.getEventType();
        while (event != XmlPullParser.END_DOCUMENT && out.size() < MAX_TITLES) {
            if (event == XmlPullParser.START_TAG) {
                String name = parser.getName();
                if ("item".equalsIgnoreCase(name)) {
                    inItem = true;
                } else if (inItem && "title".equalsIgnoreCase(name)) {
                    String title = clean(parser.nextText());
                    if (!title.isEmpty()) out.add(title);
                }
            } else if (event == XmlPullParser.END_TAG
                    && "item".equalsIgnoreCase(parser.getName())) {
                inItem = false;
            }
            event = parser.next();
        }
        return out;
    }

    /** Trims and collapses all whitespace (titles often contain newlines). */
    private static String clean(String s) {
        if (s == null) return "";
        return s.replaceAll("\\s+", " ").trim();
    }
}
