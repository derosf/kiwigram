package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

/**
 * Kiwigram Appearance -> "Сообщения" tab:
 * Live preview, bubble & text colors, incoming/outgoing fonts, message shadows,
 * corner radius, tail toggle, and .kiwi config export/import.
 */
public class KiwigramMessageColorsActivity extends BaseFragment {

    private static final int ID_OUT_BUBBLE = 1;
    private static final int ID_IN_BUBBLE = 2;
    private static final int ID_OUT_TEXT = 3;
    private static final int ID_IN_TEXT = 4;
    private static final int ID_EXPORT_CONFIG = 5;
    private static final int ID_IMPORT_CONFIG = 6;
    private static final int ID_HIDE_TAIL = 7;
    private static final int ID_IN_FONT = 8;
    private static final int ID_OUT_FONT = 9;
    private static final int ID_SHADOW_TOGGLE = 10;
    private static final int ID_SHADOW_STRENGTH = 11;
    private static final int ID_BUBBLE_RADIUS = 12;
    private static final int ID_OUT_BUBBLE_GRADIENT = 13;
    private static final int ID_MATERIAL_YOU_MESSAGES = 14;
    private static final int ID_FLOATING_INPUT = 15;
    private static final int ID_KIWI_SEND_LOGO = 16;
    private static final int ID_HIDE_INPUT_GIFT = 17;
    private static final int ID_HIDE_INPUT_BOT = 18;
    private static final int ID_STICKER_SIZE = 19;
    private static final int ID_HIDE_STICKER_TIME = 20;

    private static final int REQ_IMPORT_IN_FONT = 7401;
    private static final int REQ_IMPORT_OUT_FONT = 7402;

    private static final int[] PRESET_COLORS = new int[]{
            0xFF4F8A24, // Kiwi Green
            0xFF1B5E20, // Forest
            0xFF00897B, // Teal
            0xFF1976D2, // Google Blue
            0xFF7B1FA2, // Lavender
            0xFFD81B60, // Berry Pink
            0xFFE65100, // Tangerine
            0xFF1E2A22, // Dark Pine
            0xFFE6F4D7, // Soft Kiwi
            0xFFFFFFFF, // Clean White
            0xFF1A1D21, // Charcoal
            0xFF0D2612  // Deep Green
    };

    private UniversalRecyclerView listView;
    private KiwigramMessagesPreviewView previewView;
    private FrameLayout googleMessagesPickerCard;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Сообщения");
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

        previewView = new KiwigramMessagesPreviewView(context);
        googleMessagesPickerCard = buildGoogleMessagesPickerCard(context);

        listView = new UniversalRecyclerView(this, this::fillItems, this::onClick, null);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        androidx.recyclerview.widget.DefaultItemAnimator anim = new androidx.recyclerview.widget.DefaultItemAnimator();
        anim.setSupportsChangeAnimations(false);
        anim.setAddDuration(240);
        anim.setRemoveDuration(200);
        anim.setMoveDuration(240);
        listView.setItemAnimator(anim);
        root.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = root;
        return fragmentView;
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (previewView != null) {
            items.add(UItem.asCustomShadow(previewView, 212));
        }

        items.add(UItem.asHeader("Обои и тема чата (Google Сообщения)"));
        items.add(UItem.asCheck(ID_MATERIAL_YOU_MESSAGES, "Material You на сообщения и фон").setChecked(KiwigramThemeConfig.isMaterialYouMessages()));
        if (googleMessagesPickerCard != null) {
            items.add(UItem.asCustomShadow(googleMessagesPickerCard, LayoutHelper.WRAP_CONTENT));
        }
        items.add(UItem.asShadow("Автоматически окрашивает исходящие, входящие сообщения и фон чата в выбранную палитру или ваш цвет акцента."));

        items.add(UItem.asHeader("Шрифт и форма"));
        items.add(UItem.asButton(ID_IN_FONT, "Шрифт входящих сообщений", KiwigramThemeConfig.getMessageFontDisplayName(KiwigramThemeConfig.getInMessageFont(), false)));
        items.add(UItem.asButton(ID_OUT_FONT, "Шрифт исходящих сообщений", KiwigramThemeConfig.getMessageFontDisplayName(KiwigramThemeConfig.getOutMessageFont(), true)));
        items.add(UItem.asCheck(ID_SHADOW_TOGGLE, "Тень под сообщениями").setChecked(KiwigramThemeConfig.isMessageShadowEnabled()));
        if (KiwigramThemeConfig.isMessageShadowEnabled()) {
            items.add(UItem.asButton(ID_SHADOW_STRENGTH, "Яркость тени", KiwigramThemeConfig.getMessageShadowStrength() + "%"));
        }
        items.add(UItem.asButton(ID_BUBBLE_RADIUS, "Закругление углов", KiwigramThemeConfig.getMessageBubbleRadiusDp() + " dp"));
        items.add(UItem.asCheck(ID_HIDE_TAIL, "Скрыть хвостик сообщений").setChecked(KiwigramThemeConfig.isHideMessageTail()));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader("Поле ввода и стикеры"));
        items.add(UItem.asCheck(ID_FLOATING_INPUT, "Плавающее поле ввода (капсула)").setChecked(KiwigramThemeConfig.isFloatingChatInput()));
        items.add(UItem.asCheck(ID_KIWI_SEND_LOGO, "Лого Kiwigram на кнопке отправки").setChecked(KiwigramThemeConfig.isKiwiSendButtonLogo()));
        items.add(UItem.asCheck(ID_HIDE_INPUT_GIFT, "Скрыть кнопку подарка в строке ввода").setChecked(KiwigramThemeConfig.isHideInputGiftButton()));
        items.add(UItem.asCheck(ID_HIDE_INPUT_BOT, "Скрыть кнопку меню ботов").setChecked(KiwigramThemeConfig.isHideInputBotButton()));
        items.add(UItem.asButton(ID_STICKER_SIZE, "Размер стикеров", KiwigramThemeConfig.getStickerSizePercent() + "%"));
        items.add(UItem.asCheck(ID_HIDE_STICKER_TIME, "Скрыть время на стикерах").setChecked(KiwigramThemeConfig.isHideStickerTime()));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader("Цвета сообщений"));
        items.add(UItem.asButton(
                ID_OUT_BUBBLE,
                "Фон исходящих",
                KiwigramThemeConfig.hasCustomOutBubble()
                        ? KiwigramThemeConfig.toHex(KiwigramThemeConfig.getOutBubbleColor())
                        : "По теме"
        ));
        items.add(UItem.asButton(
                ID_OUT_BUBBLE_GRADIENT,
                "Градиент исходящих (2-й цвет)",
                KiwigramThemeConfig.hasCustomOutBubbleGradient()
                        ? KiwigramThemeConfig.toHex(KiwigramThemeConfig.getOutBubbleGradientColor())
                        : "Выкл"
        ));
        items.add(UItem.asButton(
                ID_IN_BUBBLE,
                "Фон входящих",
                KiwigramThemeConfig.hasCustomInBubble()
                        ? KiwigramThemeConfig.toHex(KiwigramThemeConfig.getInBubbleColor())
                        : "По теме"
        ));
        items.add(UItem.asButton(
                ID_OUT_TEXT,
                "Текст исходящих",
                KiwigramThemeConfig.hasCustomOutText()
                        ? KiwigramThemeConfig.toHex(KiwigramThemeConfig.getOutTextColor())
                        : "По умолчанию"
        ));
        items.add(UItem.asButton(
                ID_IN_TEXT,
                "Текст входящих",
                KiwigramThemeConfig.hasCustomInText()
                        ? KiwigramThemeConfig.toHex(KiwigramThemeConfig.getInTextColor())
                        : "По умолчанию"
        ));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader("Обмен оформлением"));
        items.add(UItem.asButton(ID_EXPORT_CONFIG, "Поделиться настройками"));
        items.add(UItem.asButton(ID_IMPORT_CONFIG, "Загрузить настройки"));
        items.add(UItem.asShadow(null));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        switch (item.id) {
            case ID_MATERIAL_YOU_MESSAGES:
                KiwigramThemeConfig.setMaterialYouMessages(!KiwigramThemeConfig.isMaterialYouMessages());
                refresh();
                break;
            case ID_IN_FONT:
                showFontPickerDialog("Шрифт входящих сообщений", false, KiwigramThemeConfig.getInMessageFont(), font -> {
                    KiwigramThemeConfig.setInMessageFont(font);
                    refresh();
                });
                break;
            case ID_OUT_FONT:
                showFontPickerDialog("Шрифт исходящих сообщений", true, KiwigramThemeConfig.getOutMessageFont(), font -> {
                    KiwigramThemeConfig.setOutMessageFont(font);
                    refresh();
                });
                break;
            case ID_SHADOW_TOGGLE:
                KiwigramThemeConfig.setMessageShadowEnabled(!KiwigramThemeConfig.isMessageShadowEnabled());
                refresh();
                break;
            case ID_SHADOW_STRENGTH:
                showSliderDialog(
                        "Сила теней сообщений",
                        10, 100, KiwigramThemeConfig.getMessageShadowStrength(), 45, "%",
                        val -> {
                            KiwigramThemeConfig.setMessageShadowStrength(val);
                            refresh();
                        }
                );
                break;
            case ID_BUBBLE_RADIUS:
                showSliderDialog(
                        "Скругление углов сообщений",
                        4, 28, KiwigramThemeConfig.getMessageBubbleRadiusDp(), 17, " dp",
                        val -> {
                            KiwigramThemeConfig.setMessageBubbleRadiusDp(val);
                            refresh();
                        }
                );
                break;
            case ID_OUT_BUBBLE:
                showColorPickerDialog("Фон исходящих сообщений", KiwigramThemeConfig.getOutBubbleColor(), color -> {
                    KiwigramThemeConfig.setOutBubbleColor(color);
                    refresh();
                });
                break;
            case ID_OUT_BUBBLE_GRADIENT:
                showColorPickerDialog("2-й цвет градиента исходящих", KiwigramThemeConfig.getOutBubbleGradientColor(), color -> {
                    KiwigramThemeConfig.setOutBubbleGradientColor(color);
                    refresh();
                });
                break;
            case ID_IN_BUBBLE:
                showColorPickerDialog("Фон входящих сообщений", KiwigramThemeConfig.getInBubbleColor(), color -> {
                    KiwigramThemeConfig.setInBubbleColor(color);
                    refresh();
                });
                break;
            case ID_OUT_TEXT:
                showColorPickerDialog("Текст исходящих сообщений", KiwigramThemeConfig.getOutTextColor(), color -> {
                    KiwigramThemeConfig.setOutTextColor(color);
                    refresh();
                });
                break;
            case ID_IN_TEXT:
                showColorPickerDialog("Текст входящих сообщений", KiwigramThemeConfig.getInTextColor(), color -> {
                    KiwigramThemeConfig.setInTextColor(color);
                    refresh();
                });
                break;
            case ID_HIDE_TAIL:
                KiwigramThemeConfig.setHideMessageTail(!KiwigramThemeConfig.isHideMessageTail());
                refresh();
                break;
            case ID_FLOATING_INPUT:
                KiwigramThemeConfig.setFloatingChatInput(!KiwigramThemeConfig.isFloatingChatInput());
                refresh();
                break;
            case ID_KIWI_SEND_LOGO:
                KiwigramThemeConfig.setKiwiSendButtonLogo(!KiwigramThemeConfig.isKiwiSendButtonLogo());
                refresh();
                break;
            case ID_HIDE_INPUT_GIFT:
                KiwigramThemeConfig.setHideInputGiftButton(!KiwigramThemeConfig.isHideInputGiftButton());
                refresh();
                break;
            case ID_HIDE_INPUT_BOT:
                KiwigramThemeConfig.setHideInputBotButton(!KiwigramThemeConfig.isHideInputBotButton());
                refresh();
                break;
            case ID_STICKER_SIZE:
                showSliderDialog(
                        "Размер стикеров",
                        50, 100, KiwigramThemeConfig.getStickerSizePercent(), 100, "%",
                        val -> {
                            KiwigramThemeConfig.setStickerSizePercent(val);
                            refresh();
                        }
                );
                break;
            case ID_HIDE_STICKER_TIME:
                KiwigramThemeConfig.setHideStickerTime(!KiwigramThemeConfig.isHideStickerTime());
                refresh();
                break;
            case ID_EXPORT_CONFIG:
                exportConfig();
                break;
            case ID_IMPORT_CONFIG:
                showImportConfigDialog();
                break;
        }
    }

    private interface IntCallback {
        void onSelected(int val);
    }

    private void showFontPickerDialog(String title, boolean isOut, int currentFont, IntCallback callback) {
        Context context = getParentActivity();
        if (context == null) return;

        android.widget.ScrollView scroll = new android.widget.ScrollView(context);
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(8), dp(16), dp(8));
        scroll.addView(root);

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(title);
        builder.setView(scroll);
        builder.setNeutralButton("Импортировать шрифт", (d, w) -> launchFontPicker(isOut));
        builder.setNegativeButton("Отмена", null);
        AlertDialog dialog = builder.create();

        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        int textColor = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);

        // Built-in fonts (0..5)
        for (int i = 0; i < KiwigramThemeConfig.MSG_FONT_CUSTOM; i++) {
            final int fontId = i;
            addFontRow(context, root, KiwigramThemeConfig.getMessageFontName(fontId),
                    KiwigramThemeConfig.getTypefaceForFont(fontId),
                    fontId == currentFont, accent, textColor, () -> {
                        callback.onSelected(fontId);
                        dialog.dismiss();
                    });
        }

        // Imported custom font if available
        if (KiwigramThemeConfig.hasCustomMessageFont(isOut)) {
            String customLabel = "Свой: " + KiwigramThemeConfig.getCustomMessageFontName(isOut);
            addFontRow(context, root, customLabel,
                    KiwigramThemeConfig.getCustomMessageTypeface(isOut),
                    currentFont == KiwigramThemeConfig.MSG_FONT_CUSTOM, accent, textColor, () -> {
                        callback.onSelected(KiwigramThemeConfig.MSG_FONT_CUSTOM);
                        dialog.dismiss();
                    });
        }

        // Prominent import button row at the bottom
        TextView importRow = new TextView(context);
        importRow.setText("+ Загрузить свой шрифт (.ttf / .otf)");
        importRow.setTypeface(AndroidUtilities.bold());
        importRow.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f);
        importRow.setTextColor(accent);
        importRow.setGravity(Gravity.CENTER);
        importRow.setPadding(dp(14), dp(12), dp(14), dp(12));
        GradientDrawable importBg = new GradientDrawable();
        importBg.setCornerRadius(dp(16));
        importBg.setColor(Theme.multAlpha(accent, 0.14f));
        importRow.setBackground(importBg);
        importRow.setOnClickListener(v -> {
            dialog.dismiss();
            launchFontPicker(isOut);
        });
        root.addView(importRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 8, 0, 4));

        showDialog(dialog);
    }

    private void addFontRow(Context context, LinearLayout root, String label, android.graphics.Typeface tf,
                            boolean selected, int accent, int textColor, Runnable onSelect) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(dp(14), dp(10), dp(14), dp(10));
        if (selected) {
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(16));
            bg.setColor(Theme.multAlpha(accent, 0.16f));
            row.setBackground(bg);
        }

        TextView nameTv = new TextView(context);
        nameTv.setText(label + (selected ? "  ✓" : ""));
        nameTv.setTypeface(tf);
        nameTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        nameTv.setTextColor(selected ? accent : textColor);
        row.addView(nameTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        TextView sampleTv = new TextView(context);
        sampleTv.setText("Пример сообщения Kiwigram 123");
        sampleTv.setTypeface(tf);
        sampleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        sampleTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        row.addView(sampleTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0));

        row.setOnClickListener(v -> onSelect.run());
        root.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 2));
    }

    private void launchFontPicker(boolean isOut) {
        try {
            android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(android.content.Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            intent.putExtra(android.content.Intent.EXTRA_MIME_TYPES, new String[]{
                    "font/ttf", "font/otf", "application/x-font-ttf", "application/x-font-otf",
                    "application/font-sfnt", "application/octet-stream", "*/*"
            });
            startActivityForResult(intent, isOut ? REQ_IMPORT_OUT_FONT : REQ_IMPORT_IN_FONT);
        } catch (Throwable e) {
            if (getParentActivity() != null) {
                android.widget.Toast.makeText(getParentActivity(), "Не удалось открыть выбор файла", android.widget.Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, android.content.Intent data) {
        super.onActivityResultFragment(requestCode, resultCode, data);
        if (resultCode != android.app.Activity.RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        if (requestCode == REQ_IMPORT_IN_FONT || requestCode == REQ_IMPORT_OUT_FONT) {
            boolean isOut = (requestCode == REQ_IMPORT_OUT_FONT);
            Context ctx = getParentActivity();
            if (ctx == null) return;
            String imported = KiwigramThemeConfig.importCustomMessageFont(ctx, data.getData(), isOut);
            if (imported != null) {
                refresh();
                android.widget.Toast.makeText(ctx, "Шрифт загружен: " + imported, android.widget.Toast.LENGTH_SHORT).show();
            } else {
                android.widget.Toast.makeText(ctx, "Выберите корректный файл шрифта (.ttf или .otf)", android.widget.Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void showSliderDialog(String title, int min, int max, int initial, int defaultVal, String suffix, IntCallback callback) {
        Context context = getParentActivity();
        if (context == null) return;

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(14), dp(20), dp(8));

        final int[] value = new int[]{Math.max(min, Math.min(max, initial))};

        TextView label = new TextView(context);
        label.setText(value[0] + suffix);
        label.setTypeface(AndroidUtilities.bold());
        label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        label.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        label.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(label, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        SeekBar sb = new SeekBar(context);
        sb.setMax(max - min);
        sb.setProgress(value[0] - min);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                value[0] = min + progress;
                label.setText(value[0] + suffix);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        root.addView(sb, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(context);
        b.setTitle(title);
        b.setView(root);
        b.setPositiveButton("Применить", (d, w) -> callback.onSelected(value[0]));
        b.setNeutralButton("Сброс", (d, w) -> callback.onSelected(defaultVal));
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    @Override
    public void onThemeColorsChanged() {
        super.onThemeColorsChanged();
        refresh();
    }

    private void refresh() {
        if (previewView != null) {
            previewView.refresh();
        }
        updateGoogleMessagesPickerCard();
        if (fragmentView != null) {
            fragmentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        }
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
            listView.invalidateItemDecorations();
        }
        if (actionBar != null) {
            actionBar.updateColors();
        }
    }

    /**
     * Builds the Google Messages-style chat theme & wallpaper picker card:
     * Row 1: Style pills (Градиент / Монотон / Сферы / Волны / Оригинал ТГ)
     * Row 2: Horizontal scrollable mini-chat theme tiles (По акценту + 10 curated palettes)
     */
    private FrameLayout buildGoogleMessagesPickerCard(Context context) {
        FrameLayout wrapper = new FrameLayout(context);
        wrapper.setPadding(dp(16), dp(6), dp(16), dp(6));

        LinearLayout card = new LinearLayout(context);
        card.setTag("gm_card");
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(14));
        wrapper.addView(card, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        // Style pills row
        android.widget.HorizontalScrollView styleScroll = new android.widget.HorizontalScrollView(context);
        styleScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout styleRow = new LinearLayout(context);
        styleRow.setTag("gm_style_row");
        styleRow.setOrientation(LinearLayout.HORIZONTAL);
        styleScroll.addView(styleRow, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));
        card.addView(styleScroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        // Google Messages theme preview tiles row
        android.widget.HorizontalScrollView tilesScroll = new android.widget.HorizontalScrollView(context);
        tilesScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout tilesRow = new LinearLayout(context);
        tilesRow.setTag("gm_tiles_row");
        tilesRow.setOrientation(LinearLayout.HORIZONTAL);
        tilesScroll.addView(tilesRow, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));
        card.addView(tilesScroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        updateGoogleMessagesPickerCard(wrapper);
        return wrapper;
    }

    private void updateGoogleMessagesPickerCard() {
        if (googleMessagesPickerCard != null) {
            updateGoogleMessagesPickerCard(googleMessagesPickerCard);
        }
    }

    private void updateGoogleMessagesPickerCard(FrameLayout wrapper) {
        Context context = wrapper.getContext();
        final boolean isDark = Theme.isCurrentThemeDark();
        final int surface = Theme.getColor(Theme.key_windowBackgroundWhite);
        final int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        final int textPrimary = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        final int textSecondary = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText);

        LinearLayout card = wrapper.findViewWithTag("gm_card");
        if (card != null) {
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(22));
            bg.setColor(surface);
            card.setBackground(bg);
        }

        LinearLayout styleRow = wrapper.findViewWithTag("gm_style_row");
        if (styleRow != null) {
            styleRow.removeAllViews();
            int curStyle = KiwigramThemeConfig.getChatWallpaperStyle();
            int[] styles = new int[]{
                    KiwigramThemeConfig.CHAT_WP_STYLE_GRADIENT,
                    KiwigramThemeConfig.CHAT_WP_STYLE_TOPO,
                    KiwigramThemeConfig.CHAT_WP_STYLE_MESH_GRAIN,
                    KiwigramThemeConfig.CHAT_WP_STYLE_DOT_GRID,
                    KiwigramThemeConfig.CHAT_WP_STYLE_SILK,
                    KiwigramThemeConfig.CHAT_WP_STYLE_M3_SHAPES,
                    KiwigramThemeConfig.CHAT_WP_STYLE_SOLID,
                    KiwigramThemeConfig.CHAT_WP_STYLE_ORBS,
                    KiwigramThemeConfig.CHAT_WP_STYLE_WAVES,
                    KiwigramThemeConfig.CHAT_WP_STYLE_ORIGINAL
            };
            for (int st : styles) {
                boolean sel = (st == curStyle);
                TextView chip = new TextView(context);
                chip.setText(KiwigramThemeConfig.getChatWallpaperStyleName(st));
                chip.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
                chip.setTypeface(AndroidUtilities.bold());
                chip.setPadding(dp(13), dp(7), dp(13), dp(7));
                GradientDrawable cbg = new GradientDrawable();
                cbg.setCornerRadius(dp(16));
                cbg.setColor(sel ? accent : androidx.core.graphics.ColorUtils.setAlphaComponent(textPrimary, isDark ? 24 : 14));
                chip.setBackground(cbg);
                chip.setTextColor(sel ? KiwigramThemeConfig.getOnAccentColor(accent) : textPrimary);
                chip.setOnClickListener(v -> {
                    KiwigramThemeConfig.setChatWallpaperStyle(st);
                    refresh();
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT);
                lp.rightMargin = dp(8);
                styleRow.addView(chip, lp);
            }
        }

        LinearLayout tilesRow = wrapper.findViewWithTag("gm_tiles_row");
        if (tilesRow != null) {
            tilesRow.removeAllViews();
            int curPreset = KiwigramThemeConfig.getChatWallpaperPreset();
            int total = 1 + KiwigramThemeConfig.GOOGLE_CHAT_PRESET_COLORS.length;
            for (int i = 0; i < total; i++) {
                final int presetIdx = i - 1; // -1 = Auto Accent, 0..9 = Google presets
                final boolean sel = (presetIdx == curPreset) && KiwigramThemeConfig.getChatWallpaperStyle() != KiwigramThemeConfig.CHAT_WP_STYLE_ORIGINAL;
                final int seed = presetIdx < 0 ? accent : KiwigramThemeConfig.GOOGLE_CHAT_PRESET_COLORS[presetIdx];
                final String labelText = presetIdx < 0 ? "Акцент" : KiwigramThemeConfig.GOOGLE_CHAT_PRESET_NAMES[presetIdx];

                LinearLayout col = new LinearLayout(context);
                col.setOrientation(LinearLayout.VERTICAL);
                col.setGravity(Gravity.CENTER_HORIZONTAL);
                col.setClickable(true);
                col.setOnClickListener(v -> {
                    KiwigramThemeConfig.setMaterialYouMessages(true);
                    KiwigramThemeConfig.setChatWallpaperPreset(presetIdx);
                    refresh();
                });

                // Mini Google Messages preview card
                View miniTile = new View(context) {
                    private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
                    private final android.graphics.RectF r = new android.graphics.RectF();

                    @Override
                    protected void onDraw(android.graphics.Canvas canvas) {
                        float w = getWidth();
                        float h = getHeight();
                        if (w <= 0 || h <= 0) return;

                        int bgBase = isDark ? 0xFF0E1218 : 0xFFF3F6FC;
                        int cTop = androidx.core.graphics.ColorUtils.blendARGB(bgBase, seed, isDark ? 0.28f : 0.25f);
                        int cBot = androidx.core.graphics.ColorUtils.blendARGB(bgBase, seed, isDark ? 0.14f : 0.14f);
                        p.setStyle(android.graphics.Paint.Style.FILL);
                        p.setShader(new android.graphics.LinearGradient(0, 0, w, h, cTop, cBot, android.graphics.Shader.TileMode.CLAMP));
                        r.set(dp(2), dp(2), w - dp(2), h - dp(2));
                        canvas.drawRoundRect(r, dp(16), dp(16), p);
                        p.setShader(null);

                        // Mini incoming bubble
                        p.setColor(isDark
                                ? androidx.core.graphics.ColorUtils.blendARGB(0xFF1A202B, seed, 0.26f)
                                : androidx.core.graphics.ColorUtils.blendARGB(0xFFFFFFFF, seed, 0.14f));
                        r.set(dp(10), dp(16), w * 0.66f, dp(32));
                        canvas.drawRoundRect(r, dp(8), dp(8), p);

                        // Mini outgoing accent bubble
                        int outC = isDark
                                ? androidx.core.graphics.ColorUtils.blendARGB(0xFF1A2230, seed, 0.78f)
                                : seed;
                        p.setColor(outC);
                        r.set(w * 0.30f, dp(38), w - dp(10), dp(54));
                        canvas.drawRoundRect(r, dp(8), dp(8), p);

                        // Mini 2nd incoming bubble
                        p.setColor(isDark
                                ? androidx.core.graphics.ColorUtils.blendARGB(0xFF1A202B, seed, 0.26f)
                                : androidx.core.graphics.ColorUtils.blendARGB(0xFFFFFFFF, seed, 0.14f));
                        r.set(dp(10), dp(60), w * 0.54f, dp(72));
                        canvas.drawRoundRect(r, dp(6), dp(6), p);

                        // Selection ring
                        p.setStyle(android.graphics.Paint.Style.STROKE);
                        if (sel) {
                            p.setColor(seed);
                            p.setStrokeWidth(dp(2.6f));
                            r.set(dp(1.5f), dp(1.5f), w - dp(1.5f), h - dp(1.5f));
                            canvas.drawRoundRect(r, dp(17), dp(17), p);
                        } else {
                            p.setColor(androidx.core.graphics.ColorUtils.setAlphaComponent(textPrimary, isDark ? 36 : 24));
                            p.setStrokeWidth(dp(1));
                            r.set(dp(2), dp(2), w - dp(2), h - dp(2));
                            canvas.drawRoundRect(r, dp(16), dp(16), p);
                        }
                    }
                };
                col.addView(miniTile, LayoutHelper.createLinear(68, 84, 0, 0, 0, 5));

                TextView lbl = new TextView(context);
                lbl.setText(labelText);
                lbl.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f);
                lbl.setTypeface(sel ? AndroidUtilities.bold() : android.graphics.Typeface.DEFAULT);
                lbl.setTextColor(sel ? accent : textSecondary);
                lbl.setSingleLine(true);
                lbl.setGravity(Gravity.CENTER);
                col.addView(lbl, LayoutHelper.createLinear(72, LayoutHelper.WRAP_CONTENT));

                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT);
                lp.rightMargin = dp(8);
                tilesRow.addView(col, lp);
            }
        }
    }

    private void exportConfig() {
        Context context = getParentActivity();
        if (context == null) return;
        String script = KiwigramThemeConfig.exportAsKiwiScript();
        try {
            java.io.File outFile = new java.io.File(context.getCacheDir(), "kiwigram_config.kiwi");
            java.io.FileOutputStream fos = new java.io.FileOutputStream(outFile);
            fos.write(script.getBytes("UTF-8"));
            fos.close();

            android.net.Uri uri = androidx.core.content.FileProvider.getUriForFile(
                    context,
                    context.getPackageName() + ".provider",
                    outFile
            );
            android.content.Intent share = new android.content.Intent(android.content.Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(android.content.Intent.EXTRA_STREAM, uri);
            share.putExtra(android.content.Intent.EXTRA_TEXT, script);
            share.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
            context.startActivity(android.content.Intent.createChooser(share, "Сохранить / отправить конфиг .kiwi"));
        } catch (Exception e) {
            android.content.Intent share = new android.content.Intent(android.content.Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(android.content.Intent.EXTRA_TEXT, script);
            context.startActivity(android.content.Intent.createChooser(share, "Отправить конфиг .kiwi"));
        }
    }

    private void showImportConfigDialog() {
        Context context = getParentActivity();
        if (context == null) return;
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(10), dp(18), dp(6));

        EditText editor = new EditText(context);
        editor.setHint("Вставьте сюда текст конфига .kiwi...");
        editor.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        editor.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        editor.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        editor.setMinLines(6);
        editor.setMaxLines(12);
        root.addView(editor, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(context);
        b.setTitle("Загрузить конфиг (.kiwi)");
        b.setView(root);
        b.setPositiveButton("Применить", (d, w) -> {
            String src = editor.getText().toString();
            org.telegram.messenger.KiwigramPluginEngine.KiwiPlugin p =
                    org.telegram.messenger.KiwigramPluginEngine.parseMetadata(src);
            org.telegram.messenger.KiwigramPluginEngine.applyPlugin(context, p);
            refresh();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private interface ColorCallback {
        void onSelected(Integer color);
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

        final int origColor = initialColor | 0xFF000000;
        final boolean[] committed = new boolean[]{false};
        final boolean[] touched = new boolean[]{false};
        final long[] lastLiveApplyMs = new long[]{0L};

        Runnable syncPreviewAndHex = () -> {
            currentColor[0] = Color.rgb(rBar.getProgress(), gBar.getProgress(), bBar.getProgress());
            previewBg.setColor(currentColor[0]);
            if (!updating[0]) {
                updating[0] = true;
                hexInput.setText(KiwigramThemeConfig.toHex(currentColor[0]));
                hexInput.setSelection(hexInput.getText().length());
                updating[0] = false;
            }
            long now = android.os.SystemClock.uptimeMillis();
            if (now - lastLiveApplyMs[0] >= 45L) {
                lastLiveApplyMs[0] = now;
                touched[0] = true;
                callback.onSelected(currentColor[0]);
            }
        };

        SeekBar.OnSeekBarChangeListener listener = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) syncPreviewAndHex.run();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                touched[0] = true;
                callback.onSelected(currentColor[0]);
            }
        };
        rBar.setOnSeekBarChangeListener(listener);
        gBar.setOnSeekBarChangeListener(listener);
        bBar.setOnSeekBarChangeListener(listener);

        hexInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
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
                        touched[0] = true;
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
                    touched[0] = true;
                    callback.onSelected(preset);
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(34), dp(34));
                lp.setMargins(dp(4), dp(6), dp(4), dp(2));
                row.addView(dot, lp);
            }
            root.addView(row, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));
        }

        Runnable revertOriginal = () -> {
            if (!committed[0] && touched[0]) {
                callback.onSelected(origColor);
            }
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
}
