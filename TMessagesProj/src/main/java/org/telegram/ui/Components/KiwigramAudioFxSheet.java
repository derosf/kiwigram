package org.telegram.ui.Components;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.KiwigramAudioFxEngine;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;

import java.util.Locale;

/**
 * Material 3 Expressive Audio FX sheet for the Kiwigram player:
 * - Vibe modes (Normal, Slowed + Reverb, Soft Slowed, Nightcore, Concert Hall)
 * - Bass Boost slider (0..100%)
 * - 5-Band Equalizer with presets + live sliders
 */
public class KiwigramAudioFxSheet extends BottomSheet {

    private final int accent;
    private final int onAccent;
    private final int primaryText;
    private final int secondaryText;
    private final int chipInactiveBg;
    private final Runnable onChanged;

    private final TextView[] vibeChips = new TextView[KiwigramAudioFxEngine.VIBE_COUNT];
    private final TextView[] eqPresetChips = new TextView[KiwigramAudioFxEngine.EQ_PRESET_NAMES.length];
    private final SeekBar[] bandBars = new SeekBar[5];
    private final TextView[] bandDbLabels = new TextView[5];
    private SeekBar bassBar;
    private TextView bassLabel;
    private Switch eqSwitch;
    private boolean updatingUi = false;

    public KiwigramAudioFxSheet(Context context, int seedAccent, Theme.ResourcesProvider resourcesProvider, Runnable onChanged) {
        super(context, false, resourcesProvider);
        this.onChanged = onChanged;
        boolean dark = Theme.isCurrentThemeDark();
        this.accent = (seedAccent != 0 ? seedAccent : Theme.getColor(Theme.key_featuredStickers_addButton)) | 0xFF000000;
        this.onAccent = KiwigramThemeConfig.getOnAccentColor(this.accent);
        this.primaryText = dark ? 0xFFF4F7F5 : 0xFF141816;
        this.secondaryText = dark ? 0xFFAAB4AE : 0xFF5A645E;
        this.chipInactiveBg = ColorUtils.setAlphaComponent(primaryText, dark ? 26 : 16);

        int sheetBg = dark
                ? ColorUtils.blendARGB(0xFF131816, this.accent, 0.16f)
                : ColorUtils.blendARGB(0xFFF7F9FC, this.accent, 0.08f);
        setBackgroundColor(sheetBg);
        fixNavigationBar(sheetBg);

        ScrollView scroll = new ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(12), dp(20), dp(20));

        // Drag handle
        View handle = new View(context);
        GradientDrawable handleBg = new GradientDrawable();
        handleBg.setCornerRadius(dp(3));
        handleBg.setColor(ColorUtils.setAlphaComponent(primaryText, 55));
        handle.setBackground(handleBg);
        root.addView(handle, LayoutHelper.createLinear(38, 4, Gravity.CENTER_HORIZONTAL, 0, 0, 0, 14));

        // Header row: Title + Reset pill
        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView titleTv = new TextView(context);
        titleTv.setText("Звук и эффекты");
        titleTv.setTypeface(AndroidUtilities.bold());
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20f);
        titleTv.setTextColor(primaryText);
        header.addView(titleTv, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));

        TextView resetBtn = new TextView(context);
        resetBtn.setText("Сбросить");
        resetBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f);
        resetBtn.setTypeface(AndroidUtilities.bold());
        resetBtn.setTextColor(this.accent);
        resetBtn.setPadding(dp(12), dp(6), dp(12), dp(6));
        GradientDrawable resetBg = new GradientDrawable();
        resetBg.setCornerRadius(dp(14));
        resetBg.setColor(ColorUtils.setAlphaComponent(this.accent, dark ? 44 : 26));
        resetBtn.setBackground(resetBg);
        resetBtn.setOnClickListener(v -> {
            KiwigramAudioFxEngine.resetAll();
            syncFromEngine();
            notifyChanged();
        });
        header.addView(resetBtn, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));
        root.addView(header, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 16));

        // Section 1: Vibe presets
        root.addView(makeSectionTitle(context, "Атмосфера (Slowed / Nightcore / Зал)"),
                LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        HorizontalScrollView vibeScroll = new HorizontalScrollView(context);
        vibeScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout vibeRow = new LinearLayout(context);
        vibeRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < KiwigramAudioFxEngine.VIBE_COUNT; i++) {
            final int mode = i;
            TextView chip = makeChip(context, KiwigramAudioFxEngine.VIBE_NAMES[i]);
            chip.setOnClickListener(v -> {
                KiwigramAudioFxEngine.setVibeMode(mode);
                syncFromEngine();
                notifyChanged();
            });
            vibeChips[i] = chip;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT);
            lp.rightMargin = dp(8);
            vibeRow.addView(chip, lp);
        }
        vibeScroll.addView(vibeRow);
        root.addView(vibeScroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 18));

        // Section 2: Bass Boost
        LinearLayout bassHeader = new LinearLayout(context);
        bassHeader.setOrientation(LinearLayout.HORIZONTAL);
        bassHeader.setGravity(Gravity.CENTER_VERTICAL);
        bassHeader.addView(makeSectionTitle(context, "Bass Boost"),
                LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
        bassLabel = new TextView(context);
        bassLabel.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
        bassLabel.setTypeface(AndroidUtilities.bold());
        bassLabel.setTextColor(this.accent);
        bassHeader.addView(bassLabel, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));
        root.addView(bassHeader, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 4));

        bassBar = new SeekBar(context);
        bassBar.setMax(100);
        bassBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean fromUser) {
                bassLabel.setText(p + "%");
                if (fromUser && !updatingUi) {
                    KiwigramAudioFxEngine.setBassBoost(p);
                    notifyChanged();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
        root.addView(bassBar, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 18));

        // Section 3: 5-Band Equalizer
        LinearLayout eqHeader = new LinearLayout(context);
        eqHeader.setOrientation(LinearLayout.HORIZONTAL);
        eqHeader.setGravity(Gravity.CENTER_VERTICAL);
        eqHeader.addView(makeSectionTitle(context, "5-полосный эквалайзер"),
                LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));

        eqSwitch = new Switch(context);
        eqSwitch.setOnCheckedChangeListener((btn, checked) -> {
            if (!updatingUi) {
                KiwigramAudioFxEngine.setEqEnabled(checked);
                syncFromEngine();
                notifyChanged();
            }
        });
        eqHeader.addView(eqSwitch, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));
        root.addView(eqHeader, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

        HorizontalScrollView eqScroll = new HorizontalScrollView(context);
        eqScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout eqPresetRow = new LinearLayout(context);
        eqPresetRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < KiwigramAudioFxEngine.EQ_PRESET_NAMES.length; i++) {
            final int pIdx = i;
            TextView chip = makeChip(context, KiwigramAudioFxEngine.EQ_PRESET_NAMES[i]);
            chip.setOnClickListener(v -> {
                KiwigramAudioFxEngine.setEqPreset(pIdx);
                syncFromEngine();
                notifyChanged();
            });
            eqPresetChips[i] = chip;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT);
            lp.rightMargin = dp(8);
            eqPresetRow.addView(chip, lp);
        }
        eqScroll.addView(eqPresetRow);
        root.addView(eqScroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        // 5 EQ band rows
        for (int i = 0; i < 5; i++) {
            final int bandIdx = i;
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);

            TextView freqTv = new TextView(context);
            freqTv.setText(KiwigramAudioFxEngine.BAND_LABELS[i]);
            freqTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
            freqTv.setTextColor(secondaryText);
            row.addView(freqTv, LayoutHelper.createLinear(54, LayoutHelper.WRAP_CONTENT));

            SeekBar sb = new SeekBar(context);
            sb.setMax(200); // 0..200 -> -100..+100
            sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar seekBar, int p, boolean fromUser) {
                    int val = p - 100;
                    bandDbLabels[bandIdx].setText(formatDb(val));
                    if (fromUser && !updatingUi) {
                        KiwigramAudioFxEngine.setBandValue(bandIdx, val);
                        syncPresetHighlightOnly();
                        notifyChanged();
                    }
                }
                @Override public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override public void onStopTrackingTouch(SeekBar seekBar) {}
            });
            bandBars[i] = sb;
            row.addView(sb, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));

            TextView dbTv = new TextView(context);
            dbTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
            dbTv.setTextColor(primaryText);
            dbTv.setGravity(Gravity.END);
            bandDbLabels[i] = dbTv;
            row.addView(dbTv, LayoutHelper.createLinear(44, LayoutHelper.WRAP_CONTENT));

            root.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 2));
        }

        scroll.addView(root, new ScrollView.LayoutParams(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        setCustomView(scroll);
        syncFromEngine();
    }

    private TextView makeSectionTitle(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
        tv.setTypeface(AndroidUtilities.bold());
        tv.setTextColor(secondaryText);
        return tv;
    }

    private TextView makeChip(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(14), dp(8), dp(14), dp(8));
        return tv;
    }

    private void styleChip(TextView chip, boolean active) {
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(18));
        gd.setColor(active ? accent : chipInactiveBg);
        chip.setBackground(gd);
        chip.setTextColor(active ? onAccent : primaryText);
        chip.setTypeface(active ? AndroidUtilities.bold() : null);
    }

    private static String formatDb(int norm) {
        int db = Math.round(norm * 0.12f);
        return db > 0 ? ("+" + db + " дБ") : (db + " дБ");
    }

    private void syncFromEngine() {
        updatingUi = true;
        int curVibe = KiwigramAudioFxEngine.getVibeMode();
        for (int i = 0; i < vibeChips.length; i++) {
            styleChip(vibeChips[i], i == curVibe);
        }
        int bass = KiwigramAudioFxEngine.getBassBoost();
        bassBar.setProgress(bass);
        bassLabel.setText(bass + "%");

        boolean eqOn = KiwigramAudioFxEngine.isEqEnabled();
        eqSwitch.setChecked(eqOn);
        syncPresetHighlightOnly();
        for (int i = 0; i < 5; i++) {
            int val = KiwigramAudioFxEngine.getBandValue(i);
            bandBars[i].setProgress(val + 100);
            bandBars[i].setAlpha(eqOn ? 1f : 0.45f);
            bandDbLabels[i].setText(formatDb(val));
            bandDbLabels[i].setAlpha(eqOn ? 1f : 0.45f);
        }
        updatingUi = false;
    }

    private void syncPresetHighlightOnly() {
        boolean eqOn = KiwigramAudioFxEngine.isEqEnabled();
        int preset = KiwigramAudioFxEngine.getEqPreset();
        for (int i = 0; i < eqPresetChips.length; i++) {
            styleChip(eqPresetChips[i], eqOn && i == preset);
        }
        if (eqSwitch != null && eqSwitch.isChecked() != eqOn) {
            boolean prev = updatingUi;
            updatingUi = true;
            eqSwitch.setChecked(eqOn);
            for (int i = 0; i < 5; i++) {
                bandBars[i].setAlpha(eqOn ? 1f : 0.45f);
                bandDbLabels[i].setAlpha(eqOn ? 1f : 0.45f);
            }
            updatingUi = prev;
        }
    }

    private void notifyChanged() {
        if (onChanged != null) onChanged.run();
    }
}
