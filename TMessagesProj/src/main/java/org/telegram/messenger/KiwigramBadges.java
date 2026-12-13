package org.telegram.messenger;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;

import androidx.core.content.ContextCompat;

import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.Theme;

import java.util.HashSet;
import java.util.Locale;

/**
 * Kiwigram badge system (always enabled).
 * Renders a background-free kiwi slice logo tinted to the active accent color.
 */
public class KiwigramBadges {

    private static final HashSet<String> CREATORS = new HashSet<>();
    private static final HashSet<String> DEVELOPERS = new HashSet<>();
    private static final HashSet<String> TESTERS = new HashSet<>();

    static {
        CREATORS.add("derosf");
    }

    public static boolean isCreator(TLRPC.User user) {
        return user != null && matchesSet(user, CREATORS);
    }

    public static boolean isDeveloper(TLRPC.User user) {
        return user != null && matchesSet(user, DEVELOPERS);
    }

    public static boolean isTester(TLRPC.User user) {
        return user != null && matchesSet(user, TESTERS);
    }

    public static boolean hasBadge(TLRPC.User user) {
        return isCreator(user) || isDeveloper(user) || isTester(user);
    }

    public static String getBadgeLabel(TLRPC.User user) {
        if (isCreator(user)) {
            return "Создатель Kiwigram";
        }
        if (isDeveloper(user)) {
            return "Разработчик Kiwigram";
        }
        if (isTester(user)) {
            return "Тестер Kiwigram";
        }
        return null;
    }

    public static Drawable createBadgeDrawable(Context context, Theme.ResourcesProvider resourcesProvider) {
        Context ctx = context != null ? context : ApplicationLoader.applicationContext;
        if (ctx == null) {
            return null;
        }
        Drawable d = ContextCompat.getDrawable(ctx, R.drawable.kiwigram_badge);
        if (d == null) {
            return null;
        }
        Drawable mutated = d.mutate();
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton, resourcesProvider);
        mutated.setColorFilter(new PorterDuffColorFilter(accent, PorterDuff.Mode.SRC_IN));
        return mutated;
    }

    public static void tintBadgeDrawable(Drawable d, Theme.ResourcesProvider resourcesProvider) {
        if (d == null) {
            return;
        }
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton, resourcesProvider);
        d.setColorFilter(new PorterDuffColorFilter(accent, PorterDuff.Mode.SRC_IN));
    }

    private static boolean matchesSet(TLRPC.User user, HashSet<String> set) {
        if (set.isEmpty()) {
            return false;
        }
        if (!TextUtils.isEmpty(user.username) && set.contains(user.username.toLowerCase(Locale.US))) {
            return true;
        }
        if (user.usernames != null) {
            for (int i = 0; i < user.usernames.size(); i++) {
                TLRPC.TL_username u = user.usernames.get(i);
                if (u != null && u.active && !TextUtils.isEmpty(u.username)
                        && set.contains(u.username.toLowerCase(Locale.US))) {
                    return true;
                }
            }
        }
        return false;
    }
}
