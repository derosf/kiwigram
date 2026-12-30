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

/**
 * 1–10 птичек киви с физикой, гравитацией и отскоком на строке ввода (и общими настройками
 * для режима свободного бега по всему приложению {@link KiwigramRoamingKiwisOverlay}).
 * Без звуков и текста, касания не перехватывает.
 */
public class KiwigramJumpingKiwis extends View {

    public static final int MIN_BIRDS = 1;
    public static final int MAX_BIRDS = 10;
    public static final int MIN_GRAVITY = 0;
    public static final int MAX_GRAVITY = 250;
    public static final int MIN_BOUNCINESS = 0;
    public static final int MAX_BOUNCINESS = 100;
    public static final int MIN_SIZE_DP = 20;
    public static final int MAX_SIZE_DP = 64;
    public static final int MIN_SPEED = 30;
    public static final int MAX_SPEED = 220;

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("kiwigram_jumping_kiwis", Context.MODE_PRIVATE);
    }

    public static boolean isActive() {
        return prefs().getBoolean("enabled", false);
    }

    public static void setActive(boolean v) {
        prefs().edit().putBoolean("enabled", v).apply();
        notifyChanged();
    }

    public static boolean isShowOnInputBar() {
        return prefs().getBoolean("show_on_input", true);
    }

    public static void setShowOnInputBar(boolean v) {
        prefs().edit().putBoolean("show_on_input", v).apply();
        notifyChanged();
    }

    public static boolean isRoamEverywhere() {
        return prefs().getBoolean("roam_everywhere", false);
    }

    public static void setRoamEverywhere(boolean v) {
        prefs().edit().putBoolean("roam_everywhere", v).apply();
        notifyChanged();
    }

    public static int count() {
        return Math.max(MIN_BIRDS, Math.min(MAX_BIRDS, prefs().getInt("count", 2)));
    }

    public static void setCount(int v) {
        prefs().edit().putInt("count", Math.max(MIN_BIRDS, Math.min(MAX_BIRDS, v))).apply();
        notifyChanged();
    }

    /** 0% = невесомость (космос), 35% = Луна, 100% = Земля, 200%+ = тяжёлая гравитация */
    public static int getGravityPercent() {
        return Math.max(MIN_GRAVITY, Math.min(MAX_GRAVITY, prefs().getInt("gravity", 100)));
    }

    public static void setGravityPercent(int v) {
        prefs().edit().putInt("gravity", Math.max(MIN_GRAVITY, Math.min(MAX_GRAVITY, v))).apply();
        notifyChanged();
    }

    public static int getBouncinessPercent() {
        return Math.max(MIN_BOUNCINESS, Math.min(MAX_BOUNCINESS, prefs().getInt("bounciness", 55)));
    }

    public static void setBouncinessPercent(int v) {
        prefs().edit().putInt("bounciness", Math.max(MIN_BOUNCINESS, Math.min(MAX_BOUNCINESS, v))).apply();
        notifyChanged();
    }

    public static int getSizeDp() {
        return Math.max(MIN_SIZE_DP, Math.min(MAX_SIZE_DP, prefs().getInt("size_dp", 34)));
    }

    public static void setSizeDp(int v) {
        prefs().edit().putInt("size_dp", Math.max(MIN_SIZE_DP, Math.min(MAX_SIZE_DP, v))).apply();
        notifyChanged();
    }

    public static int getSpeedPercent() {
        return Math.max(MIN_SPEED, Math.min(MAX_SPEED, prefs().getInt("speed", 100)));
    }

    public static void setSpeedPercent(int v) {
        prefs().edit().putInt("speed", Math.max(MIN_SPEED, Math.min(MAX_SPEED, v))).apply();
        notifyChanged();
    }

    public static boolean isTiltGravity() {
        return prefs().getBoolean("tilt_gravity", false);
    }

    public static void setTiltGravity(boolean v) {
        prefs().edit().putBoolean("tilt_gravity", v).apply();
        notifyChanged();
    }

    public static boolean isShakeBoost() {
        return prefs().getBoolean("shake_boost", true);
    }

    public static void setShakeBoost(boolean v) {
        prefs().edit().putBoolean("shake_boost", v).apply();
        notifyChanged();
    }

    /** Triggers a joyful synchronized super-jump + 360° backflip on input-bar kiwis when sending a message! */
    public static void triggerSendCelebration() {
        if (!isActive() || !isShowOnInputBar()) return;
        java.lang.ref.WeakReference<KiwigramJumpingKiwis> ref = activeInputBarRef;
        if (ref != null) {
            KiwigramJumpingKiwis v = ref.get();
            if (v != null) {
                v.post(v::doSendCelebration);
            }
        }
    }

    public static String getGravityLabel(int percent) {
        if (percent <= 0) return "0% (Невесомость)";
        if (percent <= 45) return percent + "% (Луна)";
        if (percent >= 90 && percent <= 110) return percent + "% (Земля)";
        if (percent >= 175) return percent + "% (Тяжёлая)";
        return percent + "%";
    }

    public static String getSummary() {
        if (!isActive()) return "Выкл";
        String where = isRoamEverywhere()
                ? (isShowOnInputBar() ? "Везде" : "По экрану")
                : "В чатах";
        return count() + " шт. • " + where + " • " + getGravityPercent() + "%";
    }

    private static java.lang.ref.WeakReference<KiwigramJumpingKiwis> activeInputBarRef;

    private static void notifyChanged() {
        KiwigramRoamingKiwisOverlay.syncActiveInstance();
        java.lang.ref.WeakReference<KiwigramJumpingKiwis> ref = activeInputBarRef;
        if (ref != null) {
            KiwigramJumpingKiwis v = ref.get();
            if (v != null) {
                v.postInvalidate();
            }
        }
    }

    private static File customFile() {
        return new File(ApplicationLoader.applicationContext.getFilesDir(), "kiwigram_jumper.png");
    }

    public static boolean hasCustom() {
        return customFile().exists();
    }

    private static Bitmap picture;

    public static void removeCustom() {
        customFile().delete();
        picture = null;
        notifyChanged();
    }

    public static void reset() {
        removeCustom();
        prefs().edit().clear().apply();
        notifyChanged();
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
            notifyChanged();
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

    public static Bitmap picture() {
        if (picture == null && hasCustom()) {
            picture = BitmapFactory.decodeFile(customFile().getAbsolutePath());
        }
        if (picture == null && ApplicationLoader.applicationContext != null) {
            picture = BitmapFactory.decodeResource(ApplicationLoader.applicationContext.getResources(), R.drawable.kiwi_jumper);
        }
        return picture;
    }

    private static class Bird {
        float x = -1;
        float lift = 0;
        float vy = 0;
        float direction = 1;
        float rest = 0;
        float squash = 1f;
        float floatPhase = 0;
        float speedMul = 1f;
        float flipRemaining = 0f;
    }

    private void doSendCelebration() {
        int activeCount = count();
        float gScale = Math.max(0.35f, getGravityPercent() / 100f);
        float boost = (float) Math.sqrt(gScale);
        for (int i = 0; i < activeCount; i++) {
            Bird b = birds[i];
            b.rest = 0f;
            b.vy = dp(380 + (i % 3) * 45) * boost;
            b.squash = 1.20f;
            b.flipRemaining = 360f * (b.direction >= 0 ? 1f : -1f);
        }
        postInvalidateOnAnimation();
    }

    private final ChatInputViewsContainer container;
    private final View input;
    private final Random random = new Random();
    private final Bird[] birds = new Bird[MAX_BIRDS];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF dst = new RectF();
    private long lastTime;

    public KiwigramJumpingKiwis(Context context, ChatInputViewsContainer container, View input) {
        super(context);
        this.container = container;
        this.input = input;
        for (int i = 0; i < MAX_BIRDS; i++) {
            birds[i] = new Bird();
            birds[i].floatPhase = i * 1.17f;
            birds[i].speedMul = 0.84f + (i % 5) * 0.08f;
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        activeInputBarRef = new java.lang.ref.WeakReference<>(this);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (!isActive() || !isShowOnInputBar()) {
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

        final int activeCount = count();
        final int sizeDp = getSizeDp();
        final float gravityScale = getGravityPercent() / 100f;
        final float bounceFactor = (getBouncinessPercent() / 100f) * 0.72f;
        final float speedScale = getSpeedPercent() / 100f;

        float scale = dp(sizeDp) / (float) Math.max(bmp.getWidth(), bmp.getHeight());
        float w = bmp.getWidth() * scale;
        float h = bmp.getHeight() * scale;
        float min = dp(10) + w / 2f;
        float max = getWidth() - dp(10) - w / 2f;
        if (max <= min) return;

        // Верх строки ввода: едет вместе с клавиатурой и растёт вместе с текстом
        float line = container.getInputLineTop() + dp(1);
        float maxLift = Math.max(dp(56), line - h - dp(8));

        for (int i = 0; i < activeCount; i++) {
            Bird bird = birds[i];
            if (bird.x < 0) {
                float frac = activeCount == 1 ? 0.5f : (0.12f + 0.76f * (i / (float) (activeCount - 1)));
                bird.x = min + (max - min) * frac;
                bird.direction = (i % 2 == 0) ? 1f : -1f;
                bird.rest = 0.15f + (i % 4) * 0.25f;
                bird.lift = 0;
                bird.vy = 0;
            }

            float sy = 1f;
            float tiltDeg = 0f;

            if (gravityScale <= 0.01f) {
                // Zero-G mode on input bar: birds float gently & drift above the input bar
                bird.floatPhase += dt * (1.8f + (i % 3) * 0.35f) * speedScale;
                float targetLift = dp(16 + (i % 4) * 11) + dp(12) * (float) Math.sin(bird.floatPhase);
                bird.lift += (Math.min(maxLift, targetLift) - bird.lift) * Math.min(1f, dt * 4f);
                bird.x += bird.direction * dp(32) * speedScale * bird.speedMul * dt;
                tiltDeg = (float) Math.sin(bird.floatPhase * 0.8f) * 14f * bird.direction;
                if (random.nextFloat() < dt * 0.25f) {
                    bird.direction = -bird.direction;
                }
            } else {
                float g = dp(980) * gravityScale;
                if (bird.lift > 0.5f || bird.vy > 0f) {
                    bird.vy -= g * dt;
                    bird.lift += bird.vy * dt;
                    bird.x += bird.direction * dp(54) * speedScale * bird.speedMul * dt;
                    if (bird.lift > maxLift) {
                        bird.lift = maxLift;
                        if (bird.vy > 0) bird.vy = -bird.vy * 0.45f;
                    }
                    if (bird.lift <= 0f) {
                        bird.lift = 0f;
                        float impact = Math.abs(bird.vy);
                        if (impact * bounceFactor > dp(95)) {
                            bird.vy = impact * bounceFactor;
                            bird.squash = 0.84f;
                        } else {
                            bird.vy = 0f;
                            bird.squash = 0.82f;
                            bird.rest = (0.14f + random.nextFloat() * 0.46f) / Math.max(0.5f, speedScale);
                        }
                    }
                    // Subtle stretch while leaping
                    float velNorm = Math.max(-1f, Math.min(1f, bird.vy / dp(360)));
                    sy = 1f + Math.abs(velNorm) * 0.09f;
                    tiltDeg = -velNorm * 8f * bird.direction;
                } else {
                    bird.squash += (1f - bird.squash) * Math.min(1f, dt * 14f);
                    bird.rest -= dt;
                    sy = bird.squash * (1f - 0.09f * (float) Math.abs(Math.sin(Math.max(0, bird.rest) * 9f)));
                    if (bird.rest <= 0f) {
                        // Scale jump velocity with sqrt(gravity) so hops still feel playful across gravities
                        float gBoost = (float) Math.sqrt(Math.max(0.25f, gravityScale));
                        float jumpH = dp(18 + random.nextInt(32));
                        bird.vy = (float) Math.sqrt(2f * g * jumpH) * (0.9f + 0.2f * gBoost / Math.max(0.5f, gravityScale));
                        bird.vy = Math.min(bird.vy, dp(520) * Math.max(1f, gBoost));
                        if (random.nextInt(5) == 0) {
                            bird.direction = -bird.direction;
                        }
                    }
                }
            }

            if (bird.x < min) {
                bird.x = min;
                bird.direction = 1f;
            } else if (bird.x > max) {
                bird.x = max;
                bird.direction = -1f;
            }

            if (Math.abs(bird.flipRemaining) > 1f) {
                float step = 620f * dt;
                if (Math.abs(bird.flipRemaining) <= step) {
                    bird.flipRemaining = 0f;
                } else {
                    bird.flipRemaining -= Math.signum(bird.flipRemaining) * step;
                }
                tiltDeg = bird.flipRemaining;
            }

            canvas.save();
            canvas.translate(bird.x, line - bird.lift);
            if (tiltDeg != 0f) {
                canvas.rotate(tiltDeg, 0, -h * 0.5f);
            }
            // Картинка киви смотрит влево
            float invSy = 1f / Math.max(0.75f, sy);
            canvas.scale(bird.direction > 0 ? -invSy : invSy, sy);
            dst.set(-w / 2f, -h, w / 2f, 0);
            canvas.drawBitmap(bmp, null, dst, paint);
            canvas.restore();
        }
        postInvalidateOnAnimation();
    }
}
