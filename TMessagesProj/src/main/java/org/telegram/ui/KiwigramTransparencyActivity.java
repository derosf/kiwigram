package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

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
 * Kiwigram Appearance -> "Настройки прозрачности" tab.
 */
public class KiwigramTransparencyActivity extends BaseFragment {

    private static final int ID_BLUR_MODE = 1;
    private static final int ID_PROFILE_BLUR_MODE = 2;
    private static final int ID_TRANSPARENCY = 3;

    private UniversalRecyclerView listView;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Настройки прозрачности");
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
        root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));

        listView = new UniversalRecyclerView(this, this::fillItems, this::onClick, null);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        root.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = root;
        return fragmentView;
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader("Блюр и Liquid Glass"));
        items.add(UItem.asButton(ID_BLUR_MODE, org.telegram.messenger.R.drawable.ms_kiwi_transparency, "Панели и меню", KiwigramThemeConfig.getBlurModeName()));
        items.add(UItem.asButton(ID_PROFILE_BLUR_MODE, org.telegram.messenger.R.drawable.ms_settings_account, "Верхняя панель профиля", KiwigramThemeConfig.getProfileBlurModeName()));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader("Прозрачность"));
        items.add(UItem.asButton(ID_TRANSPARENCY, org.telegram.messenger.R.drawable.ms_kiwi_tune, "Прозрачность панелей и плиток", KiwigramThemeConfig.getSurfaceTransparency() + "%"));
        items.add(UItem.asShadow("Регулирует прозрачность нижней панели, меню и плиток чатов."));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        switch (item.id) {
            case ID_BLUR_MODE:
                showBlurModeDialog("Панели и меню", which -> {
                    KiwigramThemeConfig.setBlurMode(which);
                    refresh();
                });
                break;
            case ID_PROFILE_BLUR_MODE:
                showBlurModeDialog("Верхняя панель профиля", which -> {
                    KiwigramThemeConfig.setProfileBlurMode(which);
                    refresh();
                });
                break;
            case ID_TRANSPARENCY:
                showTransparencyDialog();
                break;
        }
    }

    private interface IntCallback {
        void onSelected(int value);
    }

    private void showBlurModeDialog(String title, IntCallback callback) {
        Context context = getParentActivity();
        if (context == null) return;
        String[] options = new String[]{
                "Без блюра (Google)",
                "Блюр",
                "Liquid Glass"
        };
        AlertDialog.Builder b = new AlertDialog.Builder(context);
        b.setTitle(title);
        b.setItems(options, (dialog, which) -> {
            callback.onSelected(which);
            Toast.makeText(context, title + ": " + options[which], Toast.LENGTH_SHORT).show();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void showTransparencyDialog() {
        Context context = getParentActivity();
        if (context == null) return;

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(14), dp(20), dp(8));

        final int[] value = new int[]{KiwigramThemeConfig.getSurfaceTransparency()};

        TextView label = new TextView(context);
        label.setText("Прозрачность: " + value[0] + "%");
        label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        label.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        label.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(label, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        SeekBar seekBar = new SeekBar(context);
        seekBar.setMax(85);
        seekBar.setProgress(value[0]);
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                value[0] = progress;
                label.setText("Прозрачность: " + progress + "%");
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
        root.addView(seekBar, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        TextView hint = new TextView(context);
        hint.setText("0% — плотные поверхности Material 3\n85% — максимальная прозрачность");
        hint.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        hint.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        hint.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(hint, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(context);
        b.setTitle("Прозрачность панелей и плиток");
        b.setView(root);
        b.setPositiveButton("Применить", (d, w) -> {
            KiwigramThemeConfig.setSurfaceTransparency(value[0]);
            refresh();
            Toast.makeText(context, "Прозрачность: " + value[0] + "%", Toast.LENGTH_SHORT).show();
        });
        b.setNeutralButton("0%", (d, w) -> {
            KiwigramThemeConfig.setSurfaceTransparency(0);
            refresh();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void refresh() {
        if (fragmentView != null) {
            fragmentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        }
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
            listView.invalidateItemDecorations();
        }
        if (actionBar != null) {
            actionBar.updateColors();
        }
    }
}
