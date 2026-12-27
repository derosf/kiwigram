package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.text.TextUtils;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;

import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * KiwiScript (.kiwi) — ultra-simple HTML-like declarative plugin engine.
 * Safe and sandboxed (no arbitrary code execution).
 *
 * Example:
 * <plugin name="Komet OLED" author="@derosf" version="1.0">
 *   <amoled enabled="true" />
 *   <accent color="#F4A7B9" />
 *   <bubble out="#3D1F28" in="#161616" text-out="#FFFFFF" text-in="#FFFFFF" />
 *   <tail hidden="true" />
 *   <toast text="Плагин применён!" />
 * </plugin>
 */
public class KiwigramPluginEngine {

    private static final String PREFS_NAME = "kiwigram_plugins_prefs";
    private static final String KEY_PLUGINS = "plugins_json";

    public static class KiwiPlugin {
        public String id;
        public String name;
        public String author;
        public String version;
        public String source;
        public boolean enabled;
    }

    private static final Pattern TAG_PATTERN = Pattern.compile("<(\\w+)([^>]*)/?>");
    private static final Pattern ATTR_PATTERN = Pattern.compile("([a-zA-Z0-9_-]+)\\s*=\\s*\"([^\"]*)\"");

    private static SharedPreferences getPrefs() {
        Context ctx = ApplicationLoader.applicationContext;
        return ctx != null ? ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) : null;
    }

    public static ArrayList<KiwiPlugin> loadPlugins() {
        ArrayList<KiwiPlugin> list = new ArrayList<>();
        SharedPreferences prefs = getPrefs();
        if (prefs == null) return list;
        String raw = prefs.getString(KEY_PLUGINS, null);
        if (raw == null) {
            return list;
        }
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                KiwiPlugin p = new KiwiPlugin();
                p.id = o.optString("id", String.valueOf(i));
                p.name = o.optString("name", "Плагин");
                p.author = o.optString("author", "неизвестно");
                p.version = o.optString("version", "1.0");
                p.source = o.optString("source", "");
                p.enabled = o.optBoolean("enabled", false);
                list.add(p);
            }
        } catch (Exception ignored) {}
        return list;
    }

    public static void savePlugins(ArrayList<KiwiPlugin> list) {
        SharedPreferences prefs = getPrefs();
        if (prefs == null) return;
        JSONArray arr = new JSONArray();
        try {
            for (KiwiPlugin p : list) {
                JSONObject o = new JSONObject();
                o.put("id", p.id);
                o.put("name", p.name);
                o.put("author", p.author);
                o.put("version", p.version);
                o.put("source", p.source);
                o.put("enabled", p.enabled);
                arr.put(o);
            }
            prefs.edit().putString(KEY_PLUGINS, arr.toString()).apply();
        } catch (Exception ignored) {}
    }

    public static KiwiPlugin parseMetadata(String source) {
        KiwiPlugin p = new KiwiPlugin();
        p.id = String.valueOf(System.currentTimeMillis());
        p.name = "Мой плагин";
        p.author = "@derosf";
        p.version = "1.0";
        p.source = source != null ? source.trim() : "";
        p.enabled = false;

        Matcher m = TAG_PATTERN.matcher(p.source);
        while (m.find()) {
            String tag = m.group(1).toLowerCase();
            if ("plugin".equals(tag)) {
                String attrs = m.group(2);
                Matcher am = ATTR_PATTERN.matcher(attrs);
                while (am.find()) {
                    String k = am.group(1).toLowerCase();
                    String v = am.group(2);
                    if ("name".equals(k) && !TextUtils.isEmpty(v)) p.name = v;
                    else if ("author".equals(k) && !TextUtils.isEmpty(v)) p.author = v;
                    else if ("version".equals(k) && !TextUtils.isEmpty(v)) p.version = v;
                }
                break;
            }
        }
        return p;
    }

    public static void applyPlugin(Context context, KiwiPlugin plugin) {
        if (plugin == null || TextUtils.isEmpty(plugin.source)) return;
        Matcher m = TAG_PATTERN.matcher(plugin.source);
        String toastMsg = null;
        while (m.find()) {
            String tag = m.group(1).toLowerCase();
            String attrs = m.group(2);
            Matcher am = ATTR_PATTERN.matcher(attrs);
            while (am.find()) {
                String k = am.group(1).toLowerCase();
                String v = am.group(2).trim();
                try {
                    if ("accent".equals(tag) && "color".equals(k)) {
                        KiwigramThemeConfig.setAccentColor(Color.parseColor(v));
                    } else if ("amoled".equals(tag) && "enabled".equals(k)) {
                        KiwigramThemeConfig.setAmoledDark("true".equalsIgnoreCase(v));
                    } else if ("wallpaper".equals(tag) && "enabled".equals(k)) {
                        KiwigramThemeConfig.setUseWallpaperColors("true".equalsIgnoreCase(v));
                    } else if ("tail".equals(tag) && "hidden".equals(k)) {
                        KiwigramThemeConfig.setHideMessageTail("true".equalsIgnoreCase(v));
                    } else if ("bubble".equals(tag)) {
                        if ("out".equals(k)) KiwigramThemeConfig.setOutBubbleColor(Color.parseColor(v));
                        else if ("out-grad".equals(k)) KiwigramThemeConfig.setOutBubbleGradientColor(Color.parseColor(v));
                        else if ("in".equals(k)) KiwigramThemeConfig.setInBubbleColor(Color.parseColor(v));
                        else if ("text-out".equals(k) || "text".equals(k)) KiwigramThemeConfig.setOutTextColor(Color.parseColor(v));
                        else if ("text-in".equals(k)) KiwigramThemeConfig.setInTextColor(Color.parseColor(v));
                        else if ("radius".equals(k)) KiwigramThemeConfig.setMessageBubbleRadiusDp(Integer.parseInt(v));
                    } else if ("monet".equals(tag)) {
                        if ("style".equals(k)) KiwigramThemeConfig.setMonetPaletteStyle(Integer.parseInt(v));
                        else if ("tint".equals(k)) KiwigramThemeConfig.setMonetTintStrength(Integer.parseInt(v));
                        else if ("contrast".equals(k)) KiwigramThemeConfig.setMonetContrastLevel(Integer.parseInt(v));
                    } else if ("ui".equals(tag)) {
                        if ("radius".equals(k)) KiwigramFeaturesConfig.setGlobalCornerRadiusDp(Integer.parseInt(v));
                        else if ("chat-list".equals(k)) KiwigramThemeConfig.setChatListStyle(Integer.parseInt(v));
                        else if ("badge".equals(k)) KiwigramThemeConfig.setUnreadBadgeStyle(Integer.parseInt(v));
                        else if ("blur".equals(k)) KiwigramThemeConfig.setBlurMode(Integer.parseInt(v));
                        else if ("bar-m3".equals(k)) KiwigramThemeConfig.setBottomBarMaterialYou("true".equalsIgnoreCase(v));
                        else if ("bar-alpha".equals(k)) KiwigramThemeConfig.setBottomBarTransparency(Integer.parseInt(v));
                        else if ("bar-radius".equals(k)) KiwigramThemeConfig.setBottomBarRadiusDp(Integer.parseInt(v));
                    } else if ("header".equals(tag) && "title".equals(k)) {
                        KiwigramThemeConfig.setCustomChatHeaderTitle(v);
                    } else if ("weather".equals(tag)) {
                        if ("mode".equals(k)) KiwigramFeaturesConfig.setWeatherEffect(Integer.parseInt(v));
                        else if ("intensity".equals(k)) KiwigramThemeConfig.setWeatherIntensity(Integer.parseInt(v));
                    } else if ("pixel".equals(tag)) {
                        if ("expressive".equals(k)) KiwigramThemeConfig.setPixelExpressiveUi("true".equalsIgnoreCase(v));
                        else if ("glance".equals(k)) KiwigramThemeConfig.setPixelAtAGlance("true".equalsIgnoreCase(v));
                        else if ("fab".equals(k)) KiwigramThemeConfig.setPixelExtendedFab("true".equalsIgnoreCase(v));
                        else if ("bubbles".equals(k)) KiwigramThemeConfig.setPixelExpressiveBubbles("true".equalsIgnoreCase(v));
                        else if ("header-blur".equals(k)) KiwigramThemeConfig.setHeaderBlurMode(Integer.parseInt(v));
                    } else if ("chatwp".equals(tag)) {
                        if ("style".equals(k)) KiwigramThemeConfig.setChatWallpaperStyle(Integer.parseInt(v));
                        else if ("my".equals(k)) KiwigramThemeConfig.setMaterialYouMessages("true".equalsIgnoreCase(v));
                    } else if ("toast".equals(tag) && "text".equals(k)) {
                        toastMsg = v;
                    }
                } catch (Exception ignored) {}
            }
        }
        if (context != null && !TextUtils.isEmpty(toastMsg)) {
            Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show();
        }
    }

    public static final String TEMPLATE_KOMET =
            "<plugin name=\"Komet OLED\" author=\"@derosf\" version=\"1.0\">\n" +
            "  <amoled enabled=\"true\" />\n" +
            "  <accent color=\"#F4A7B9\" />\n" +
            "  <bubble out=\"#3B2028\" in=\"#161616\" text-out=\"#FFFFFF\" text-in=\"#FFFFFF\" />\n" +
            "  <tail hidden=\"true\" />\n" +
            "  <toast text=\"Komet OLED активирован!\" />\n" +
            "</plugin>";

    public static final String TEMPLATE_KIWI =
            "<plugin name=\"Киви Лайм\" author=\"@derosf\" version=\"1.0\">\n" +
            "  <amoled enabled=\"true\" />\n" +
            "  <accent color=\"#76D637\" />\n" +
            "  <bubble out=\"#1B3311\" in=\"#141414\" text-out=\"#FFFFFF\" text-in=\"#FFFFFF\" />\n" +
            "  <tail hidden=\"true\" />\n" +
            "  <toast text=\"Киви Лайм применён!\" />\n" +
            "</plugin>";

    public static final String DOCS =
            "Язык плагинов KiwiScript (.kiwi) похож на простой HTML:\n\n" +
            "<plugin name=\"Имя\" author=\"@ник\" version=\"1.0\">\n" +
            "  <amoled enabled=\"true\" />\n" +
            "  <wallpaper enabled=\"false\" />\n" +
            "  <accent color=\"#76D637\" />\n" +
            "  <bubble out=\"#1B3311\" in=\"#141414\"\n" +
            "          text-out=\"#FFFFFF\" text-in=\"#FFFFFF\" />\n" +
            "  <tail hidden=\"true\" />\n" +
            "  <toast text=\"Готово!\" />\n" +
            "</plugin>\n\n" +
            "Плагины безопасны: они только меняют оформление Kiwigram и не имеют доступа к вашим сообщениям.";
}
