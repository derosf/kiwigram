package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;

import org.telegram.messenger.KiwigramFeaturesConfig;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

/**
 * Kiwigram Settings hub with top brand card and 4 crystal-clear sections:
 * 1. Внешний вид (all visual customization, live preview, themes, icons, effects)
 * 2. Функции (deleted & edited history, auto-reply, quick replies, voice/video, local Premium)
 * 3. Приватность и защита (Ghost mode, per-chat PIN lock, hide phone, confirmations, focus, anti-spam)
 * 4. О Kiwigram (creator, official channel, support)
 * Pixel OS circular icons are shown ONLY on this top-level Kiwigram screen.
 */
public class KiwigramSettingsActivity extends BaseFragment {

    private static final int ID_APPEARANCE = 1;
    private static final int ID_FEATURES = 2;
    private static final int ID_PRIVACY = 3;
    private static final int ID_ABOUT = 4;
    private static final int ID_DEV_TOOLS = 5;
    private static final int ID_ARCADE = 6;

    private UniversalRecyclerView listView;
    private FrameLayout headerCard;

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
        org.telegram.ui.ActionBar.ThemeBind.backgroundColor(frameLayout, Theme.key_windowBackgroundGray);

        headerCard = KiwigramAboutActivity.createBrandHeaderCard(context, this);

        listView = new UniversalRecyclerView(this, this::fillItems, this::onClick, null);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        androidx.recyclerview.widget.DefaultItemAnimator anim = new androidx.recyclerview.widget.DefaultItemAnimator();
        anim.setSupportsChangeAnimations(false);
        anim.setAddDuration(240);
        anim.setRemoveDuration(200);
        anim.setMoveDuration(240);
        listView.setItemAnimator(anim);
        frameLayout.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = frameLayout;
        return fragmentView;
    }

    @Override
    public void onThemeColorsChanged() {
        super.onThemeColorsChanged();
        if (headerCard != null) {
            KiwigramAboutActivity.updateBrandHeaderCard(headerCard);
            org.telegram.messenger.KiwigramUpdater.checkForUpdatesAsync(false, () -> KiwigramAboutActivity.updateBrandHeaderCard(headerCard));
        }
        if (fragmentView != null) {
            fragmentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        }
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(false);
            listView.invalidateItemDecorations();
            listView.invalidate();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (headerCard != null) {
            KiwigramAboutActivity.updateBrandHeaderCard(headerCard);
            org.telegram.messenger.KiwigramUpdater.checkForUpdatesAsync(false, () -> KiwigramAboutActivity.updateBrandHeaderCard(headerCard));
        }
        if (fragmentView != null) {
            fragmentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        }
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (headerCard != null) {
            items.add(UItem.asCustomShadow(headerCard, LayoutHelper.WRAP_CONTENT));
        }

        items.add(UItem.asHeader("Основные разделы"));
        items.add(UItem.asButton(ID_APPEARANCE, org.telegram.messenger.R.drawable.ms_kiwi_palette, "Внешний вид"));
        items.add(UItem.asButton(ID_FEATURES, org.telegram.messenger.R.drawable.ms_kiwi_tune, "Функции"));
        items.add(UItem.asButton(ID_PRIVACY, org.telegram.messenger.R.drawable.ms_settings_privacy, "Приватность и защита"));
        items.add(UItem.asButton(ID_ARCADE, org.telegram.messenger.R.drawable.ms_kiwi_games, "Игровой уголок"));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader("О приложении"));
        items.add(UItem.asButton(ID_ABOUT, org.telegram.messenger.R.drawable.ms_settings_features, "О Kiwigram"));
        if (KiwigramDevToolsActivity.isAuthorizedDeveloper(currentAccount)) {
            items.add(UItem.asButton(ID_DEV_TOOLS, org.telegram.messenger.R.drawable.ms_kiwi_tune, "Панель разработчика"));
        }
        items.add(UItem.asShadow(null));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        switch (item.id) {
            case ID_APPEARANCE:
                presentFragment(new KiwigramAppearanceActivity());
                break;
            case ID_FEATURES:
                presentFragment(new KiwigramFeaturesActivity());
                break;
            case ID_PRIVACY:
                presentFragment(new KiwigramPrivacyActivity());
                break;
            case ID_ARCADE:
                presentFragment(new KiwigramArcadeHubActivity());
                break;
            case ID_ABOUT:
                presentFragment(new KiwigramAboutActivity());
                break;
            case ID_DEV_TOOLS:
                presentFragment(new KiwigramDevToolsActivity());
                break;
        }
    }
}
