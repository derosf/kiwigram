package org.telegram.ui;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;

import org.telegram.messenger.KiwigramFeaturesConfig;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;
import java.util.Locale;

/**
 * Features -> "Голосовые и видео".
 * Voice/round speed, disable next voice autoplay, double-tap video seek step.
 */
public class KiwigramMediaToolsActivity extends BaseFragment {

    private static final int ID_VOICE_SPEED = 1;
    private static final int ID_DISABLE_VOICE_AUTOPLAY = 2;
    private static final int ID_VIDEO_SEEK = 3;

    private UniversalRecyclerView listView;

    public static String getSummary() {
        return String.format(Locale.US, "%.1fx • %d сек",
                KiwigramFeaturesConfig.getVoiceSpeed(),
                KiwigramFeaturesConfig.getVideoSeekSeconds());
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Голосовые и видео");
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
        items.add(UItem.asHeader("Голосовые и кружки"));
        items.add(UItem.asButton(ID_VOICE_SPEED, "Скорость воспроизведения", String.format(Locale.US, "%.1fx", KiwigramFeaturesConfig.getVoiceSpeed())));
        items.add(UItem.asCheck(ID_DISABLE_VOICE_AUTOPLAY, "Не включать следующее голосовое само").setChecked(KiwigramFeaturesConfig.isDisableNextVoiceAutoplay()));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader("Видео"));
        items.add(UItem.asButton(ID_VIDEO_SEEK, "Перемотка двойным тапом", KiwigramFeaturesConfig.getVideoSeekSeconds() + " сек"));
        items.add(UItem.asShadow("Задаёт шаг перемотки вперёд и назад при двойном нажатии на края видеоплеера."));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        switch (item.id) {
            case ID_VOICE_SPEED:
                showVoiceSpeedPicker();
                break;
            case ID_DISABLE_VOICE_AUTOPLAY:
                KiwigramFeaturesConfig.setDisableNextVoiceAutoplay(!KiwigramFeaturesConfig.isDisableNextVoiceAutoplay());
                refresh();
                break;
            case ID_VIDEO_SEEK:
                showVideoSeekPicker();
                break;
        }
    }

    private void showVoiceSpeedPicker() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        String[] labels = new String[]{"0.5x", "0.8x", "1.0x (обычная)", "1.5x", "2.0x", "2.5x", "3.0x"};
        float[] speeds = new float[]{0.5f, 0.8f, 1.0f, 1.5f, 2.0f, 2.5f, 3.0f};
        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Скорость голосовых и кружков");
        b.setItems(labels, (d, which) -> {
            KiwigramFeaturesConfig.setVoiceSpeed(speeds[which]);
            org.telegram.messenger.MediaController.getInstance().setPlaybackSpeed(false, speeds[which]);
            refresh();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void showVideoSeekPicker() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        String[] labels = new String[]{"5 секунд", "10 секунд", "15 секунд", "30 секунд"};
        int[] secs = new int[]{5, 10, 15, 30};
        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Перемотка двойным тапом");
        b.setItems(labels, (d, which) -> {
            KiwigramFeaturesConfig.setVideoSeekSeconds(secs[which]);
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
