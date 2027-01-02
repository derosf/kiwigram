package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Outline;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.provider.MediaStore;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.graphics.ColorUtils;
import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.KiwigramBannerSync;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Components.LayoutHelper;

/**
 * Clean "Баннер профиля" screen:
 * - Pick photo directly from Photo Gallery (Android Photo Picker / MediaStore Gallery)
 * - Curated gradient presets
 * - Toggle "Слияние баннера с фоном" (smooth bottom fade into profile background)
 * - Cross-user banner visibility via invisible zero-width bio tag ({@link KiwigramBannerSync})
 */
public class KiwigramProfileBannerSettingsActivity extends BaseFragment {

    private static final int REQ_PICK_BANNER = 7455;

    private ImageView previewImage;
    private View previewGradient;
    private View previewBlendFade;
    private TextView previewCaption;
    private LinearLayout presetsContainer;
    private TextCheckCell blendCell;
    private TextCheckCell tintBannerCell;
    private TextCheckCell avatarBlurCell;
    private TextCheckCell publishCell;
    private TextCheckCell showOthersCell;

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

        FrameLayout root = new FrameLayout(context);
        org.telegram.ui.ActionBar.ThemeBind.backgroundColor(root, Theme.key_windowBackgroundGray);

        ScrollView scroll = new ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);
        root.addView(scroll, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(10), dp(16), dp(24));
        scroll.addView(content, new ScrollView.LayoutParams(ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));

        // Live preview card
        FrameLayout previewCard = new FrameLayout(context);
        previewCard.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(24));
            }
        });
        previewCard.setClipToOutline(true);

        previewGradient = new View(context);
        previewCard.addView(previewGradient, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        previewImage = new ImageView(context);
        previewImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
        previewCard.addView(previewImage, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        View scrim = new View(context);
        GradientDrawable scrimGrad = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0x18000000, 0x55000000});
        scrim.setBackground(scrimGrad);
        previewCard.addView(scrim, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        previewBlendFade = new View(context);
        previewCard.addView(previewBlendFade, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 96, Gravity.BOTTOM));

        previewCaption = new TextView(context);
        previewCaption.setTextColor(0xFFFFFFFF);
        previewCaption.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        previewCaption.setTypeface(AndroidUtilities.bold());
        previewCard.addView(previewCaption, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.BOTTOM | Gravity.START, 18, 0, 18, 14));

        content.addView(previewCard, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 180, 0, 0, 0, 14));

        // Action buttons
        LinearLayout actions = new LinearLayout(context);
        actions.setOrientation(LinearLayout.HORIZONTAL);

        TextView pickBtn = createPillButton(context, "Выбрать из галереи", true);
        pickBtn.setOnClickListener(v -> {
            playSpringPop(v);
            openGallery();
        });
        TextView resetBtn = createPillButton(context, "Сбросить", false);
        resetBtn.setOnClickListener(v -> {
            playSpringPop(v);
            KiwigramThemeConfig.clearProfileBanner();
            KiwigramBannerSync.clearUploadedId();
            syncBannerIfPublished();
            buildPresets(context);
            refreshPreview();
            Toast.makeText(context, "Баннер сброшен", Toast.LENGTH_SHORT).show();
        });

        actions.addView(pickBtn, LayoutHelper.createLinear(0, 48, 1f, 0, 0, 6, 0));
        actions.addView(resetBtn, LayoutHelper.createLinear(0, 48, 1f, 6, 0, 0, 0));
        content.addView(actions, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 16));

        // Options card (Blend + Publish to other Kiwigram users + Show others' banners)
        LinearLayout optionsCard = new LinearLayout(context);
        optionsCard.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable optBg = new GradientDrawable();
        optBg.setCornerRadius(dp(Math.min(24, org.telegram.messenger.KiwigramFeaturesConfig.getGlobalCornerRadiusDp())));
        optBg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        optionsCard.setBackground(optBg);
        optionsCard.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(Math.min(24, org.telegram.messenger.KiwigramFeaturesConfig.getGlobalCornerRadiusDp())));
            }
        });
        optionsCard.setClipToOutline(true);

        blendCell = new TextCheckCell(context);
        blendCell.setTextAndCheck("Слияние баннера с фоном", KiwigramThemeConfig.isProfileBannerBlendWithBg(), true);
        blendCell.setOnClickListener(v -> {
            boolean next = !KiwigramThemeConfig.isProfileBannerBlendWithBg();
            KiwigramThemeConfig.setProfileBannerBlendWithBg(next);
            blendCell.setChecked(next);
            refreshPreview();
        });
        optionsCard.addView(blendCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        tintBannerCell = new TextCheckCell(context);
        tintBannerCell.setTextAndCheck("Окрашивать профиль под баннер", KiwigramThemeConfig.isProfileTintFromBanner(), true);
        tintBannerCell.setOnClickListener(v -> {
            boolean next = !KiwigramThemeConfig.isProfileTintFromBanner();
            KiwigramThemeConfig.setProfileTintFromBanner(next);
            tintBannerCell.setChecked(next);
        });
        optionsCard.addView(tintBannerCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        avatarBlurCell = new TextCheckCell(context);
        avatarBlurCell.setTextAndCheck("Размытая аватарка в шапке (без баннера)", KiwigramThemeConfig.isProfileAvatarBlurCover(), true);
        avatarBlurCell.setOnClickListener(v -> {
            boolean next = !KiwigramThemeConfig.isProfileAvatarBlurCover();
            KiwigramThemeConfig.setProfileAvatarBlurCover(next);
            avatarBlurCell.setChecked(next);
        });
        optionsCard.addView(avatarBlurCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        publishCell = new TextCheckCell(context);
        publishCell.setTextAndCheck("Другие видят мой баннер", KiwigramBannerSync.isPublish(), true);
        publishCell.setOnClickListener(v -> {
            boolean next = !KiwigramBannerSync.isPublish();
            KiwigramBannerSync.setPublish(next);
            publishCell.setChecked(next);
            if (next) {
                if (!KiwigramThemeConfig.hasCustomProfileBanner()) {
                    Toast.makeText(context, "Выберите градиент или фото — баннер автоматически станет виден другим", Toast.LENGTH_LONG).show();
                    return;
                }
                Toast.makeText(context, "Синхронизация баннера...", Toast.LENGTH_SHORT).show();
            }
            syncBanner();
        });
        optionsCard.addView(publishCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        showOthersCell = new TextCheckCell(context);
        showOthersCell.setTextAndCheck("Видеть баннеры других", KiwigramBannerSync.isShowOthers(), false);
        showOthersCell.setOnClickListener(v -> {
            boolean next = !KiwigramBannerSync.isShowOthers();
            KiwigramBannerSync.setShowOthers(next);
            showOthersCell.setChecked(next);
        });
        optionsCard.addView(showOthersCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        content.addView(optionsCard, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        TextView syncHint = new TextView(context);
        syncHint.setText("Другие пользователи Kiwigram увидят ваш баннер в вашем профиле (для этого в «О себе» добавляется невидимая метка).");
        syncHint.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        syncHint.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        content.addView(syncHint, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 8, 0, 8, 18));

        TextView header = new TextView(context);
        header.setText("Готовые градиенты");
        header.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        header.setTypeface(AndroidUtilities.bold());
        header.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueHeader));
        content.addView(header, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 6, 0, 0, 10));

        presetsContainer = new LinearLayout(context);
        presetsContainer.setOrientation(LinearLayout.VERTICAL);
        content.addView(presetsContainer, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        buildPresets(context);
        refreshPreview();

        fragmentView = root;
        return root;
    }

    private void syncBannerIfPublished() {
        if (KiwigramBannerSync.isPublish()) {
            syncBanner();
        }
    }

    private void syncBanner() {
        KiwigramBannerSync.sync(currentAccount, error -> {
            Context ctx = getParentActivity();
            if (ctx == null) return;
            if (error != null) {
                Toast.makeText(ctx, error, Toast.LENGTH_LONG).show();
            } else if (KiwigramBannerSync.isPublish() && KiwigramThemeConfig.hasCustomProfileBanner()) {
                Toast.makeText(ctx, "Баннер синхронизирован — другие в Kiwigram его увидят!", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private static void playSpringPop(View v) {
        if (v == null) return;
        v.setScaleX(0.92f);
        v.setScaleY(0.92f);
        SpringAnimation sx = new SpringAnimation(v, DynamicAnimation.SCALE_X, 1.0f);
        SpringAnimation sy = new SpringAnimation(v, DynamicAnimation.SCALE_Y, 1.0f);
        sx.setSpring(new SpringForce(1.0f).setStiffness(420f).setDampingRatio(0.58f));
        sy.setSpring(new SpringForce(1.0f).setStiffness(420f).setDampingRatio(0.58f));
        sx.start();
        sy.start();
    }

    private TextView createPillButton(Context context, String label, boolean primary) {
        TextView tv = new TextView(context);
        tv.setText(label);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
        tv.setTypeface(AndroidUtilities.bold());
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        int bg = primary ? accent : ColorUtils.blendARGB(Theme.getColor(Theme.key_windowBackgroundWhite), accent, 0.16f);
        tv.setTextColor(primary ? 0xFFFFFFFF : Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(24));
        gd.setColor(bg);
        tv.setBackground(gd);
        return tv;
    }

    private void buildPresets(Context context) {
        presetsContainer.removeAllViews();
        int count = KiwigramThemeConfig.getProfileBannerPresetCount();
        LinearLayout row = null;
        for (int i = 0; i < count; i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(context);
                row.setOrientation(LinearLayout.HORIZONTAL);
                presetsContainer.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));
            }
            final int presetIdx = i;
            int[] cols = KiwigramThemeConfig.getProfileBannerPresetColors(i);
            boolean selected = KiwigramThemeConfig.getProfileBannerMode() == KiwigramThemeConfig.PROFILE_BANNER_PRESET
                    && KiwigramThemeConfig.getProfileBannerPreset() == i;

            FrameLayout tile = new FrameLayout(context);
            GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TL_BR, cols);
            gd.setCornerRadius(dp(20));
            if (selected) {
                gd.setStroke(dp(3), 0xFFFFFFFF);
            }
            tile.setBackground(gd);

            TextView name = new TextView(context);
            name.setText(selected ? KiwigramThemeConfig.getProfileBannerPresetName(i) + " ✓" : KiwigramThemeConfig.getProfileBannerPresetName(i));
            name.setTextColor(0xFFFFFFFF);
            name.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
            name.setTypeface(AndroidUtilities.bold());
            tile.addView(name, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.BOTTOM | Gravity.START, 12, 0, 12, 10));

            tile.setOnClickListener(v -> {
                playSpringPop(v);
                KiwigramThemeConfig.setProfileBannerPreset(presetIdx);
                buildPresets(context);
                refreshPreview();
                syncBannerIfPublished();
            });

            if (row != null) {
                row.addView(tile, LayoutHelper.createLinear(0, 84, 1f, i % 2 == 0 ? 0 : 5, 0, i % 2 == 0 ? 5 : 0, 0));
            }
        }
    }

    private void refreshPreview() {
        int bgCol = Theme.getColor(Theme.key_windowBackgroundGray);
        if (KiwigramThemeConfig.isProfileBannerBlendWithBg()) {
            previewBlendFade.setVisibility(View.VISIBLE);
            previewBlendFade.setBackground(new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{ColorUtils.setAlphaComponent(bgCol, 0), ColorUtils.setAlphaComponent(bgCol, 220), bgCol}
            ));
            previewCaption.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        } else {
            previewBlendFade.setVisibility(View.GONE);
            previewCaption.setTextColor(0xFFFFFFFF);
        }

        int mode = KiwigramThemeConfig.getProfileBannerMode();
        if (mode == KiwigramThemeConfig.PROFILE_BANNER_CUSTOM) {
            Bitmap bmp = KiwigramThemeConfig.getProfileBannerBitmap();
            if (bmp != null) {
                previewImage.setImageBitmap(bmp);
                previewImage.setVisibility(View.VISIBLE);
                previewCaption.setText("Свой баннер из галереи");
                return;
            }
        }
        previewImage.setVisibility(View.GONE);
        if (mode == KiwigramThemeConfig.PROFILE_BANNER_PRESET) {
            int p = KiwigramThemeConfig.getProfileBannerPreset();
            GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TL_BR, KiwigramThemeConfig.getProfileBannerPresetColors(p));
            previewGradient.setBackground(gd);
            previewCaption.setText(KiwigramThemeConfig.getProfileBannerPresetName(p));
        } else {
            int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
            GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{
                    ColorUtils.blendARGB(0xFF1A1E24, accent, 0.35f),
                    accent
            });
            previewGradient.setBackground(gd);
            previewCaption.setText("По умолчанию (тема Telegram)");
        }
    }

    private void openGallery() {
        try {
            Intent intent;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent = new Intent(MediaStore.ACTION_PICK_IMAGES);
                intent.setType("image/*");
            } else {
                intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
                intent.setType("image/*");
            }
            startActivityForResult(intent, REQ_PICK_BANNER);
        } catch (Throwable e) {
            try {
                Intent fallback = new Intent(Intent.ACTION_PICK);
                fallback.setType("image/*");
                startActivityForResult(fallback, REQ_PICK_BANNER);
            } catch (Throwable e2) {
                if (getParentActivity() != null) {
                    Toast.makeText(getParentActivity(), "Не удалось открыть галерею", Toast.LENGTH_SHORT).show();
                }
            }
        }
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        super.onActivityResultFragment(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_BANNER && resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
            Context ctx = getParentActivity();
            if (ctx == null) return;
            boolean ok = KiwigramThemeConfig.importProfileBanner(ctx, data.getData());
            if (ok) {
                KiwigramBannerSync.clearUploadedId();
                buildPresets(ctx);
                refreshPreview();
                Toast.makeText(ctx, "Баннер профиля обновлён", Toast.LENGTH_SHORT).show();
                syncBannerIfPublished();
            } else {
                Toast.makeText(ctx, "Не удалось загрузить изображение", Toast.LENGTH_SHORT).show();
            }
        }
    }
}
