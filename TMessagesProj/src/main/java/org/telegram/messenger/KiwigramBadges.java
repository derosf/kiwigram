package org.telegram.messenger;

import android.text.TextUtils;

import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;

import java.util.HashSet;
import java.util.Locale;

/**
 * Kiwigram badge system.
 * Recognizes Kiwigram creators, developers, and beta testers by username.
 */
public class KiwigramBadges {

    private static final HashSet<String> CREATORS = new HashSet<>();
    private static final HashSet<String> DEVELOPERS = new HashSet<>();
    private static final HashSet<String> TESTERS = new HashSet<>();

    static {
        CREATORS.add("derosf");
    }

    public static boolean isCreator(TLRPC.User user) {
        if (user == null || !KiwigramThemeConfig.isShowBadges()) {
            return false;
        }
        return matchesSet(user, CREATORS);
    }

    public static boolean isDeveloper(TLRPC.User user) {
        if (user == null || !KiwigramThemeConfig.isShowBadges()) {
            return false;
        }
        return matchesSet(user, DEVELOPERS);
    }

    public static boolean isTester(TLRPC.User user) {
        if (user == null || !KiwigramThemeConfig.isShowBadges()) {
            return false;
        }
        return matchesSet(user, TESTERS);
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
