package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.KiwigramProfileBanner;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

/**
 * "Баннер профиля": choose the banner of the profile screen — automatic gradient, a ready preset or a picture from
 * the gallery.
 */
public class KiwigramProfileBannerActivity extends BaseFragment {

    private static final int REQUEST_PICK_IMAGE = 7311;
    private static final int COLUMNS = 3;

    private FrameLayout previewView;
    private TextView previewLabel;
    private LinearLayout swatchesContainer;
    private TextView resetButton;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Баннер профиля");
        actionBar.setAllowOverlayTitle(true);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        final FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));

        final ScrollView scroll = new ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);
        root.addView(scroll, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        final LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(8), dp(16), dp(24));
        scroll.addView(content, new ScrollView.LayoutParams(ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));

        // preview
        previewView = new FrameLayout(context);
        previewView.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(28));
            }
        });
        previewView.setClipToOutline(true);
        previewLabel = new TextView(context);
        previewLabel.setTextColor(0xFFFFFFFF);
        previewLabel.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        previewLabel.setTypeface(AndroidUtilities.bold());
        previewLabel.setShadowLayer(dp(3), 0, dp(1), 0x99000000);
        previewView.addView(previewLabel, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.BOTTOM | Gravity.START, 18, 0, 18, 16));
        content.addView(previewView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 190, 0, 0, 0, 16));

        // actions
        final LinearLayout actions = new LinearLayout(context);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        final TextView pick = makeButton(context, "Из галереи", true);
        pick.setOnClickListener(v -> openGallery());
        final TextView reset = makeButton(context, "Сбросить", false);
        resetButton = reset;
        reset.setOnClickListener(v -> {
            if (KiwigramProfileBanner.getMode() == KiwigramProfileBanner.MODE_CUSTOM) {
                KiwigramProfileBanner.removeCustom();
            } else {
                KiwigramProfileBanner.reset();
            }
            refresh();
        });
        actions.addView(pick, LayoutHelper.createLinear(0, 52, 1f, 0, 0, 6, 0));
        actions.addView(reset, LayoutHelper.createLinear(0, 52, 1f, 6, 0, 0, 0));
        content.addView(actions, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 20));

        final TextView header = new TextView(context);
        header.setText("Готовые баннеры");
        header.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        header.setTypeface(AndroidUtilities.bold());
        header.setTextColor(accent());
        content.addView(header, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 6, 0, 0, 10));

        swatchesContainer = new LinearLayout(context);
        swatchesContainer.setOrientation(LinearLayout.VERTICAL);
        content.addView(swatchesContainer, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        fragmentView = root;
        refresh();
        return root;
    }

    private int accent() {
        return Theme.getColor(Theme.key_featuredStickers_addButton);
    }

    private TextView makeButton(Context context, String text, boolean filled) {
        final TextView tv = new TextView(context);
        tv.setText(text);
        tv.setGravity(Gravity.CENTER);
        tv.setTypeface(AndroidUtilities.bold());
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        final int accent = accent();
        final int fill = filled ? accent : ColorUtils.blendARGB(Theme.getColor(Theme.key_windowBackgroundWhite), accent, 0.2f);
        final int textColor = filled ? 0xFFFFFFFF : Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        tv.setTextColor(textColor);
        final GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(dp(26));
        shape.setColor(fill);
        final GradientDrawable mask = new GradientDrawable();
        mask.setCornerRadius(dp(26));
        mask.setColor(0xFFFFFFFF);
        tv.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), shape, mask));
        return tv;
    }

    private void openGallery() {
        try {
            final Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("image/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(Intent.createChooser(intent, "Выберите баннер"), REQUEST_PICK_IMAGE);
        } catch (Exception e) {
            org.telegram.messenger.FileLog.e(e);
        }
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        if (requestCode != REQUEST_PICK_IMAGE || resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        final Uri uri = data.getData();
        final Context context = getParentActivity();
        if (context == null) {
            return;
        }
        Utilities.globalQueue.postRunnable(() -> {
            final boolean ok = KiwigramProfileBanner.setCustomFromUri(context, uri);
            AndroidUtilities.runOnUIThread(() -> {
                if (ok) {
                    refresh();
                } else if (getParentActivity() != null) {
                    Toast.makeText(getParentActivity(), "Не удалось загрузить изображение", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void refresh() {
        if (previewView == null || swatchesContainer == null) {
            return;
        }
        final Context context = previewView.getContext();
        final int mode = KiwigramProfileBanner.getMode();
        final int preset = KiwigramProfileBanner.getPreset();
        final int accent = accent();

        previewView.setBackground(KiwigramProfileBanner.createDrawable(accent));
        resetButton.setText(mode == KiwigramProfileBanner.MODE_CUSTOM ? "Убрать фото" : "Сбросить");
        if (mode == KiwigramProfileBanner.MODE_CUSTOM) {
            previewLabel.setText("Своё изображение");
        } else if (mode == KiwigramProfileBanner.MODE_PRESET) {
            previewLabel.setText(KiwigramProfileBanner.getPresetName(preset));
        } else {
            previewLabel.setText("Авто (по цвету темы)");
        }

        swatchesContainer.removeAllViews();
        final int count = KiwigramProfileBanner.getPresetCount() + 1; // the first one is "Авто"
        LinearLayout row = null;
        for (int i = 0; i < count; i++) {
            if (i % COLUMNS == 0) {
                row = new LinearLayout(context);
                row.setOrientation(LinearLayout.HORIZONTAL);
                swatchesContainer.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 76, 0, 0, 0, 8));
            }
            final boolean isAuto = i == 0;
            final int presetIndex = i - 1;
            final boolean selected = isAuto ? mode == KiwigramProfileBanner.MODE_AUTO : mode == KiwigramProfileBanner.MODE_PRESET && preset == presetIndex;

            final FrameLayout swatch = new FrameLayout(context);
            final GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    isAuto ? KiwigramProfileBanner.getAutoColors(accent) : KiwigramProfileBanner.getPresetColors(presetIndex));
            bg.setCornerRadius(dp(20));
            swatch.setBackground(bg);
            swatch.setClipToOutline(true);
            swatch.setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View view, Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(20));
                }
            });

            final TextView name = new TextView(context);
            name.setText(isAuto ? "Авто" : KiwigramProfileBanner.getPresetName(presetIndex));
            name.setTextColor(0xFFFFFFFF);
            name.setTypeface(Typeface.DEFAULT_BOLD);
            name.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            name.setShadowLayer(dp(2), 0, dp(1), 0x99000000);
            swatch.addView(name, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.BOTTOM | Gravity.START, 12, 0, 8, 10));

            if (selected) {
                final View ring = new View(context);
                final GradientDrawable ringShape = new GradientDrawable();
                ringShape.setCornerRadius(dp(20));
                ringShape.setStroke(dp(3), 0xFFFFFFFF);
                ring.setBackground(ringShape);
                swatch.addView(ring, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
            }

            swatch.setOnClickListener(v -> {
                if (isAuto) {
                    KiwigramProfileBanner.setAuto();
                } else {
                    KiwigramProfileBanner.setPreset(presetIndex);
                }
                refresh();
            });
            final boolean last = i % COLUMNS == COLUMNS - 1;
            row.addView(swatch, LayoutHelper.createLinear(0, LayoutHelper.MATCH_PARENT, 1f, 0, 0, last ? 0 : 8, 0));
        }
        // empty cells keep the widths of the last row equal
        final int rem = count % COLUMNS;
        if (rem != 0 && row != null) {
            for (int i = rem; i < COLUMNS; i++) {
                final View filler = new View(context);
                row.addView(filler, LayoutHelper.createLinear(0, LayoutHelper.MATCH_PARENT, 1f, 0, 0, i == COLUMNS - 1 ? 0 : 8, 0));
            }
        }
    }
}
