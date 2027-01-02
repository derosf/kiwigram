package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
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
import java.util.Random;

/**
 * Kiwigram Material You vertical arcade: Kiwi Jump (Doodle Jump style).
 * Supports both smooth touch drag and optional accelerometer tilt.
 */
public class KiwigramKiwiJumpActivity extends BaseFragment {

    private KiwiJumpView gameView;

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("kiwigram_kiwi_jump", Context.MODE_PRIVATE);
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
    public boolean isSwipeBackEnabled(MotionEvent event) {
        return gameView == null || !gameView.isPlayingActive();
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Kiwi Jump 🥝");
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
        gameView = new KiwiJumpView(context);
        root.addView(gameView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = root;
        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (gameView != null) {
            gameView.registerSensors();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (gameView != null) {
            gameView.unregisterSensors();
        }
    }

    private static final class Platform {
        static final int TYPE_NORMAL = 0;
        static final int TYPE_MOVING = 1;
        static final int TYPE_SPRING = 2;
        static final int TYPE_FRAGILE = 3;

        float x, y, w, h;
        float vx;
        int type;
        boolean broken;
        float bounceAnim;
    }

    private static final class KiwiJumpView extends View implements SensorEventListener {

        private final ArrayList<Platform> platforms = new ArrayList<>();
        private final Random random = new Random();

        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint platPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint springPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bmpPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint hudBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint subTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint btnPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        private final RectF rectF = new RectF();
        private final RectF hudRect = new RectF();
        private final RectF btnRect = new RectF();
        private final RectF modeRect = new RectF();

        private final SensorManager sensorManager;
        private final Sensor accelSensor;
        private boolean useTilt = false;
        private float tiltAccelX = 0f;

        private boolean started = false;
        private boolean gameOver = false;
        private boolean dragging = false;
        private float dragTargetX = 0f;

        private float kiwiX, kiwiY, kiwiVx, kiwiVy;
        private float kiwiFacing = 1f;
        private float kiwiSquash = 1f;
        private float cameraY = 0f;
        private float maxHeight = 0f;
        private int score = 0;
        private int bestScore = getBestScore();
        private long lastFrameMs = 0L;

        private int cachedH = -1;
        private boolean cachedDark = false;
        private int cachedAccent = 0;

        KiwiJumpView(Context context) {
            super(context);
            sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
            accelSensor = sensorManager != null ? sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) : null;

            textPaint.setTypeface(AndroidUtilities.bold());
            textPaint.setTextAlign(Paint.Align.CENTER);
            subTextPaint.setTextAlign(Paint.Align.CENTER);
        }

        boolean isPlayingActive() {
            return started && !gameOver;
        }

        void registerSensors() {
            if (useTilt && sensorManager != null && accelSensor != null) {
                sensorManager.registerListener(this, accelSensor, SensorManager.SENSOR_DELAY_GAME);
            }
        }

        void unregisterSensors() {
            if (sensorManager != null) {
                sensorManager.unregisterListener(this);
            }
        }

        @Override
        public void onSensorChanged(SensorEvent event) {
            if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
                // Smooth low-pass filter on X tilt
                tiltAccelX = tiltAccelX * 0.72f + (-event.values[0]) * 0.28f;
            }
        }

        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {}

        private void resetGame() {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            platforms.clear();
            score = 0;
            maxHeight = 0f;
            cameraY = 0f;
            gameOver = false;
            started = true;
            lastFrameMs = 0L;

            kiwiX = w * 0.5f;
            kiwiY = h - dp(150);
            kiwiVx = 0f;
            kiwiVy = -dp(760);
            kiwiSquash = 1.18f;
            dragTargetX = kiwiX;

            // Guaranteed starting floor platform under kiwi
            Platform base = new Platform();
            base.w = dp(110);
            base.h = dp(14);
            base.x = w * 0.5f - base.w * 0.5f;
            base.y = h - dp(110);
            base.type = Platform.TYPE_NORMAL;
            platforms.add(base);

            float y = base.y - dp(80);
            while (y > -h * 0.6f) {
                platforms.add(createPlatform(w, y, 0));
                y -= dp(74 + random.nextInt(32));
            }
            invalidate();
        }

        private Platform createPlatform(int w, float y, int curScore) {
            Platform p = new Platform();
            p.w = dp(Math.max(62, 86 - curScore / 35));
            p.h = dp(14);
            p.x = dp(16) + random.nextFloat() * Math.max(1f, w - dp(32) - p.w);
            p.y = y;

            float r = random.nextFloat();
            float movingChance = Math.min(0.32f, 0.08f + curScore * 0.0012f);
            float fragileChance = Math.min(0.18f, 0.05f + curScore * 0.0007f);
            float springChance = 0.14f;

            if (r < springChance) {
                p.type = Platform.TYPE_SPRING;
            } else if (r < springChance + movingChance) {
                p.type = Platform.TYPE_MOVING;
                float speed = dp(75 + Math.min(130, curScore * 0.7f));
                p.vx = random.nextBoolean() ? speed : -speed;
            } else if (r < springChance + movingChance + fragileChance) {
                p.type = Platform.TYPE_FRAGILE;
            } else {
                p.type = Platform.TYPE_NORMAL;
            }
            return p;
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            float tx = event.getX();
            float ty = event.getY();

            if (action == MotionEvent.ACTION_DOWN) {
                if (modeRect.contains(tx, ty)) {
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    useTilt = !useTilt;
                    if (useTilt) {
                        registerSensors();
                    } else {
                        unregisterSensors();
                    }
                    invalidate();
                    return true;
                }
                if (!started || gameOver) {
                    if (!started || btnRect.contains(tx, ty) || ty > getHeight() * 0.45f) {
                        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                        resetGame();
                    }
                    return true;
                }
                if (getParent() != null) {
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                dragging = true;
                dragTargetX = tx;
                return true;
            } else if (action == MotionEvent.ACTION_MOVE) {
                if (dragging && started && !gameOver) {
                    dragTargetX = tx;
                }
                return true;
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                dragging = false;
                return true;
            }
            return super.onTouchEvent(event);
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
                int topC = ColorUtils.blendARGB(isDark ? 0xFF0C1216 : 0xFFEAF4FF, accent, isDark ? 0.24f : 0.14f);
                int botC = ColorUtils.blendARGB(isDark ? 0xFF141C18 : 0xFFF5FAF6, accent, isDark ? 0.12f : 0.08f);
                bgPaint.setShader(new LinearGradient(0, 0, 0, h, topC, botC, Shader.TileMode.CLAMP));
            }
            canvas.drawRect(0, 0, w, h, bgPaint);

            Bitmap bmp = KiwigramJumpingKiwis.picture();
            float kiwiSize = dp(52);
            float halfW = kiwiSize * 0.5f;
            float halfH = kiwiSize * 0.5f;
            if (bmp != null && !bmp.isRecycled()) {
                float sc = kiwiSize / (float) Math.max(bmp.getWidth(), bmp.getHeight());
                halfW = bmp.getWidth() * sc * 0.5f;
                halfH = bmp.getHeight() * sc * 0.5f;
            }

            if (started && !gameOver) {
                long now = SystemClock.uptimeMillis();
                float dt = lastFrameMs == 0L ? 0.016f : Math.min(0.04f, Math.max(0.001f, (now - lastFrameMs) / 1000f));
                lastFrameMs = now;

                // Horizontal steering (drag overrides tilt, tilt works hands-free)
                if (dragging) {
                    float diff = dragTargetX - kiwiX;
                    kiwiVx = Math.max(-dp(540), Math.min(dp(540), diff * 11f));
                } else if (useTilt) {
                    kiwiVx = Math.max(-dp(520), Math.min(dp(520), tiltAccelX * dp(135)));
                } else {
                    kiwiVx *= (float) Math.pow(0.08, dt);
                }
                if (Math.abs(kiwiVx) > dp(18)) {
                    kiwiFacing = kiwiVx > 0 ? 1f : -1f;
                }

                float gravity = dp(1480);
                float prevBottom = kiwiY + halfH;
                kiwiVy += gravity * dt;
                kiwiX += kiwiVx * dt;
                kiwiY += kiwiVy * dt;
                kiwiSquash += (1f - kiwiSquash) * Math.min(1f, dt * 11f);

                // Wrap horizontally across screen edges
                if (kiwiX < -halfW) kiwiX = w + halfW;
                if (kiwiX > w + halfW) kiwiX = -halfW;

                // Update platforms & check downward landing
                float newBottom = kiwiY + halfH;
                for (int i = 0; i < platforms.size(); i++) {
                    Platform p = platforms.get(i);
                    if (p.type == Platform.TYPE_MOVING) {
                        p.x += p.vx * dt;
                        if (p.x < dp(10)) {
                            p.x = dp(10);
                            p.vx = Math.abs(p.vx);
                        } else if (p.x + p.w > w - dp(10)) {
                            p.x = w - dp(10) - p.w;
                            p.vx = -Math.abs(p.vx);
                        }
                    }
                    if (p.bounceAnim > 0f) {
                        p.bounceAnim = Math.max(0f, p.bounceAnim - dt * 5f);
                    }
                    if (!p.broken && kiwiVy > 0f) {
                        if (prevBottom <= p.y + dp(8) && newBottom >= p.y && kiwiX + halfW * 0.65f >= p.x && kiwiX - halfW * 0.65f <= p.x + p.w) {
                            if (p.type == Platform.TYPE_FRAGILE) {
                                p.broken = true;
                                kiwiVy = -dp(660);
                                kiwiSquash = 1.20f;
                                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                            } else if (p.type == Platform.TYPE_SPRING) {
                                kiwiVy = -dp(1160);
                                kiwiSquash = 1.32f;
                                p.bounceAnim = 1f;
                                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                            } else {
                                kiwiVy = -dp(760);
                                kiwiSquash = 1.20f;
                                p.bounceAnim = 1f;
                                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                            }
                        }
                    }
                }

                // Follow kiwi upward with camera
                float anchorY = h * 0.42f;
                if (kiwiY - cameraY < anchorY) {
                    cameraY = kiwiY - anchorY;
                    float climbed = -cameraY;
                    if (climbed > maxHeight) {
                        maxHeight = climbed;
                        score = (int) (maxHeight / dp(14));
                        if (score > bestScore) {
                            bestScore = score;
                            saveBestScore(bestScore);
                        }
                    }
                }

                // Recycle offscreen platforms & generate higher ones
                float highestY = Float.MAX_VALUE;
                for (int i = platforms.size() - 1; i >= 0; i--) {
                    Platform p = platforms.get(i);
                    if (p.y - cameraY > h + dp(40)) {
                        platforms.remove(i);
                    } else if (p.y < highestY) {
                        highestY = p.y;
                    }
                }
                while (highestY > cameraY - dp(260)) {
                    float gap = dp(76 + random.nextInt(Math.min(54, 28 + score / 14)));
                    highestY -= gap;
                    platforms.add(createPlatform(w, highestY, score));
                }

                if (kiwiY - cameraY - halfH > h + dp(30)) {
                    gameOver = true;
                    saveBestScore(score);
                }
            }

            // Draw platforms
            for (int i = 0; i < platforms.size(); i++) {
                Platform p = platforms.get(i);
                if (p.broken) continue;
                float sy = p.y - cameraY + p.bounceAnim * dp(4);
                if (sy < -dp(30) || sy > h + dp(30)) continue;

                int pColor;
                if (p.type == Platform.TYPE_MOVING) {
                    pColor = isDark ? 0xFF4FC3F7 : 0xFF0288D1;
                } else if (p.type == Platform.TYPE_SPRING) {
                    pColor = isDark ? 0xFFFFB74D : 0xFFF57C00;
                } else if (p.type == Platform.TYPE_FRAGILE) {
                    pColor = ColorUtils.setAlphaComponent(textSec, 145);
                } else {
                    pColor = accent;
                }
                platPaint.setColor(pColor);
                rectF.set(p.x, sy, p.x + p.w, sy + p.h);
                canvas.drawRoundRect(rectF, p.h * 0.5f, p.h * 0.5f, platPaint);

                if (p.type == Platform.TYPE_SPRING) {
                    springPaint.setColor(onAccent);
                    float cx = p.x + p.w * 0.5f;
                    rectF.set(cx - dp(12), sy - dp(6), cx + dp(12), sy + dp(2));
                    canvas.drawRoundRect(rectF, dp(4), dp(4), springPaint);
                }
            }

            // Draw kiwi
            if (started && bmp != null && !bmp.isRecycled()) {
                float sy = Math.max(0.78f, Math.min(1.28f, kiwiSquash));
                float sx = 1f / sy;
                canvas.save();
                canvas.translate(kiwiX, kiwiY - cameraY);
                canvas.scale(kiwiFacing > 0 ? -sx : sx, sy);
                rectF.set(-halfW, -halfH, halfW, halfH);
                canvas.drawBitmap(bmp, null, rectF, bmpPaint);
                canvas.restore();
            }

            // Top HUD bar
            hudBgPaint.setColor(ColorUtils.blendARGB(isDark ? 0xFF1A2220 : 0xFFFFFFFF, accent, isDark ? 0.18f : 0.08f));
            hudRect.set(dp(16), dp(12), w - dp(16), dp(66));
            canvas.drawRoundRect(hudRect, dp(20), dp(20), hudBgPaint);

            textPaint.setColor(textPri);
            textPaint.setTextSize(dp(18));
            canvas.drawText("Высота: " + score, w * 0.24f, dp(45), textPaint);

            subTextPaint.setColor(accent);
            subTextPaint.setTypeface(AndroidUtilities.bold());
            subTextPaint.setTextSize(dp(14.5f));
            canvas.drawText("Рекорд: " + bestScore, w * 0.55f, dp(44), subTextPaint);

            // Tilt / Touch mode pill button
            modeRect.set(w - dp(116), dp(20), w - dp(24), dp(58));
            pillPaint.setColor(useTilt ? accent : ColorUtils.setAlphaComponent(accent, isDark ? 45 : 30));
            canvas.drawRoundRect(modeRect, dp(16), dp(16), pillPaint);
            subTextPaint.setColor(useTilt ? onAccent : accent);
            subTextPaint.setTextSize(dp(12.5f));
            canvas.drawText(useTilt ? "Гироскоп" : "Палец", modeRect.centerX(), modeRect.centerY() + dp(4.5f), subTextPaint);

            if (!started || gameOver) {
                float cy = h * 0.50f;
                hudRect.set(dp(32), cy - dp(112), w - dp(32), cy + dp(112));
                canvas.drawRoundRect(hudRect, dp(28), dp(28), hudBgPaint);

                textPaint.setColor(textPri);
                textPaint.setTextSize(dp(24));
                canvas.drawText(gameOver ? "Киви упал! 🥝" : "Kiwi Jump 🥝", w * 0.5f, cy - dp(50), textPaint);

                subTextPaint.setColor(textSec);
                subTextPaint.setTypeface(null);
                subTextPaint.setTextSize(dp(14));
                String desc = gameOver
                        ? ("Высота: " + score + "  •  Рекорд: " + bestScore)
                        : "Води пальцем или включи гироскоп сверху";
                canvas.drawText(desc, w * 0.5f, cy - dp(12), subTextPaint);

                btnPaint.setColor(accent);
                btnRect.set(w * 0.5f - dp(98), cy + dp(24), w * 0.5f + dp(98), cy + dp(74));
                canvas.drawRoundRect(btnRect, dp(25), dp(25), btnPaint);

                textPaint.setColor(onAccent);
                textPaint.setTextSize(dp(16));
                canvas.drawText(gameOver ? "Ещё раз" : "Прыгать!", w * 0.5f, cy + dp(55), textPaint);
            } else {
                postInvalidateOnAnimation();
            }
        }
    }
}
