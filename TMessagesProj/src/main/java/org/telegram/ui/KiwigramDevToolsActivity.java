package org.telegram.ui;

import android.content.Context;
import android.text.TextUtils;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.Toast;

import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.KiwigramBannerSync;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;
import java.util.Locale;

/**
 * Exclusive Developer & Creator Preview Panel visible ONLY for @derosf and @kyyrick.
 * Lets the team preview any onboarding, login, keypad, banner sync, or theme flow in 1 tap.
 */
public class KiwigramDevToolsActivity extends BaseFragment {

    private static final int ID_PREVIEW_PIXEL_LOGIN = 1;
    private static final int ID_PREVIEW_PIXEL_SETUP = 2;
    private static final int ID_RESET_OOBE_FLAG = 3;
    private static final int ID_PREVIEW_LOGIN_KEYPAD = 4;
    private static final int ID_PREVIEW_CLASSIC_INTRO = 5;
    private static final int ID_TOGGLE_THEME = 6;
    private static final int ID_SYNC_BANNER_NOW = 7;
    private static final int ID_PREVIEW_EASTER_EGG = 8;
    private static final int ID_REBUILD_UI = 9;

    private UniversalRecyclerView listView;

    /** Returns true ONLY if the active account (or any logged-in account) is @derosf or @kyyrick. */
    public static boolean isAuthorizedDeveloper(int account) {
        if (isDevUser(UserConfig.getInstance(account).getCurrentUser())) {
            return true;
        }
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            if (UserConfig.getInstance(a).isClientActivated() && isDevUser(UserConfig.getInstance(a).getCurrentUser())) {
                return true;
            }
        }
        return false;
    }

    private static boolean isDevUser(TLRPC.User user) {
        if (user == null) return false;
        if (matchesDevUsername(user.username)) return true;
        if (user.usernames != null) {
            for (TLRPC.TL_username u : user.usernames) {
                if (u != null && u.active && matchesDevUsername(u.username)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean matchesDevUsername(String username) {
        if (TextUtils.isEmpty(username)) return false;
        String lower = username.trim().toLowerCase(Locale.US);
        if (lower.startsWith("@")) lower = lower.substring(1);
        return "derosf".equals(lower) || "kyyrick".equals(lower);
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Панель разработчика");
        actionBar.setAllowOverlayTitle(true);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) finishFragment();
            }
        });

        FrameLayout root = new FrameLayout(context);
        org.telegram.ui.ActionBar.ThemeBind.backgroundColor(root, Theme.key_windowBackgroundGray);

        listView = new UniversalRecyclerView(this, this::fillItems, this::onClick, null);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        root.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = root;
        return root;
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader("Первый запуск и вход"));
        items.add(UItem.asButton(ID_PREVIEW_PIXEL_LOGIN, "Pixel OS: первый запуск → экран входа", "Полный флоу"));
        items.add(UItem.asButton(ID_PREVIEW_PIXEL_SETUP, "Pixel OS: только мастер настройки", "3 шага"));
        items.add(UItem.asButton(ID_PREVIEW_LOGIN_KEYPAD, "Ввод номера + Material You клавиатура", "LoginActivity"));
        items.add(UItem.asButton(ID_PREVIEW_CLASSIC_INTRO, "Старый экран приветствия (Intro)", "IntroActivity"));
        items.add(UItem.asButton(ID_RESET_OOBE_FLAG, "Сбросить флаг первого запуска", KiwigramPixelWelcomeActivity.isCompleted() ? "Пройден" : "Сброшен"));
        items.add(UItem.asShadow("Позволяет в 1 клик проверить первый заход, ввод номера и клавиатуру без выхода из аккаунта."));

        items.add(UItem.asHeader("Быстрые действия и тесты"));
        items.add(UItem.asButton(ID_TOGGLE_THEME, "Переключить Светлая / Тёмная тема", Theme.isCurrentThemeDark() ? "Тёмная" : "Светлая"));
        items.add(UItem.asButton(ID_SYNC_BANNER_NOW, "Синхронизировать глобальный баннер сейчас"));
        items.add(UItem.asButton(ID_PREVIEW_EASTER_EGG, "Показать пасхалку 🥝"));
        items.add(UItem.asButton(ID_REBUILD_UI, "Перерисовать все экраны"));
        items.add(UItem.asShadow("Доступно только для @derosf и @kyyrick."));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        Context ctx = getParentActivity();
        switch (item.id) {
            case ID_PREVIEW_PIXEL_LOGIN:
                presentFragment(new KiwigramPixelWelcomeActivity(true));
                break;
            case ID_PREVIEW_PIXEL_SETUP:
                presentFragment(new KiwigramPixelWelcomeActivity(false));
                break;
            case ID_PREVIEW_LOGIN_KEYPAD: {
                int freeAcc = UserConfig.MAX_ACCOUNT_COUNT - 1;
                for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
                    if (!UserConfig.getInstance(a).isClientActivated()) {
                        freeAcc = a;
                        break;
                    }
                }
                presentFragment(new LoginActivity(freeAcc));
                break;
            }
            case ID_PREVIEW_CLASSIC_INTRO:
                presentFragment(new IntroActivity());
                break;
            case ID_RESET_OOBE_FLAG:
                KiwigramPixelWelcomeActivity.resetCompleted();
                if (listView != null && listView.adapter != null) listView.adapter.update(true);
                if (ctx != null) Toast.makeText(ctx, "Флаг сброшен — при следующем запуске откроется мастер Pixel OS", Toast.LENGTH_SHORT).show();
                break;
            case ID_TOGGLE_THEME: {
                if (DialogsActivity.switchingTheme) return;
                DialogsActivity.switchingTheme = true;
                boolean toDark = !Theme.isCurrentThemeDark();
                Theme.ThemeInfo themeInfo = Theme.getTheme(toDark ? "Night" : "Blue");
                Theme.selectedAutoNightType = Theme.AUTO_NIGHT_TYPE_NONE;
                Theme.saveAutoNightThemeConfig();
                Theme.cancelAutoNightThemeCallbacks();
                int[] pos = new int[2];
                view.getLocationInWindow(pos);
                pos[0] += view.getMeasuredWidth() / 2;
                pos[1] += view.getMeasuredHeight() / 2;
                NotificationCenter.getGlobalInstance().postNotificationName(
                        NotificationCenter.needSetDayNightTheme, themeInfo, false, pos, -1, toDark, view);
                break;
            }
            case ID_SYNC_BANNER_NOW:
                if (ctx != null) Toast.makeText(ctx, "Синхронизация баннера...", Toast.LENGTH_SHORT).show();
                KiwigramBannerSync.clearUploadedId();
                KiwigramBannerSync.sync(currentAccount, err -> {
                    Context c = getParentActivity();
                    if (c == null) return;
                    Toast.makeText(c, err != null ? ("Ошибка: " + err) : "Баннер успешно синхронизирован!", Toast.LENGTH_LONG).show();
                });
                break;
            case ID_PREVIEW_EASTER_EGG:
                KiwigramAboutActivity.showKiwiBirdEasterEgg(ctx);
                break;
            case ID_REBUILD_UI:
                if (getParentLayout() != null) {
                    getParentLayout().rebuildAllFragmentViews(true, true);
                }
                if (ctx != null) Toast.makeText(ctx, "Интерфейс перерисован", Toast.LENGTH_SHORT).show();
                break;
        }
    }
}
