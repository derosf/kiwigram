package org.telegram.ui.Components;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.text.Editable;
import android.text.Layout;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.TextWatcher;
import android.text.style.CharacterStyle;
import android.text.style.ReplacementSpan;
import android.text.style.UpdateAppearance;
import android.widget.EditText;

import org.telegram.messenger.ApplicationLoader;

import java.util.ArrayList;

/**
 * Анимация набора текста: буквы плавно появляются, стёртые улетают, курсор скользит.
 * Сам текст не меняется: на время анимации буква скрывается своим span'ом
 * (он не попадает ни в сообщение, ни в буфер обмена) и рисуется поверх поля.
 */
public class KiwigramTypingAnim implements TextWatcher {

    public static final String ENABLED = "enabled", BLUR = "blur", SLIDE = "slide", SCALE = "scale",
            ROTATE = "rotate", GHOST = "ghost", CURSOR = "cursor", SPEED = "speed", CURVE = "curve";
    public static final String[] SPEEDS = {"Быстро", "Плавно", "Медленно"};
    public static final String[] CURVES = {"Мягкая", "Пружина", "Резкая", "Выскок"};
    private static final long[] DURATIONS = {180, 320, 520};
    private static final float[] CURSOR_TAU = {35, 65, 110};

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("kiwigram_typing_anim", Context.MODE_PRIVATE);
    }

    public static boolean is(String key) {
        boolean fallback = !ENABLED.equals(key) && !ROTATE.equals(key);
        return prefs().getBoolean(key, fallback);
    }

    public static void toggle(String key) { prefs().edit().putBoolean(key, !is(key)).apply(); }
    public static int speed() { return Math.max(0, Math.min(2, prefs().getInt(SPEED, 1))); }
    public static int curve() { return Math.max(0, Math.min(3, prefs().getInt(CURVE, 1))); }
    public static void setNumber(String key, int value) { prefs().edit().putInt(key, value).apply(); }
    public static void reset() { prefs().edit().clear().apply(); }

    public static boolean smoothCursor() { return is(ENABLED) && is(CURSOR); }
    public static float cursorTau() { return CURSOR_TAU[speed()]; }

    private static class HideSpan extends CharacterStyle implements UpdateAppearance {
        final long start = SystemClock.uptimeMillis();
        boolean removalPosted = false;

        @Override
        public void updateDrawState(TextPaint paint) {
            // Preserve the real text RGB and zero ONLY alpha so hardware Skia never blends with black (#000000)
            paint.setColor(paint.getColor() & 0x00FFFFFF);
        }
    }

    private static class Ghost {
        String text;
        float x, y;
        long start = SystemClock.uptimeMillis();
    }

    private final EditText view;
    private final ArrayList<HideSpan> letters = new ArrayList<>();
    private final ArrayList<Ghost> ghosts = new ArrayList<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int insertStart, insertEnd;

    public KiwigramTypingAnim(EditText view) {
        this.view = view;
    }

    @Override
    public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        Layout layout = view.getLayout();
        int removed = count - after;
        if (removed <= 0 || removed > 16 || layout == null || !view.isFocused() || !is(ENABLED) || !is(GHOST)) return;
        int from = start + after;
        if (from + removed > layout.getText().length() || layout.isRtlCharAt(from)) return;
        if (s instanceof Spanned && ((Spanned) s).getSpans(from, from + removed, ReplacementSpan.class).length > 0) return;
        Ghost ghost = new Ghost();
        ghost.text = s.subSequence(from, from + removed).toString().replace('\n', ' ');
        ghost.x = layout.getPrimaryHorizontal(from);
        ghost.y = layout.getLineBaseline(layout.getLineForOffset(from));
        ghosts.add(ghost);
        if (ghosts.size() > 24) ghosts.remove(0);
        view.postInvalidateOnAnimation();
    }

    @Override
    public void onTextChanged(CharSequence s, int start, int before, int count) {
        // только то, что набрано: вставку и подстановку черновика не трогаем
        int added = count - before;
        insertStart = added > 0 && added <= 2 && view.isFocused() ? start + before : 0;
        insertEnd = added > 0 && added <= 2 && view.isFocused() ? start + count : 0;
    }

    @Override
    public void afterTextChanged(Editable text) {
        int from = insertStart, to = Math.min(insertEnd, text.length());
        insertStart = insertEnd = 0;
        if (from >= to || !is(ENABLED) || text.getSpans(from, to, ReplacementSpan.class).length > 0) return;
        for (int i = from; i < to; ) {
            int next = i + Character.charCount(Character.codePointAt(text, i));
            // эмодзи и пробелы не анимируем
            if (next - i == 1 && !Character.isWhitespace(text.charAt(i)) && !Character.isSurrogate(text.charAt(i))) {
                HideSpan span = new HideSpan();
                letters.add(span);
                text.setSpan(span, i, next, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            i = next;
        }
    }

    private static float ease(float t) {
        float left = 1f - t;
        switch (curve()) {
            case 1: {
                float u = t - 1f;
                return 1f + 3.2f * u * u * u + 2.2f * u * u;
            }
            case 2:
                return 1f - left * left * left * left * left;
            case 3:
                return 1f - (float) (Math.exp(-5.2 * t) * Math.cos(Math.PI * 2.7 * t));
            default:
                return 1f - left * left * left;
        }
    }

    /** Вызывается из onDraw поля после отрисовки самого текста. */
    public void draw(Canvas canvas) {
        Editable text = view.getText();
        Layout layout = view.getLayout();
        if ((letters.isEmpty() && ghosts.isEmpty()) || layout == null || text == null) return;
        long now = SystemClock.uptimeMillis();
        long duration = DURATIONS[speed()];
        boolean blur = is(BLUR), slide = is(SLIDE), scale = is(SCALE), rotate = is(ROTATE);
        float size = view.getTextSize();

        paint.reset();
        paint.set(view.getPaint());
        paint.setShader(null);
        paint.setMaskFilter(null);
        paint.clearShadowLayer();
        final int baseColor = view.getCurrentTextColor();
        final int baseRgb = baseColor & 0x00FFFFFF;
        final int baseAlpha = (baseColor >>> 24) & 0xFF;
        paint.setColor(baseColor);

        boolean needsNextFrame = false;

        canvas.save();
        canvas.translate(view.getCompoundPaddingLeft(), view.getTotalPaddingTop());
        for (int i = letters.size() - 1; i >= 0; i--) {
            final HideSpan span = letters.get(i);
            int at = text.getSpanStart(span);
            if (at < 0 || text.getSpanEnd(span) <= at || at >= layout.getText().length() || layout.isRtlCharAt(at)) {
                letters.remove(i);
                if (!span.removalPosted) {
                    span.removalPosted = true;
                    view.post(() -> {
                        Editable cur = view.getText();
                        if (cur != null) cur.removeSpan(span);
                    });
                }
                continue;
            }
            float rawT = (now - span.start) / (float) duration;
            float t = Math.max(0f, Math.min(1f, rawT));
            if (rawT >= 1f) {
                // Draw this final frame cleanly at t=1f so the letter NEVER blinks or flashes,
                // and defer span removal until after onDraw() finishes so DynamicLayout stays intact!
                if (!span.removalPosted) {
                    span.removalPosted = true;
                    view.post(() -> {
                        letters.remove(span);
                        Editable cur = view.getText();
                        if (cur != null) cur.removeSpan(span);
                        view.invalidate();
                    });
                }
            } else {
                needsNextFrame = true;
            }

            float e = ease(t);
            String letter = String.valueOf(text.charAt(at));
            float width = paint.measureText(letter);
            int curAlpha = (int) (baseAlpha * Math.min(1f, t * 3f));
            paint.setColor(baseRgb | (curAlpha << 24));
            if (blur && t < 0.55f) {
                float blurFrac = 1f - (t / 0.55f);
                float haloRadius = Math.max(0.5f, size * 0.14f * blurFrac);
                int haloAlpha = (int) (curAlpha * 0.45f * blurFrac);
                paint.setShadowLayer(haloRadius, 0f, 0f, baseRgb | (haloAlpha << 24));
            } else {
                paint.clearShadowLayer();
            }

            canvas.save();
            canvas.translate(layout.getPrimaryHorizontal(at) + width / 2f, layout.getLineBaseline(layout.getLineForOffset(at)));
            if (slide) canvas.translate(0, size * 0.65f * (1f - e));
            if (scale) {
                float s = Math.max(0.15f, 0.25f + 0.75f * e);
                canvas.scale(s, s);
            }
            if (rotate) canvas.rotate((at % 2 == 0 ? 16f : -16f) * (1f - e));
            canvas.drawText(letter, -width / 2f, 0, paint);
            canvas.restore();
        }
        for (int i = ghosts.size() - 1; i >= 0; i--) {
            Ghost ghost = ghosts.get(i);
            float t = (now - ghost.start) / (float) duration;
            if (t >= 1f) {
                ghosts.remove(i);
                continue;
            }
            needsNextFrame = true;
            int gAlpha = (int) (baseAlpha * (1f - t) * (1f - t));
            paint.setColor(baseRgb | (gAlpha << 24));
            if (blur) {
                float haloRadius = Math.max(0.5f, size * 0.18f * t);
                int haloAlpha = (int) (gAlpha * 0.45f);
                paint.setShadowLayer(haloRadius, 0f, 0f, baseRgb | (haloAlpha << 24));
            } else {
                paint.clearShadowLayer();
            }
            canvas.drawText(ghost.text, ghost.x, ghost.y - size * 0.6f * t, paint);
        }
        paint.clearShadowLayer();
        canvas.restore();
        if (needsNextFrame) view.postInvalidateOnAnimation();
    }
}
