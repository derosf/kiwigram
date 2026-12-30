package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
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
import org.telegram.ui.ActionBar.KiwigramAvatarShape;
import org.telegram.ui.ActionBar.KiwigramMotionBlur;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

/**
 * Kiwigram "Внешний вид" hub — clean, complete, zero jargon:
 * - Живой предпросмотр Kiwigram (#24)
 * - Стиль и цвета (Nothing OS Бета, Обои, Акцент, Скругление всего интерфейса #20)
 * - Инлайн-плашки: Иконка приложения, Форма аватарок, Эффект поверх экрана (#9)
 * - Экраны и элементы (Сообщения, Нижняя панель, Размытие и прозрачность, Баннер профиля, Фон настроек #12, Статус-слоган #8)
 * - Шрифты, звуки и анимации (Шрифт всего интерфейса #11, Звуки #22, Подсветка аватарок #21, Плавные сообщения #10, Режим одной рукой #23, Размытие при прокрутке)
 */
public class KiwigramAppearanceActivity extends BaseFragment {

    private static final int ID_NOTHING_DESIGN = 1;
    private static final int ID_WALLPAPER_COLORS = 2;
    private static final int ID_AUTO_ACCENT = 3;
    private static final int ID_ACCENT = 4;
    private static final int ID_GLOBAL_RADIUS = 5;
    private static final int ID_TAB_MESSAGES = 6;
    private static final int ID_TAB_BOTTOM_BAR = 7;
    private static final int ID_TAB_TRANSPARENCY = 8;
    private static final int ID_TAB_PROFILE_BANNER = 9;
    private static final int ID_SETTINGS_BG = 10;
    private static final int ID_CUSTOM_SLOGAN = 11;
    private static final int ID_GLOBAL_FONT = 12;
    private static final int ID_SOUND_STYLE = 13;
    private static final int ID_AVATAR_GLOW = 14;
    private static final int ID_SMOOTH_MSG_ANIM = 15;
    private static final int ID_ONE_HANDED = 16;
    private static final int ID_CENTER_TITLE = 17;
    private static final int ID_HIDE_DIVIDERS = 18;
    private static final int ID_MOTION_BLUR = 19;
    private static final int ID_MOTION_BLUR_STRENGTH = 20;
    private static final int ID_RESET_ALL = 21;
    private static final int ID_NICK_STYLE = 22;
    private static final int ID_KIWIS = 23;
    private static final int ID_KIWIS_COUNT = 24;
    private static final int ID_KIWIS_IMAGE = 25;
    private static final int ID_KIWIS_DEFAULT = 26;
    private static final int ID_TAB_PRESETS = 27;
    private static final int ID_TAB_PALETTE_STUDIO = 28;
    private static final int ID_TAB_CHAT_LIST = 29;
    private static final int ID_WEATHER_INTENSITY = 30;
    private static final int ID_CUSTOM_BG_COLOR = 31;
    private static final int ID_CUSTOM_HEADER_COLOR = 32;
    private static final int ID_PHOTO_PALETTE = 33;
    private static final int ID_KIWIS_SETTINGS = 34;
    private static final int ID_TAB_MATERIAL_YOU = 40;

    private static final int REQ_IMPORT_GLOBAL_FONT = 7501;
    private static final int REQ_PICK_SETTINGS_BG = 7502;
    private static final int REQ_PICK_KIWI = 7503;
    private static final int REQ_PICK_PHOTO_PALETTE = 7504;

    private static final int[] PRESET_COLORS = new int[]{
            0xFF4F8A24, 0xFF1B5E20, 0xFF00897B, 0xFF1976D2, 0xFF7B1FA2, 0xFFD81B60,
            0xFFE65100, 0xFF0B57D0, 0xFF386A20, 0xFF6750A4, 0xFF006A6A, 0xFF984061
    };

    private static final String[] ICON_LABELS = new String[]{"Зелёная", "Синяя", "Тёмная", "Птичка киви"};
    private static final int[] ICON_DRAWABLES = new int[]{
            org.telegram.messenger.R.mipmap.ic_launcher_round,
            org.telegram.messenger.R.mipmap.icon_4_launcher_round,
            org.telegram.messenger.R.mipmap.icon_2_launcher_round,
            org.telegram.messenger.R.mipmap.icon_6_launcher_round
    };
    private static final LauncherIconController.LauncherIcon[] LAUNCHER_ICONS = new LauncherIconController.LauncherIcon[]{
            LauncherIconController.LauncherIcon.DEFAULT,
            LauncherIconController.LauncherIcon.AQUA,
            LauncherIconController.LauncherIcon.NOX,
            LauncherIconController.LauncherIcon.VINTAGE
    };
    private static final String[] SHAPE_LABELS = new String[]{"Круг", "Квадрат", "Печенье", "Звезда"};

    private UniversalRecyclerView listView;
    private KiwigramLiveUiPreviewView livePreviewView;
    private FrameLayout appIconPickerCard;
    private FrameLayout avatarShapePickerCard;
    private FrameLayout weatherPickerCard;
    private KiwigramAvatarFrameCard avatarFrameCard;
    private KiwigramTypingAnimCard typingAnimCard;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Внешний вид");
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

        livePreviewView = new KiwigramLiveUiPreviewView(context, getParentLayout());
        appIconPickerCard = buildAppIconPickerCard(context);
        avatarShapePickerCard = buildAvatarShapePickerCard(context);
        weatherPickerCard = buildWeatherPickerCard(context);
        avatarFrameCard = new KiwigramAvatarFrameCard(context, () -> {
            if (listView != null && listView.adapter != null) listView.adapter.update(true);
        });
        typingAnimCard = new KiwigramTypingAnimCard(context);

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
    public void onResume() {
        super.onResume();
        refreshUi();
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (KiwigramFeaturesConfig.isOneHandedMode()) {
            items.add(UItem.asSpace(dp(72)));
        }
        if (livePreviewView != null) {
            items.add(UItem.asCustomShadow(livePreviewView, LayoutHelper.WRAP_CONTENT));
        }

        items.add(UItem.asHeader("Стиль и цвета"));
        items.add(UItem.asButton(ID_TAB_MATERIAL_YOU, "Material You дизайн", KiwigramThemeConfig.getMaterialYouSummary()));
        items.add(UItem.asButton(ID_TAB_PRESETS, "Галерея пресетов и обмен стилем", "6 тем • .kiwi"));
        String accentSummary;
        if (KiwigramThemeConfig.hasCustomAccent()) accentSummary = KiwigramThemeConfig.toHex(KiwigramThemeConfig.getAccentColor());
        else if (KiwigramThemeConfig.isUseWallpaperColors()) accentSummary = "Под обои";
        else accentSummary = "Авто (по теме)";
        items.add(UItem.asButton(ID_ACCENT, "Свой цвет акцента", accentSummary));
        items.add(UItem.asButton(ID_CUSTOM_BG_COLOR, "Цвет фона",
                KiwigramThemeConfig.hasCustomBgColor() ? KiwigramThemeConfig.toHex(KiwigramThemeConfig.getCustomBgColor()) : "По умолчанию"));
        items.add(UItem.asButton(ID_CUSTOM_HEADER_COLOR, "Цвет верхней панели",
                KiwigramThemeConfig.hasCustomHeaderColor() ? KiwigramThemeConfig.toHex(KiwigramThemeConfig.getCustomHeaderColor()) : "По умолчанию"));
        items.add(UItem.asButton(ID_GLOBAL_RADIUS, "Скругление всего интерфейса", KiwigramFeaturesConfig.getGlobalCornerRadiusDp() + " dp"));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader("Иконка приложения"));
        if (appIconPickerCard != null) {
            items.add(UItem.asCustomShadow(appIconPickerCard, 146));
        }

        items.add(UItem.asHeader("Форма аватарок"));
        if (avatarShapePickerCard != null) {
            items.add(UItem.asCustomShadow(avatarShapePickerCard, 146));
        }
        if (avatarFrameCard != null) {
            items.add(UItem.asCustomShadow(avatarFrameCard, LayoutHelper.WRAP_CONTENT));
        }
        if (typingAnimCard != null) {
            items.add(UItem.asCustomShadow(typingAnimCard, LayoutHelper.WRAP_CONTENT));
        }

        items.add(UItem.asHeader("Киви и физика"));
        items.add(UItem.asCheck(ID_KIWIS, "Прыгающие и бегающие киви").setChecked(org.telegram.ui.Components.KiwigramJumpingKiwis.isActive()));
        items.add(UItem.asButton(ID_KIWIS_SETTINGS, "Настройки киви (1–10 шт., гравитация, бег)", org.telegram.ui.Components.KiwigramJumpingKiwis.getSummary()));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader("Эффект поверх экрана"));
        if (weatherPickerCard != null) {
            items.add(UItem.asCustomShadow(weatherPickerCard, 86));
        }
        if (KiwigramFeaturesConfig.getWeatherEffect() != KiwigramFeaturesConfig.WEATHER_OFF) {
            items.add(UItem.asButton(ID_WEATHER_INTENSITY, "Интенсивность эффекта", KiwigramThemeConfig.getWeatherIntensity() + "%"));
            items.add(UItem.asShadow(null));
        }

        items.add(UItem.asHeader("Экраны и элементы"));
        items.add(UItem.asButton(ID_TAB_CHAT_LIST, "Список чатов и шапка",
                KiwigramThemeConfig.getChatListStyleName(KiwigramThemeConfig.getChatListStyle())));
        items.add(UItem.asButton(ID_TAB_MESSAGES, "Сообщения и обои чата", KiwigramThemeConfig.getChatWallpaperSummary()));
        items.add(UItem.asButton(ID_TAB_BOTTOM_BAR, "Нижняя панель"));
        items.add(UItem.asButton(ID_TAB_TRANSPARENCY, "Размытие и прозрачность"));
        items.add(UItem.asButton(ID_TAB_PROFILE_BANNER, "Баннер профиля", KiwigramThemeConfig.getProfileBannerSummary()));
        items.add(UItem.asButton(ID_NICK_STYLE, "Стиль имени", org.telegram.ui.ActionBar.KiwigramNickStyle.getSummary()));
        String slogan = KiwigramFeaturesConfig.getCustomSettingsSlogan();
        items.add(UItem.asButton(ID_CUSTOM_SLOGAN, "Статус-слоган в настройках", slogan.isEmpty() ? "Нет" : slogan));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader("Шрифты и анимации"));
        items.add(UItem.asButton(ID_GLOBAL_FONT, "Шрифт всего интерфейса", KiwigramFeaturesConfig.getGlobalUiFontName()));
        items.add(UItem.asCheck(ID_SMOOTH_MSG_ANIM, "Плавное появление сообщений").setChecked(KiwigramFeaturesConfig.isSmoothMessageAnimations()));
        items.add(UItem.asCheck(ID_ONE_HANDED, "Режим одной рукой в настройках").setChecked(KiwigramFeaturesConfig.isOneHandedMode()));
        items.add(UItem.asCheck(ID_CENTER_TITLE, "Заголовок чата по центру").setChecked(KiwigramThemeConfig.isCenterTitle()));
        items.add(UItem.asCheck(ID_HIDE_DIVIDERS, "Убрать разделители").setChecked(KiwigramThemeConfig.isHideDividers()));
        items.add(UItem.asCheck(ID_MOTION_BLUR, "Размытие при прокрутке").setChecked(KiwigramThemeConfig.isMotionBlurEnabled()));
        if (KiwigramThemeConfig.isMotionBlurEnabled()) {
            items.add(UItem.asButton(ID_MOTION_BLUR_STRENGTH, "Сила размытия при прокрутке", KiwigramThemeConfig.getMotionBlurStrength() + "%"));
        }
        items.add(UItem.asButton(ID_RESET_ALL, "Сбросить всё оформление"));
        items.add(UItem.asShadow(null));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        switch (item.id) {
            case ID_NOTHING_DESIGN:
                boolean enableNothing = !KiwigramThemeConfig.isNothingDesign();
                KiwigramThemeConfig.setNothingDesign(enableNothing);
                refreshUi();
                if (getParentActivity() != null) {
                    Toast.makeText(getParentActivity(), enableNothing ? "Дизайн Nothing (Бета) включён" : "Дизайн Nothing выключен", Toast.LENGTH_SHORT).show();
                }
                break;
            case ID_WALLPAPER_COLORS:
                if (!KiwigramThemeConfig.isWallpaperColorsSupported()) {
                    if (getParentActivity() != null) Toast.makeText(getParentActivity(), "Цвета под обои доступны на Android 12 и выше", Toast.LENGTH_SHORT).show();
                    return;
                }
                KiwigramThemeConfig.setUseWallpaperColors(!KiwigramThemeConfig.isUseWallpaperColors());
                refreshUi();
                break;
            case ID_AUTO_ACCENT:
                KiwigramThemeConfig.setAutoThemeAccent(!KiwigramThemeConfig.isAutoThemeAccent());
                refreshUi();
                break;
            case ID_ACCENT:
                showColorPickerDialog("Свой цвет акцента", KiwigramThemeConfig.getAccentColor(), color -> {
                    KiwigramThemeConfig.setAccentColor(color);
                    refreshUi();
                });
                break;
            case ID_PHOTO_PALETTE:
                Intent pickPhoto = new Intent(Intent.ACTION_GET_CONTENT);
                pickPhoto.setType("image/*");
                try {
                    startActivityForResult(pickPhoto, REQ_PICK_PHOTO_PALETTE);
                } catch (Exception e) {
                    org.telegram.messenger.FileLog.e(e);
                }
                break;
            case ID_TAB_MATERIAL_YOU:
                presentFragment(new KiwigramMaterialYouActivity());
                break;
            case ID_KIWIS_SETTINGS:
                presentFragment(new KiwigramKiwisSettingsActivity());
                break;
            case ID_CUSTOM_BG_COLOR:
                showSurfaceColorPickerDialog(
                        "Цвет фона",
                        KiwigramThemeConfig.getCustomBgColor(),
                        KiwigramThemeConfig.hasCustomBgColor(),
                        color -> {
                            KiwigramThemeConfig.setCustomBgColor(color);
                            refreshUi();
                        }
                );
                break;
            case ID_CUSTOM_HEADER_COLOR:
                showSurfaceColorPickerDialog(
                        "Цвет верхней панели",
                        KiwigramThemeConfig.getCustomHeaderColor(),
                        KiwigramThemeConfig.hasCustomHeaderColor(),
                        color -> {
                            KiwigramThemeConfig.setCustomHeaderColor(color);
                            refreshUi();
                        }
                );
                break;
            case ID_GLOBAL_RADIUS:
                showGlobalRadiusDialog();
                break;
            case ID_TAB_PRESETS:
                presentFragment(new KiwigramPresetsActivity());
                break;
            case ID_TAB_CHAT_LIST:
                presentFragment(new KiwigramChatListStyleActivity());
                break;
            case ID_WEATHER_INTENSITY:
                showWeatherIntensityDialog();
                break;
            case ID_TAB_MESSAGES:
                presentFragment(new KiwigramMessageColorsActivity());
                break;
            case ID_TAB_BOTTOM_BAR:
                presentFragment(new KiwigramBottomBarActivity());
                break;
            case ID_TAB_TRANSPARENCY:
                presentFragment(new KiwigramTransparencyActivity());
                break;
            case ID_TAB_PROFILE_BANNER:
                presentFragment(new KiwigramProfileBannerSettingsActivity());
                break;
            case ID_NICK_STYLE:
                presentFragment(new KiwigramNickStyleActivity());
                break;
            case ID_SETTINGS_BG:
                showSettingsBgDialog();
                break;
            case ID_CUSTOM_SLOGAN:
                showSloganDialog();
                break;
            case ID_GLOBAL_FONT:
                showGlobalFontDialog();
                break;
            case ID_AVATAR_GLOW:
                KiwigramFeaturesConfig.setAvatarGlowRing(!KiwigramFeaturesConfig.isAvatarGlowRing());
                refreshUi();
                break;
            case ID_SMOOTH_MSG_ANIM:
                KiwigramFeaturesConfig.setSmoothMessageAnimations(!KiwigramFeaturesConfig.isSmoothMessageAnimations());
                refreshUi();
                break;
            case ID_ONE_HANDED:
                KiwigramFeaturesConfig.setOneHandedMode(!KiwigramFeaturesConfig.isOneHandedMode());
                refreshUi();
                break;
            case ID_CENTER_TITLE:
                KiwigramThemeConfig.setCenterTitle(!KiwigramThemeConfig.isCenterTitle());
                refreshUi();
                break;
            case ID_HIDE_DIVIDERS:
                KiwigramThemeConfig.setHideDividers(!KiwigramThemeConfig.isHideDividers());
                refreshUi();
                break;
            case ID_MOTION_BLUR:
                if (!KiwigramMotionBlur.isSupported()) {
                    if (getParentActivity() != null) Toast.makeText(getParentActivity(), "Размытие при прокрутке доступно на Android 12 и выше", Toast.LENGTH_SHORT).show();
                    return;
                }
                KiwigramThemeConfig.setMotionBlurEnabled(!KiwigramThemeConfig.isMotionBlurEnabled());
                refreshUi();
                break;
            case ID_MOTION_BLUR_STRENGTH:
                showMotionBlurStrengthDialog();
                break;
            case ID_KIWIS:
                org.telegram.ui.Components.KiwigramJumpingKiwis.setActive(!org.telegram.ui.Components.KiwigramJumpingKiwis.isActive());
                refreshUi();
                break;
            case ID_KIWIS_COUNT:
                org.telegram.ui.Components.KiwigramJumpingKiwis.setCount(org.telegram.ui.Components.KiwigramJumpingKiwis.count() == 1 ? 2 : 1);
                refreshUi();
                break;
            case ID_KIWIS_IMAGE:
                Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
                pick.setType("image/*");
                try {
                    startActivityForResult(pick, REQ_PICK_KIWI);
                } catch (Exception e) {
                    org.telegram.messenger.FileLog.e(e);
                }
                break;
            case ID_KIWIS_DEFAULT:
                org.telegram.ui.Components.KiwigramJumpingKiwis.removeCustom();
                refreshUi();
                break;
            case ID_RESET_ALL:
                org.telegram.ui.Components.KiwigramJumpingKiwis.reset();
                KiwigramThemeConfig.resetAll();
                org.telegram.ui.ActionBar.KiwigramNickStyle.reset();
                org.telegram.ui.Components.KiwigramTypingAnim.reset();
                if (typingAnimCard != null) typingAnimCard.build();
                boolean framePublished = org.telegram.ui.ActionBar.KiwigramAvatarFrames.isPublish();
                org.telegram.ui.ActionBar.KiwigramAvatarFrames.reset();
                if (framePublished) {
                    org.telegram.ui.ActionBar.KiwigramAvatarFrames.sync(currentAccount, error -> {});
                }
                if (org.telegram.ui.ActionBar.KiwigramBannerSync.isPublish()) {
                    org.telegram.ui.ActionBar.KiwigramBannerSync.setPublish(false);
                    org.telegram.ui.ActionBar.KiwigramBannerSync.clearUploadedId();
                    org.telegram.ui.ActionBar.KiwigramBannerSync.sync(currentAccount, error -> {});
                }
                KiwigramFeaturesConfig.resetAppearanceExtras();
                refreshUi();
                if (getParentActivity() != null) Toast.makeText(getParentActivity(), "Все настройки оформления сброшены", Toast.LENGTH_SHORT).show();
                break;
        }
    }

    // ==================== INLINE WEATHER EFFECT PICKER (#9) ====================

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

    // ==================== DIALOGS (#8, #11, #12, #20, #22) ====================

    private void showGlobalRadiusDialog() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(14), dp(20), dp(8));

        final int[] val = new int[]{KiwigramFeaturesConfig.getGlobalCornerRadiusDp()};
        TextView label = new TextView(ctx);
        label.setText("Скругление: " + val[0] + " dp");
        label.setTypeface(AndroidUtilities.bold());
        label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        label.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        label.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(label, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

        SeekBar sb = new SeekBar(ctx);
        sb.setMax(28);
        sb.setProgress(Math.max(0, val[0] - 4));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int p, boolean fromUser) {
                val[0] = p + 4;
                label.setText("Скругление: " + val[0] + " dp");
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        root.addView(sb, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

        TextView hint = new TextView(ctx);
        hint.setText("10 dp — строгий  •  24 dp — Pixel OS  •  30 dp — максимально мягкий");
        hint.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        hint.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        hint.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(hint, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Скругление всего интерфейса");
        b.setView(root);
        b.setPositiveButton("Применить", (d, w) -> {
            KiwigramFeaturesConfig.setGlobalCornerRadiusDp(val[0]);
            refreshUi();
        });
        b.setNeutralButton("Pixel (24 dp)", (d, w) -> {
            KiwigramFeaturesConfig.setGlobalCornerRadiusDp(24);
            refreshUi();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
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

    private void showSettingsBgDialog() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        String[] options = new String[]{"По умолчанию", "Мягкий градиент акцента", "Выбрать своё фото из галереи"};
        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Фон настроек");
        b.setItems(options, (d, which) -> {
            if (which == 0) {
                KiwigramFeaturesConfig.setSettingsBgMode(KiwigramFeaturesConfig.SETTINGS_BG_DEFAULT);
                refreshUi();
            } else if (which == 1) {
                KiwigramFeaturesConfig.setSettingsBgMode(KiwigramFeaturesConfig.SETTINGS_BG_GRADIENT);
                refreshUi();
            } else {
                try {
                    Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    intent.setType("image/*");
                    startActivityForResult(intent, REQ_PICK_SETTINGS_BG);
                } catch (Throwable ignored) {}
            }
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void showSloganDialog() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(12), dp(20), dp(8));

        EditText et = new EditText(ctx);
        et.setText(KiwigramFeaturesConfig.getCustomSettingsSlogan());
        et.setHint("Например: Вдохновляйся каждый день 🥝");
        et.setSingleLine(true);
        et.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        et.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        et.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        box.addView(et, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Статус-слоган в настройках");
        b.setView(box);
        b.setPositiveButton("Сохранить", (d, w) -> {
            KiwigramFeaturesConfig.setCustomSettingsSlogan(et.getText().toString());
            refreshUi();
        });
        b.setNeutralButton("Убрать", (d, w) -> {
            KiwigramFeaturesConfig.setCustomSettingsSlogan("");
            refreshUi();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void showGlobalFontDialog() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        String[] opts = new String[]{
                "Системный",
                "Моноширинный",
                "С засечками (Serif)",
                "Жирный",
                "Загрузить свой файл (.ttf / .otf)..."
        };
        int[] fontValues = new int[]{
                KiwigramFeaturesConfig.UI_FONT_SYSTEM,
                KiwigramFeaturesConfig.UI_FONT_MONOSPACE,
                KiwigramFeaturesConfig.UI_FONT_SERIF,
                KiwigramFeaturesConfig.UI_FONT_BOLD
        };
        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Шрифт всего интерфейса");
        b.setItems(opts, (d, which) -> {
            if (which == 4) {
                try {
                    Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    intent.setType("*/*");
                    startActivityForResult(intent, REQ_IMPORT_GLOBAL_FONT);
                } catch (Throwable ignored) {}
            } else {
                KiwigramFeaturesConfig.setGlobalUiFont(fontValues[which]);
                refreshUi();
                if (getParentLayout() != null) {
                    getParentLayout().rebuildAllFragmentViews(true, true);
                }
                Toast.makeText(ctx, "Шрифт применён: " + opts[which], Toast.LENGTH_SHORT).show();
            }
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        super.onActivityResultFragment(requestCode, resultCode, data);
        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) return;
        Context ctx = getParentActivity();
        if (ctx == null) return;
        if (requestCode == REQ_PICK_KIWI) {
            if (org.telegram.ui.Components.KiwigramJumpingKiwis.importCustom(data.getData())) {
                refreshUi();
            } else {
                Toast.makeText(ctx, "Не удалось загрузить картинку", Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == REQ_IMPORT_GLOBAL_FONT) {
            String name = KiwigramFeaturesConfig.importGlobalUiFont(ctx, data.getData());
            if (name != null) {
                refreshUi();
                if (getParentLayout() != null) {
                    getParentLayout().rebuildAllFragmentViews(true, true);
                }
                Toast.makeText(ctx, "Шрифт загружен: " + name, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(ctx, "Выберите корректный .ttf или .otf файл", Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == REQ_PICK_PHOTO_PALETTE) {
            android.graphics.Bitmap bmp = org.telegram.messenger.ImageLoader.loadBitmap(null, data.getData(), 384, 384, false);
            if (bmp != null && !bmp.isRecycled()) {
                showPhotoPaletteDialog(bmp);
            } else {
                Toast.makeText(ctx, "Не удалось прочитать изображение", Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == REQ_PICK_SETTINGS_BG) {
            boolean ok = KiwigramFeaturesConfig.importSettingsBgPhoto(ctx, data.getData());
            if (ok) {
                refreshUi();
                Toast.makeText(ctx, "Фон настроек обновлён", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(ctx, "Не удалось загрузить фото", Toast.LENGTH_SHORT).show();
            }
        }
    }

    // ==================== INLINE APP ICON PICKER CARD ====================

    private FrameLayout buildAppIconPickerCard(Context context) {
        FrameLayout outer = new FrameLayout(context);
        outer.setPadding(dp(16), dp(4), dp(16), dp(10));

        FrameLayout card = new FrameLayout(context);
        card.setTag("card");
        card.setPadding(dp(4), dp(10), dp(4), dp(10));

        HorizontalScrollView hsv = new HorizontalScrollView(context);
        hsv.setHorizontalScrollBarEnabled(false);
        hsv.setOverScrollMode(View.OVER_SCROLL_ALWAYS);

        LinearLayout row = new LinearLayout(context);
        row.setTag("row");
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(6), 0, dp(6), 0);

        for (int i = 0; i < LAUNCHER_ICONS.length; i++) {
            final int idx = i;
            LinearLayout item = new LinearLayout(context);
            item.setTag("icon_item_" + i);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            item.setPadding(dp(8), dp(8), dp(8), dp(8));

            FrameLayout ring = new FrameLayout(context);
            ring.setTag("ring");
            ring.setPadding(dp(3), dp(3), dp(3), dp(3));

            ImageView iv = new ImageView(context);
            iv.setImageResource(ICON_DRAWABLES[i]);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setOutlineProvider(org.telegram.messenger.utils.ViewOutlineProviderImpl.BOUNDS_OVAL);
            iv.setClipToOutline(true);
            ring.addView(iv, LayoutHelper.createFrame(52, 52, Gravity.CENTER));

            item.addView(ring, LayoutHelper.createLinear(58, 58, Gravity.CENTER_HORIZONTAL));

            TextView label = new TextView(context);
            label.setTag("label");
            label.setText(ICON_LABELS[i]);
            label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
            label.setSingleLine(true);
            label.setMaxLines(1);
            label.setEllipsize(TextUtils.TruncateAt.END);
            label.setGravity(Gravity.CENTER);
            item.addView(label, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 0, 7, 0, 0));

            item.setOnClickListener(v -> {
                playSpringPop(v);
                LauncherIconController.setIcon(LAUNCHER_ICONS[idx]);
                updateAppIconPickerCard();
                if (getParentActivity() != null) {
                    Toast.makeText(getParentActivity(), "Иконка изменена: " + ICON_LABELS[idx], Toast.LENGTH_SHORT).show();
                }
            });

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(102), LayoutHelper.WRAP_CONTENT);
            lp.setMargins(dp(3), 0, dp(3), 0);
            row.addView(item, lp);
        }

        hsv.addView(row, new HorizontalScrollView.LayoutParams(HorizontalScrollView.LayoutParams.WRAP_CONTENT, HorizontalScrollView.LayoutParams.WRAP_CONTENT));
        card.addView(hsv, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        outer.addView(card, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        updateAppIconPickerCard(outer);
        return outer;
    }

    private void updateAppIconPickerCard() {
        updateAppIconPickerCard(appIconPickerCard);
    }

    private void updateAppIconPickerCard(FrameLayout outer) {
        if (outer == null) return;
        boolean isDark = Theme.isCurrentThemeDark();
        boolean nothing = KiwigramThemeConfig.isNothingDesign();
        int surface = Theme.getColor(Theme.key_windowBackgroundWhite);
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        int textPrimary = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        int textSecondary = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText);

        View card = outer.findViewWithTag("card");
        if (card != null) {
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(Math.min(28, KiwigramFeaturesConfig.getGlobalCornerRadiusDp())));
            bg.setColor(surface);
            if (nothing) bg.setStroke(dp(1), isDark ? 0x3AFFFFFF : 0x24000000);
            card.setBackground(bg);
        }

        for (int i = 0; i < LAUNCHER_ICONS.length; i++) {
            View item = outer.findViewWithTag("icon_item_" + i);
            if (item == null) continue;
            boolean selected = LauncherIconController.isEnabled(LAUNCHER_ICONS[i]);

            GradientDrawable itemBg = new GradientDrawable();
            itemBg.setCornerRadius(dp(18));
            itemBg.setColor(selected ? ColorUtils.setAlphaComponent(accent, isDark ? 44 : 28) : Color.TRANSPARENT);
            item.setBackground(itemBg);

            View ring = item.findViewWithTag("ring");
            if (ring != null) {
                GradientDrawable ringBg = new GradientDrawable();
                ringBg.setShape(GradientDrawable.OVAL);
                ringBg.setColor(Color.TRANSPARENT);
                ringBg.setStroke(selected ? dp(2.5f) : dp(1), selected ? accent : ColorUtils.setAlphaComponent(textSecondary, 45));
                ring.setBackground(ringBg);
            }

            View label = item.findViewWithTag("label");
            if (label instanceof TextView) {
                TextView tv = (TextView) label;
                tv.setText(selected ? ICON_LABELS[i] + " ✓" : ICON_LABELS[i]);
                tv.setTextColor(selected ? accent : textPrimary);
                tv.setTypeface(selected ? AndroidUtilities.bold() : null);
            }
        }
    }

    // ==================== INLINE AVATAR SHAPE PICKER CARD ====================

    private FrameLayout buildAvatarShapePickerCard(Context context) {
        FrameLayout outer = new FrameLayout(context);
        outer.setPadding(dp(16), dp(4), dp(16), dp(10));

        FrameLayout card = new FrameLayout(context);
        card.setTag("card");
        card.setPadding(dp(4), dp(10), dp(4), dp(10));

        HorizontalScrollView hsv = new HorizontalScrollView(context);
        hsv.setHorizontalScrollBarEnabled(false);
        hsv.setOverScrollMode(View.OVER_SCROLL_ALWAYS);

        LinearLayout row = new LinearLayout(context);
        row.setTag("row");
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(6), 0, dp(6), 0);

        for (int i = 0; i < KiwigramAvatarShape.COUNT; i++) {
            final int shape = i;
            LinearLayout item = new LinearLayout(context);
            item.setTag("shape_item_" + i);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            item.setPadding(dp(8), dp(8), dp(8), dp(8));

            ShapeTile tile = new ShapeTile(context, shape);
            tile.setTag("tile");
            item.addView(tile, LayoutHelper.createLinear(58, 58, Gravity.CENTER_HORIZONTAL));

            TextView label = new TextView(context);
            label.setTag("label");
            label.setText(SHAPE_LABELS[i]);
            label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
            label.setSingleLine(true);
            label.setMaxLines(1);
            label.setEllipsize(TextUtils.TruncateAt.END);
            label.setGravity(Gravity.CENTER);
            item.addView(label, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 0, 7, 0, 0));

            item.setOnClickListener(v -> {
                playSpringPop(v);
                KiwigramThemeConfig.setAvatarShape(shape);
                updateAvatarShapePickerCard();
                if (avatarFrameCard != null) avatarFrameCard.refresh();
                if (livePreviewView != null) livePreviewView.refresh();
            });

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(92), LayoutHelper.WRAP_CONTENT);
            lp.setMargins(dp(3), 0, dp(3), 0);
            row.addView(item, lp);
        }

        hsv.addView(row, new HorizontalScrollView.LayoutParams(HorizontalScrollView.LayoutParams.WRAP_CONTENT, HorizontalScrollView.LayoutParams.WRAP_CONTENT));
        card.addView(hsv, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        outer.addView(card, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        updateAvatarShapePickerCard(outer);
        return outer;
    }

    private void updateAvatarShapePickerCard() {
        updateAvatarShapePickerCard(avatarShapePickerCard);
    }

    private void updateAvatarShapePickerCard(FrameLayout outer) {
        if (outer == null) return;
        boolean isDark = Theme.isCurrentThemeDark();
        boolean nothing = KiwigramThemeConfig.isNothingDesign();
        int surface = Theme.getColor(Theme.key_windowBackgroundWhite);
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        int textPrimary = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        int currentShape = KiwigramThemeConfig.getAvatarShape();

        View card = outer.findViewWithTag("card");
        if (card != null) {
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(Math.min(28, KiwigramFeaturesConfig.getGlobalCornerRadiusDp())));
            bg.setColor(surface);
            if (nothing) bg.setStroke(dp(1), isDark ? 0x3AFFFFFF : 0x24000000);
            card.setBackground(bg);
        }

        for (int i = 0; i < KiwigramAvatarShape.COUNT; i++) {
            View item = outer.findViewWithTag("shape_item_" + i);
            if (item == null) continue;
            boolean selected = (i == currentShape);

            GradientDrawable itemBg = new GradientDrawable();
            itemBg.setCornerRadius(dp(18));
            itemBg.setColor(selected ? ColorUtils.setAlphaComponent(accent, isDark ? 44 : 28) : Color.TRANSPARENT);
            item.setBackground(itemBg);

            View tile = item.findViewWithTag("tile");
            if (tile instanceof ShapeTile) ((ShapeTile) tile).setChecked(selected);

            View label = item.findViewWithTag("label");
            if (label instanceof TextView) {
                TextView tv = (TextView) label;
                tv.setText(selected ? SHAPE_LABELS[i] + " ✓" : SHAPE_LABELS[i]);
                tv.setTextColor(selected ? accent : textPrimary);
                tv.setTypeface(selected ? AndroidUtilities.bold() : null);
            }
        }
    }

    private static void playSpringPop(View v) {
        if (v == null) return;
        v.setScaleX(0.88f);
        v.setScaleY(0.88f);
        SpringAnimation sx = new SpringAnimation(v, DynamicAnimation.SCALE_X, 1.0f);
        SpringAnimation sy = new SpringAnimation(v, DynamicAnimation.SCALE_Y, 1.0f);
        sx.setSpring(new SpringForce(1.0f).setStiffness(420f).setDampingRatio(0.55f));
        sy.setSpring(new SpringForce(1.0f).setStiffness(420f).setDampingRatio(0.55f));
        sx.start();
        sy.start();
    }

    private static class ShapeTile extends View {
        final int shape;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF rect = new RectF();
        private boolean checked;

        ShapeTile(Context context, int shape) {
            super(context);
            this.shape = shape;
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(dp(2.4f));
        }

        void setChecked(boolean value) {
            checked = value;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
            fill.setColor(checked ? accent : ColorUtils.setAlphaComponent(accent, 96));
            ring.setColor(accent);
            float pad = dp(7);
            rect.set(pad, pad, getWidth() - pad, getHeight() - pad);
            KiwigramAvatarShape.buildPath(path, rect, shape);
            canvas.drawPath(path, fill);
            if (checked) {
                rect.set(dp(2), dp(2), getWidth() - dp(2), getHeight() - dp(2));
                KiwigramAvatarShape.buildPath(path, rect, shape);
                canvas.drawPath(path, ring);
            }
        }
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

    @Override
    public void onThemeColorsChanged() {
        super.onThemeColorsChanged();
        if (fragmentView != null) {
            fragmentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        }
        if (livePreviewView != null) livePreviewView.refresh();
        updateAppIconPickerCard();
        updateAvatarShapePickerCard();
        updateWeatherPickerCard();
        if (avatarFrameCard != null) avatarFrameCard.refresh();
        if (typingAnimCard != null) typingAnimCard.build();
        if (listView != null) {
            if (listView.adapter != null) listView.adapter.update(false);
            listView.invalidateItemDecorations();
            listView.invalidate();
        }
        if (actionBar != null) {
            actionBar.updateColors();
        }
    }

    private void refreshUi() {
        if (fragmentView != null) {
            fragmentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        }
        if (livePreviewView != null) livePreviewView.refresh();
        updateAppIconPickerCard();
        updateAvatarShapePickerCard();
        updateWeatherPickerCard();
        if (avatarFrameCard != null) avatarFrameCard.refresh();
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

    private interface ColorCallback {
        void onSelected(Integer color);
    }

    private void showSurfaceColorPickerDialog(String title, int initialColor, boolean hadInitialCustom, ColorCallback callback) {
        Context context = getParentActivity();
        if (context == null) return;

        final int[] currentColor = new int[]{initialColor | 0xFF000000};
        final boolean[] updating = new boolean[]{false};

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(12), dp(20), dp(8));

        View preview = new View(context);
        GradientDrawable previewBg = new GradientDrawable();
        previewBg.setCornerRadius(dp(18));
        previewBg.setColor(currentColor[0]);
        previewBg.setStroke(dp(1), 0x33000000);
        preview.setBackground(previewBg);
        root.addView(preview, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 54, 0, 0, 0, 12));

        EditText hexInput = new EditText(context);
        hexInput.setSingleLine(true);
        hexInput.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        hexInput.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        hexInput.setHint("#141820");
        hexInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(7)});
        hexInput.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        hexInput.setText(KiwigramThemeConfig.toHex(currentColor[0]));
        root.addView(hexInput, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        SeekBar rBar = makeSeekRow(context, root, "R", Color.red(currentColor[0]));
        SeekBar gBar = makeSeekRow(context, root, "G", Color.green(currentColor[0]));
        SeekBar bBar = makeSeekRow(context, root, "B", Color.blue(currentColor[0]));

        final int origColor = initialColor | 0xFF000000;
        final boolean[] committed = new boolean[]{false};
        final long[] lastLiveApplyMs = new long[]{0L};

        Runnable applyLiveColor = () -> {
            long now = android.os.SystemClock.uptimeMillis();
            if (now - lastLiveApplyMs[0] < 45L) return;
            lastLiveApplyMs[0] = now;
            callback.onSelected(currentColor[0]);
        };

        Runnable syncPreviewAndHex = () -> {
            currentColor[0] = Color.rgb(rBar.getProgress(), gBar.getProgress(), bBar.getProgress());
            previewBg.setColor(currentColor[0]);
            if (!updating[0]) {
                updating[0] = true;
                hexInput.setText(KiwigramThemeConfig.toHex(currentColor[0]));
                hexInput.setSelection(hexInput.getText().length());
                updating[0] = false;
            }
            applyLiveColor.run();
        };

        SeekBar.OnSeekBarChangeListener listener = new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) syncPreviewAndHex.run();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                callback.onSelected(currentColor[0]);
            }
        };
        rBar.setOnSeekBarChangeListener(listener);
        gBar.setOnSeekBarChangeListener(listener);
        bBar.setOnSeekBarChangeListener(listener);

        hexInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                if (updating[0]) return;
                String str = s.toString().trim();
                if (str.length() == 7 && str.startsWith("#")) {
                    try {
                        int parsed = Color.parseColor(str);
                        updating[0] = true;
                        currentColor[0] = parsed | 0xFF000000;
                        previewBg.setColor(currentColor[0]);
                        rBar.setProgress(Color.red(currentColor[0]));
                        gBar.setProgress(Color.green(currentColor[0]));
                        bBar.setProgress(Color.blue(currentColor[0]));
                        updating[0] = false;
                        callback.onSelected(currentColor[0]);
                    } catch (Exception ignored) {}
                }
            }
        });

        final int[] surfacePresets = new int[]{
                0xFF0E1117, 0xFF121C16, 0xFF141826, 0xFF1C1424, 0xFF221418, 0xFF1D1A12,
                0xFFF2F5FA, 0xFFEBF5EE, 0xFFEAF0FA, 0xFFF4ECFA, 0xFFFAECEE, 0xFFFAF4E6
        };
        for (int rowIdx = 0; rowIdx < 2; rowIdx++) {
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            for (int col = 0; col < 6; col++) {
                final int preset = surfacePresets[rowIdx * 6 + col];
                View dot = new View(context);
                GradientDrawable dotBg = new GradientDrawable();
                dotBg.setShape(GradientDrawable.OVAL);
                dotBg.setColor(preset);
                dotBg.setStroke(dp(1), 0x44808080);
                dot.setBackground(dotBg);
                dot.setOnClickListener(v -> {
                    updating[0] = true;
                    currentColor[0] = preset;
                    previewBg.setColor(preset);
                    rBar.setProgress(Color.red(preset));
                    gBar.setProgress(Color.green(preset));
                    bBar.setProgress(Color.blue(preset));
                    hexInput.setText(KiwigramThemeConfig.toHex(preset));
                    hexInput.setSelection(hexInput.getText().length());
                    updating[0] = false;
                    callback.onSelected(preset);
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(34), dp(34));
                lp.setMargins(dp(4), dp(6), dp(4), dp(2));
                row.addView(dot, lp);
            }
            root.addView(row, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));
        }

        Runnable revertOriginal = () -> {
            if (committed[0]) return;
            callback.onSelected(hadInitialCustom ? origColor : null);
        };

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(title);
        builder.setView(root);
        builder.setPositiveButton("Применить", (d, w) -> {
            committed[0] = true;
            callback.onSelected(currentColor[0]);
        });
        builder.setNeutralButton("Сбросить", (d, w) -> {
            committed[0] = true;
            callback.onSelected(null);
        });
        builder.setNegativeButton("Отмена", (d, w) -> revertOriginal.run());
        AlertDialog dialog = builder.create();
        dialog.setOnCancelListener(d -> revertOriginal.run());
        showDialog(dialog);
    }

    private void showColorPickerDialog(String title, int initialColor, ColorCallback callback) {
        Context context = getParentActivity();
        if (context == null) return;

        final int[] currentColor = new int[]{initialColor | 0xFF000000};
        final boolean[] updating = new boolean[]{false};

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(12), dp(20), dp(8));

        View preview = new View(context);
        GradientDrawable previewBg = new GradientDrawable();
        previewBg.setCornerRadius(dp(18));
        previewBg.setColor(currentColor[0]);
        previewBg.setStroke(dp(1), 0x33000000);
        preview.setBackground(previewBg);
        root.addView(preview, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 54, 0, 0, 0, 12));

        EditText hexInput = new EditText(context);
        hexInput.setSingleLine(true);
        hexInput.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        hexInput.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        hexInput.setHint("#4F8A24");
        hexInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(7)});
        hexInput.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        hexInput.setText(KiwigramThemeConfig.toHex(currentColor[0]));
        root.addView(hexInput, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        SeekBar rBar = makeSeekRow(context, root, "R", Color.red(currentColor[0]));
        SeekBar gBar = makeSeekRow(context, root, "G", Color.green(currentColor[0]));
        SeekBar bBar = makeSeekRow(context, root, "B", Color.blue(currentColor[0]));

        final boolean hadInitialCustom = KiwigramThemeConfig.hasCustomAccent();
        final boolean hadInitialWallpaper = KiwigramThemeConfig.isUseWallpaperColors();
        final int origColor = initialColor | 0xFF000000;
        final boolean[] committed = new boolean[]{false};
        final long[] lastLiveApplyMs = new long[]{0L};

        Runnable applyLiveColor = () -> {
            long now = android.os.SystemClock.uptimeMillis();
            if (now - lastLiveApplyMs[0] < 45L) return;
            lastLiveApplyMs[0] = now;
            callback.onSelected(currentColor[0]);
        };

        Runnable syncPreviewAndHex = () -> {
            currentColor[0] = Color.rgb(rBar.getProgress(), gBar.getProgress(), bBar.getProgress());
            previewBg.setColor(currentColor[0]);
            if (!updating[0]) {
                updating[0] = true;
                hexInput.setText(KiwigramThemeConfig.toHex(currentColor[0]));
                hexInput.setSelection(hexInput.getText().length());
                updating[0] = false;
            }
            applyLiveColor.run();
        };

        SeekBar.OnSeekBarChangeListener listener = new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) syncPreviewAndHex.run();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                callback.onSelected(currentColor[0]);
            }
        };
        rBar.setOnSeekBarChangeListener(listener);
        gBar.setOnSeekBarChangeListener(listener);
        bBar.setOnSeekBarChangeListener(listener);

        hexInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                if (updating[0]) return;
                String str = s.toString().trim();
                if (str.length() == 7 && str.startsWith("#")) {
                    try {
                        int parsed = Color.parseColor(str);
                        updating[0] = true;
                        currentColor[0] = parsed | 0xFF000000;
                        previewBg.setColor(currentColor[0]);
                        rBar.setProgress(Color.red(currentColor[0]));
                        gBar.setProgress(Color.green(currentColor[0]));
                        bBar.setProgress(Color.blue(currentColor[0]));
                        updating[0] = false;
                        callback.onSelected(currentColor[0]);
                    } catch (Exception ignored) {}
                }
            }
        });

        for (int rowIdx = 0; rowIdx < 2; rowIdx++) {
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            for (int col = 0; col < 6; col++) {
                final int preset = PRESET_COLORS[rowIdx * 6 + col];
                View dot = new View(context);
                GradientDrawable dotBg = new GradientDrawable();
                dotBg.setShape(GradientDrawable.OVAL);
                dotBg.setColor(preset);
                dotBg.setStroke(dp(1), 0x33000000);
                dot.setBackground(dotBg);
                dot.setOnClickListener(v -> {
                    updating[0] = true;
                    currentColor[0] = preset;
                    previewBg.setColor(preset);
                    rBar.setProgress(Color.red(preset));
                    gBar.setProgress(Color.green(preset));
                    bBar.setProgress(Color.blue(preset));
                    hexInput.setText(KiwigramThemeConfig.toHex(preset));
                    hexInput.setSelection(hexInput.getText().length());
                    updating[0] = false;
                    callback.onSelected(preset);
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(34), dp(34));
                lp.setMargins(dp(4), dp(6), dp(4), dp(2));
                row.addView(dot, lp);
            }
            root.addView(row, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));
        }

        Runnable revertOriginal = () -> {
            if (committed[0]) return;
            if (hadInitialCustom) {
                KiwigramThemeConfig.setAccentColor(origColor);
            } else if (hadInitialWallpaper) {
                KiwigramThemeConfig.setUseWallpaperColors(true);
            } else {
                KiwigramThemeConfig.setAccentColor(null);
            }
            refreshUi();
        };

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(title);
        builder.setView(root);
        builder.setPositiveButton("Применить", (dialog, which) -> {
            committed[0] = true;
            callback.onSelected(currentColor[0]);
        });
        builder.setNeutralButton("Сбросить", (dialog, which) -> {
            committed[0] = true;
            callback.onSelected(null);
        });
        builder.setNegativeButton("Отмена", (dialog, which) -> revertOriginal.run());
        builder.setOnDismissListener(dialog -> revertOriginal.run());
        showDialog(builder.create());
    }

    private SeekBar makeSeekRow(Context context, LinearLayout parent, String label, int value) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView tv = new TextView(context);
        tv.setText(label);
        tv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        tv.setGravity(Gravity.CENTER);
        row.addView(tv, LayoutHelper.createLinear(24, LayoutHelper.WRAP_CONTENT));

        SeekBar sb = new SeekBar(context);
        sb.setMax(255);
        sb.setProgress(value);
        row.addView(sb, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));

        parent.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 2));
        return sb;
    }

    private void showPhotoPaletteDialog(android.graphics.Bitmap bmp) {
        Context ctx = getParentActivity();
        if (ctx == null || bmp == null || bmp.isRecycled()) return;

        org.telegram.ui.ActionBar.KiwigramColorExtractor.ExtractedPalette[] palettes =
                org.telegram.ui.ActionBar.KiwigramColorExtractor.extractFourPalettes(bmp);

        android.widget.ScrollView scroll = new android.widget.ScrollView(ctx);
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(12), dp(18), dp(8));
        scroll.addView(root);

        // Rounded photo preview banner
        ImageView previewImg = new ImageView(ctx);
        previewImg.setImageBitmap(bmp);
        previewImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        previewImg.setOutlineProvider(org.telegram.messenger.utils.ViewOutlineProviderImpl.boundsWithPaddingRoundRect(0, dp(18)));
        previewImg.setClipToOutline(true);
        root.addView(previewImg, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 118, 0, 0, 0, 12));

        boolean isDark = Theme.isCurrentThemeDark();
        int textPrimary = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        int textSecondary = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText);

        AlertDialog.Builder builder = new AlertDialog.Builder(ctx);
        builder.setTitle("Палитра Material You из фото");
        builder.setView(scroll);
        builder.setNegativeButton("Закрыть", null);
        AlertDialog dialog = builder.create();

        for (org.telegram.ui.ActionBar.KiwigramColorExtractor.ExtractedPalette p : palettes) {
            LinearLayout card = new LinearLayout(ctx);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(14), dp(11), dp(14), dp(11));

            GradientDrawable cardBg = new GradientDrawable();
            cardBg.setCornerRadius(dp(18));
            cardBg.setColor(ColorUtils.blendARGB(
                    isDark ? 0xFF1A1F28 : 0xFFF3F6FC,
                    p.accentColor,
                    isDark ? 0.22f : 0.14f));
            card.setBackground(cardBg);

            LinearLayout textCol = new LinearLayout(ctx);
            textCol.setOrientation(LinearLayout.VERTICAL);
            TextView titleTv = new TextView(ctx);
            titleTv.setText(p.title);
            titleTv.setTypeface(AndroidUtilities.bold());
            titleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f);
            titleTv.setTextColor(textPrimary);
            textCol.addView(titleTv);

            TextView subTv = new TextView(ctx);
            subTv.setText(p.subtitle + " • " + KiwigramThemeConfig.toHex(p.accentColor));
            subTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
            subTv.setTextColor(textSecondary);
            textCol.addView(subTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0));

            card.addView(textCol, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, 0, 0, 10, 0));

            // 4 Material 3 swatch circles (accent, container, light surface, dark surface)
            LinearLayout dots = new LinearLayout(ctx);
            dots.setOrientation(LinearLayout.HORIZONTAL);
            dots.setGravity(Gravity.CENTER_VERTICAL);
            for (int c : p.swatches) {
                View dot = new View(ctx);
                GradientDrawable dBg = new GradientDrawable();
                dBg.setShape(GradientDrawable.OVAL);
                dBg.setColor(c);
                dBg.setStroke(dp(1), isDark ? 0x38FFFFFF : 0x24000000);
                dot.setBackground(dBg);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(20), dp(20));
                dlp.leftMargin = dp(4);
                dots.addView(dot, dlp);
            }
            card.addView(dots, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

            card.setOnClickListener(v -> {
                KiwigramThemeConfig.setMonetPaletteStyle(p.paletteStyle);
                KiwigramThemeConfig.setAccentColor(p.accentColor);
                refreshUi();
                dialog.dismiss();
                Toast.makeText(ctx, "Применена палитра: " + p.title, Toast.LENGTH_SHORT).show();
            });

            root.addView(card, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));
        }

        showDialog(dialog);
    }
}
