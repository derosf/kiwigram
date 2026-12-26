package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.util.TypedValue;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Toast;

import org.telegram.messenger.KiwigramPluginEngine;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

/**
 * Kiwigram Plugins screen for HTML-like KiwiScript (.kiwi) plugins.
 */
public class KiwigramPluginsActivity extends BaseFragment {

    private static final int ID_ADD_PLUGIN = 1;
    private static final int ID_TEMPLATE_KOMET = 2;
    private static final int ID_TEMPLATE_KIWI = 3;
    private static final int ID_DOCS = 4;
    private static final int ID_PLUGIN_BASE = 100;

    private UniversalRecyclerView listView;
    private ArrayList<KiwigramPluginEngine.KiwiPlugin> plugins = new ArrayList<>();

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Плагины (.kiwi)");
        actionBar.setAllowOverlayTitle(true);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        plugins = KiwigramPluginEngine.loadPlugins();

        FrameLayout frameLayout = new FrameLayout(context);
        org.telegram.ui.ActionBar.ThemeBind.backgroundColor(frameLayout, Theme.key_windowBackgroundGray);

        listView = new UniversalRecyclerView(this, this::fillItems, this::onClick, this::onLongClick);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        frameLayout.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = frameLayout;
        return fragmentView;
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader("KiwiScript (.kiwi)"));
        items.add(UItem.asButton(ID_ADD_PLUGIN, "Добавить плагин (.kiwi)", "Вставить свой код"));
        items.add(UItem.asButton(ID_DOCS, "Справка по KiwiScript", "Синтаксис тегов"));
        items.add(UItem.asShadow("Ультра-лёгкий язык плагинов, похожий на HTML. Полностью безопасен."));

        items.add(UItem.asHeader("Готовые шаблоны"));
        items.add(UItem.asButton(ID_TEMPLATE_KOMET, "Komet OLED", "Чёрная тема с пастельным акцентом"));
        items.add(UItem.asButton(ID_TEMPLATE_KIWI, "Киви Лайм", "Чёрная тема с ярким киви"));
        items.add(UItem.asShadow("Нажмите, чтобы установить и применить шаблон в один тап."));

        if (!plugins.isEmpty()) {
            items.add(UItem.asHeader("Установленные плагины"));
            for (int i = 0; i < plugins.size(); i++) {
                KiwigramPluginEngine.KiwiPlugin p = plugins.get(i);
                items.add(UItem.asButton(
                        ID_PLUGIN_BASE + i,
                        p.name + " v" + p.version,
                        "от " + p.author
                ));
            }
            items.add(UItem.asShadow("Нажмите — применить. Зажмите — удалить."));
        }
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        if (item.id == ID_ADD_PLUGIN) {
            showEditorDialog(KiwigramPluginEngine.TEMPLATE_KIWI);
        } else if (item.id == ID_TEMPLATE_KOMET) {
            installAndApply(KiwigramPluginEngine.TEMPLATE_KOMET);
        } else if (item.id == ID_TEMPLATE_KIWI) {
            installAndApply(KiwigramPluginEngine.TEMPLATE_KIWI);
        } else if (item.id == ID_DOCS) {
            if (getParentActivity() == null) return;
            AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
            b.setTitle("Справка KiwiScript (.kiwi)");
            b.setMessage(KiwigramPluginEngine.DOCS);
            b.setPositiveButton("Понятно", null);
            showDialog(b.create());
        } else if (item.id >= ID_PLUGIN_BASE) {
            int idx = item.id - ID_PLUGIN_BASE;
            if (idx >= 0 && idx < plugins.size()) {
                KiwigramPluginEngine.KiwiPlugin p = plugins.get(idx);
                KiwigramPluginEngine.applyPlugin(getParentActivity(), p);
                p.enabled = true;
                KiwigramPluginEngine.savePlugins(plugins);
                refresh();
            }
        }
    }

    private boolean onLongClick(UItem item, View view, int position, float x, float y) {
        if (item == null || item.id < ID_PLUGIN_BASE) return false;
        int idx = item.id - ID_PLUGIN_BASE;
        if (idx < 0 || idx >= plugins.size() || getParentActivity() == null) return false;
        KiwigramPluginEngine.KiwiPlugin p = plugins.get(idx);
        AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
        b.setTitle("Удалить плагин?");
        b.setMessage(p.name);
        b.setPositiveButton("Удалить", (d, w) -> {
            plugins.remove(idx);
            KiwigramPluginEngine.savePlugins(plugins);
            refresh();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
        return true;
    }

    private void showEditorDialog(String initialCode) {
        Context context = getParentActivity();
        if (context == null) return;
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(10), dp(18), dp(6));

        EditText editor = new EditText(context);
        editor.setText(initialCode);
        editor.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        editor.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        editor.setMinLines(8);
        editor.setMaxLines(14);
        root.addView(editor, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(context);
        b.setTitle("Новый плагин (.kiwi)");
        b.setView(root);
        b.setPositiveButton("Сохранить и применить", (d, w) -> installAndApply(editor.getText().toString()));
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void installAndApply(String source) {
        KiwigramPluginEngine.KiwiPlugin p = KiwigramPluginEngine.parseMetadata(source);
        p.enabled = true;
        plugins.add(0, p);
        KiwigramPluginEngine.savePlugins(plugins);
        KiwigramPluginEngine.applyPlugin(getParentActivity(), p);
        if (getParentActivity() != null) {
            Toast.makeText(getParentActivity(), "Плагин «" + p.name + "» установлен", Toast.LENGTH_SHORT).show();
        }
        refresh();
    }

    private void refresh() {
        if (fragmentView != null) {
            fragmentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        }
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
            listView.invalidate();
        }
        if (actionBar != null) {
            actionBar.updateColors();
        }
    }
}
