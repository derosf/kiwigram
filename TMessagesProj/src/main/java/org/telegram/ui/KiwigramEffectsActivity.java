package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.graphics.ColorUtils;
import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.KiwigramFeaturesConfig;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.KiwigramMotionBlur;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.KiwigramJumpingKiwis;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

/**
 * Appearance -> "Эффекты, киви и анимации".
 * Groups jumping/running kiwis, weather screen overlay, typing animation and scroll/message animations.
 */
public class KiwigramEffectsActivity extends BaseFragment {

    private static final int ID_KIWIS = 1;
    private static final int ID_KIWIS_SETTINGS = 2;
    private static final int ID_WEATHER_INTENSITY = 3;
    private static final int ID_SMOOTH_MSG_ANIM = 4;
    private static final int ID_MOTION_BLUR = 5;
    private static final int ID_MOTION_BLUR_STRENGTH = 6;

    private UniversalRecyclerView listView;
    private FrameLayout weatherPickerCard;
    private KiwigramTypingAnimCard typingAnimCard;

    public static String getSummary() {
        ArrayList<String> active = new ArrayList<>();
        if (KiwigramJumpingKiwis.isActive()) active.add("Киви");
        int w = KiwigramFeaturesConfig.getWeatherEffect();
        if (w != KiwigramFeaturesConfig.WEATHER_OFF) {
            active.add(KiwigramFeaturesConfig.getWeatherEffectName(w));
        }
        if (KiwigramThemeConfig.isMotionBlurEnabled()) active.add("Motion Blur");
        if (active.isEmpty()) return "Стандартные";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < active.size(); i++) {
            if (i > 0) sb.append(" • ");
            sb.append(active.get(i));
        }
        return sb.toString();
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Эффекты, киви и анимации");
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

        weatherPickerCard = buildWeatherPickerCard(context);
        typingAnimCard = new KiwigramTypingAnimCard(context);

        listView = new UniversalRecyclerView(this, this::fillItems, this::onClick, null);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        androidx.recyclerview.widget.DefaultItemAnimator anim = new androidx.recyclerview.widget.DefaultItemAnimator();
        anim.setSupportsChangeAnimations(false);
        listView.setItemAnimator(anim);
        root.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = root;
        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshUi();
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader("Киви и физика"));
        items.add(UItem.asCheck(ID_KIWIS, "Прыгающие и бегающие киви").setChecked(KiwigramJumpingKiwis.isActive()));
        items.add(UItem.asButton(ID_KIWIS_SETTINGS, "Настройки киви (количество, гравитация, бег)", KiwigramJumpingKiwis.getSummary()));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader("Эффект поверх экрана"));
        if (weatherPickerCard != null) {
            items.add(UItem.asCustomShadow(weatherPickerCard, 86));
        }
        if (KiwigramFeaturesConfig.getWeatherEffect() != KiwigramFeaturesConfig.WEATHER_OFF) {
            items.add(UItem.asButton(ID_WEATHER_INTENSITY, "Интенсивность эффекта", KiwigramThemeConfig.getWeatherIntensity() + "%"));
            items.add(UItem.asShadow(null));
        }

        items.add(UItem.asHeader("Анимация печати"));
        if (typingAnimCard != null) {
            items.add(UItem.asCustomShadow(typingAnimCard, LayoutHelper.WRAP_CONTENT));
        }

        items.add(UItem.asHeader("Анимации интерфейса"));
        items.add(UItem.asCheck(ID_SMOOTH_MSG_ANIM, "Плавное появление сообщений").setChecked(KiwigramFeaturesConfig.isSmoothMessageAnimations()));
        items.add(UItem.asCheck(ID_MOTION_BLUR, "Размытие при прокрутке").setChecked(KiwigramThemeConfig.isMotionBlurEnabled()));
        if (KiwigramThemeConfig.isMotionBlurEnabled()) {
            items.add(UItem.asButton(ID_MOTION_BLUR_STRENGTH, "Сила размытия при прокрутке", KiwigramThemeConfig.getMotionBlurStrength() + "%"));
        }
        items.add(UItem.asShadow(null));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        switch (item.id) {
            case ID_KIWIS:
                KiwigramJumpingKiwis.setActive(!KiwigramJumpingKiwis.isActive());
                refreshUi();
                break;
            case ID_KIWIS_SETTINGS:
                presentFragment(new KiwigramKiwisSettingsActivity());
                break;
            case ID_WEATHER_INTENSITY:
                showWeatherIntensityDialog();
                break;
            case ID_SMOOTH_MSG_ANIM:
                KiwigramFeaturesConfig.setSmoothMessageAnimations(!KiwigramFeaturesConfig.isSmoothMessageAnimations());
                refreshUi();
                break;
            case ID_MOTION_BLUR:
                if (!KiwigramMotionBlur.isSupported()) {
                    if (getParentActivity() != null) {
                        Toast.makeText(getParentActivity(), "Размытие при прокрутке доступно на Android 12 и выше", Toast.LENGTH_SHORT).show();
                    }
                    return;
                }
                KiwigramThemeConfig.setMotionBlurEnabled(!KiwigramThemeConfig.isMotionBlurEnabled());
                refreshUi();
                break;
            case ID_MOTION_BLUR_STRENGTH:
                showMotionBlurStrengthDialog();
                break;
        }
    }

    private FrameLayout buildWeatherPickerCard(Context context) {
        FrameLayout outer = new FrameLayout(context);
        outer.setPadding(dp(16), dp(2), dp(16), dp(10));

        FrameLayout card = new FrameLayout(context);
        card.setTag("card");
        card.setPadding(dp(6), dp(10), dp(6), dp(10));

        HorizontalScrollView hsv = new HorizontalScrollView(context);
        hsv.setHorizontalScrollBarEnabled(false);

        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(4), 0, dp(4), 0);

        for (int i = 0; i <= KiwigramFeaturesConfig.WEATHER_STARDUST; i++) {
            final int mode = i;
            TextView pill = new TextView(context);
            pill.setTag("weather_" + i);
            pill.setText(KiwigramFeaturesConfig.getWeatherEffectName(i));
            pill.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
            pill.setGravity(Gravity.CENTER);
            pill.setPadding(dp(14), dp(10), dp(14), dp(10));
            pill.setOnClickListener(v -> {
                playSpringPop(v);
                KiwigramFeaturesConfig.setWeatherEffect(mode);
                updateWeatherPickerCard();
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT);
            lp.setMargins(dp(4), 0, dp(4), 0);
            row.addView(pill, lp);
        }

        hsv.addView(row, new HorizontalScrollView.LayoutParams(HorizontalScrollView.LayoutParams.WRAP_CONTENT, HorizontalScrollView.LayoutParams.WRAP_CONTENT));
        card.addView(hsv, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        outer.addView(card, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        updateWeatherPickerCard(outer);
        return outer;
    }

    private void updateWeatherPickerCard() {
        updateWeatherPickerCard(weatherPickerCard);
    }

    private void updateWeatherPickerCard(FrameLayout outer) {
        if (outer == null) return;
        boolean isDark = Theme.isCurrentThemeDark();
        boolean nothing = KiwigramThemeConfig.isNothingDesign();
        int surface = Theme.getColor(Theme.key_windowBackgroundWhite);
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        int textPrimary = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        int cur = KiwigramFeaturesConfig.getWeatherEffect();

        View card = outer.findViewWithTag("card");
        if (card != null) {
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(Math.min(24, KiwigramFeaturesConfig.getGlobalCornerRadiusDp())));
            bg.setColor(surface);
            if (nothing) bg.setStroke(dp(1), isDark ? 0x3AFFFFFF : 0x24000000);
            card.setBackground(bg);
        }

        for (int i = 0; i <= KiwigramFeaturesConfig.WEATHER_STARDUST; i++) {
            View v = outer.findViewWithTag("weather_" + i);
            if (!(v instanceof TextView)) continue;
            TextView tv = (TextView) v;
            boolean sel = (i == cur);
            GradientDrawable gd = new GradientDrawable();
            gd.setCornerRadius(dp(18));
            gd.setColor(sel ? accent : ColorUtils.setAlphaComponent(textPrimary, isDark ? 24 : 14));
            tv.setBackground(gd);
            tv.setTextColor(sel ? 0xFFFFFFFF : textPrimary);
            tv.setTypeface(sel ? AndroidUtilities.bold() : null);
        }
    }

    private void showWeatherIntensityDialog() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(14), dp(20), dp(8));

        final int[] val = new int[]{KiwigramThemeConfig.getWeatherIntensity()};
        TextView label = new TextView(ctx);
        label.setText("Интенсивность: " + val[0] + "%");
        label.setTypeface(AndroidUtilities.bold());
        label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        label.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        label.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(label, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

        SeekBar sb = new SeekBar(ctx);
        sb.setMax(150);
        sb.setProgress(Math.max(0, val[0] - 30));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int p, boolean fromUser) {
                val[0] = p + 30;
                label.setText("Интенсивность: " + val[0] + "%");
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        root.addView(sb, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Интенсивность эффекта");
        b.setView(root);
        b.setPositiveButton("Применить", (d, w) -> {
            KiwigramThemeConfig.setWeatherIntensity(val[0]);
            refreshUi();
        });
        b.setNeutralButton("100%", (d, w) -> {
            KiwigramThemeConfig.setWeatherIntensity(100);
            refreshUi();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void showMotionBlurStrengthDialog() {
        Context context = getParentActivity();
        if (context == null) return;

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(14), dp(20), dp(8));

        final int[] value = new int[]{KiwigramThemeConfig.getMotionBlurStrength()};
        TextView label = new TextView(context);
        label.setText("Сила: " + value[0] + "%");
        label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        label.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        label.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(label, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        SeekBar seekBar = new SeekBar(context);
        seekBar.setMax(100);
        seekBar.setProgress(value[0]);
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                value[0] = progress;
                label.setText("Сила: " + progress + "%");
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
        root.addView(seekBar, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        AlertDialog.Builder b = new AlertDialog.Builder(context);
        b.setTitle("Сила размытия при прокрутке");
        b.setView(root);
        b.setPositiveButton("Применить", (d, w) -> {
            KiwigramThemeConfig.setMotionBlurStrength(value[0]);
            refreshUi();
        });
        b.setNeutralButton("По умолчанию", (d, w) -> {
            KiwigramThemeConfig.setMotionBlurStrength(50);
            refreshUi();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private static void playSpringPop(View v) {
        if (v == null) return;
        v.setScaleX(0.9f);
        v.setScaleY(0.9f);
        SpringAnimation sx = new SpringAnimation(v, DynamicAnimation.SCALE_X, 1.0f);
        SpringAnimation sy = new SpringAnimation(v, DynamicAnimation.SCALE_Y, 1.0f);
        sx.setSpring(new SpringForce(1.0f).setStiffness(420f).setDampingRatio(0.55f));
        sy.setSpring(new SpringForce(1.0f).setStiffness(420f).setDampingRatio(0.55f));
        sx.start();
        sy.start();
    }

    @Override
    public void onThemeColorsChanged() {
        super.onThemeColorsChanged();
        refreshUi();
    }

    private void refreshUi() {
        if (fragmentView != null) {
            fragmentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        }
        updateWeatherPickerCard();
        if (typingAnimCard != null) typingAnimCard.build();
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
