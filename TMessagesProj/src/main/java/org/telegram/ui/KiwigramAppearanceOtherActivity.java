package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.util.TypedValue;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Toast;

import org.telegram.messenger.KiwigramFeaturesConfig;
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
 * Appearance -> "Прочее и сброс".
 * Center chat title, hide dividers, settings slogan and full appearance reset.
 */
public class KiwigramAppearanceOtherActivity extends BaseFragment {

    private static final int ID_CENTER_TITLE = 1;
    private static final int ID_HIDE_DIVIDERS = 2;
    private static final int ID_CUSTOM_SLOGAN = 3;
    private static final int ID_RESET_ALL = 4;

    private UniversalRecyclerView listView;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Прочее и сброс");
        actionBar.setAllowOverlayTitle(true);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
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
        items.add(UItem.asHeader("Интерфейс"));
        items.add(UItem.asCheck(ID_CENTER_TITLE, "Заголовок чата по центру").setChecked(KiwigramThemeConfig.isCenterTitle()));
        items.add(UItem.asCheck(ID_HIDE_DIVIDERS, "Убрать разделители").setChecked(KiwigramThemeConfig.isHideDividers()));
        String slogan = KiwigramFeaturesConfig.getCustomSettingsSlogan();
        items.add(UItem.asButton(ID_CUSTOM_SLOGAN, "Статус-слоган в настройках", slogan.isEmpty() ? "Нет" : slogan));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader("Сброс"));
        items.add(UItem.asButton(ID_RESET_ALL, "Сбросить всё оформление"));
        items.add(UItem.asShadow("Вернёт все цвета, шрифт, скругления, эффекты, киви, баннер и рамку к настройкам по умолчанию."));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        switch (item.id) {
            case ID_CENTER_TITLE:
                KiwigramThemeConfig.setCenterTitle(!KiwigramThemeConfig.isCenterTitle());
                refresh();
                break;
            case ID_HIDE_DIVIDERS:
                KiwigramThemeConfig.setHideDividers(!KiwigramThemeConfig.isHideDividers());
                refresh();
                break;
            case ID_CUSTOM_SLOGAN:
                showSloganDialog();
                break;
            case ID_RESET_ALL:
                showResetConfirmationDialog();
                break;
        }
    }

    private void showSloganDialog() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(12), dp(20), dp(8));

        EditText et = new EditText(ctx);
        et.setText(KiwigramFeaturesConfig.getCustomSettingsSlogan());
        et.setHint("Например: Вдохновляйся каждый день 🥝");
        et.setSingleLine(true);
        et.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        et.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        et.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        box.addView(et, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Статус-слоган в настройках");
        b.setView(box);
        b.setPositiveButton("Сохранить", (d, w) -> {
            KiwigramFeaturesConfig.setCustomSettingsSlogan(et.getText().toString());
            refresh();
        });
        b.setNeutralButton("Убрать", (d, w) -> {
            KiwigramFeaturesConfig.setCustomSettingsSlogan("");
            refresh();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void showResetConfirmationDialog() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Сбросить всё оформление?");
        b.setMessage("Цвета, шрифт, скругление, рамки, баннер, киви и эффекты вернутся к стандартным значениям.");
        b.setPositiveButton("Сбросить", (d, w) -> performFullReset());
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void performFullReset() {
        org.telegram.ui.Components.KiwigramJumpingKiwis.reset();
        KiwigramThemeConfig.resetAll();
        org.telegram.ui.ActionBar.KiwigramNickStyle.reset();
        org.telegram.ui.Components.KiwigramTypingAnim.reset();
        boolean framePublished = org.telegram.ui.ActionBar.KiwigramAvatarFrames.isPublish();
        org.telegram.ui.ActionBar.KiwigramAvatarFrames.reset();
        if (framePublished) {
            org.telegram.ui.ActionBar.KiwigramAvatarFrames.sync(currentAccount, error -> {});
        }
        if (org.telegram.ui.ActionBar.KiwigramBannerSync.isPublish()) {
            org.telegram.ui.ActionBar.KiwigramBannerSync.setPublish(false);
            org.telegram.ui.ActionBar.KiwigramBannerSync.clearUploadedId();
            org.telegram.ui.ActionBar.KiwigramBannerSync.sync(currentAccount, error -> {});
        }
        KiwigramFeaturesConfig.resetAppearanceExtras();
        refresh();
        if (getParentLayout() != null) {
            getParentLayout().rebuildAllFragmentViews(true, true);
        }
        if (getParentActivity() != null) {
            Toast.makeText(getParentActivity(), "Все настройки оформления сброшены", Toast.LENGTH_SHORT).show();
        }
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
