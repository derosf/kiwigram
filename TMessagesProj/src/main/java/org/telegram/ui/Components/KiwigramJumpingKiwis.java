package org.telegram.ui.Components;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.net.Uri;
import android.os.SystemClock;
import android.view.View;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.ImageLoader;
import org.telegram.messenger.R;
import org.telegram.ui.Components.chat.ChatInputViewsContainer;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Random;

/** 1–2 птички прыгают по верхнему краю строки ввода. Без звуков и текста, касания не перехватывает. */
public class KiwigramJumpingKiwis extends View {

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("kiwigram_jumping_kiwis", Context.MODE_PRIVATE);
    }

    public static boolean isActive() { return prefs().getBoolean("enabled", false); }
    public static void setActive(boolean v) { prefs().edit().putBoolean("enabled", v).apply(); }
    public static int count() { return prefs().getInt("count", 2) == 1 ? 1 : 2; }
    public static void setCount(int v) { prefs().edit().putInt("count", v).apply(); }

    private static File customFile() {
        return new File(ApplicationLoader.applicationContext.getFilesDir(), "kiwigram_jumper.png");
    }

    public static boolean hasCustom() { return customFile().exists(); }

    private static Bitmap picture;

    public static void removeCustom() {
        customFile().delete();
        picture = null;
    }

    public static void reset() {
        removeCustom();
        prefs().edit().clear().apply();
    }

    /** Сохраняет свою картинку: убирает однотонный фон и обрезает пустые поля. */
    public static boolean importCustom(Uri uri) {
        try {
            Bitmap src = ImageLoader.loadBitmap(null, uri, 384, 384, false);
            if (src == null) return false;
            float k = Math.min(1f, 256f / Math.max(src.getWidth(), src.getHeight()));
            int w = Math.max(1, Math.round(src.getWidth() * k)), h = Math.max(1, Math.round(src.getHeight() * k));
            Bitmap scaled = Bitmap.createScaledBitmap(src, w, h, true);
            int[] px = new int[w * h];
            scaled.getPixels(px, 0, w, 0, 0, w, h);
            removeBackground(px, w, h);

            int left = w, top = h, right = -1, bottom = -1;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    if (Color.alpha(px[y * w + x]) > 20) {
                        left = Math.min(left, x);
                        right = Math.max(right, x);
                        top = Math.min(top, y);
                        bottom = Math.max(bottom, y);
                    }
                }
            }
            if (right < left) return false;
            Bitmap out = Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888);
            out = Bitmap.createBitmap(out, left, top, right - left + 1, bottom - top + 1);
            try (FileOutputStream stream = new FileOutputStream(customFile())) {
                out.compress(Bitmap.CompressFormat.PNG, 100, stream);
            }
            picture = null;
            return true;
        } catch (Throwable e) {
            org.telegram.messenger.FileLog.e(e);
            return false;
        }
    }

    /** Заливка от краёв цветом левого верхнего угла. Картинки с готовой прозрачностью не трогаем. */
    private static void removeBackground(int[] px, int w, int h) {
        int bg = px[0];
        if (Color.alpha(bg) < 250 || Color.alpha(px[w - 1]) < 250 || Color.alpha(px[w * h - 1]) < 250) return;
        int[] queue = new int[w * h];
        boolean[] seen = new boolean[w * h];
        int size = 0;
        for (int i = 0; i < w * h; i++) {
            int x = i % w, y = i / w;
            if ((x == 0 || y == 0 || x == w - 1 || y == h - 1) && similar(px[i], bg)) {
                seen[i] = true;
                queue[size++] = i;
            }
        }
        for (int head = 0; head < size; head++) {
            int i = queue[head], x = i % w, y = i / w;
            px[i] = 0;
            int[] next = {x > 0 ? i - 1 : -1, x < w - 1 ? i + 1 : -1, y > 0 ? i - w : -1, y < h - 1 ? i + w : -1};
            for (int n : next) {
                if (n >= 0 && !seen[n] && similar(px[n], bg)) {
                    seen[n] = true;
                    queue[size++] = n;
                }
            }
        }
    }

    private static boolean similar(int a, int b) {
        return Math.abs(Color.red(a) - Color.red(b)) + Math.abs(Color.green(a) - Color.green(b))
                + Math.abs(Color.blue(a) - Color.blue(b)) < 60;
    }

    private static Bitmap picture() {
        if (picture == null && hasCustom()) {
            picture = BitmapFactory.decodeFile(customFile().getAbsolutePath());
        }
        if (picture == null) {
            picture = BitmapFactory.decodeResource(ApplicationLoader.applicationContext.getResources(), R.drawable.kiwi_jumper);
        }
        return picture;
    }

    private static class Bird {
        float x = -1, direction, air, duration, height, rest;
    }

    private final ChatInputViewsContainer container;
    private final View input;
    private final Random random = new Random();
    private final Bird[] birds = {new Bird(), new Bird()};
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF dst = new RectF();
    private long lastTime;

    public KiwigramJumpingKiwis(Context context, ChatInputViewsContainer container, View input) {
        super(context);
        this.container = container;
        this.input = input;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (!isActive()) {
            lastTime = 0;
            return;
        }
        Bitmap bmp = picture();
        if (bmp == null || !input.isShown() || input.getAlpha() < 0.5f) {
            lastTime = 0;
            postInvalidateDelayed(250);
            return;
        }
        long now = SystemClock.uptimeMillis();
        float dt = lastTime == 0 ? 0 : Math.min(0.05f, (now - lastTime) / 1000f);
        lastTime = now;

        float scale = dp(34) / (float) Math.max(bmp.getWidth(), bmp.getHeight());
        float w = bmp.getWidth() * scale, h = bmp.getHeight() * scale;
        float min = dp(12) + w / 2f, max = getWidth() - dp(12) - w / 2f;
        if (max <= min) return;
        // верх строки ввода: едет вместе с клавиатурой и растёт вместе с текстом
        float line = container.getInputLineTop() + dp(1);

        for (int i = 0; i < count(); i++) {
            Bird bird = birds[i];
            if (bird.x < 0) {
                bird.x = min + (max - min) * (i == 0 ? 0.25f : 0.7f);
                bird.direction = i == 0 ? 1 : -1;
                bird.rest = 0.3f + i * 0.5f;
            }
            float lift = 0, sy = 1f;
            if (bird.rest > 0) {
                bird.rest -= dt;
                // приседание перед прыжком и после приземления
                sy = 1f - 0.12f * (float) Math.abs(Math.sin(Math.max(0, bird.rest) * 9f));
                if (bird.rest <= 0) {
                    bird.air = 0;
                    bird.duration = 0.55f + random.nextFloat() * 0.3f;
                    bird.height = dp(18 + random.nextInt(30));
                    if (random.nextInt(5) == 0) bird.direction = -bird.direction;
                }
            } else {
                bird.air += dt;
                float u = Math.min(1f, bird.air / bird.duration);
                lift = 4f * bird.height * u * (1f - u);
                bird.x += bird.direction * dp(48) * dt;
                if (u >= 1f) bird.rest = 0.15f + random.nextFloat() * 0.5f;
            }
            if (bird.x < min) { bird.x = min; bird.direction = 1; }
            if (bird.x > max) { bird.x = max; bird.direction = -1; }

            canvas.save();
            canvas.translate(bird.x, line - lift);
            // картинка киви смотрит влево
            canvas.scale(bird.direction > 0 ? -1f / sy : 1f / sy, sy);
            dst.set(-w / 2f, -h, w / 2f, 0);
            canvas.drawBitmap(bmp, null, dst, paint);
            canvas.restore();
        }
        postInvalidateOnAnimation();
    }
}
