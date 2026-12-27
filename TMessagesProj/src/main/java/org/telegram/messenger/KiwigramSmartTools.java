package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.text.TextUtils;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Functional smart utilities for Kiwigram:
 * - Math expression evaluator (+, -, *, /, ^, %, sqrt, sin, cos, pi, parentheses)
 * - Currency converter with live cached USD exchange rates + offline fallbacks
 * - Tracking parameter cleaner for shared/opened URLs
 * - Approximate Telegram account registration date from User ID
 */
public final class KiwigramSmartTools {

    private static final String PREFS = "kiwigram_smart_tools";
    private static final String KEY_RATES_JSON = "rates_json";
    private static final String KEY_RATES_TS = "rates_ts";
    private static final long RATES_TTL_MS = 6L * 60L * 60L * 1000L; // 6 hours

    private static final Map<String, Double> DEFAULT_RATES_USD = new HashMap<>();
    private static final Map<String, String> CURRENCY_ALIASES = new HashMap<>();
    private static final Map<String, String> CURRENCY_SYMBOLS = new HashMap<>();
    private static volatile Map<String, Double> cachedRates;
    private static volatile boolean fetchingRates = false;

    static {
        // Offline fallback rates relative to 1 USD (updated live from open.er-api.com when online)
        DEFAULT_RATES_USD.put("USD", 1.0);
        DEFAULT_RATES_USD.put("EUR", 0.92);
        DEFAULT_RATES_USD.put("RUB", 92.0);
        DEFAULT_RATES_USD.put("UAH", 41.5);
        DEFAULT_RATES_USD.put("KZT", 515.0);
        DEFAULT_RATES_USD.put("BYN", 3.25);
        DEFAULT_RATES_USD.put("GBP", 0.79);
        DEFAULT_RATES_USD.put("TRY", 35.5);
        DEFAULT_RATES_USD.put("CNY", 7.25);
        DEFAULT_RATES_USD.put("JPY", 154.0);
        DEFAULT_RATES_USD.put("PLN", 4.05);
        DEFAULT_RATES_USD.put("AED", 3.67);
        DEFAULT_RATES_USD.put("USDT", 1.0);
        DEFAULT_RATES_USD.put("TON", 0.19);

        String[][] aliases = {
                {"USD", "usd", "$", "долл", "доллар", "долларов", "доллара", "бакс", "баксов", "usdt"},
                {"EUR", "eur", "€", "евро"},
                {"RUB", "rub", "₽", "руб", "рубль", "рублей", "рубля", "р"},
                {"UAH", "uah", "₴", "грн", "гривен", "гривна", "гривны"},
                {"KZT", "kzt", "₸", "тенге", "тг"},
                {"BYN", "byn", "бел", "бр"},
                {"GBP", "gbp", "£", "фунт", "фунтов"},
                {"TRY", "try", "₺", "лир", "лира", "лиры"},
                {"CNY", "cny", "¥", "юань", "юаней", "юаня"},
                {"JPY", "jpy", "иен", "йен", "иена"},
                {"PLN", "pln", "зл", "злотых", "злотый"},
                {"AED", "aed", "дирхам", "дирхамов"},
                {"TON", "ton", "тон"}
        };
        for (String[] row : aliases) {
            for (int i = 1; i < row.length; i++) {
                CURRENCY_ALIASES.put(row[i], row[0]);
            }
        }
        CURRENCY_SYMBOLS.put("USD", "$");
        CURRENCY_SYMBOLS.put("EUR", "€");
        CURRENCY_SYMBOLS.put("RUB", "₽");
        CURRENCY_SYMBOLS.put("UAH", "₴");
        CURRENCY_SYMBOLS.put("KZT", "₸");
        CURRENCY_SYMBOLS.put("BYN", "BYN");
        CURRENCY_SYMBOLS.put("GBP", "£");
        CURRENCY_SYMBOLS.put("TRY", "₺");
        CURRENCY_SYMBOLS.put("CNY", "¥");
        CURRENCY_SYMBOLS.put("JPY", "¥");
        CURRENCY_SYMBOLS.put("PLN", "zł");
        CURRENCY_SYMBOLS.put("AED", "AED");
        CURRENCY_SYMBOLS.put("TON", "TON");
    }

    private KiwigramSmartTools() {}

    public static void prefetchRatesIfNeeded() {
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx == null || fetchingRates) return;
        SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        long lastTs = p.getLong(KEY_RATES_TS, 0L);
        if (cachedRates == null) {
            loadCachedRates(p);
        }
        if (System.currentTimeMillis() - lastTs < RATES_TTL_MS) {
            return;
        }
        fetchingRates = true;
        Utilities.globalQueue.postRunnable(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL("https://open.er-api.com/v6/latest/USD");
                conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);
                conn.setRequestProperty("User-Agent", "Kiwigram");
                if (conn.getResponseCode() == 200) {
                    StringBuilder sb = new StringBuilder();
                    try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"))) {
                        String line;
                        while ((line = br.readLine()) != null) sb.append(line);
                    }
                    JSONObject root = new JSONObject(sb.toString());
                    JSONObject ratesObj = root.optJSONObject("rates");
                    if (ratesObj != null) {
                        Map<String, Double> next = new HashMap<>(DEFAULT_RATES_USD);
                        for (String code : DEFAULT_RATES_USD.keySet()) {
                            double v = ratesObj.optDouble(code, -1);
                            if (v > 0) next.put(code, v);
                        }
                        cachedRates = next;
                        p.edit()
                                .putString(KEY_RATES_JSON, ratesObj.toString())
                                .putLong(KEY_RATES_TS, System.currentTimeMillis())
                                .apply();
                    }
                }
            } catch (Throwable ignored) {
            } finally {
                fetchingRates = false;
                if (conn != null) conn.disconnect();
            }
        });
    }

    private static void loadCachedRates(SharedPreferences p) {
        Map<String, Double> map = new HashMap<>(DEFAULT_RATES_USD);
        String json = p.getString(KEY_RATES_JSON, null);
        if (!TextUtils.isEmpty(json)) {
            try {
                JSONObject ratesObj = new JSONObject(json);
                for (String code : DEFAULT_RATES_USD.keySet()) {
                    double v = ratesObj.optDouble(code, -1);
                    if (v > 0) map.put(code, v);
                }
            } catch (Throwable ignored) {}
        }
        cachedRates = map;
    }

    private static Map<String, Double> getRates() {
        if (cachedRates == null) {
            Context ctx = ApplicationLoader.applicationContext;
            if (ctx != null) {
                loadCachedRates(ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE));
            } else {
                cachedRates = new HashMap<>(DEFAULT_RATES_USD);
            }
        }
        prefetchRatesIfNeeded();
        return cachedRates;
    }

    public static class SmartResult {
        public final String displayLabel; // e.g. "🧮 245 × 18 = 4 410" or "💱 100 $ = 9 200 ₽"
        public final String insertText;   // e.g. "4 410" or "9 200 ₽"
        public final String fullSendText; // e.g. "245 × 18 = 4 410"

        public SmartResult(String displayLabel, String insertText, String fullSendText) {
            this.displayLabel = displayLabel;
            this.insertText = insertText;
            this.fullSendText = fullSendText;
        }
    }

    private static final Pattern CURRENCY_PATTERN = Pattern.compile(
            "^([0-9]+(?:[.,][0-9]+)?)\\s*([a-zA-Zа-яА-ЯёЁ$€₽₴₸£₺¥]+)(?:\\s*(?:в|to|in|->|=>|=)\\s*([a-zA-Zа-яА-ЯёЁ$€₽₴₸£₺¥]+))?$",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
    );

    /**
     * Evaluates a live input string for math or currency conversion.
     * Supports: "=245*18", "245*18=", "=100 usd в rub", "=100$", "5000 руб в $="
     */
    public static SmartResult evaluateSmartInput(String rawInput) {
        if (TextUtils.isEmpty(rawInput)) return null;
        String trimmed = rawInput.trim();
        boolean triggered = trimmed.startsWith("=") || (trimmed.endsWith("=") && trimmed.length() >= 3);
        if (!triggered) return null;

        String expr = trimmed.startsWith("=") ? trimmed.substring(1).trim() : trimmed.substring(0, trimmed.length() - 1).trim();
        if (expr.isEmpty()) return null;

        // 1. Try currency converter first
        SmartResult curr = tryCurrencyConvert(expr);
        if (curr != null) return curr;

        // 2. Try math evaluator
        Double val = evaluateMath(expr);
        if (val != null && !Double.isNaN(val) && !Double.isInfinite(val)) {
            String formatted = formatNumber(val);
            String prettyExpr = expr.replace('*', '×').replace('/', '÷');
            return new SmartResult(
                    "🧮 " + prettyExpr + " = " + formatted,
                    formatted,
                    prettyExpr + " = " + formatted
            );
        }
        return null;
    }

    private static SmartResult tryCurrencyConvert(String expr) {
        Matcher m = CURRENCY_PATTERN.matcher(expr.trim());
        if (!m.matches()) return null;
        String amountStr = m.group(1).replace(',', '.');
        String fromRaw = m.group(2).toLowerCase(Locale.ROOT);
        String toRaw = m.group(3) != null ? m.group(3).toLowerCase(Locale.ROOT) : null;

        String fromCode = CURRENCY_ALIASES.get(fromRaw);
        if (fromCode == null) return null;

        String toCode;
        if (toRaw != null) {
            toCode = CURRENCY_ALIASES.get(toRaw);
            if (toCode == null) return null;
        } else {
            toCode = "RUB".equals(fromCode) ? "USD" : "RUB";
        }
        if (fromCode.equals(toCode)) return null;

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            return null;
        }

        Map<String, Double> rates = getRates();
        Double rFrom = rates.get(fromCode);
        Double rTo = rates.get(toCode);
        if (rFrom == null || rTo == null || rFrom <= 0) return null;

        double converted = (amount / rFrom) * rTo;
        String fromSym = CURRENCY_SYMBOLS.getOrDefault(fromCode, fromCode);
        String toSym = CURRENCY_SYMBOLS.getOrDefault(toCode, toCode);
        String amtFmt = formatNumber(amount);
        String resFmt = formatNumber(converted);
        return new SmartResult(
                "💱 " + amtFmt + " " + fromSym + " ≈ " + resFmt + " " + toSym,
                resFmt + " " + toSym,
                amtFmt + " " + fromSym + " ≈ " + resFmt + " " + toSym
        );
    }

    public static String formatNumber(double v) {
        DecimalFormatSymbols sym = new DecimalFormatSymbols(Locale.US);
        sym.setGroupingSeparator(' ');
        if (Math.abs(v - Math.rint(v)) < 1e-9 && Math.abs(v) < 1e15) {
            DecimalFormat df = new DecimalFormat("#,##0", sym);
            return df.format(Math.rint(v));
        }
        DecimalFormat df = new DecimalFormat("#,##0.####", sym);
        return df.format(v);
    }

    /** Clean recursive-descent math expression parser (no external deps). */
    public static Double evaluateMath(String raw) {
        if (TextUtils.isEmpty(raw)) return null;
        String s = raw.replace('×', '*')
                .replace('÷', '/')
                .replace(',', '.')
                .replace(" ", "");
        // Must contain at least one digit and one operator/function so plain numbers don't trigger
        boolean hasOp = false, hasDigit = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isDigit(c)) hasDigit = true;
            if ("+-*/^%()".indexOf(c) >= 0) hasOp = true;
        }
        if (!hasDigit || !hasOp) return null;
        try {
            MathParser parser = new MathParser(s);
            double res = parser.parseExpression();
            if (parser.pos != s.length()) return null;
            return res;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static final class MathParser {
        private final String s;
        int pos = 0;

        MathParser(String s) {
            this.s = s;
        }

        private int peek() {
            return pos < s.length() ? s.charAt(pos) : -1;
        }

        private boolean eat(int ch) {
            if (peek() == ch) {
                pos++;
                return true;
            }
            return false;
        }

        double parseExpression() {
            double x = parseTerm();
            while (true) {
                if (eat('+')) x += parseTerm();
                else if (eat('-')) x -= parseTerm();
                else return x;
            }
        }

        private double parseTerm() {
            double x = parseFactor();
            while (true) {
                if (eat('*')) x *= parseFactor();
                else if (eat('/')) {
                    double d = parseFactor();
                    if (d == 0) throw new ArithmeticException("div0");
                    x /= d;
                } else if (eat('%')) {
                    double d = parseFactor();
                    if (d == 0) throw new ArithmeticException("mod0");
                    x %= d;
                } else return x;
            }
        }

        private double parseFactor() {
            if (eat('+')) return parseFactor();
            if (eat('-')) return -parseFactor();
            double x;
            int startPos = pos;
            if (eat('(')) {
                x = parseExpression();
                if (!eat(')')) throw new IllegalArgumentException("Missing )");
            } else if ((peek() >= '0' && peek() <= '9') || peek() == '.') {
                while ((peek() >= '0' && peek() <= '9') || peek() == '.') pos++;
                x = Double.parseDouble(s.substring(startPos, pos));
            } else if (Character.isLetter(peek())) {
                while (peek() != -1 && Character.isLetter(peek())) pos++;
                String func = s.substring(startPos, pos).toLowerCase(Locale.ROOT);
                if ("pi".equals(func)) {
                    x = Math.PI;
                } else if ("e".equals(func)) {
                    x = Math.E;
                } else {
                    double arg = parseFactor();
                    switch (func) {
                        case "sqrt": x = Math.sqrt(arg); break;
                        case "abs": x = Math.abs(arg); break;
                        case "sin": x = Math.sin(Math.toRadians(arg)); break;
                        case "cos": x = Math.cos(Math.toRadians(arg)); break;
                        case "tan": x = Math.tan(Math.toRadians(arg)); break;
                        case "ln": x = Math.log(arg); break;
                        case "log": x = Math.log10(arg); break;
                        default: throw new IllegalArgumentException("Unknown func: " + func);
                    }
                }
            } else {
                throw new IllegalArgumentException("Unexpected char");
            }
            if (eat('^')) x = Math.pow(x, parseFactor());
            return x;
        }
    }

    // ==================== LINK TRACKER CLEANER ====================

    private static final Set<String> TRACKER_PARAMS = new HashSet<>(Arrays.asList(
            "si", "igshid", "igsh", "fbclid", "gclid", "dclid", "yclid", "ysclid",
            "mc_cid", "mc_eid", "ref_src", "ref_url", "feature", "pp", "mibextid",
            "_branch_match_id", "_branch_referrer", "spm", "scm", "share_id",
            "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content",
            "utm_id", "utm_reader", "utm_name", "is_from_webapp", "sender_device"
    ));

    private static final Pattern URL_PATTERN = Pattern.compile("https?://[^\\s<>\"']+");

    public static String cleanLinkTrackersInText(String text) {
        if (TextUtils.isEmpty(text) || !text.contains("?")) return text;
        Matcher m = URL_PATTERN.matcher(text);
        StringBuffer sb = new StringBuffer();
        boolean changed = false;
        while (m.find()) {
            String orig = m.group();
            String cleaned = cleanSingleUrl(orig);
            if (!orig.equals(cleaned)) {
                changed = true;
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(cleaned));
        }
        if (!changed) return text;
        m.appendTail(sb);
        return sb.toString();
    }

    public static String cleanSingleUrl(String url) {
        if (TextUtils.isEmpty(url) || !url.contains("?")) return url;
        try {
            Uri uri = Uri.parse(url);
            Set<String> names = uri.getQueryParameterNames();
            if (names == null || names.isEmpty()) return url;
            boolean anyRemoved = false;
            Uri.Builder b = uri.buildUpon().clearQuery();
            for (String name : names) {
                String low = name.toLowerCase(Locale.ROOT);
                if (low.startsWith("utm_") || TRACKER_PARAMS.contains(low)) {
                    anyRemoved = true;
                    continue;
                }
                for (String val : uri.getQueryParameters(name)) {
                    b.appendQueryParameter(name, val);
                }
            }
            return anyRemoved ? b.build().toString() : url;
        } catch (Throwable ignored) {
            return url;
        }
    }

    // ==================== APPROXIMATE REGISTRATION DATE ====================

    private static final long[][] ID_DATES = {
            {1000000L, 1383264000L},      // Nov 2013
            {2768409L, 1383264000L},      // Nov 2013
            {7679610L, 1388534400L},      // Jan 2014
            {11538514L, 1391212800L},     // Feb 2014
            {15835244L, 1393632000L},     // Mar 2014
            {23646077L, 1398902400L},     // May 2014
            {38015510L, 1409529600L},     // Sep 2014
            {55000000L, 1420070400L},     // Jan 2015
            {90000000L, 1435708800L},     // Jul 2015
            {145000000L, 1451606400L},    // Jan 2016
            {220000000L, 1467331200L},    // Jul 2016
            {310000000L, 1483228800L},    // Jan 2017
            {420000000L, 1501545600L},    // Aug 2017
            {520000000L, 1514764800L},    // Jan 2018
            {680000000L, 1538352000L},    // Oct 2018
            {790000000L, 1546300800L},    // Jan 2019
            {950000000L, 1569888000L},    // Oct 2019
            {1080000000L, 1577836800L},   // Jan 2020
            {1380000000L, 1598918400L},   // Sep 2020
            {1620000000L, 1609459200L},   // Jan 2021
            {1950000000L, 1627776000L},   // Aug 2021
            {5050000000L, 1640995200L},   // Jan 2022
            {5650000000L, 1661990400L},   // Sep 2022
            {5950000000L, 1672531200L},   // Jan 2023
            {6550000000L, 1693526400L},   // Sep 2023
            {6950000000L, 1704067200L},   // Jan 2024
            {7550000000L, 1725148800L},   // Sep 2024
            {7900000000L, 1735689600L},   // Jan 2025
            {8400000000L, 1767225600L}    // Jan 2026
    };

    private static final String[] MONTHS_RU = {
            "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
            "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
    };

    public static String estimateRegistrationDate(long userId) {
        if (userId <= 0) return "";
        if (userId < ID_DATES[0][0]) return "раньше 11.2013";
        long lastId = ID_DATES[ID_DATES.length - 1][0];
        if (userId >= lastId) return "после 01.2026";
        for (int i = 1; i < ID_DATES.length; i++) {
            if (userId <= ID_DATES[i][0]) {
                long id0 = ID_DATES[i - 1][0], t0 = ID_DATES[i - 1][1];
                long id1 = ID_DATES[i][0], t1 = ID_DATES[i][1];
                double frac = (double) (userId - id0) / Math.max(1L, id1 - id0);
                long estSec = t0 + Math.round(frac * (t1 - t0));
                java.util.Calendar cal = java.util.Calendar.getInstance();
                cal.setTimeInMillis(estSec * 1000L);
                int m = Math.max(0, Math.min(11, cal.get(java.util.Calendar.MONTH)));
                int y = cal.get(java.util.Calendar.YEAR);
                return "~" + MONTHS_RU[m] + " " + y;
            }
        }
        return "";
    }
}
