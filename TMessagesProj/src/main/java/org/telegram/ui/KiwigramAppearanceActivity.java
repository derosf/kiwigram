package org.telegram.ui;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;

import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

/**
 * Kiwigram "Внешний вид" hub — calm, structured 3-section overview:
 *  - Тема и цвета (Material You, Пресеты, Цвета/шрифт/скругление, AMOLED)
 *  - Экраны (Список чатов, Сообщения/ввод/стикеры, Нижняя панель, Профиль/аватарки/ник, Размытие)
 *  - Персонализация (Иконка приложения, Эффекты/киви/анимации, Прочее и сброс)
 */
public class KiwigramAppearanceActivity extends BaseFragment {

    private static final int ID_TAB_MATERIAL_YOU = 1;
    private static final int ID_TAB_PRESETS = 2;
    private static final int ID_TAB_COLORS_SHAPE = 3;
    private static final int ID_AMOLED_BLACK = 4;

    private static final int ID_TAB_CHAT_LIST = 10;
    private static final int ID_TAB_MESSAGES = 11;
    private static final int ID_TAB_BOTTOM_BAR = 12;
    private static final int ID_TAB_PROFILE_LOOK = 13;
    private static final int ID_TAB_TRANSPARENCY = 14;

    private static final int ID_TAB_APP_ICONS = 20;
    private static final int ID_TAB_EFFECTS = 21;
    private static final int ID_TAB_OTHER = 22;

    private UniversalRecyclerView listView;
    private KiwigramLiveUiPreviewView livePreviewView;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Внешний вид");
        actionBar.setAllowOverlayTitle(true);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        FrameLayout frameLayout = new FrameLayout(context);
        org.telegram.ui.ActionBar.ThemeBind.backgroundColor(frameLayout, Theme.key_windowBackgroundGray);

        livePreviewView = new KiwigramLiveUiPreviewView(context, getParentLayout());

        listView = new UniversalRecyclerView(this, this::fillItems, this::onClick, null);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        androidx.recyclerview.widget.DefaultItemAnimator anim = new androidx.recyclerview.widget.DefaultItemAnimator();
        anim.setSupportsChangeAnimations(false);
        listView.setItemAnimator(anim);
        frameLayout.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = frameLayout;
        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshUi();
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (livePreviewView != null) {
            items.add(UItem.asCustomShadow(livePreviewView, LayoutHelper.WRAP_CONTENT));
        }

        items.add(UItem.asHeader("Тема и цвета"));
        items.add(UItem.asButton(ID_TAB_MATERIAL_YOU, "Material You дизайн", KiwigramThemeConfig.getMaterialYouSummary()));
        items.add(UItem.asButton(ID_TAB_PRESETS, "Галерея пресетов и .kiwi", "6 тем"));
        items.add(UItem.asButton(ID_TAB_COLORS_SHAPE, "Цвета, шрифт и скругление", KiwigramColorsShapeActivity.getSummary()));
        items.add(UItem.asCheck(ID_AMOLED_BLACK, "AMOLED чёрный (Pure Black)").setChecked(KiwigramThemeConfig.isAmoledDark()));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader("Экраны"));
        items.add(UItem.asButton(ID_TAB_CHAT_LIST, "Список чатов и шапка",
                KiwigramThemeConfig.getChatListStyleName(KiwigramThemeConfig.getChatListStyle())));
        items.add(UItem.asButton(ID_TAB_MESSAGES, "Сообщения, ввод и стикеры", KiwigramThemeConfig.getChatWallpaperSummary()));
        items.add(UItem.asButton(ID_TAB_BOTTOM_BAR, "Нижняя панель"));
        items.add(UItem.asButton(ID_TAB_PROFILE_LOOK, "Профиль, аватарки и ник", KiwigramProfileLookActivity.getSummary()));
        items.add(UItem.asButton(ID_TAB_TRANSPARENCY, "Размытие и прозрачность"));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader("Персонализация"));
        items.add(UItem.asButton(ID_TAB_APP_ICONS, "Иконка приложения", KiwigramAppIconsActivity.getCurrentIconName()));
        items.add(UItem.asButton(ID_TAB_EFFECTS, "Эффекты, киви и анимации", KiwigramEffectsActivity.getSummary()));
        items.add(UItem.asButton(ID_TAB_OTHER, "Прочее и сброс"));
        items.add(UItem.asShadow(null));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        switch (item.id) {
            case ID_TAB_MATERIAL_YOU:
                presentFragment(new KiwigramMaterialYouActivity());
                break;
            case ID_TAB_PRESETS:
                presentFragment(new KiwigramPresetsActivity());
                break;
            case ID_TAB_COLORS_SHAPE:
                presentFragment(new KiwigramColorsShapeActivity());
                break;
            case ID_AMOLED_BLACK:
                KiwigramThemeConfig.setAmoledDark(!KiwigramThemeConfig.isAmoledDark());
                refreshUi();
                break;
            case ID_TAB_CHAT_LIST:
                presentFragment(new KiwigramChatListStyleActivity());
                break;
            case ID_TAB_MESSAGES:
                presentFragment(new KiwigramMessageColorsActivity());
                break;
            case ID_TAB_BOTTOM_BAR:
                presentFragment(new KiwigramBottomBarActivity());
                break;
            case ID_TAB_PROFILE_LOOK:
                presentFragment(new KiwigramProfileLookActivity());
                break;
            case ID_TAB_TRANSPARENCY:
                presentFragment(new KiwigramTransparencyActivity());
                break;
            case ID_TAB_APP_ICONS:
                presentFragment(new KiwigramAppIconsActivity());
                break;
            case ID_TAB_EFFECTS:
                presentFragment(new KiwigramEffectsActivity());
                break;
            case ID_TAB_OTHER:
                presentFragment(new KiwigramAppearanceOtherActivity());
                break;
        }
    }

    @Override
    public void onThemeColorsChanged() {
        super.onThemeColorsChanged();
        refreshUi();
    }

    private void refreshUi() {
        if (fragmentView != null) {
            fragmentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        }
        if (livePreviewView != null) {
            livePreviewView.refresh();
        }
        if (listView != null && listView.adapter != null) {
            listView.setSections();
            listView.adapter.update(true);
            listView.invalidateItemDecorations();
            listView.invalidate();
        }
        if (actionBar != null) {
            actionBar.updateColors();
        }
    }
}
