package org.telegram.messenger;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.security.MessageDigest;
import java.util.HashSet;
import java.util.Set;

/**
 * Per-chat PIN lock manager for Kiwigram (#13).
 * Locks specific dialogs with a 4-digit PIN (SHA-256 hashed) and hides their preview in the chat list.
 */
public final class KiwigramChatLock {

    private static final String PREFS_NAME = "kiwigram_chat_lock_prefs";
    private static final String KEY_PIN_HASH = "pin_hash";
    private static final String KEY_LOCKED_IDS = "locked_dialog_ids";

    private static Set<String> cachedLockedIds;

    private KiwigramChatLock() {}

    private static SharedPreferences getPrefs() {
        Context ctx = ApplicationLoader.applicationContext;
        return ctx != null ? ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) : null;
    }

    private static String sha256(String pin) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] b = md.digest(("kiwigram_lock_" + pin).getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte x : b) sb.append(String.format("%02x", x));
            return sb.toString();
        } catch (Throwable e) {
            return String.valueOf(pin.hashCode());
        }
    }

    public static boolean hasPin() {
        SharedPreferences p = getPrefs();
        return p != null && !TextUtils.isEmpty(p.getString(KEY_PIN_HASH, null));
    }

    public static void setPin(String pin) {
        SharedPreferences p = getPrefs();
        if (p != null && !TextUtils.isEmpty(pin)) {
            p.edit().putString(KEY_PIN_HASH, sha256(pin.trim())).apply();
        }
    }

    public static void clearPinAndAllLocks() {
        cachedLockedIds = new HashSet<>();
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().clear().apply();
        org.telegram.ui.ActionBar.KiwigramThemeConfig.notifyThemeChanged();
    }

    public static boolean checkPin(String pin) {
        SharedPreferences p = getPrefs();
        if (p == null || TextUtils.isEmpty(pin)) return false;
        String stored = p.getString(KEY_PIN_HASH, null);
        return stored != null && stored.equals(sha256(pin.trim()));
    }

    private static Set<String> getLockedSet() {
        if (cachedLockedIds == null) {
            SharedPreferences p = getPrefs();
            Set<String> s = p != null ? p.getStringSet(KEY_LOCKED_IDS, null) : null;
            cachedLockedIds = s != null ? new HashSet<>(s) : new HashSet<>();
        }
        return cachedLockedIds;
    }

    public static boolean isChatLocked(long dialogId) {
        if (!hasPin() || dialogId == 0) return false;
        return getLockedSet().contains(String.valueOf(dialogId));
    }

    public static int getLockedCount() {
        return hasPin() ? getLockedSet().size() : 0;
    }

    public static void setChatLocked(long dialogId, boolean locked) {
        Set<String> set = new HashSet<>(getLockedSet());
        if (locked) {
            set.add(String.valueOf(dialogId));
        } else {
            set.remove(String.valueOf(dialogId));
        }
        cachedLockedIds = set;
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putStringSet(KEY_LOCKED_IDS, set).apply();
        org.telegram.ui.ActionBar.KiwigramThemeConfig.notifyThemeChanged();
    }

    public static void promptSetPin(BaseFragment fragment, Runnable onDone) {
        Context ctx = fragment != null ? fragment.getParentActivity() : null;
        if (ctx == null) return;
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(24), dp(14), dp(24), dp(6));

        EditText et = new EditText(ctx);
        et.setHint("4 цифры PIN-кода");
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        et.setFilters(new InputFilter[]{new InputFilter.LengthFilter(6)});
        et.setGravity(Gravity.CENTER);
        et.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18);
        et.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        et.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        box.addView(et, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Установить PIN для чатов");
        b.setView(box);
        b.setPositiveButton("Сохранить", (d, w) -> {
            String pin = et.getText().toString().trim();
            if (pin.length() < 4) {
                Toast.makeText(ctx, "Введите минимум 4 цифры", Toast.LENGTH_SHORT).show();
                return;
            }
            setPin(pin);
            Toast.makeText(ctx, "PIN-код установлен", Toast.LENGTH_SHORT).show();
            if (onDone != null) onDone.run();
        });
        b.setNegativeButton("Отмена", null);
        fragment.showDialog(b.create());
    }

    public static void promptUnlock(BaseFragment fragment, Runnable onSuccess) {
        if (!hasPin()) {
            if (onSuccess != null) onSuccess.run();
            return;
        }
        Context ctx = fragment != null ? fragment.getParentActivity() : null;
        if (ctx == null) return;

        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(24), dp(14), dp(24), dp(6));

        EditText et = new EditText(ctx);
        et.setHint("Введите PIN-код");
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        et.setFilters(new InputFilter[]{new InputFilter.LengthFilter(6)});
        et.setGravity(Gravity.CENTER);
        et.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18);
        et.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        et.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        box.addView(et, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("🔒 Чат защищён");
        b.setView(box);
        b.setPositiveButton("Открыть", (d, w) -> {
            if (checkPin(et.getText().toString())) {
                if (onSuccess != null) onSuccess.run();
            } else {
                Toast.makeText(ctx, "Неверный PIN-код", Toast.LENGTH_SHORT).show();
            }
        });
        b.setNegativeButton("Отмена", null);
        fragment.showDialog(b.create());
    }
}
