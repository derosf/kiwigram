package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.KiwigramFeaturesConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.KiwigramNickStyle;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Components.LayoutHelper;

/**
 * Clean, live-preview editor for Nickname colors, gradients, and neon glow/shadows.
 */
public class KiwigramNickStyleActivity extends BaseFragment {

    private static final int[] SOLID_PRESETS = new int[]{
            0xFF64DD17, 0xFF00E5FF, 0xFF448AFF, 0xFFB388FF,
            0xFFFF4081, 0xFFFF5252, 0xFFFFAB40, 0xFFFFD740
    };

    private TextView previewName;
    private LinearLayout gradientsContainer;
    private LinearLayout solidsRow;
    private LinearLayout glowRow;
    private TextCheckCell applyAllCell;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Стиль имени");
        actionBar.setAllowOverlayTitle(true);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) finishFragment();
            }
        });

        FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));

        ScrollView scroll = new ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);
        root.addView(scroll, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(10), dp(16), dp(28));
        content.setLayoutTransition(new android.animation.LayoutTransition());
        scroll.addView(content, new ScrollView.LayoutParams(ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));

        // Live preview card
        FrameLayout previewCard = new FrameLayout(context);
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setCornerRadius(dp(Math.min(28, KiwigramFeaturesConfig.getGlobalCornerRadiusDp())));
        cardBg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        previewCard.setBackground(cardBg);
        previewCard.setPadding(dp(20), dp(26), dp(20), dp(26));

        TLRPC.User self = UserConfig.getInstance(currentAccount).getCurrentUser();
        String displayName = self != null ? UserObject.getUserName(self) : "Kiwigram User";

        previewName = new TextView(context);
        previewName.setText(displayName);
        previewName.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 25);
        previewName.setTypeface(AndroidUtilities.bold());
        previewName.setGravity(Gravity.CENTER);
        previewName.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        previewCard.addView(previewName, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER));

        content.addView(previewCard, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 14));

        // Reset button pill
        TextView resetBtn = new TextView(context);
        resetBtn.setText("Сбросить стиль имени");
        resetBtn.setGravity(Gravity.CENTER);
        resetBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        resetBtn.setTypeface(AndroidUtilities.bold());
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        resetBtn.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        GradientDrawable resetBg = new GradientDrawable();
        resetBg.setCornerRadius(dp(22));
        resetBg.setColor(ColorUtils.blendARGB(Theme.getColor(Theme.key_windowBackgroundWhite), accent, 0.14f));
        resetBtn.setBackground(resetBg);
        resetBtn.setOnClickListener(v -> {
            KiwigramNickStyle.reset();
            rebuildAll(context);
            Toast.makeText(context, "Стиль имени сброшен", Toast.LENGTH_SHORT).show();
        });
        content.addView(resetBtn, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 44, 0, 0, 0, 16));

        // Glow & shadow section
        addHeader(context, content, "Свечение и тень");
        glowRow = new LinearLayout(context);
        glowRow.setOrientation(LinearLayout.HORIZONTAL);
        content.addView(glowRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 16));

        // Solid colors section
        addHeader(context, content, "Однотонный цвет");
        solidsRow = new LinearLayout(context);
        solidsRow.setOrientation(LinearLayout.HORIZONTAL);
        solidsRow.setGravity(Gravity.CENTER);
        content.addView(solidsRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 16));

        // Gradients section
        addHeader(context, content, "Градиенты");
        gradientsContainer = new LinearLayout(context);
        gradientsContainer.setOrientation(LinearLayout.VERTICAL);
        content.addView(gradientsContainer, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 14));

        // Apply scope toggle
        FrameLayout optCard = new FrameLayout(context);
        GradientDrawable optBg = new GradientDrawable();
        optBg.setCornerRadius(dp(Math.min(24, KiwigramFeaturesConfig.getGlobalCornerRadiusDp())));
        optBg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        optCard.setBackground(optBg);
        applyAllCell = new TextCheckCell(context);
        applyAllCell.setTextAndCheck("Применять ко всем чатам и профилям", KiwigramNickStyle.isApplyToAllChats(), false);
        applyAllCell.setOnClickListener(v -> {
            boolean next = !KiwigramNickStyle.isApplyToAllChats();
            KiwigramNickStyle.setApplyToAllChats(next);
            applyAllCell.setChecked(next);
        });
        optCard.addView(applyAllCell, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        content.addView(optCard, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        rebuildAll(context);
        fragmentView = root;
        return root;
    }

    private void addHeader(Context context, LinearLayout parent, String text) {
        TextView tv = new TextView(context);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        tv.setTypeface(AndroidUtilities.bold());
        tv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueHeader));
        parent.addView(tv, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 6, 0, 0, 8));
    }

    private void rebuildAll(Context context) {
        int primary = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        KiwigramNickStyle.applyToTextView(previewName, primary);

        // Glow pills
        glowRow.removeAllViews();
        int curGlow = KiwigramNickStyle.getGlowMode();
        String[] gNames = new String[]{"Выкл", "Тень", "Неон", "Яркий"};
        for (int i = 0; i < gNames.length; i++) {
            final int g = i;
            TextView pill = new TextView(context);
            pill.setText(gNames[i]);
            pill.setGravity(Gravity.CENTER);
            pill.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            pill.setTypeface(i == curGlow ? AndroidUtilities.bold() : null);
            pill.setTextColor(i == curGlow ? 0xFFFFFFFF : primary);
            GradientDrawable gd = new GradientDrawable();
            gd.setCornerRadius(dp(18));
            gd.setColor(i == curGlow ? accent : ColorUtils.setAlphaComponent(primary, 18));
            pill.setBackground(gd);
            pill.setOnClickListener(v -> {
                KiwigramNickStyle.setGlowMode(g);
                rebuildAll(context);
            });
            glowRow.addView(pill, LayoutHelper.createLinear(0, 38, 1f, i == 0 ? 0 : 4, 0, i == gNames.length - 1 ? 0 : 4, 0));
        }

        // Solid dots
        solidsRow.removeAllViews();
        boolean isSolid = KiwigramNickStyle.getMode() == KiwigramNickStyle.MODE_SOLID;
        int curSolid = KiwigramNickStyle.getSolidColor();
        for (int col : SOLID_PRESETS) {
            View dot = new View(context);
            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            gd.setColor(col);
            if (isSolid && (curSolid | 0xFF000000) == col) {
                gd.setStroke(dp(3), primary);
            } else {
                gd.setStroke(dp(1), 0x33000000);
            }
            dot.setBackground(gd);
            dot.setOnClickListener(v -> {
                KiwigramNickStyle.setSolidColor(col);
                rebuildAll(context);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(34), dp(34));
            lp.setMargins(dp(4), dp(4), dp(4), dp(4));
            solidsRow.addView(dot, lp);
        }

        // Gradient tiles
        gradientsContainer.removeAllViews();
        boolean isGrad = KiwigramNickStyle.getMode() == KiwigramNickStyle.MODE_GRADIENT;
        int curGrad = KiwigramNickStyle.getGradientIndex();
        LinearLayout row = null;
        for (int i = 0; i < KiwigramNickStyle.GRADIENT_NAMES.length; i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(context);
                row.setOrientation(LinearLayout.HORIZONTAL);
                gradientsContainer.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));
            }
            final int idx = i;
            boolean sel = isGrad && curGrad == i;
            FrameLayout tile = new FrameLayout(context);
            GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, KiwigramNickStyle.GRADIENT_COLORS[i]);
            gd.setCornerRadius(dp(18));
            if (sel) gd.setStroke(dp(3), Color.WHITE);
            tile.setBackground(gd);

            TextView label = new TextView(context);
            label.setText(sel ? KiwigramNickStyle.GRADIENT_NAMES[i] + " ✓" : KiwigramNickStyle.GRADIENT_NAMES[i]);
            label.setTextColor(0xFFFFFFFF);
            label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
            label.setTypeface(AndroidUtilities.bold());
            label.setShadowLayer(dp(3), 0, dp(1), 0x88000000);
            tile.addView(label, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER));

            tile.setOnClickListener(v -> {
                KiwigramNickStyle.setGradientIndex(idx);
                rebuildAll(context);
            });
            if (row != null) {
                row.addView(tile, LayoutHelper.createLinear(0, 52, 1f, i % 2 == 0 ? 0 : 4, 0, i % 2 == 0 ? 4 : 0, 0));
            }
        }
    }
}
