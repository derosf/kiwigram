package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.content.Context;
import android.content.SharedPreferences;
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
import org.telegram.ui.Components.LayoutHelper;

/**
 * Kiwigram Material You Air Hockey:
 * Full multi-touch 2-player mode on a single phone, or solo vs Bot (Easy / Hard).
 */
public class KiwigramHockeyActivity extends BaseFragment {

    private HockeyArenaView arenaView;

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("kiwigram_hockey", Context.MODE_PRIVATE);
    }

    public static int getWins() {
        return prefs().getInt("wins", 0);
    }

    private static void addWin() {
        prefs().edit().putInt("wins", getWins() + 1).apply();
    }

    @Override
    public boolean isSwipeBackEnabled(MotionEvent event) {
        return arenaView == null || !arenaView.isPlayingActive();
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Аэрохоккей 🏒");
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
        arenaView = new HockeyArenaView(context);
        root.addView(arenaView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = root;
        return fragmentView;
    }

    private static final class HockeyArenaView extends View {

        private static final int WIN_SCORE = 7;
        private static final int MODE_BOT_EASY = 0;
        private static final int MODE_BOT_HARD = 1;
        private static final int MODE_2P = 2;

        private int mode = MODE_BOT_EASY;
        private boolean started = false;
        private boolean matchOver = false;
        private int scoreBot = 0; // top player
        private int scorePlayer = 0; // bottom player
        private long goalFlashMs = 0L;
        private int goalFlashColor = 0;

        // Positions & velocities in px
        private float puckX, puckY, puckVx, puckVy;
        private float p1X, p1Y, p1PrevX, p1PrevY, p1Vx, p1Vy; // bottom
        private float p2X, p2Y, p2PrevX, p2PrevY, p2Vx, p2Vy; // top
        private int p1PointerId = -1;
        private int p2PointerId = -1;

        private final float[] trailX = new float[10];
        private final float[] trailY = new float[10];
        private int trailCount = 0;

        private long lastFrameMs = 0L;
        private float fieldL, fieldT, fieldR, fieldB;

        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint puckPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint malletPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint hudPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        private final RectF rectF = new RectF();
        private final RectF modeRect = new RectF();
        private final RectF btnRect = new RectF();

        private int cachedH = -1;
        private boolean cachedDark = false;
        private int cachedAccent = 0;

        HockeyArenaView(Context context) {
            super(context);
            mode = prefs().getInt("mode", MODE_BOT_EASY);
            linePaint.setStyle(Paint.Style.STROKE);
            linePaint.setStrokeWidth(dpf2(2.2f));
            ringPaint.setStyle(Paint.Style.STROKE);
            ringPaint.setStrokeWidth(dp(3));
            textPaint.setTypeface(AndroidUtilities.bold());
            textPaint.setTextAlign(Paint.Align.CENTER);
            subPaint.setTypeface(AndroidUtilities.bold());
            subPaint.setTextAlign(Paint.Align.CENTER);
        }

        boolean isPlayingActive() {
            return started && !matchOver;
        }

        private float malletRadius() {
            return dp(30);
        }

        private float puckRadius() {
            return dp(17);
        }

        private float goalHalfWidth() {
            return Math.max(dp(56), (fieldR - fieldL) * 0.24f);
        }

        private void startMatch() {
            scoreBot = 0;
            scorePlayer = 0;
            matchOver = false;
            started = true;
            p1PointerId = -1;
            p2PointerId = -1;
            resetPositions(0);
            lastFrameMs = 0L;
            invalidate();
        }

        private void resetPositions(int serveToward) {
            float cx = (fieldL + fieldR) * 0.5f;
            float cy = (fieldT + fieldB) * 0.5f;
            float fh = fieldB - fieldT;
            p1X = p1PrevX = cx;
            p1Y = p1PrevY = fieldB - fh * 0.16f;
            p1Vx = p1Vy = 0f;

            p2X = p2PrevX = cx;
            p2Y = p2PrevY = fieldT + fh * 0.16f;
            p2Vx = p2Vy = 0f;

            puckX = cx;
            puckY = cy + (serveToward > 0 ? dp(48) : (serveToward < 0 ? -dp(48) : 0f));
            puckVx = 0f;
            puckVy = 0f;
            trailCount = 0;
        }

        private void clampMallet(boolean isBottom) {
            float mr = malletRadius();
            float midY = (fieldT + fieldB) * 0.5f;
            if (isBottom) {
                p1X = Math.max(fieldL + mr, Math.min(fieldR - mr, p1X));
                p1Y = Math.max(midY + mr, Math.min(fieldB - mr, p1Y));
            } else {
                p2X = Math.max(fieldL + mr, Math.min(fieldR - mr, p2X));
                p2Y = Math.max(fieldT + mr, Math.min(midY - mr, p2Y));
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            int idx = event.getActionIndex();
            int pid = event.getPointerId(idx);
            float tx = event.getX(idx);
            float ty = event.getY(idx);

            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
                if (action == MotionEvent.ACTION_DOWN && modeRect.contains(tx, ty)) {
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    mode = (mode + 1) % 3;
                    prefs().edit().putInt("mode", mode).apply();
                    if (started) {
                        startMatch();
                    } else {
                        invalidate();
                    }
                    return true;
                }
                if (!started || matchOver) {
                    if (action == MotionEvent.ACTION_DOWN && (!started || btnRect.contains(tx, ty) || ty > getHeight() * 0.42f)) {
                        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                        startMatch();
                    }
                    return true;
                }
                if (getParent() != null) {
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                float midY = (fieldT + fieldB) * 0.5f;
                if (ty >= midY) {
                    if (p1PointerId == -1) {
                        p1PointerId = pid;
                        p1X = tx;
                        p1Y = ty;
                        clampMallet(true);
                    }
                } else if (mode == MODE_2P) {
                    if (p2PointerId == -1) {
                        p2PointerId = pid;
                        p2X = tx;
                        p2Y = ty;
                        clampMallet(false);
                    }
                }
                return true;
            } else if (action == MotionEvent.ACTION_MOVE) {
                if (started && !matchOver) {
                    for (int i = 0; i < event.getPointerCount(); i++) {
                        int id = event.getPointerId(i);
                        if (id == p1PointerId) {
                            p1X = event.getX(i);
                            p1Y = event.getY(i);
                            clampMallet(true);
                        } else if (id == p2PointerId && mode == MODE_2P) {
                            p2X = event.getX(i);
                            p2Y = event.getY(i);
                            clampMallet(false);
                        }
                    }
                }
                return true;
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP || action == MotionEvent.ACTION_CANCEL) {
                if (action == MotionEvent.ACTION_CANCEL) {
                    p1PointerId = -1;
                    p2PointerId = -1;
                } else {
                    if (pid == p1PointerId) p1PointerId = -1;
                    if (pid == p2PointerId) p2PointerId = -1;
                }
                return true;
            }
            return super.onTouchEvent(event);
        }

        private void resolveMalletCollision(float mx, float my, float mvx, float mvy) {
            float dx = puckX - mx;
            float dy = puckY - my;
            float minDist = malletRadius() + puckRadius();
            float distSq = dx * dx + dy * dy;
            if (distSq < minDist * minDist && distSq > 0.0001f) {
                float dist = (float) Math.sqrt(distSq);
                float nx = dx / dist;
                float ny = dy / dist;
                puckX = mx + nx * (minDist + 1f);
                puckY = my + ny * (minDist + 1f);

                float rvx = puckVx - mvx;
                float rvy = puckVy - mvy;
                float velAlongNormal = rvx * nx + rvy * ny;
                if (velAlongNormal < 0f) {
                    float restitution = 0.92f;
                    puckVx -= (1f + restitution) * velAlongNormal * nx;
                    puckVy -= (1f + restitution) * velAlongNormal * ny;
                }
                // Add mallet push impulse
                puckVx += mvx * 0.45f + nx * dp(110);
                puckVy += mvy * 0.45f + ny * dp(110);

                float speed = (float) Math.hypot(puckVx, puckVy);
                float maxSpeed = dp(1280);
                if (speed > maxSpeed) {
                    puckVx = puckVx / speed * maxSpeed;
                    puckVy = puckVy / speed * maxSpeed;
                }
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            }
        }

        private void stepPhysics(float dt, int accent) {
            float midY = (fieldT + fieldB) * 0.5f;
            float cx = (fieldL + fieldR) * 0.5f;

            // Bottom player velocity estimate
            p1Vx = (p1X - p1PrevX) / Math.max(0.005f, dt);
            p1Vy = (p1Y - p1PrevY) / Math.max(0.005f, dt);
            p1PrevX = p1X;
            p1PrevY = p1Y;

            // Top player (Bot AI or 2nd human)
            if (mode != MODE_2P) {
                float aiSpeed = dp(mode == MODE_BOT_HARD ? 560 : 350);
                float targetX;
                float targetY;
                if (puckY < midY + dp(20)) {
                    targetX = puckX;
                    targetY = Math.min(midY - malletRadius() - dp(4), Math.max(fieldT + malletRadius() + dp(10), puckY - dp(6)));
                } else {
                    targetX = cx + (puckX - cx) * 0.45f;
                    targetY = fieldT + (fieldB - fieldT) * 0.14f;
                }
                float dx = targetX - p2X;
                float dy = targetY - p2Y;
                float dist = (float) Math.hypot(dx, dy);
                if (dist > 1f) {
                    float move = Math.min(dist, aiSpeed * dt);
                    p2X += (dx / dist) * move;
                    p2Y += (dy / dist) * move;
                }
                clampMallet(false);
            }
            p2Vx = (p2X - p2PrevX) / Math.max(0.005f, dt);
            p2Vy = (p2Y - p2PrevY) / Math.max(0.005f, dt);
            p2PrevX = p2X;
            p2PrevY = p2Y;

            // Substep puck for crisp collisions
            int subSteps = 2;
            float subDt = dt / subSteps;
            float pr = puckRadius();
            float gHalf = goalHalfWidth();
            for (int s = 0; s < subSteps; s++) {
                puckX += puckVx * subDt;
                puckY += puckVy * subDt;
                float drag = (float) Math.pow(0.74, subDt);
                puckVx *= drag;
                puckVy *= drag;

                // Left / Right wall bounce
                if (puckX - pr < fieldL) {
                    puckX = fieldL + pr;
                    puckVx = Math.abs(puckVx) * 0.90f;
                } else if (puckX + pr > fieldR) {
                    puckX = fieldR - pr;
                    puckVx = -Math.abs(puckVx) * 0.90f;
                }

                boolean inGoalX = Math.abs(puckX - cx) < gHalf - pr * 0.45f;
                // Top wall / Goal
                if (puckY - pr < fieldT) {
                    if (inGoalX) {
                        scorePlayer++;
                        goalFlashMs = SystemClock.uptimeMillis();
                        goalFlashColor = accent;
                        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                        if (scorePlayer >= WIN_SCORE) {
                            matchOver = true;
                            if (mode != MODE_2P) addWin();
                        } else {
                            resetPositions(-1);
                        }
                        return;
                    } else {
                        puckY = fieldT + pr;
                        puckVy = Math.abs(puckVy) * 0.90f;
                    }
                }
                // Bottom wall / Goal
                if (puckY + pr > fieldB) {
                    if (inGoalX) {
                        scoreBot++;
                        goalFlashMs = SystemClock.uptimeMillis();
                        goalFlashColor = 0xFFEF5350;
                        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                        if (scoreBot >= WIN_SCORE) {
                            matchOver = true;
                        } else {
                            resetPositions(1);
                        }
                        return;
                    } else {
                        puckY = fieldB - pr;
                        puckVy = -Math.abs(puckVy) * 0.90f;
                    }
                }

                resolveMalletCollision(p1X, p1Y, p1Vx, p1Vy);
                resolveMalletCollision(p2X, p2Y, p2Vx, p2Vy);
            }

            // Record puck trail
            for (int i = Math.min(trailCount, trailX.length - 1); i > 0; i--) {
                trailX[i] = trailX[i - 1];
                trailY[i] = trailY[i - 1];
            }
            trailX[0] = puckX;
            trailY[0] = puckY;
            if (trailCount < trailX.length) trailCount++;
        }

        private String modeLabel() {
            if (mode == MODE_2P) return "2 игрока";
            return mode == MODE_BOT_HARD ? "Бот: Профи" : "Бот: Лёгкий";
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            fieldL = dp(14);
            fieldT = dp(64);
            fieldR = w - dp(14);
            fieldB = h - dp(14);

            boolean isDark = Theme.isCurrentThemeDark();
            int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
            int topColor = isDark ? 0xFFFF7043 : 0xFFE53935;
            int onAccent = KiwigramThemeConfig.getOnAccentColor(accent);
            int textPri = isDark ? 0xFFF3F7F4 : 0xFF141916;
            int textSec = isDark ? 0xB8D0DDD4 : 0xB848564D;

            if (cachedH != h || cachedDark != isDark || cachedAccent != accent) {
                cachedH = h;
                cachedDark = isDark;
                cachedAccent = accent;
                int topC = ColorUtils.blendARGB(isDark ? 0xFF0E1316 : 0xFFF2F6F8, accent, isDark ? 0.14f : 0.06f);
                int botC = ColorUtils.blendARGB(isDark ? 0xFF131A1D : 0xFFE7EFF2, accent, isDark ? 0.10f : 0.05f);
                bgPaint.setShader(new LinearGradient(0, 0, 0, h, topC, botC, Shader.TileMode.CLAMP));
            }
            canvas.drawRect(0, 0, w, h, bgPaint);

            // Top bar: score & mode toggle
            hudPaint.setColor(ColorUtils.blendARGB(isDark ? 0xFF1B2326 : 0xFFFFFFFF, accent, isDark ? 0.16f : 0.06f));
            rectF.set(dp(14), dp(8), w - dp(14), dp(54));
            canvas.drawRoundRect(rectF, dp(18), dp(18), hudPaint);

            textPaint.setColor(topColor);
            textPaint.setTextSize(dp(18));
            canvas.drawText(String.valueOf(scoreBot), w * 0.17f, dp(37), textPaint);
            textPaint.setColor(textSec);
            canvas.drawText(":", w * 0.25f, dp(36), textPaint);
            textPaint.setColor(accent);
            canvas.drawText(String.valueOf(scorePlayer), w * 0.33f, dp(37), textPaint);

            modeRect.set(w - dp(142), dp(14), w - dp(22), dp(48));
            pillPaint.setColor(ColorUtils.setAlphaComponent(accent, isDark ? 46 : 30));
            canvas.drawRoundRect(modeRect, dp(15), dp(15), pillPaint);
            subPaint.setColor(accent);
            subPaint.setTextSize(dp(12.5f));
            canvas.drawText(modeLabel(), modeRect.centerX(), modeRect.centerY() + dp(4.5f), subPaint);

            // Rink surface & markings
            float cx = (fieldL + fieldR) * 0.5f;
            float cy = (fieldT + fieldB) * 0.5f;
            float gHalf = goalHalfWidth();

            int rinkBg = ColorUtils.blendARGB(isDark ? 0xFF131B1F : 0xFFFCFEFF, accent, isDark ? 0.08f : 0.04f);
            hudPaint.setColor(rinkBg);
            rectF.set(fieldL, fieldT, fieldR, fieldB);
            canvas.drawRoundRect(rectF, dp(24), dp(24), hudPaint);

            linePaint.setColor(ColorUtils.setAlphaComponent(accent, isDark ? 70 : 55));
            canvas.drawRoundRect(rectF, dp(24), dp(24), linePaint);
            canvas.drawLine(fieldL + dp(6), cy, fieldR - dp(6), cy, linePaint);
            canvas.drawCircle(cx, cy, dp(46), linePaint);

            // Goals
            pillPaint.setColor(ColorUtils.setAlphaComponent(topColor, 180));
            rectF.set(cx - gHalf, fieldT - dp(3), cx + gHalf, fieldT + dp(6));
            canvas.drawRoundRect(rectF, dp(4), dp(4), pillPaint);

            pillPaint.setColor(ColorUtils.setAlphaComponent(accent, 180));
            rectF.set(cx - gHalf, fieldB - dp(6), cx + gHalf, fieldB + dp(3));
            canvas.drawRoundRect(rectF, dp(4), dp(4), pillPaint);

            // Goal flash
            long now = SystemClock.uptimeMillis();
            if (goalFlashMs > 0 && now - goalFlashMs < 320L) {
                float a = 1f - (now - goalFlashMs) / 320f;
                pillPaint.setColor(ColorUtils.setAlphaComponent(goalFlashColor, (int) (a * 64)));
                rectF.set(fieldL, fieldT, fieldR, fieldB);
                canvas.drawRoundRect(rectF, dp(24), dp(24), pillPaint);
            }

            if (started && !matchOver) {
                float dt = lastFrameMs == 0L ? 0.016f : Math.min(0.035f, Math.max(0.002f, (now - lastFrameMs) / 1000f));
                lastFrameMs = now;
                stepPhysics(dt, accent);
            }

            if (started) {
                // Puck trail
                float pr = puckRadius();
                for (int i = trailCount - 1; i >= 1; i--) {
                    float t = 1f - (i / (float) trailCount);
                    puckPaint.setColor(ColorUtils.setAlphaComponent(accent, (int) (t * 60)));
                    canvas.drawCircle(trailX[i], trailY[i], pr * (0.5f + 0.45f * t), puckPaint);
                }

                // Puck
                puckPaint.setColor(textPri);
                canvas.drawCircle(puckX, puckY, pr, puckPaint);
                ringPaint.setColor(accent);
                canvas.drawCircle(puckX, puckY, pr * 0.56f, ringPaint);

                // Top mallet (Bot / Player 2)
                float mr = malletRadius();
                malletPaint.setColor(topColor);
                canvas.drawCircle(p2X, p2Y, mr, malletPaint);
                ringPaint.setColor(0xFFFFFFFF);
                canvas.drawCircle(p2X, p2Y, mr * 0.52f, ringPaint);

                // Bottom mallet (Player 1)
                malletPaint.setColor(accent);
                canvas.drawCircle(p1X, p1Y, mr, malletPaint);
                ringPaint.setColor(onAccent);
                canvas.drawCircle(p1X, p1Y, mr * 0.52f, ringPaint);
            }

            if (!started || matchOver) {
                hudPaint.setColor(ColorUtils.setAlphaComponent(
                        ColorUtils.blendARGB(isDark ? 0xFF1A2226 : 0xFFFFFFFF, accent, isDark ? 0.16f : 0.07f), 240));
                rectF.set(dp(30), cy - dp(112), w - dp(30), cy + dp(112));
                canvas.drawRoundRect(rectF, dp(28), dp(28), hudPaint);

                textPaint.setColor(textPri);
                textPaint.setTextSize(dp(23));
                String title;
                if (!started) {
                    title = "Аэрохоккей 🏒";
                } else if (mode == MODE_2P) {
                    title = scorePlayer > scoreBot ? "Победил нижний! 🏆" : "Победил верхний! 🏆";
                } else {
                    title = scorePlayer > scoreBot ? "Ты победил! 🏆" : "Бот выиграл 🤖";
                }
                canvas.drawText(title, cx, cy - dp(48), textPaint);

                subPaint.setColor(textSec);
                subPaint.setTextSize(dp(14));
                String desc = matchOver
                        ? ("Счёт " + scoreBot + " : " + scorePlayer + "  •  Побед над ботом: " + getWins())
                        : ("Игра до " + WIN_SCORE + " голов • Режим: " + modeLabel());
                canvas.drawText(desc, cx, cy - dp(12), subPaint);

                pillPaint.setColor(accent);
                btnRect.set(cx - dp(96), cy + dp(24), cx + dp(96), cy + dp(74));
                canvas.drawRoundRect(btnRect, dp(25), dp(25), pillPaint);

                textPaint.setColor(onAccent);
                textPaint.setTextSize(dp(16));
                canvas.drawText(matchOver ? "Реванш!" : "Играть!", cx, cy + dp(55), textPaint);
            } else {
                postInvalidateOnAnimation();
            }
        }
    }
}
