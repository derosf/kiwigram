package org.telegram.messenger;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Local visual collectible NFT gifts for Kiwigram profiles.
 * Purely client-side visual customization (zero fake Telegram Stars/TON server calls).
 */
public final class KiwigramVisualGifts {

    private static final String PREFS_NAME = "kiwigram_visual_gifts_prefs";
    private static final String KEY_ORBIT_ENABLED = "orbit_enabled_";
    private static final String KEY_ITEMS = "nft_items_";

    public static final class NftModel {
        public final String id;
        public final String title;
        public final String emoji;
        public final String rarityLabel;
        public final String rarityPercent;
        public final int defaultBackdrop;

        public NftModel(String id, String title, String emoji, String rarityLabel, String rarityPercent, int defaultBackdrop) {
            this.id = id;
            this.title = title;
            this.emoji = emoji;
            this.rarityLabel = rarityLabel;
            this.rarityPercent = rarityPercent;
            this.defaultBackdrop = defaultBackdrop;
        }
    }

    public static final class Backdrop {
        public final String name;
        public final int centerColor;
        public final int edgeColor;
        public final int accentColor;

        public Backdrop(String name, int centerColor, int edgeColor, int accentColor) {
            this.name = name;
            this.centerColor = centerColor;
            this.edgeColor = edgeColor;
            this.accentColor = accentColor;
        }
    }

    public static final class EquippedNft {
        public final String uid;
        public final String modelId;
        public final int number;
        public final int backdropIndex;
        public final boolean pinnedToAvatar;

        public EquippedNft(String uid, String modelId, int number, int backdropIndex, boolean pinnedToAvatar) {
            this.uid = uid;
            this.modelId = modelId;
            this.number = Math.max(1, number);
            this.backdropIndex = Math.max(0, Math.min(backdropIndex, BACKDROPS.length - 1));
            this.pinnedToAvatar = pinnedToAvatar;
        }

        public NftModel getModel() {
            return findModel(modelId);
        }

        public Backdrop getBackdrop() {
            return BACKDROPS[Math.max(0, Math.min(backdropIndex, BACKDROPS.length - 1))];
        }
    }

    public static final Backdrop[] BACKDROPS = new Backdrop[]{
            new Backdrop("Неон-Киви", 0xFF2ECC71, 0xFF0E4D2D, 0xFF7DFF9B),
            new Backdrop("Обсидиан", 0xFF3E4554, 0xFF141821, 0xFF9EB3D6),
            new Backdrop("Космос", 0xFF6A4CFF, 0xFF1B1247, 0xFFB8A6FF),
            new Backdrop("Золото", 0xFFE6A825, 0xFF5A3706, 0xFFFFE07D),
            new Backdrop("Рубин", 0xFFE53E6B, 0xFF4F0E26, 0xFFFF9BB7),
            new Backdrop("Океан", 0xFF1E9BF0, 0xFF0A335C, 0xFF7FD4FF),
            new Backdrop("Изумруд", 0xFF16A085, 0xFF093B31, 0xFF76F7D4),
            new Backdrop("Закат", 0xFFFF6B4A, 0xFF5B1B2E, 0xFFFFB79B)
    };

    public static final NftModel[] MODELS = new NftModel[]{
            new NftModel("plush_pepe", "Plush Pepe", "🐸", "Мифический", "0.5%", 6),
            new NftModel("durov_cap", "Durov's Cap", "🧢", "Мифический", "0.8%", 1),
            new NftModel("kiwi_diamond", "Kiwi Diamond", "🥝", "Мифический", "0.1%", 0),
            new NftModel("golden_crown", "Golden Crown", "👑", "Легендарный", "1.5%", 3),
            new NftModel("astral_shard", "Astral Shard", "🔮", "Легендарный", "1.2%", 2),
            new NftModel("cyber_skull", "Cyber Skull", "💀", "Легендарный", "2.0%", 1),
            new NftModel("crystal_heart", "Crystal Heart", "💎", "Эпический", "2.5%", 5),
            new NftModel("pixel_dragon", "Pixel Dragon", "🐉", "Эпический", "2.2%", 4),
            new NftModel("swiss_chrono", "Swiss Chrono", "⌚", "Эпический", "3.0%", 1),
            new NftModel("emerald_lotus", "Emerald Lotus", "🪷", "Редкий", "4.0%", 4),
            new NftModel("signet_ring", "Signet Ring", "💍", "Редкий", "4.5%", 3),
            new NftModel("heroic_medal", "Heroic Medal", "🏅", "Редкий", "5.0%", 7)
    };

    private static final Paint orbFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint orbRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint orbHighlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint emojiPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private static final RectF tmpRect = new RectF();

    static {
        orbRimPaint.setStyle(Paint.Style.STROKE);
        emojiPaint.setTextAlign(Paint.Align.CENTER);
    }

    private KiwigramVisualGifts() {}

    private static SharedPreferences getPrefs() {
        Context ctx = ApplicationLoader.applicationContext;
        return ctx != null ? ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) : null;
    }

    public static NftModel findModel(String id) {
        if (!TextUtils.isEmpty(id)) {
            for (NftModel m : MODELS) {
                if (m.id.equals(id)) return m;
            }
        }
        return MODELS[0];
    }

    public static boolean isOrbitEnabled(int account) {
        SharedPreferences p = getPrefs();
        return p == null || p.getBoolean(KEY_ORBIT_ENABLED + account, true);
    }

    public static void setOrbitEnabled(int account, boolean enabled) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_ORBIT_ENABLED + account, enabled).apply();
        }
    }

    public static List<EquippedNft> getEquipped(int account) {
        List<EquippedNft> list = new ArrayList<>();
        SharedPreferences p = getPrefs();
        if (p == null) return list;
        String raw = p.getString(KEY_ITEMS + account, null);
        if (TextUtils.isEmpty(raw)) return list;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String uid = o.optString("uid", "nft_" + i);
                String modelId = o.optString("m", MODELS[0].id);
                int number = o.optInt("n", 1);
                int bg = o.optInt("b", 0);
                boolean pin = o.optBoolean("p", true);
                list.add(new EquippedNft(uid, modelId, number, bg, pin));
            }
        } catch (Throwable ignore) {}
        return list;
    }

    public static List<EquippedNft> getOrbitPinned(int account) {
        List<EquippedNft> all = getEquipped(account);
        List<EquippedNft> pinned = new ArrayList<>();
        for (EquippedNft n : all) {
            if (n.pinnedToAvatar) {
                pinned.add(n);
                if (pinned.size() >= 6) break;
            }
        }
        return pinned;
    }

    private static void saveAll(int account, List<EquippedNft> list) {
        SharedPreferences p = getPrefs();
        if (p == null) return;
        JSONArray arr = new JSONArray();
        for (EquippedNft n : list) {
            try {
                JSONObject o = new JSONObject();
                o.put("uid", n.uid);
                o.put("m", n.modelId);
                o.put("n", n.number);
                o.put("b", n.backdropIndex);
                o.put("p", n.pinnedToAvatar);
                arr.put(o);
            } catch (Throwable ignore) {}
        }
        p.edit().putString(KEY_ITEMS + account, arr.toString()).apply();
    }

    public static void addOrUpdate(int account, EquippedNft item) {
        if (item == null) return;
        List<EquippedNft> list = getEquipped(account);
        boolean replaced = false;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).uid.equals(item.uid)) {
                list.set(i, item);
                replaced = true;
                break;
            }
        }
        if (!replaced) {
            list.add(0, item);
            while (list.size() > 18) {
                list.remove(list.size() - 1);
            }
        }
        saveAll(account, list);
    }

    public static void remove(int account, String uid) {
        List<EquippedNft> list = getEquipped(account);
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).uid.equals(uid)) {
                list.remove(i);
                break;
            }
        }
        saveAll(account, list);
    }

    public static void clearAll(int account) {
        saveAll(account, new ArrayList<>());
    }

    public static void applyStarterPack(int account) {
        List<EquippedNft> pack = new ArrayList<>();
        pack.add(new EquippedNft("pack_1", "plush_pepe", 7, 6, true));
        pack.add(new EquippedNft("pack_2", "durov_cap", 1, 1, true));
        pack.add(new EquippedNft("pack_3", "kiwi_diamond", 1337, 0, true));
        pack.add(new EquippedNft("pack_4", "golden_crown", 777, 3, true));
        pack.add(new EquippedNft("pack_5", "astral_shard", 42, 2, true));
        pack.add(new EquippedNft("pack_6", "crystal_heart", 99, 5, true));
        saveAll(account, pack);
        setOrbitEnabled(account, true);
    }

    /**
     * Draws up to 6 glowing glass-orb collectible NFT gifts orbiting smoothly around the profile avatar.
     */
    public static boolean drawAvatarOrbitNfts(Canvas canvas, int account, float cx, float cy, float avatarRadius, float alpha, View hostView) {
        if (canvas == null || alpha <= 0.02f || !isOrbitEnabled(account)) {
            return false;
        }
        List<EquippedNft> pinned = getOrbitPinned(account);
        if (pinned.isEmpty()) {
            return false;
        }
        // 6 well-balanced positions around avatar (3 left, 3 right), matching Telegram collectible orbits
        final float[][] offsets = new float[][]{
                {-1.55f, -0.58f, 1.00f},
                { 1.55f, -0.58f, 1.00f},
                {-1.82f,  0.16f, 0.92f},
                { 1.82f,  0.16f, 0.92f},
                {-1.38f,  0.84f, 0.86f},
                { 1.38f,  0.84f, 0.86f}
        };
        long now = android.os.SystemClock.uptimeMillis();
        float t = now / 1000f;
        float baseR = Math.max(dp(17), Math.min(dp(22), avatarRadius * 0.40f));

        for (int i = 0; i < pinned.size() && i < offsets.length; i++) {
            EquippedNft nft = pinned.get(i);
            NftModel model = nft.getModel();
            Backdrop bg = nft.getBackdrop();

            float phase = i * 1.15f;
            float bobY = (float) Math.sin(t * 1.7f + phase) * dp(3.5f);
            float bobX = (float) Math.cos(t * 1.1f + phase) * dp(2.0f);
            float scalePulse = 1f + 0.035f * (float) Math.sin(t * 2.2f + phase);

            float ox = cx + offsets[i][0] * avatarRadius + bobX;
            float oy = cy + offsets[i][1] * avatarRadius + bobY;
            float r = baseR * offsets[i][2] * scalePulse;

            int a255 = Math.max(0, Math.min(255, (int) (255 * alpha)));

            // Outer soft glow
            orbFillPaint.setShader(new RadialGradient(
                    ox, oy, r * 1.55f,
                    new int[]{Color.argb((int) (120 * alpha), Color.red(bg.accentColor), Color.green(bg.accentColor), Color.blue(bg.accentColor)), Color.TRANSPARENT},
                    new float[]{0.35f, 1f},
                    Shader.TileMode.CLAMP));
            orbFillPaint.setAlpha(255);
            canvas.drawCircle(ox, oy, r * 1.55f, orbFillPaint);

            // Glass sphere backdrop gradient
            orbFillPaint.setShader(new RadialGradient(
                    ox - r * 0.25f, oy - r * 0.30f, r * 1.25f,
                    bg.centerColor, bg.edgeColor, Shader.TileMode.CLAMP));
            orbFillPaint.setAlpha((int) (235 * alpha));
            canvas.drawCircle(ox, oy, r, orbFillPaint);
            orbFillPaint.setShader(null);

            // Glass specular crescent at top
            orbHighlightPaint.setShader(new LinearGradient(
                    ox, oy - r, ox, oy,
                    Color.argb((int) (135 * alpha), 255, 255, 255),
                    Color.TRANSPARENT, Shader.TileMode.CLAMP));
            tmpRect.set(ox - r * 0.72f, oy - r * 0.88f, ox + r * 0.72f, oy + r * 0.08f);
            canvas.drawOval(tmpRect, orbHighlightPaint);
            orbHighlightPaint.setShader(null);

            // Luminous rim
            orbRimPaint.setStrokeWidth(dp(1.25f));
            orbRimPaint.setColor(Color.argb((int) (170 * alpha), Color.red(bg.accentColor), Color.green(bg.accentColor), Color.blue(bg.accentColor)));
            canvas.drawCircle(ox, oy, r - dp(0.6f), orbRimPaint);

            // Collectible artwork emoji centered inside the orb
            emojiPaint.setTextSize(r * 1.08f);
            emojiPaint.setAlpha(a255);
            Paint.FontMetrics fm = emojiPaint.getFontMetrics();
            float textY = oy - (fm.ascent + fm.descent) * 0.5f;
            canvas.drawText(model.emoji, ox, textY, emojiPaint);
        }

        if (hostView != null && alpha > 0.1f) {
            hostView.postInvalidateOnAnimation();
        }
        return true;
    }

    /**
     * Shows a rich Telegram-Collectible-style NFT inspection dialog.
     */
    public static void showNftInspectDialog(Context ctx, EquippedNft nft, Theme.ResourcesProvider rp, Runnable onManageClick) {
        if (ctx == null || nft == null) return;
        NftModel model = nft.getModel();
        Backdrop bg = nft.getBackdrop();

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(14), dp(16), dp(6));

        // Collectible gradient hero card
        LinearLayout hero = new LinearLayout(ctx);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(dp(16), dp(22), dp(16), dp(18));
        GradientDrawable heroBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{bg.centerColor, bg.edgeColor});
        heroBg.setCornerRadius(dp(20));
        heroBg.setStroke(dp(1.2f), Color.argb(120, Color.red(bg.accentColor), Color.green(bg.accentColor), Color.blue(bg.accentColor)));
        hero.setBackground(heroBg);

        TextView badge = new TextView(ctx);
        badge.setText("NFT #" + nft.number + "  •  " + model.rarityLabel);
        badge.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f);
        badge.setTypeface(AndroidUtilities.bold());
        badge.setTextColor(Color.WHITE);
        badge.setPadding(dp(10), dp(4), dp(10), dp(4));
        GradientDrawable pillBg = new GradientDrawable();
        pillBg.setColor(Color.argb(70, 0, 0, 0));
        pillBg.setCornerRadius(dp(12));
        badge.setBackground(pillBg);
        hero.addView(badge, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));

        TextView iconTv = new TextView(ctx);
        iconTv.setText(model.emoji);
        iconTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 60);
        iconTv.setGravity(Gravity.CENTER);
        hero.addView(iconTv, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 0, 10, 0, 6));

        TextView titleTv = new TextView(ctx);
        titleTv.setText(model.title);
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 19);
        titleTv.setTypeface(AndroidUtilities.bold());
        titleTv.setTextColor(Color.WHITE);
        hero.addView(titleTv, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));

        TextView subTv = new TextView(ctx);
        subTv.setText("Визуальный коллекционный NFT • Kiwigram");
        subTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
        subTv.setTextColor(Color.argb(215, 255, 255, 255));
        hero.addView(subTv, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 0, 3, 0, 0));

        root.addView(hero, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        addMetaRow(ctx, root, "Модель", model.title + " (" + model.rarityPercent + ")", rp);
        addMetaRow(ctx, root, "Фон", bg.name, rp);
        addMetaRow(ctx, root, "Редкость", model.rarityLabel, rp);
        addMetaRow(ctx, root, "Орбита вокруг аватара", nft.pinnedToAvatar ? "Включена" : "Только витрина", rp);

        AlertDialog.Builder b = new AlertDialog.Builder(ctx, rp);
        b.setView(root);
        if (onManageClick != null) {
            b.setNeutralButton("Настроить NFT", (d, w) -> onManageClick.run());
        }
        b.setPositiveButton("Готово", null);
        b.show();
    }

    private static void addMetaRow(Context ctx, LinearLayout parent, String label, String value, Theme.ResourcesProvider rp) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(dp(6), dp(6), dp(6), dp(6));

        TextView l = new TextView(ctx);
        l.setText(label);
        l.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
        l.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, rp));
        row.addView(l, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));

        TextView v = new TextView(ctx);
        v.setText(value);
        v.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
        v.setTypeface(AndroidUtilities.bold());
        v.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, rp));
        row.addView(v, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

        parent.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
    }
}
