package org.telegram.ui.Components;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.KiwigramLyricsManager;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;

import java.util.ArrayList;

/**
 * Apple Music / Pixel M3 Expressive synced lyrics view for the full-screen Kiwigram player.
 * Supports synchronized auto-scrolling, tap-to-seek on any synced line, manual query search and copy.
 */
public class KiwigramLyricsView extends FrameLayout {

    public interface SeekCallback {
        void onSeekToMs(long timeMs);
    }

    private final ScrollView scrollView;
    private final LinearLayout linesContainer;
    private final LinearLayout topActionsRow;
    private final TextView searchBtn;
    private final TextView copyBtn;
    private final ProgressBar loadingBar;
    private final LinearLayout emptyBox;
    private final TextView emptyTitle;
    private final TextView emptyActionBtn;

    private final ArrayList<TextView> lineViews = new ArrayList<>();
    private KiwigramLyricsManager.LyricsResult currentResult;
    private int activeLineIndex = -1;
    private long lastUserScrollMs = 0L;
    private int requestSeq = 0;

    private String lastArtist = "";
    private String lastTitle = "";
    private int lastDurationSec = 0;
    private int accentColor = 0xFF67C23A;
    private int textColor = 0xFFF4F7F5;
    private int containerColor = 0x33FFFFFF;
    private SeekCallback seekCallback;

    public KiwigramLyricsView(Context context) {
        super(context);

        scrollView = new ScrollView(context) {
            @Override
            public boolean onTouchEvent(MotionEvent ev) {
                if (ev.getAction() == MotionEvent.ACTION_MOVE || ev.getAction() == MotionEvent.ACTION_DOWN) {
                    lastUserScrollMs = SystemClock.uptimeMillis();
                }
                return super.onTouchEvent(ev);
            }
        };
        scrollView.setVerticalScrollBarEnabled(false);
        scrollView.setVerticalFadingEdgeEnabled(true);
        scrollView.setFadingEdgeLength(dp(34));
        scrollView.setOverScrollMode(OVER_SCROLL_ALWAYS);

        linesContainer = new LinearLayout(context);
        linesContainer.setOrientation(LinearLayout.VERTICAL);
        linesContainer.setPadding(dp(24), dp(46), dp(24), dp(72));
        scrollView.addView(linesContainer, new ScrollView.LayoutParams(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        addView(scrollView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        topActionsRow = new LinearLayout(context);
        topActionsRow.setOrientation(LinearLayout.HORIZONTAL);
        topActionsRow.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);

        copyBtn = createActionChip(context, "Копировать");
        copyBtn.setVisibility(GONE);
        copyBtn.setOnClickListener(v -> copyCurrentLyrics());
        topActionsRow.addView(copyBtn, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, 30, 0, 0, 8, 0));

        searchBtn = createActionChip(context, "Найти вручную");
        searchBtn.setOnClickListener(v -> showManualSearchDialog());
        topActionsRow.addView(searchBtn, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, 30));
        addView(topActionsRow, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP | Gravity.RIGHT, 20, 6, 20, 0));

        loadingBar = new ProgressBar(context);
        loadingBar.setIndeterminate(true);
        loadingBar.setVisibility(GONE);
        addView(loadingBar, LayoutHelper.createFrame(36, 36, Gravity.CENTER));

        emptyBox = new LinearLayout(context);
        emptyBox.setOrientation(LinearLayout.VERTICAL);
        emptyBox.setGravity(Gravity.CENTER);
        emptyBox.setPadding(dp(28), dp(16), dp(28), dp(16));
        emptyBox.setVisibility(GONE);

        emptyTitle = new TextView(context);
        emptyTitle.setText("Текст для этого трека не найден");
        emptyTitle.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16.5f);
        emptyTitle.setTypeface(AndroidUtilities.bold());
        emptyTitle.setGravity(Gravity.CENTER);
        emptyBox.addView(emptyTitle, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 14));

        emptyActionBtn = new TextView(context);
        emptyActionBtn.setText("Ввести название вручную");
        emptyActionBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
        emptyActionBtn.setTypeface(AndroidUtilities.bold());
        emptyActionBtn.setGravity(Gravity.CENTER);
        emptyActionBtn.setPadding(dp(18), dp(10), dp(18), dp(10));
        emptyActionBtn.setOnClickListener(v -> showManualSearchDialog());
        emptyBox.addView(emptyActionBtn, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));
        addView(emptyBox, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER));

        updateThemeColors(accentColor, textColor, containerColor);
    }

    private TextView createActionChip(Context context, String label) {
        TextView tv = new TextView(context);
        tv.setText(label);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
        tv.setTypeface(AndroidUtilities.bold());
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(12), 0, dp(12), 0);
        return tv;
    }

    public void setSeekCallback(SeekCallback callback) {
        this.seekCallback = callback;
    }

    public void updateThemeColors(int accent, int primaryText, int chipBg) {
        this.accentColor = accent;
        this.textColor = primaryText;
        this.containerColor = chipBg;

        GradientDrawable chipDrawable1 = new GradientDrawable();
        chipDrawable1.setCornerRadius(dp(15));
        chipDrawable1.setColor(ColorUtils.setAlphaComponent(chipBg, 210));
        searchBtn.setBackground(chipDrawable1);
        searchBtn.setTextColor(primaryText);

        GradientDrawable chipDrawable2 = new GradientDrawable();
        chipDrawable2.setCornerRadius(dp(15));
        chipDrawable2.setColor(ColorUtils.setAlphaComponent(chipBg, 210));
        copyBtn.setBackground(chipDrawable2);
        copyBtn.setTextColor(primaryText);

        GradientDrawable emptyBtnBg = new GradientDrawable();
        emptyBtnBg.setCornerRadius(dp(20));
        emptyBtnBg.setColor(accent);
        emptyActionBtn.setBackground(emptyBtnBg);
        emptyActionBtn.setTextColor(org.telegram.ui.ActionBar.KiwigramThemeConfig.getOnAccentColor(accent));
        emptyTitle.setTextColor(ColorUtils.setAlphaComponent(primaryText, 210));

        if (loadingBar.getIndeterminateDrawable() != null) {
            loadingBar.getIndeterminateDrawable().setTint(accent);
        }
        refreshLineStyles();
    }

    public void loadForTrack(String artist, String title, int durationSec, boolean forceRefresh) {
        String a = artist != null ? artist.trim() : "";
        String t = title != null ? title.trim() : "";
        if (!forceRefresh && a.equals(lastArtist) && t.equals(lastTitle) && currentResult != null) {
            return;
        }
        lastArtist = a;
        lastTitle = t;
        lastDurationSec = durationSec;
        currentResult = null;
        activeLineIndex = -1;
        linesContainer.removeAllViews();
        lineViews.clear();
        copyBtn.setVisibility(GONE);
        emptyBox.setVisibility(GONE);
        loadingBar.setVisibility(VISIBLE);

        final int seq = ++requestSeq;
        KiwigramLyricsManager.fetchLyrics(a, t, durationSec, forceRefresh, result -> {
            if (seq != requestSeq) return;
            loadingBar.setVisibility(GONE);
            bindResult(result);
        });
    }

    private void bindResult(KiwigramLyricsManager.LyricsResult result) {
        currentResult = result;
        linesContainer.removeAllViews();
        lineViews.clear();
        activeLineIndex = -1;

        if (result == null || result.notFound || result.lines.isEmpty()) {
            copyBtn.setVisibility(GONE);
            emptyBox.setVisibility(VISIBLE);
            return;
        }
        emptyBox.setVisibility(GONE);
        copyBtn.setVisibility(VISIBLE);

        Context ctx = getContext();
        for (int i = 0; i < result.lines.size(); i++) {
            final KiwigramLyricsManager.LyricLine line = result.lines.get(i);
            TextView tv = new TextView(ctx);
            tv.setText(line.text);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, result.synced ? 22f : 18.5f);
            tv.setTypeface(AndroidUtilities.bold());
            tv.setLineSpacing(dp(4), 1.0f);
            tv.setPadding(0, dp(9), 0, dp(9));
            tv.setPivotX(0f);
            if (result.synced && line.timeMs >= 0) {
                tv.setOnClickListener(v -> {
                    lastUserScrollMs = 0L;
                    if (seekCallback != null) {
                        seekCallback.onSeekToMs(line.timeMs);
                    }
                });
            }
            linesContainer.addView(tv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            lineViews.add(tv);
        }
        refreshLineStyles();
        scrollView.scrollTo(0, 0);
    }

    public void updatePositionMs(long positionMs) {
        if (currentResult == null || !currentResult.synced || currentResult.lines.isEmpty()) {
            return;
        }
        // Small lookahead (220ms) makes karaoke highlighting feel snappy and musical
        long target = positionMs + 220L;
        int found = -1;
        for (int i = 0; i < currentResult.lines.size(); i++) {
            if (currentResult.lines.get(i).timeMs <= target) {
                found = i;
            } else {
                break;
            }
        }
        if (found != activeLineIndex) {
            int prev = activeLineIndex;
            activeLineIndex = found;
            updateSingleLineStyle(prev, false, true);
            updateSingleLineStyle(activeLineIndex, true, true);
            if (activeLineIndex >= 0 && activeLineIndex < lineViews.size()) {
                long now = SystemClock.uptimeMillis();
                if (now - lastUserScrollMs > 3400L) {
                    TextView activeTv = lineViews.get(activeLineIndex);
                    int targetY = Math.max(0, activeTv.getTop() - (scrollView.getHeight() / 3));
                    scrollView.smoothScrollTo(0, targetY);
                }
            }
        }
    }

    private void refreshLineStyles() {
        boolean synced = currentResult != null && currentResult.synced;
        for (int i = 0; i < lineViews.size(); i++) {
            updateSingleLineStyle(i, synced && i == activeLineIndex, false);
        }
    }

    private void updateSingleLineStyle(int idx, boolean active, boolean animated) {
        if (idx < 0 || idx >= lineViews.size()) return;
        TextView tv = lineViews.get(idx);
        boolean synced = currentResult != null && currentResult.synced;
        float targetAlpha = !synced ? 0.90f : (active ? 1.0f : 0.36f);
        float targetScale = (synced && active) ? 1.035f : 1.0f;
        tv.setTextColor(active ? textColor : ColorUtils.setAlphaComponent(textColor, 235));
        if (animated) {
            tv.animate().alpha(targetAlpha).scaleX(targetScale).scaleY(targetScale).setDuration(200).start();
        } else {
            tv.animate().cancel();
            tv.setAlpha(targetAlpha);
            tv.setScaleX(targetScale);
            tv.setScaleY(targetScale);
        }
    }

    private void copyCurrentLyrics() {
        if (currentResult == null) return;
        String text = currentResult.getFullCopyableText();
        if (TextUtils.isEmpty(text)) return;
        try {
            ClipboardManager cm = (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("Lyrics", text));
                Toast.makeText(getContext(), "Текст скопирован", Toast.LENGTH_SHORT).show();
            }
        } catch (Throwable ignored) {}
    }

    private void showManualSearchDialog() {
        Context ctx = getContext();
        if (ctx == null) return;
        String[] pair = KiwigramLyricsManager.normalizeArtistAndTitle(lastArtist, lastTitle);

        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(12), dp(20), dp(6));

        EditText artistEt = new EditText(ctx);
        artistEt.setHint("Исполнитель");
        artistEt.setText(pair[0]);
        artistEt.setSingleLine(true);
        artistEt.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
        artistEt.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        artistEt.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        box.addView(artistEt, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

        EditText titleEt = new EditText(ctx);
        titleEt.setHint("Название трека");
        titleEt.setText(pair[1]);
        titleEt.setSingleLine(true);
        titleEt.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
        titleEt.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        titleEt.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        box.addView(titleEt, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Поиск текста песни");
        b.setView(box);
        b.setPositiveButton("Найти", (d, w) -> loadForTrack(
                artistEt.getText().toString(),
                titleEt.getText().toString(),
                lastDurationSec,
                true
        ));
        b.setNegativeButton("Отмена", null);
        b.show();
    }
}
