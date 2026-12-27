package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.util.TypedValue;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

/**
 * Full Chat List & Header customization:
 * - Chat list layout style (Pixel OS Tiles / Compact Tiles / Seamless Classic)
 * - Unread counter badge style (Filled Pill / Outlined Pill / Minimal Dot)
 * - Custom chat list header title (Kiwigram / Account Name / Custom Text)
 * - Center header title, Hide search bar, Hide stories bar, Hide dividers
 */
public class KiwigramChatListStyleActivity extends BaseFragment {

    private static final int ID_LIST_PIXEL = 1;
    private static final int ID_LIST_COMPACT = 2;
    private static final int ID_LIST_CLASSIC = 3;

    private static final int ID_BADGE_PILL = 10;
    private static final int ID_BADGE_OUTLINE = 11;
    private static final int ID_BADGE_DOT = 12;

    private static final int ID_HEADER_TITLE = 20;
    private static final int ID_CENTER_TITLE = 21;
    private static final int ID_HIDE_SEARCH = 22;
    private static final int ID_HIDE_STORIES = 23;
    private static final int ID_HIDE_DIVIDERS = 24;
    private static final int ID_PIXEL_EXPRESSIVE = 25;
    private static final int ID_PIXEL_AT_A_GLANCE = 26;
    private static final int ID_PIXEL_EXTENDED_FAB = 27;
    private static final int ID_HEADER_BLUR_MODE = 28;

    private UniversalRecyclerView listView;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Список чатов и шапка");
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
        return fragmentView;
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        int listStyle = KiwigramThemeConfig.getChatListStyle();
        items.add(UItem.asHeader("Стиль списка чатов"));
        items.add(UItem.asRadio(ID_LIST_PIXEL, "Плитки Pixel OS").setChecked(listStyle == KiwigramThemeConfig.CHAT_LIST_PIXEL_TILES));
        items.add(UItem.asRadio(ID_LIST_COMPACT, "Компактные плитки").setChecked(listStyle == KiwigramThemeConfig.CHAT_LIST_COMPACT_TILES));
        items.add(UItem.asRadio(ID_LIST_CLASSIC, "Сплошной (Классика)").setChecked(listStyle == KiwigramThemeConfig.CHAT_LIST_CLASSIC));
        items.add(UItem.asShadow(null));

        int badgeStyle = KiwigramThemeConfig.getUnreadBadgeStyle();
        items.add(UItem.asHeader("Стиль счётчика непрочитанных"));
        items.add(UItem.asRadio(ID_BADGE_PILL, "Пилюля (Стандарт)").setChecked(badgeStyle == KiwigramThemeConfig.BADGE_PILL));
        items.add(UItem.asRadio(ID_BADGE_OUTLINE, "Контурная пилюля").setChecked(badgeStyle == KiwigramThemeConfig.BADGE_OUTLINE));
        items.add(UItem.asRadio(ID_BADGE_DOT, "Компактная точка").setChecked(badgeStyle == KiwigramThemeConfig.BADGE_DOT));
        items.add(UItem.asShadow(null));

        String rawTitle = KiwigramThemeConfig.getCustomChatHeaderTitleRaw();
        String titleVal = rawTitle.isEmpty() ? "Kiwigram"
                : (KiwigramThemeConfig.HEADER_TITLE_ACCOUNT.equals(rawTitle) ? "Имя аккаунта" : rawTitle);
        items.add(UItem.asHeader("Шапка и элементы Pixel OS"));
        items.add(UItem.asCheck(ID_PIXEL_EXPRESSIVE, "Material 3 Expressive стиль").setChecked(KiwigramThemeConfig.isPixelExpressiveUi()));
        items.add(UItem.asCheck(ID_PIXEL_AT_A_GLANCE, "Шапка Pixel «At a Glance» (дата и счётчик)").setChecked(KiwigramThemeConfig.isPixelAtAGlance()));
        items.add(UItem.asButton(ID_HEADER_BLUR_MODE, "Стиль шапки (Блюр / Liquid Glass)", KiwigramThemeConfig.getHeaderBlurModeName()));
        items.add(UItem.asCheck(ID_PIXEL_EXTENDED_FAB, "Кнопка «Написать» в стиле Pixel").setChecked(KiwigramThemeConfig.isPixelExtendedFab()));
        items.add(UItem.asButton(ID_HEADER_TITLE, "Заголовок в шапке", titleVal));
        items.add(UItem.asCheck(ID_HIDE_SEARCH, "Скрыть строку поиска в чатах").setChecked(KiwigramThemeConfig.isHideChatsSearchBar()));
        items.add(UItem.asCheck(ID_HIDE_STORIES, "Скрыть истории (Stories)").setChecked(KiwigramThemeConfig.isHideChatsStories()));
        items.add(UItem.asCheck(ID_HIDE_DIVIDERS, "Убрать разделители").setChecked(KiwigramThemeConfig.isHideDividers()));
        items.add(UItem.asShadow(null));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        switch (item.id) {
            case ID_LIST_PIXEL:
                KiwigramThemeConfig.setChatListStyle(KiwigramThemeConfig.CHAT_LIST_PIXEL_TILES);
                refresh();
                break;
            case ID_LIST_COMPACT:
                KiwigramThemeConfig.setChatListStyle(KiwigramThemeConfig.CHAT_LIST_COMPACT_TILES);
                refresh();
                break;
            case ID_LIST_CLASSIC:
                KiwigramThemeConfig.setChatListStyle(KiwigramThemeConfig.CHAT_LIST_CLASSIC);
                refresh();
                break;
            case ID_BADGE_PILL:
                KiwigramThemeConfig.setUnreadBadgeStyle(KiwigramThemeConfig.BADGE_PILL);
                refresh();
                break;
            case ID_BADGE_OUTLINE:
                KiwigramThemeConfig.setUnreadBadgeStyle(KiwigramThemeConfig.BADGE_OUTLINE);
                refresh();
                break;
            case ID_BADGE_DOT:
                KiwigramThemeConfig.setUnreadBadgeStyle(KiwigramThemeConfig.BADGE_DOT);
                refresh();
                break;
            case ID_HEADER_TITLE:
                showHeaderTitleDialog();
                break;
            case ID_CENTER_TITLE:
                KiwigramThemeConfig.setCenterTitle(!KiwigramThemeConfig.isCenterTitle());
                refresh();
                break;
            case ID_HIDE_SEARCH:
                KiwigramThemeConfig.setHideChatsSearchBar(!KiwigramThemeConfig.isHideChatsSearchBar());
                refresh();
                break;
            case ID_HIDE_STORIES:
                KiwigramThemeConfig.setHideChatsStories(!KiwigramThemeConfig.isHideChatsStories());
                refresh();
                break;
            case ID_HIDE_DIVIDERS:
                KiwigramThemeConfig.setHideDividers(!KiwigramThemeConfig.isHideDividers());
                refresh();
                break;
            case ID_PIXEL_EXPRESSIVE:
                KiwigramThemeConfig.setPixelExpressiveUi(!KiwigramThemeConfig.isPixelExpressiveUi());
                refresh();
                break;
            case ID_PIXEL_AT_A_GLANCE:
                KiwigramThemeConfig.setPixelAtAGlance(!KiwigramThemeConfig.isPixelAtAGlance());
                refresh();
                break;
            case ID_PIXEL_EXTENDED_FAB:
                KiwigramThemeConfig.setPixelExtendedFab(!KiwigramThemeConfig.isPixelExtendedFab());
                refresh();
                break;
            case ID_HEADER_BLUR_MODE: {
                Context ctx = getParentActivity();
                if (ctx == null) break;
                AlertDialog.Builder b = new AlertDialog.Builder(ctx);
                b.setTitle("Стиль шапки");
                b.setItems(new String[]{"Стандарт (сплошная)", "Блюр", "Liquid Glass"}, (d, which) -> {
                    KiwigramThemeConfig.setHeaderBlurMode(which);
                    refresh();
                });
                b.setNegativeButton("Отмена", null);
                showDialog(b.create());
                break;
            }
        }
    }

    private void showHeaderTitleDialog() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(12), dp(20), dp(8));

        EditText et = new EditText(ctx);
        String cur = KiwigramThemeConfig.getCustomChatHeaderTitleRaw();
        et.setText(KiwigramThemeConfig.HEADER_TITLE_ACCOUNT.equals(cur) ? "" : cur);
        et.setHint("Например: Pixel Chat 🥝 (пусто = Kiwigram)");
        et.setSingleLine(true);
        et.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        et.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        et.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        box.addView(et, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Заголовок в списке чатов");
        b.setView(box);
        b.setPositiveButton("Сохранить", (d, w) -> {
            KiwigramThemeConfig.setCustomChatHeaderTitle(et.getText().toString());
            refresh();
        });
        b.setNeutralButton("Имя аккаунта", (d, w) -> {
            KiwigramThemeConfig.setCustomChatHeaderTitle(KiwigramThemeConfig.HEADER_TITLE_ACCOUNT);
            refresh();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    @Override
    public void onThemeColorsChanged() {
        super.onThemeColorsChanged();
        refresh();
    }

    private void refresh() {
        if (fragmentView != null) {
            fragmentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        }
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(false);
            listView.invalidateItemDecorations();
            listView.invalidate();
        }
    }
}
