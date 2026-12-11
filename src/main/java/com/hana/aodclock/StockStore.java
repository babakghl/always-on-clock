package com.hana.aodclock;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Major-stocks trends (v5.4): today's move + a 1-day sparkline per
 * symbol, from the free Yahoo Finance chart API (no key). The phone
 * fetches it; a failed symbol is skipped, never fails the whole block.
 */
public class StockStore {

    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor();

    /** One symbol's trend: today's price, change and intraday closes. */
    public static class Quote {
        public String symbol;    // e.g. "^GSPC" or "AAPL"
        public String display;   // "S&P 500" for indices, else the symbol
        public double price;
        public double prevClose;
        public double changePct;
        public double[] closes = new double[0]; // 1D closes, downsampled
    }

    /** Short label for the well-known indices; anything else shows as-is. */
    public static String displayName(String symbol) {
        if ("^GSPC".equals(symbol)) return "S&P 500";
        if ("^IXIC".equals(symbol)) return "Nasdaq";
        if ("^DJI".equals(symbol)) return "Dow";
        if ("^GSPTSE".equals(symbol)) return "TSX";
        if ("^FTSE".equals(symbol)) return "FTSE 100";
        return symbol;
    }

    // ---------- cache ----------

    public static Quote[] load(Context ctx) {
        String raw = Prefs.sp(ctx).getString(Prefs.KEY_STOCK_CACHE, null);
        if (raw == null) return new Quote[0];
        try {
            JSONObject o = new JSONObject(raw);
            JSONArray arr = o.optJSONArray("quotes");
            if (arr == null) return new Quote[0];
            List<Quote> out = new ArrayList<Quote>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject q = arr.optJSONObject(i);
                if (q == null) continue;
                Quote quote = new Quote();
                quote.symbol = q.optString("sym", "");
                quote.display = displayName(quote.symbol);
                quote.price = q.optDouble("price", 0);
                quote.prevClose = q.optDouble("prev", 0);
                quote.changePct = q.optDouble("pct", 0);
                JSONArray closes = q.optJSONArray("closes");
                if (closes != null) {
                    quote.closes = new double[closes.length()];
                    for (int k = 0; k < closes.length(); k++) {
                        quote.closes[k] = closes.optDouble(k, 0);
                    }
                }
                out.add(quote);
            }
            return out.toArray(new Quote[0]);
        } catch (Exception e) {
            return new Quote[0];
        }
    }

    public static long cacheTime(Context ctx) {
        return Prefs.sp(ctx).getLong(Prefs.KEY_STOCK_CACHE_AT, 0);
    }

    /** Stale when there is no cache, or older than the weather refresh interval. */
    public static boolean isStale(Context ctx) {
        long at = cacheTime(ctx);
        if (at == 0) return true;
        return System.currentTimeMillis() - at > Prefs.wxRefreshMin(ctx) * 60000L;
    }

    // ---------- fetching ----------

    public static void refreshAsync(Context ctx, Runnable onDone) {
        final Context app = ctx.getApplicationContext();
        EXEC.execute(() -> {
            refresh(app);
            if (onDone != null) onDone.run();
        });
    }

    /** Synchronous; call from a background thread only. Returns true on success. */
    public static boolean refresh(Context ctx) {
        try {
            List<String> symbols = Prefs.stockSymbols(ctx);
            JSONArray arr = new JSONArray();
            for (String sym : symbols) {
                try {
                    String body = httpGet("https://query1.finance.yahoo.com/v8/finance/chart/"
                            + URLEncoder.encode(sym, "UTF-8")
                            + "?range=1d&interval=5m&includePrePost=true");
                    Quote q = parseQuote(sym, body);
                    if (q == null) continue;
                    JSONObject o = new JSONObject();
                    o.put("sym", q.symbol);
                    o.put("price", q.price);
                    o.put("prev", q.prevClose);
                    o.put("pct", q.changePct);
                    JSONArray closes = new JSONArray();
                    for (double c : q.closes) closes.put(c);
                    o.put("closes", closes);
                    arr.put(o);
                } catch (Exception ignored) {
                    // one bad symbol never fails the whole block
                }
            }
            if (arr.length() == 0) return false;
            JSONObject out = new JSONObject();
            out.put("quotes", arr);
            Prefs.sp(ctx).edit()
                    .putString(Prefs.KEY_STOCK_CACHE, out.toString())
                    .putLong(Prefs.KEY_STOCK_CACHE_AT, System.currentTimeMillis())
                    .apply();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Parses one Yahoo chart response into a Quote, or null when it has no
     * usable data. Package-private for desktop testing.
     */
    static Quote parseQuote(String symbol, String body) {
        if (body == null) return null;
        try {
            JSONArray results = new JSONObject(body).optJSONObject("chart")
                    .optJSONArray("result");
            if (results == null || results.length() == 0) return null;
            JSONObject res = results.optJSONObject(0);
            JSONObject meta = res.optJSONObject("meta");
            if (meta == null || meta.isNull("regularMarketPrice")) return null;
            Quote q = new Quote();
            q.symbol = symbol;
            q.display = displayName(symbol);
            q.price = meta.optDouble("regularMarketPrice", 0);
            q.prevClose = meta.optDouble("chartPreviousClose", 0);
            if (!meta.isNull("regularMarketChangePercent")) {
                q.changePct = meta.optDouble("regularMarketChangePercent", 0);
            } else if (q.prevClose != 0) {
                q.changePct = (q.price - q.prevClose) / q.prevClose * 100;
            }
            JSONObject indicators = res.optJSONObject("indicators");
            JSONArray quotes = indicators == null ? null : indicators.optJSONArray("quote");
            JSONObject quote = (quotes == null || quotes.length() == 0)
                    ? null : quotes.optJSONObject(0);
            JSONArray closes = quote == null ? null : quote.optJSONArray("close");
            List<Double> pts = new ArrayList<Double>();
            if (closes != null) {
                for (int i = 0; i < closes.length(); i++) {
                    if (!closes.isNull(i)) pts.add(closes.optDouble(i));
                }
            }
            // Downsample to at most 48 points: sparklines don't need more.
            int n = pts.size();
            int step = n > 48 ? (int) Math.ceil(n / 48.0) : 1;
            List<Double> sampled = new ArrayList<Double>();
            for (int i = 0; i < n; i += step) sampled.add(pts.get(i));
            if (n > 0 && (n - 1) % step != 0) sampled.add(pts.get(n - 1));
            q.closes = new double[sampled.size()];
            for (int i = 0; i < sampled.size(); i++) q.closes[i] = sampled.get(i);
            return q;
        } catch (Exception e) {
            return null;
        }
    }

    private static String httpGet(String urlStr) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(10000);
        conn.setRequestProperty("User-Agent", "AlwaysOnClock/2.0 (Android)");
        int code = conn.getResponseCode();
        if (code != 200) throw new Exception("HTTP " + code);
        BufferedReader reader = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) sb.append(line);
        reader.close();
        conn.disconnect();
        return sb.toString();
    }
}
