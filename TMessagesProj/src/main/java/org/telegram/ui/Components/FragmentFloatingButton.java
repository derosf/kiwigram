package org.telegram.ui.Components;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;
import static org.telegram.messenger.AndroidUtilities.lerp;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RawRes;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.utils.ViewOutlineProviderImpl;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable;
import org.telegram.ui.Components.blur3.drawable.color.BlurredBackgroundColorProviderThemed;
import org.telegram.utils.glass.source.GlassSourceColor;

import java.util.ArrayList;

import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;

@SuppressLint("ViewConstructor")
public class FragmentFloatingButton extends FrameLayout implements FactorAnimator.Target, Theme.Colorable {
    private final int ANIMATOR_ID_BUTTON_VISIBLE = 0;
    private final int ANIMATOR_ID_PROGRESS_VISIBLE = 1;

    private final BoolAnimator animatorButtonVisible = new BoolAnimator(ANIMATOR_ID_BUTTON_VISIBLE, this,
        CubicBezierInterpolator.EASE_OUT_QUINT, 380, true);

    private final BoolAnimator animatorProgressVisible = new BoolAnimator(ANIMATOR_ID_PROGRESS_VISIBLE, this,
        CubicBezierInterpolator.EASE_OUT_QUINT, 380);


    public final RLottieImageView imageView;
    public final RadialProgressView progressView;
    private android.widget.TextView extendedLabelView;
    private boolean extendedMode;
    private final Theme.ResourcesProvider resourcesProvider;
    private ArrayList<View> additionalContentViews;
    private final boolean isSubButton;

    public FragmentFloatingButton(@NonNull Context context, Theme.ResourcesProvider resourcesProvider) {
        this(context, resourcesProvider, false);
    }

    public FragmentFloatingButton(@NonNull Context context, Theme.ResourcesProvider resourcesProvider, boolean isSubButton) {
        super(context);

        this.resourcesProvider = resourcesProvider;
        this.isSubButton = isSubButton;

        imageView = new RLottieImageView(context);
        imageView.setScaleType(ImageView.ScaleType.CENTER);
        addView(imageView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        progressView = new RadialProgressView(context);
        progressView.setSize(dp(18));
        progressView.setStrokeWidth(2);
        addView(progressView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        setAnimatedVisibility(progressView, 0);

        ScaleStateListAnimator.apply(this);
        if (!isSubButton) {
            // Material 3 Expressive Rounded-Square FAB (Google Messages style)
            setOutlineProvider(ViewOutlineProviderImpl.boundsWithPaddingRoundRect(0, dp(18)));
            setClipToOutline(true);
            setTranslationZ(dpf2(1.5f));
        }

        if (isSubButton) {
            iBlur3ColorProviderTabs = new BlurredBackgroundColorProviderThemed(null, Theme.key_dialogBackground) {
                @Override
                public int getStrokeColorTop() {
                    return isDark() ? 0x06FFFFFF : 0x11000000;
                }

                @Override
                public int getStrokeColorBottom() {
                    return isDark() ? 0x11FFFFFF : 0x20000000;
                }

                @Override
                public int getShadowColor() {
                    return isDark() ? 0x04FFFFFF : 0x20000000;
                }
            };
            iBlur3SourceColor = new GlassSourceColor();
            iBlur3Background = new BlurredBackgroundDrawable(iBlur3SourceColor);
            iBlur3Background.setColorProvider(iBlur3ColorProviderTabs);
            iBlur3Background.setStrokeWidth(dpf2(0.4f), dpf2(0.4f));
            iBlur3Background.setRadius(dp(18));
            iBlur3Background.setPadding(dp(5.66f));
        }

        updateColors();
    }

    public void setProgressVisible(boolean visible, boolean animated) {
        animatorProgressVisible.setValue(visible, animated);
    }

    public void setButtonVisible(boolean visible, boolean animated) {
        animatorButtonVisible.setValue(visible, animated);
    }

    public boolean getButtonVisible() {
        return animatorButtonVisible.getValue();
    }

    public boolean getProgressVisible() {
        return animatorProgressVisible.getValue();
    }

    @Override
    public void onFactorChanged(int id, float factor, float fraction, FactorAnimator callee) {
        if (id == ANIMATOR_ID_BUTTON_VISIBLE) {
            setAnimatedVisibility(this, factor);
            setClickable(factor >= 0.99f);
            setAdditionalTranslationY(dp(isSubButton ? 64 : 40) * (1f - factor));
        } else if (id == ANIMATOR_ID_PROGRESS_VISIBLE) {
            setAnimatedVisibility(progressView, factor);
            setAnimatedVisibility(imageView, 1f - factor);
            if (additionalContentViews != null) {
                for (View v : additionalContentViews) {
                    setAnimatedVisibility(v, 1f - factor);
                }
            }
        }
    }

    public void setAnimation(@RawRes int animation, int size) {
        imageView.setAnimation(animation, size, size);
    }

    public void setImageResource(@DrawableRes int drawable) {
        imageView.setImageResource(drawable);
    }

    /**
     * Enables/disables Pixel OS Material 3 Extended FAB style (rounded square pill with label e.g. "Написать").
     */
    public void setPixelExtendedLabel(@Nullable String label) {
        if (isSubButton) return;
        boolean wantExtended = !android.text.TextUtils.isEmpty(label);
        if (wantExtended) {
            if (extendedLabelView == null) {
                extendedLabelView = new android.widget.TextView(getContext());
                extendedLabelView.setSingleLine(true);
                extendedLabelView.setTypeface(org.telegram.messenger.AndroidUtilities.bold());
                extendedLabelView.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 15f);
                extendedLabelView.setGravity(Gravity.CENTER_VERTICAL);
                addView(extendedLabelView, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.MATCH_PARENT, Gravity.LEFT | Gravity.CENTER_VERTICAL, 46, 0, 18, 0));
            }
            extendedLabelView.setText(label);
            extendedLabelView.setVisibility(VISIBLE);
            FrameLayout.LayoutParams imgLp = (FrameLayout.LayoutParams) imageView.getLayoutParams();
            if (imgLp != null) {
                imgLp.width = dp(22);
                imgLp.height = dp(22);
                imgLp.gravity = Gravity.LEFT | Gravity.CENTER_VERTICAL;
                imgLp.leftMargin = dp(16);
                imageView.setLayoutParams(imgLp);
                imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
            }
            android.view.ViewGroup.LayoutParams lp = getLayoutParams();
            if (lp != null) {
                lp.width = LayoutHelper.WRAP_CONTENT;
                lp.height = dp(52);
                setLayoutParams(lp);
            }
            setMinimumWidth(dp(136));
            setOutlineProvider(ViewOutlineProviderImpl.boundsWithPaddingRoundRect(0, dp(16)));
            setClipToOutline(true);
            extendedMode = true;
        } else {
            if (extendedLabelView != null) {
                extendedLabelView.setVisibility(GONE);
            }
            FrameLayout.LayoutParams imgLp = (FrameLayout.LayoutParams) imageView.getLayoutParams();
            if (imgLp != null) {
                imgLp.width = LayoutHelper.MATCH_PARENT;
                imgLp.height = LayoutHelper.MATCH_PARENT;
                imgLp.gravity = Gravity.CENTER;
                imgLp.leftMargin = 0;
                imageView.setLayoutParams(imgLp);
                imageView.setScaleType(ImageView.ScaleType.CENTER);
            }
            android.view.ViewGroup.LayoutParams lp = getLayoutParams();
            if (lp != null) {
                lp.width = dp(56);
                lp.height = dp(56);
                setLayoutParams(lp);
            }
            setMinimumWidth(0);
            setOutlineProvider(ViewOutlineProviderImpl.boundsWithPaddingRoundRect(0, dp(18)));
            extendedMode = false;
        }
        themedIconColorSet = false;
        themedBackground = null;
        updateColors();
        requestLayout();
        invalidate();
    }

    private GlassSourceColor iBlur3SourceColor;
    private BlurredBackgroundDrawable iBlur3Background;
    private BlurredBackgroundColorProviderThemed iBlur3ColorProviderTabs;

    private Drawable themedBackground;
    private int themedIconColor;
    private boolean themedIconColorSet;
    private int themedBackgroundColor, themedBackgroundPressedColor;

    @Override
    public void updateColors() {
        if (imageView == null || progressView == null) {
            return;
        }
        final boolean recolorBackground = themedBackground != null && getBackground() == themedBackground;
        if (isSubButton) {
            final int iconColor = Theme.getColor(Theme.key_actionBarDefaultIcon, resourcesProvider);
            if (iconColor != themedIconColor || !themedIconColorSet) {
                themedIconColor = iconColor;
                themedIconColorSet = true;
                imageView.setColorFilter(iconColor, PorterDuff.Mode.SRC_IN);
            }
            progressView.setProgressColor(Theme.getColor(Theme.key_actionBarDefaultIcon, resourcesProvider));

            if (iBlur3SourceColor != null) {
                iBlur3SourceColor.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            }
            if (iBlur3ColorProviderTabs != null) {
                iBlur3ColorProviderTabs.updateColors();
            }
            if (iBlur3Background != null) {
                iBlur3Background.updateColors();
            }
            invalidate();

            int rad = dp(18);
            int pressedColor = Theme.getColor(Theme.key_listSelector, resourcesProvider);
            if (recolorBackground) {
                if (pressedColor != themedBackgroundPressedColor) {
                    themedBackgroundPressedColor = pressedColor;
                    Theme.setSelectorDrawableColor(themedBackground, pressedColor, true);
                }
            } else {
                setBackground(themedBackground = Theme.createInsetRoundRectDrawable(themedBackgroundPressedColor = pressedColor, rad, dp(6)));
            }
        } else {
            final int accentBase = Theme.getColor(Theme.key_featuredStickers_addButton, resourcesProvider);
            final boolean pixelM3 = org.telegram.ui.ActionBar.KiwigramThemeConfig.isPixelExpressiveUi();
            final boolean isDark = Theme.isCurrentThemeDark();
            final int color;
            final int pressedColor;
            final int iconColor;
            if (pixelM3 && isDark) {
                // Authentic Android 16 Pixel M3 Expressive pastel tonal FAB container with crisp dark ink
                color = androidx.core.graphics.ColorUtils.blendARGB(accentBase, 0xFFFFFFFF, 0.44f);
                pressedColor = androidx.core.graphics.ColorUtils.blendARGB(accentBase, 0xFFFFFFFF, 0.30f);
                iconColor = androidx.core.graphics.ColorUtils.blendARGB(accentBase, 0xFF0A140D, 0.84f);
            } else if (pixelM3) {
                color = accentBase;
                pressedColor = Theme.getColor(Theme.key_featuredStickers_addButtonPressed, resourcesProvider);
                iconColor = 0xFFFFFFFF;
            } else {
                color = accentBase;
                pressedColor = Theme.getColor(Theme.key_featuredStickers_addButtonPressed, resourcesProvider);
                iconColor = Theme.getColor(Theme.key_chats_actionIcon, resourcesProvider);
            }
            if (iconColor != themedIconColor || !themedIconColorSet) {
                themedIconColor = iconColor;
                themedIconColorSet = true;
                imageView.setColorFilter(iconColor, PorterDuff.Mode.SRC_IN);
            }
            if (extendedLabelView != null) {
                extendedLabelView.setTextColor(iconColor);
            }
            progressView.setProgressColor(iconColor);
            if (recolorBackground) {
                if (color != themedBackgroundColor || pressedColor != themedBackgroundPressedColor) {
                    themedBackgroundColor = color;
                    themedBackgroundPressedColor = pressedColor;
                    Theme.setSelectorDrawableColor(themedBackground, color, false);
                    Theme.setSelectorDrawableColor(themedBackground, pressedColor, true);
                    themedBackground.invalidateSelf();
                }
            } else {
                themedBackgroundColor = color;
                themedBackgroundPressedColor = pressedColor;
                setBackground(themedBackground = Theme.createSimpleSelectorRoundRectDrawable(dp(extendedMode ? 16 : 18), color, pressedColor));
            }
        }
    }

    public static final int SIZE = 56;

    public static FrameLayout.LayoutParams createSubButtonLayoutParams() {
        return LayoutHelper.createFrame(48, 48,
                (LocaleController.isRTL ? Gravity.LEFT : Gravity.RIGHT) | Gravity.BOTTOM,
                20, 0, 20, 14);
    }

    public static FrameLayout.LayoutParams createDefaultLayoutParams() {
        return LayoutHelper.createFrame(56, 56,
                (LocaleController.isRTL ? Gravity.LEFT : Gravity.RIGHT) | Gravity.BOTTOM,
                20, 0, 20, 14);
    }


    public static FrameLayout.LayoutParams createDefaultLayoutParamsBig() {
        return LayoutHelper.createFrame(56, 56,
                (LocaleController.isRTL ? Gravity.LEFT : Gravity.RIGHT) | Gravity.BOTTOM,
                20 /*24*/, 0, 20 /*24*/, 14 /*16*/);
    }

    private float additionalTranslationY;
    private float internalTranslationY;
    private boolean setTranslationInternal;

    private void setAdditionalTranslationY(float translationY) {
        if (additionalTranslationY != translationY) {
            setTranslationInternal = true;
            super.setTranslationY(internalTranslationY + translationY);
            setTranslationInternal = false;
            additionalTranslationY = translationY;
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (iBlur3Background != null) {
            iBlur3Background.setBounds(0, 0, w, h);
        }
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        if (iBlur3Background != null) {
            iBlur3Background.draw(canvas);
        }
        super.draw(canvas);
    }

    @Override
    public void setTranslationY(float translationY) {
        if (internalTranslationY != translationY) {
            setTranslationInternal = true;
            super.setTranslationY(translationY + additionalTranslationY);
            setTranslationInternal = false;
            internalTranslationY = translationY;
        }
    }

    @Override
    public float getTranslationY() {
        if (setTranslationInternal) {
            return super.getTranslationY();
        }

        return internalTranslationY;
    }

    public void addAdditionalView(View view) {
        if (additionalContentViews == null) {
            additionalContentViews = new ArrayList<>();
        }
        additionalContentViews.add(view);
        setAnimatedVisibility(view, 1f - animatorProgressVisible.getFloatValue());
    }

    public static void setAnimatedVisibility(@Nullable View v, float f) {
        if (v == null) {
            return;
        }

        v.setAlpha(f);
        v.setScaleX(lerp(0.4f, 1f, f));
        v.setScaleY(lerp(0.4f, 1f, f));
        v.setVisibility(f > 0 ? VISIBLE : GONE);
    }
}
