package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.KiwigramJumpingKiwis;
import org.telegram.ui.Components.LayoutHelper;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.Random;

/**
 * Secret Kiwigram Material 3 physics mini-arcade: "Не урони киви!"
 * Tap falling kiwis to juggle them upward, build combos, unlock up to 4 kiwis at once,
 * and beat your persistent high score.
 */
public class KiwigramKiwiGameActivity extends BaseFragment {

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("kiwigram_kiwi_game", Context.MODE_PRIVATE);
    }

    public static int getBestScore() {
        return prefs().getInt("best_score", 0);
    }

    private static void saveBestScore(int score) {
        if (score > getBestScore()) {
            prefs().edit().putInt("best_score", score).apply();
        }
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Не урони киви 🥝");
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
        KiwiArenaView arena = new KiwiArenaView(context);
        root.addView(arena, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = root;
        return fragmentView;
    }

    private static final class KiwiBall {
        float x, y;
        float vx, vy;
        float angle;
        float angVel;
        float squash = 1f;
        float facing = 1f;
        long lastHitMs = 0L;
    }

    private static final class PopText {
        float x, y, vy, alpha = 1f;
        String text;
    }

    private static final class TapRing {
        float x, y, radius, alpha = 1f;
        boolean hit;
    }

    private static final class KiwiArenaView extends View {

        private final ArrayList<KiwiBall> balls = new ArrayList<>();
        private final ArrayList<PopText> pops = new ArrayList<>();
        private final ArrayList<TapRing> rings = new ArrayList<>();
        private final Random random = new Random();

        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bmpPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint hudBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint subTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint popPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint btnPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint floorGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        private final RectF dst = new RectF();
        private final RectF hudRect = new RectF();
        private final RectF btnRect = new RectF();

        private int score = 0;
        private int bestScore = getBestScore();
        private boolean gameOver = false;
        private boolean started = false;
        private long lastFrameMs = 0L;
        private int cachedH = -1;
        private boolean cachedDark = false;
        private int cachedAccent = 0;

        KiwiArenaView(Context context) {
            super(context);
            textPaint.setTypeface(AndroidUtilities.bold());
            textPaint.setTextAlign(Paint.Align.CENTER);
            subTextPaint.setTextAlign(Paint.Align.CENTER);
            popPaint.setTypeface(AndroidUtilities.bold());
            popPaint.setTextAlign(Paint.Align.CENTER);
            popPaint.setTextSize(dp(20));
            ringPaint.setStyle(Paint.Style.STROKE);
            ringPaint.setStrokeWidth(dp(2.5f));
        }

        private void resetGame() {
            balls.clear();
            pops.clear();
            rings.clear();
            score = 0;
            gameOver = false;
            started = true;
            lastFrameMs = 0L;
            spawnBall(0.5f);
            invalidate();
        }

        private void spawnBall(float xFrac) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;
            KiwiBall b = new KiwiBall();
            b.x = w * xFrac;
            b.y = dp(115);
            b.vx = (-dp(75) + random.nextFloat() * dp(150));
            b.vy = -dp(140);
            b.angVel = (-90f + random.nextFloat() * 180f);
            b.facing = b.vx >= 0 ? 1f : -1f;
            balls.add(b);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            final int action = event.getActionMasked();
            if (action != MotionEvent.ACTION_DOWN && action != MotionEvent.ACTION_POINTER_DOWN) {
                return true;
            }
            if (started && !gameOver && getParent() != null) {
                getParent().requestDisallowInterceptTouchEvent(true);
            }
            final int pointerIndex = event.getActionIndex();
            final float tx = event.getX(pointerIndex);
            final float ty = event.getY(pointerIndex);

            if (!started || gameOver) {
                if (action == MotionEvent.ACTION_DOWN && (!started || btnRect.contains(tx, ty) || ty > getHeight() * 0.45f)) {
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    resetGame();
                }
                return true;
            }

            handleTapAt(tx, ty);
            return true;
        }

        private void handleTapAt(float tx, float ty) {
            final long now = SystemClock.uptimeMillis();
            // Generous hit radius so multi-finger juggling feels super responsive & fun
            float hitRadius = dp(66);
            KiwiBall closest = null;
            float bestDistSq = hitRadius * hitRadius;
            for (KiwiBall b : balls) {
                if (now - b.lastHitMs < 75L) {
                    continue;
                }
                float dx = tx - b.x;
                float dy = ty - b.y;
                float dSq = dx * dx + dy * dy;
                if (dSq < bestDistSq) {
                    bestDistSq = dSq;
                    closest = b;
                }
            }

            TapRing ring = new TapRing();
            ring.x = tx;
            ring.y = ty;
            ring.radius = dp(10);
            ring.hit = closest != null;
            if (rings.size() < 24) {
                rings.add(ring);
            }

            if (closest != null) {
                closest.lastHitMs = now;
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                score++;
                if (score > bestScore) {
                    bestScore = score;
                    saveBestScore(bestScore);
                }
                // Kick upward + away from tap offset for real soccer-juggling feel!
                float dx = closest.x - tx;
                closest.vx = Math.max(-dp(360), Math.min(dp(360), dx * 5.2f + (-dp(50) + random.nextFloat() * dp(100))));
                closest.vy = -dp(640 + Math.min(180, score * 4));
                closest.angVel = (closest.vx >= 0 ? 1f : -1f) * (160f + random.nextFloat() * 180f);
                closest.facing = closest.vx >= 0 ? 1f : -1f;
                closest.squash = 1.24f;

                PopText pop = new PopText();
                pop.x = closest.x;
                pop.y = closest.y - dp(30);
                pop.vy = -dp(85);
                pop.text = (score % 10 == 0) ? ("🔥 " + score + "!") : "+1";
                pops.add(pop);

                // Escalate fun: add another kiwi every 8 points (up to 5 for multi-finger chaos!)
                int desiredBalls = Math.min(5, 1 + score / 8);
                if (balls.size() < desiredBalls) {
                    spawnBall(0.20f + random.nextFloat() * 0.60f);
                }
            }
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            boolean isDark = Theme.isCurrentThemeDark();
            int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
            int onAccent = KiwigramThemeConfig.getOnAccentColor(accent);
            int textPri = isDark ? 0xFFF3F7F4 : 0xFF141916;
            int textSec = isDark ? 0xB8D0DDD4 : 0xB848564D;

            if (cachedH != h || cachedDark != isDark || cachedAccent != accent) {
                cachedH = h;
                cachedDark = isDark;
                cachedAccent = accent;
                int topC = ColorUtils.blendARGB(isDark ? 0xFF0E1310 : 0xFFF4F8F4, accent, isDark ? 0.22f : 0.14f);
                int botC = ColorUtils.blendARGB(isDark ? 0xFF151C18 : 0xFFE9F2EC, accent, isDark ? 0.14f : 0.08f);
                bgPaint.setShader(new LinearGradient(0, 0, 0, h, topC, botC, Shader.TileMode.CLAMP));
                floorGlowPaint.setShader(new LinearGradient(0, h - dp(44), 0, h,
                        ColorUtils.setAlphaComponent(0xFFE53935, 0),
                        ColorUtils.setAlphaComponent(0xFFE53935, isDark ? 72 : 54),
                        Shader.TileMode.CLAMP));
            }
            canvas.drawRect(0, 0, w, h, bgPaint);
            canvas.drawRect(0, h - dp(44), w, h, floorGlowPaint);

            // Top HUD pill card
            hudBgPaint.setColor(ColorUtils.blendARGB(isDark ? 0xFF1C2420 : 0xFFFFFFFF, accent, isDark ? 0.18f : 0.10f));
            hudRect.set(dp(20), dp(14), w - dp(20), dp(74));
            canvas.drawRoundRect(hudRect, dp(22), dp(22), hudBgPaint);

            textPaint.setColor(textPri);
            textPaint.setTextSize(dp(20));
            canvas.drawText("Счёт: " + score, w * 0.30f, dp(51), textPaint);
            subTextPaint.setColor(accent);
            subTextPaint.setTypeface(AndroidUtilities.bold());
            subTextPaint.setTextSize(dp(16));
            canvas.drawText("Рекорд: " + bestScore, w * 0.72f, dp(50), subTextPaint);

            Bitmap bmp = KiwigramJumpingKiwis.picture();
            float sizePx = dp(64);
            float halfW = sizePx * 0.5f;
            float halfH = sizePx * 0.5f;
            if (bmp != null && !bmp.isRecycled()) {
                float sc = sizePx / (float) Math.max(bmp.getWidth(), bmp.getHeight());
                halfW = bmp.getWidth() * sc * 0.5f;
                halfH = bmp.getHeight() * sc * 0.5f;
            }

            if (started && !gameOver) {
                long now = SystemClock.uptimeMillis();
                float dt = lastFrameMs == 0L ? 0.016f : Math.min(0.045f, Math.max(0.001f, (now - lastFrameMs) / 1000f));
                lastFrameMs = now;

                float g = dp(980);
                float minX = dp(10) + halfW;
                float maxX = w - dp(10) - halfW;
                float minY = dp(86) + halfH;

                for (KiwiBall b : balls) {
                    b.vy += g * dt;
                    b.x += b.vx * dt;
                    b.y += b.vy * dt;
                    b.angle = (b.angle + b.angVel * dt) % 360f;
                    b.squash += (1f - b.squash) * Math.min(1f, dt * 10f);

                    if (b.x < minX) {
                        b.x = minX;
                        b.vx = Math.abs(b.vx) * 0.85f;
                        b.facing = 1f;
                    } else if (b.x > maxX) {
                        b.x = maxX;
                        b.vx = -Math.abs(b.vx) * 0.85f;
                        b.facing = -1f;
                    }
                    if (b.y < minY) {
                        b.y = minY;
                        b.vy = Math.abs(b.vy) * 0.65f;
                    }
                    if (b.y - halfH > h) {
                        gameOver = true;
                        saveBestScore(score);
                    }
                }

                // Draw multi-touch tap ripples
                Iterator<TapRing> ringIt = rings.iterator();
                while (ringIt.hasNext()) {
                    TapRing r = ringIt.next();
                    r.radius += dp(r.hit ? 170 : 120) * dt;
                    r.alpha -= dt * (r.hit ? 2.6f : 3.2f);
                    if (r.alpha <= 0f) {
                        ringIt.remove();
                    } else {
                        int baseColor = r.hit ? accent : textSec;
                        ringPaint.setColor(ColorUtils.setAlphaComponent(baseColor, (int) (r.alpha * (r.hit ? 180 : 90))));
                        canvas.drawCircle(r.x, r.y, r.radius, ringPaint);
                    }
                }

                // Draw floating +1 pops
                Iterator<PopText> it = pops.iterator();
                while (it.hasNext()) {
                    PopText p = it.next();
                    p.y += p.vy * dt;
                    p.alpha -= dt * 1.45f;
                    if (p.alpha <= 0f) {
                        it.remove();
                    } else {
                        popPaint.setColor(ColorUtils.setAlphaComponent(accent, (int) (p.alpha * 255)));
                        canvas.drawText(p.text, p.x, p.y, popPaint);
                    }
                }
            }

            // Draw kiwis
            if (bmp != null && !bmp.isRecycled()) {
                for (KiwiBall b : balls) {
                    float sy = Math.max(0.78f, Math.min(1.26f, b.squash));
                    float sx = 1f / sy;
                    canvas.save();
                    canvas.translate(b.x, b.y);
                    canvas.rotate(b.angle);
                    canvas.scale(b.facing > 0 ? -sx : sx, sy);
                    dst.set(-halfW, -halfH, halfW, halfH);
                    canvas.drawBitmap(bmp, null, dst, bmpPaint);
                    canvas.restore();
                }
            }

            // Start / Game Over overlay card
            if (!started || gameOver) {
                float cy = h * 0.50f;
                hudRect.set(dp(34), cy - dp(110), w - dp(34), cy + dp(110));
                canvas.drawRoundRect(hudRect, dp(28), dp(28), hudBgPaint);

                textPaint.setColor(textPri);
                textPaint.setTextSize(dp(24));
                canvas.drawText(gameOver ? "Киви упал! 🥝" : "Не урони киви! 🥝", w * 0.5f, cy - dp(50), textPaint);

                subTextPaint.setColor(textSec);
                subTextPaint.setTypeface(null);
                subTextPaint.setTextSize(dp(14.5f));
                String desc = gameOver
                        ? ("Счёт: " + score + "  •  Рекорд: " + bestScore)
                        : "Тапай по киви хоть всеми пальцами!";
                canvas.drawText(desc, w * 0.5f, cy - dp(12), subTextPaint);

                btnPaint.setColor(accent);
                btnRect.set(w * 0.5f - dp(96), cy + dp(24), w * 0.5f + dp(96), cy + dp(74));
                canvas.drawRoundRect(btnRect, dp(25), dp(25), btnPaint);

                textPaint.setColor(onAccent);
                textPaint.setTextSize(dp(16));
                canvas.drawText(gameOver ? "Ещё раз" : "Играть!", w * 0.5f, cy + dp(55), textPaint);
            } else {
                postInvalidateOnAnimation();
            }
        }
    }
}
