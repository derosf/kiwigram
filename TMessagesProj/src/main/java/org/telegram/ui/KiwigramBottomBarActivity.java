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
 * Kiwigram Bottom Bar customization screen:
 * corner radius, hiding tab labels, blur/glass style, and toggling individual tabs.
 */
public class KiwigramBottomBarActivity extends BaseFragment {

    private static final int ID_RADIUS = 1;
    private static final int ID_HIDE_LABELS = 2;
    private static final int ID_BLUR_STYLE = 3;
    private static final int ID_TAB_CONTACTS = 4;
    private static final int ID_TAB_CALLS_SETTINGS = 5;
    private static final int ID_TAB_PROFILE = 6;

    private UniversalRecyclerView listView;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Нижняя панель");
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
        items.add(UItem.asHeader("Форма и стиль"));
        items.add(UItem.asButton(ID_RADIUS, "Закругление углов", KiwigramThemeConfig.getBottomBarRadiusDp() + " dp"));
        items.add(UItem.asCheck(ID_HIDE_LABELS, "Скрыть подписи под иконками").setChecked(KiwigramThemeConfig.isBottomBarHideLabels()));
        items.add(UItem.asButton(ID_BLUR_STYLE, "Эффект блюра и стекла", KiwigramThemeConfig.getBlurModeName()));
        items.add(UItem.asShadow("0 dp — прямоугольная панель, 28–32 dp — капсула в стиле Material You / Liquid Glass."));

        items.add(UItem.asHeader("Вкладки нижней панели"));
        items.add(UItem.asCheck(ID_TAB_CONTACTS, "Контакты / Новости").setChecked(KiwigramThemeConfig.isBottomBarShowContacts()));
        items.add(UItem.asCheck(ID_TAB_CALLS_SETTINGS, "Настройки / Звонки").setChecked(KiwigramThemeConfig.isBottomBarShowCallsSettings()));
        items.add(UItem.asCheck(ID_TAB_PROFILE, "Профиль").setChecked(KiwigramThemeConfig.isBottomBarShowProfile()));
        items.add(UItem.asShadow("Уберите ненужные вкладки для минимализма. Вкладка «Чаты» всегда остаётся закреплённой."));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        switch (item.id) {
            case ID_RADIUS:
                showRadiusDialog();
                break;
            case ID_HIDE_LABELS:
                KiwigramThemeConfig.setBottomBarHideLabels(!KiwigramThemeConfig.isBottomBarHideLabels());
                refresh();
                break;
            case ID_BLUR_STYLE:
                showBlurDialog();
                break;
            case ID_TAB_CONTACTS:
                KiwigramThemeConfig.setBottomBarShowContacts(!KiwigramThemeConfig.isBottomBarShowContacts());
                refresh();
                break;
            case ID_TAB_CALLS_SETTINGS:
                KiwigramThemeConfig.setBottomBarShowCallsSettings(!KiwigramThemeConfig.isBottomBarShowCallsSettings());
                refresh();
                break;
            case ID_TAB_PROFILE:
                KiwigramThemeConfig.setBottomBarShowProfile(!KiwigramThemeConfig.isBottomBarShowProfile());
                refresh();
                break;
        }
    }

    private void showRadiusDialog() {
        Context context = getParentActivity();
        if (context == null) return;

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(14), dp(20), dp(8));

        final int[] value = new int[]{KiwigramThemeConfig.getBottomBarRadiusDp()};

        TextView label = new TextView(context);
        label.setText("Закругление: " + value[0] + " dp");
        label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        label.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        label.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(label, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        SeekBar seekBar = new SeekBar(context);
        seekBar.setMax(32);
        seekBar.setProgress(value[0]);
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                value[0] = progress;
                label.setText("Закругление: " + progress + " dp");
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
        root.addView(seekBar, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        TextView hint = new TextView(context);
        hint.setText("0 dp — острые углы  •  16 dp — мягкая плитка  •  28 dp — пилюля");
        hint.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        hint.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        hint.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(hint, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(context);
        b.setTitle("Закругление нижней панели");
        b.setView(root);
        b.setPositiveButton("Применить", (d, w) -> {
            KiwigramThemeConfig.setBottomBarRadiusDp(value[0]);
            refresh();
            Toast.makeText(context, "Закругление: " + value[0] + " dp", Toast.LENGTH_SHORT).show();
        });
        b.setNeutralButton("По умолчанию (28 dp)", (d, w) -> {
            KiwigramThemeConfig.setBottomBarRadiusDp(28);
            refresh();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void showBlurDialog() {
        Context context = getParentActivity();
        if (context == null) return;
        String[] options = new String[]{
                "Без блюра (Google)",
                "Блюр",
                "Liquid Glass"
        };
        AlertDialog.Builder b = new AlertDialog.Builder(context);
        b.setTitle("Эффект блюра и стекла");
        b.setItems(options, (d, which) -> {
            KiwigramThemeConfig.setBlurMode(which);
            refresh();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void refresh() {
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }
}
