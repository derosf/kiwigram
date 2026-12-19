package org.telegram.ui;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.Toast;

import org.telegram.messenger.MessagesController;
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
 * Kiwigram Settings hub with clean logical categories:
 * 1. Оформление (Внешний вид, Нижняя панель, Иконка приложения)
 * 2. Чаты (Сохранение удалённых, Автоответчик, Пузырьки)
 * 3. О Kiwigram (создатель и официальный канал)
 */
public class KiwigramSettingsActivity extends BaseFragment {

    private static final int ID_APPEARANCE = 1;
    private static final int ID_BOTTOM_BAR = 2;
    private static final int ID_APP_ICON = 3;
    private static final int ID_CHATS = 4;
    private static final int ID_CREATOR = 5;
    private static final int ID_CHANNEL = 6;

    private UniversalRecyclerView listView;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Настройки Kiwigram");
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
        frameLayout.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));

        listView = new UniversalRecyclerView(this, this::fillItems, this::onClick, null);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        frameLayout.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = frameLayout;
        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }

    private String getCurrentIconName() {
        if (LauncherIconController.isEnabled(LauncherIconController.LauncherIcon.AQUA)) {
            return "Синий неон";
        }
        if (LauncherIconController.isEnabled(LauncherIconController.LauncherIcon.NOX)) {
            return "Тёмный монохром";
        }
        return "Kiwi Зелёная";
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader("Оформление"));
        items.add(UItem.asButton(ID_APPEARANCE, "Внешний вид", "Material You, прозрачность, цвета сообщений и другое"));
        items.add(UItem.asButton(ID_BOTTOM_BAR, "Нижняя панель", "Цвета, закругление " + org.telegram.ui.ActionBar.KiwigramThemeConfig.getBottomBarRadiusDp() + " dp, вкладки и подписи"));
        items.add(UItem.asButton(ID_APP_ICON, "Иконка приложения", getCurrentIconName()));
        items.add(UItem.asShadow("Гибкая настройка Material You, Liquid Glass, прозрачности, нижней панели и иконки приложения."));

        items.add(UItem.asHeader("Чаты"));
        String chatsSummary;
        boolean saveDel = org.telegram.messenger.KiwigramDeletedMessages.isSaveDeletedMessages();
        boolean autoRep = org.telegram.messenger.KiwigramAutoReply.isEnabled();
        if (saveDel && autoRep) {
            chatsSummary = "Анти-удаление и автоответчик включены";
        } else if (saveDel) {
            chatsSummary = "Сохранение удалённых включено";
        } else if (autoRep) {
            chatsSummary = "Автоответчик включён";
        } else {
            chatsSummary = "Удалённые сообщения, автоответчик, пузырьки";
        }
        items.add(UItem.asButton(ID_CHATS, "Чаты", chatsSummary));
        items.add(UItem.asShadow("Сохранение удалённых сообщений, автоответчик и стиль пузырьков. Лента каналов доступна в меню (⋮) на главном экране."));

        items.add(UItem.asHeader("О Kiwigram"));
        items.add(UItem.asButton(ID_CREATOR, "Создатель", "@derosf"));
        items.add(UItem.asButton(ID_CHANNEL, "Официальный канал", "@kiwigramoffical"));
        items.add(UItem.asShadow("Значки обновляются автоматически из репозитория GitHub (badges.json)."));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        switch (item.id) {
            case ID_APPEARANCE:
                presentFragment(new KiwigramAppearanceActivity());
                break;
            case ID_BOTTOM_BAR:
                presentFragment(new KiwigramBottomBarActivity());
                break;
            case ID_APP_ICON:
                showIconPickerDialog();
                break;
            case ID_CHATS:
                presentFragment(new KiwigramChatsActivity());
                break;
            case ID_CREATOR:
                MessagesController.getInstance(currentAccount).openByUserName("derosf", this, 0);
                break;
            case ID_CHANNEL:
                MessagesController.getInstance(currentAccount).openByUserName("kiwigramoffical", this, 0);
                break;
        }
    }

    private void showIconPickerDialog() {
        Context context = getParentActivity();
        if (context == null) return;
        String[] labels = new String[]{
                "Kiwi Зелёная",
                "Синий неон",
                "Тёмный монохром"
        };
        int[] iconRes = new int[]{
                org.telegram.messenger.R.mipmap.ic_launcher_round,
                org.telegram.messenger.R.mipmap.icon_4_launcher_round,
                org.telegram.messenger.R.mipmap.icon_2_launcher_round
        };
        LauncherIconController.LauncherIcon[] icons = new LauncherIconController.LauncherIcon[]{
                LauncherIconController.LauncherIcon.DEFAULT,
                LauncherIconController.LauncherIcon.AQUA,
                LauncherIconController.LauncherIcon.NOX
        };

        android.widget.LinearLayout root = new android.widget.LinearLayout(context);
        root.setOrientation(android.widget.LinearLayout.VERTICAL);
        int p = org.telegram.messenger.AndroidUtilities.dp(16);
        root.setPadding(p, org.telegram.messenger.AndroidUtilities.dp(8), p, org.telegram.messenger.AndroidUtilities.dp(8));

        AlertDialog.Builder b = new AlertDialog.Builder(context);
        b.setTitle("Иконка приложения");
        b.setView(root);
        b.setNegativeButton("Закрыть", null);
        AlertDialog dialog = b.create();

        for (int i = 0; i < icons.length; i++) {
            final int idx = i;
            boolean active = LauncherIconController.isEnabled(icons[i]);
            android.widget.LinearLayout row = new android.widget.LinearLayout(context);
            row.setOrientation(android.widget.LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setPadding(org.telegram.messenger.AndroidUtilities.dp(12), org.telegram.messenger.AndroidUtilities.dp(10),
                    org.telegram.messenger.AndroidUtilities.dp(12), org.telegram.messenger.AndroidUtilities.dp(10));
            if (active) {
                android.graphics.drawable.GradientDrawable activeBg = new android.graphics.drawable.GradientDrawable();
                activeBg.setCornerRadius(org.telegram.messenger.AndroidUtilities.dp(20));
                activeBg.setColor(Theme.multAlpha(Theme.getColor(Theme.key_featuredStickers_addButton), 0.16f));
                row.setBackground(activeBg);
            }

            android.widget.ImageView iv = new android.widget.ImageView(context);
            iv.setImageResource(iconRes[i]);
            iv.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
            iv.setOutlineProvider(org.telegram.messenger.utils.ViewOutlineProviderImpl.BOUNDS_OVAL);
            iv.setClipToOutline(true);
            row.addView(iv, LayoutHelper.createLinear(48, 48, 0, 0, 14, 0));

            android.widget.TextView tv = new android.widget.TextView(context);
            tv.setText(active ? labels[i] + "  ✓" : labels[i]);
            tv.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 16);
            tv.setTextColor(Theme.getColor(active ? Theme.key_windowBackgroundWhiteBlueText : Theme.key_windowBackgroundWhiteBlackText));
            row.addView(tv, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));

            row.setOnClickListener(v -> {
                LauncherIconController.setIcon(icons[idx]);
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                Toast.makeText(context, "Иконка изменена: " + labels[idx], Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            });
            root.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        }

        showDialog(dialog);
    }
}
