package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Outline;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.KiwigramFeaturesConfig;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.INavigationLayout;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.ThemePreviewMessagesCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.glass.GlassTabView;

/**
 * 100% genuine in-app live UI preview built from Telegram's ACTUAL runtime views:
 * - Real {@link ThemePreviewMessagesCell} (real ChatMessageCell bubbles + real chat wallpaper)
 * - Real interactive {@link GlassTabView} bottom navigation bar (reflects Material You / Floating & colors)
 */
public class KiwigramLiveUiPreviewView extends FrameLayout {

    private final FrameLayout clippedContainer;
    private final ThemePreviewMessagesCell realMessagesPreview;
    private final FrameLayout realBottomBarHost;
    private final LinearLayout realTabsRow;
    private final GlassTabView[] realTabs = new GlassTabView[4];
    private int selectedTab = 0;

    public KiwigramLiveUiPreviewView(Context context, INavigationLayout parentLayout) {
        super(context);
        setPadding(dp(16), dp(6), dp(16), dp(8));

        clippedContainer = new FrameLayout(context);
        clippedContainer.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                float r = dp(Math.max(10, Math.min(28, KiwigramFeaturesConfig.getGlobalCornerRadiusDp())));
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), r);
            }
        });
        clippedContainer.setClipToOutline(true);

        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);

        // 1. REAL Telegram ThemePreviewMessagesCell (actual ChatMessageCells + real wallpaper)
        realMessagesPreview = new ThemePreviewMessagesCell(context, parentLayout, ThemePreviewMessagesCell.TYPE_KIWIGRAM);
        column.addView(realMessagesPreview, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        // 2. REAL Telegram GlassTabView bottom bar (interactive!)
        realBottomBarHost = new FrameLayout(context);
        realTabsRow = new LinearLayout(context);
        realTabsRow.setOrientation(LinearLayout.HORIZONTAL);
        realTabsRow.setGravity(Gravity.CENTER_VERTICAL);

        realTabs[0] = GlassTabView.createMainTab(context, null, GlassTabView.TabAnimation.CHATS, R.string.MainTabsChats);
        realTabs[1] = GlassTabView.createMainTab(context, null, GlassTabView.TabAnimation.CONTACTS, R.string.MainTabsContacts);
        realTabs[2] = GlassTabView.createMainTab(context, null, GlassTabView.TabAnimation.SETTINGS, R.string.Settings);
        realTabs[3] = GlassTabView.createAvatar(context, null, UserConfig.selectedAccount, R.string.MainTabsProfile);

        for (int i = 0; i < realTabs.length; i++) {
            final int idx = i;
            realTabs[i].setSelected(i == selectedTab, false);
            realTabs[i].setOnClickListener(v -> {
                selectedTab = idx;
                for (int j = 0; j < realTabs.length; j++) {
                    realTabs[j].setSelected(j == selectedTab, true);
                }
            });
            realTabsRow.addView(realTabs[i], LayoutHelper.createLinear(0, 56, 1f));
        }

        realBottomBarHost.addView(realTabsRow, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 60, Gravity.CENTER));
        column.addView(realBottomBarHost, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        clippedContainer.addView(column, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        addView(clippedContainer, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        refresh();
    }

    public void refresh() {
        clippedContainer.invalidateOutline();
        realMessagesPreview.invalidate();

        final boolean isDark = Theme.isCurrentThemeDark();
        final boolean materialYou = KiwigramThemeConfig.isBottomBarMaterialYou();
        int barCol = Theme.getColor(Theme.key_glass_targetMainTabs);
        int barAlpha = KiwigramThemeConfig.getSurfaceAlpha();
        if (KiwigramThemeConfig.getBlurMode() != KiwigramThemeConfig.BLUR_MODE_NONE && KiwigramThemeConfig.getSurfaceTransparency() == 0) {
            barAlpha = 230;
        }
        int finalBarCol = ColorUtils.setAlphaComponent(barCol, barAlpha);

        if (materialYou) {
            realBottomBarHost.setPadding(0, 0, 0, 0);
            realBottomBarHost.setBackgroundColor(finalBarCol);
            realTabsRow.setBackground(null);
            realTabsRow.setPadding(dp(4), dp(4), dp(4), dp(2));
        } else {
            realBottomBarHost.setPadding(dp(10), dp(6), dp(10), dp(8));
            realBottomBarHost.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            GradientDrawable pillBg = new GradientDrawable();
            pillBg.setCornerRadius(dp(Math.min(30, KiwigramThemeConfig.getBottomBarRadiusDp())));
            pillBg.setColor(finalBarCol);
            pillBg.setStroke(dp(1), isDark ? 0x22FFFFFF : 0x16000000);
            realTabsRow.setBackground(pillBg);
            realTabsRow.setPadding(dp(6), dp(4), dp(6), dp(2));
        }

        realTabs[1].setVisibility(KiwigramThemeConfig.isBottomBarShowContacts() ? VISIBLE : GONE);
        realTabs[2].setVisibility(KiwigramThemeConfig.isBottomBarShowCallsSettings() ? VISIBLE : GONE);
        realTabs[3].setVisibility(KiwigramThemeConfig.isBottomBarShowProfile() ? VISIBLE : GONE);
        for (GlassTabView tab : realTabs) {
            tab.updateKiwigramLayout();
            tab.updateColorsLottie();
        }
        invalidate();
    }
}
