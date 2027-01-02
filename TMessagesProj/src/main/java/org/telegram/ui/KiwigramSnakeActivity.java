package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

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

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Random;

/**
 * Kiwigram Material You Snake with smooth interpolated movement,
 * 2-step swipe input queue, golden bonus berries, and Walls / Wrap mode toggle.
 */
public class KiwigramSnakeActivity extends BaseFragment {

    private SnakeArenaView snakeView;

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("kiwigram_snake", Context.MODE_PRIVATE);
    }

    public static int getBestScore() {
        return Math.max(prefs().getInt("best_walls", 0), prefs().getInt("best_wrap", 0));
    }

    private static int getBestScore(boolean wrapMode) {
        return prefs().getInt(wrapMode ? "best_wrap" : "best_walls", 0);
    }

    private static void saveBestScore(boolean wrapMode, int score) {
        String key = wrapMode ? "best_wrap" : "best_walls";
        if (score > prefs().getInt(key, 0)) {
            prefs().edit().putInt(key, score).apply();
        }
    }

    @Override
    public boolean isSwipeBackEnabled(MotionEvent event) {
        return snakeView == null || !snakeView.isPlayingActive();
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Змейка M3 🐍");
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
        snakeView = new SnakeArenaView(context);
        root.addView(snakeView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = root;
        return fragmentView;
    }

    private static final class SnakeArenaView extends View {

        private static final int COLS = 15;
        private static final int ROWS = 21;

        // 0=right, 1=down, 2=left, 3=up
        private static final int[] DX = {1, 0, -1, 0};
        private static final int[] DY = {0, 1, 0, -1};

        private final ArrayList<int[]> snake = new ArrayList<>();
        private final ArrayList<int[]> prevSnake = new ArrayList<>();
        private final ArrayDeque<Integer> dirQueue = new ArrayDeque<>();
        private final Random random = new Random();

        private int dir = 0;
        private int foodX = 10, foodY = 10;
        private boolean hasBonus = false;
        private int bonusX = -1, bonusY = -1;
        private long bonusExpireMs = 0L;

        private boolean wrapWalls = false;
        private boolean started = false;
        private boolean gameOver = false;
        private int score = 0;
        private int bestScore = 0;

        private long lastTickMs = 0L;
        private float downX, downY;

        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint boardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint snakePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint eyePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint foodPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint hudBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        private final RectF rectF = new RectF();
        private final RectF hudRect = new RectF();
        private final RectF modeRect = new RectF();
        private final RectF btnRect = new RectF();

        private int cachedH = -1;
        private boolean cachedDark = false;
        private int cachedAccent = 0;

        SnakeArenaView(Context context) {
            super(context);
            wrapWalls = prefs().getBoolean("wrap_walls", false);
            bestScore = getBestScore(wrapWalls);
            textPaint.setTypeface(AndroidUtilities.bold());
            textPaint.setTextAlign(Paint.Align.CENTER);
            subPaint.setTextAlign(Paint.Align.CENTER);
            subPaint.setTypeface(AndroidUtilities.bold());
        }

        boolean isPlayingActive() {
            return started && !gameOver;
        }

        private void resetGame() {
            snake.clear();
            prevSnake.clear();
            dirQueue.clear();
            dir = 0;
            int sx = COLS / 2;
            int sy = ROWS / 2;
            for (int i = 0; i < 4; i++) {
                snake.add(new int[]{sx - i, sy});
                prevSnake.add(new int[]{sx - i, sy});
            }
            score = 0;
            bestScore = getBestScore(wrapWalls);
            hasBonus = false;
            gameOver = false;
            started = true;
            lastTickMs = SystemClock.uptimeMillis();
            spawnFood();
            invalidate();
        }

        private boolean occupies(int x, int y) {
            for (int i = 0; i < snake.size(); i++) {
                int[] s = snake.get(i);
                if (s[0] == x && s[1] == y) return true;
            }
            return false;
        }

        private void spawnFood() {
            for (int tries = 0; tries < 200; tries++) {
                int x = random.nextInt(COLS);
                int y = random.nextInt(ROWS);
                if (!occupies(x, y) && (!hasBonus || x != bonusX || y != bonusY)) {
                    foodX = x;
                    foodY = y;
                    return;
                }
            }
        }

        private void maybeSpawnBonus() {
            if (hasBonus || score == 0 || score % 5 != 0) return;
            for (int tries = 0; tries < 100; tries++) {
                int x = random.nextInt(COLS);
                int y = random.nextInt(ROWS);
                if (!occupies(x, y) && (x != foodX || y != foodY)) {
                    bonusX = x;
                    bonusY = y;
                    hasBonus = true;
                    bonusExpireMs = SystemClock.uptimeMillis() + 6500L;
                    return;
                }
            }
        }

        private void enqueueDir(int nextDir) {
            int refDir = dirQueue.isEmpty() ? dir : dirQueue.peekLast();
            if (nextDir == refDir || (nextDir + 2) % 4 == refDir) return;
            if (dirQueue.size() < 2) {
                dirQueue.addLast(nextDir);
            }
        }

        private long getStepMs() {
            return Math.max(76L, 148L - score * 2L);
        }

        private void step() {
            if (!dirQueue.isEmpty()) {
                dir = dirQueue.pollFirst();
            }

            prevSnake.clear();
            for (int i = 0; i < snake.size(); i++) {
                int[] s = snake.get(i);
                prevSnake.add(new int[]{s[0], s[1]});
            }

            int[] head = snake.get(0);
            int nx = head[0] + DX[dir];
            int ny = head[1] + DY[dir];

            if (wrapWalls) {
                nx = (nx + COLS) % COLS;
                ny = (ny + ROWS) % ROWS;
            } else if (nx < 0 || nx >= COLS || ny < 0 || ny >= ROWS) {
                gameOver = true;
                performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                saveBestScore(wrapWalls, score);
                return;
            }

            boolean ateFood = (nx == foodX && ny == foodY);
            boolean ateBonus = hasBonus && (nx == bonusX && ny == bonusY);
            int checkLimit = (ateFood || ateBonus) ? snake.size() : snake.size() - 1;
            for (int i = 0; i < checkLimit; i++) {
                int[] s = snake.get(i);
                if (s[0] == nx && s[1] == ny) {
                    gameOver = true;
                    performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                    saveBestScore(wrapWalls, score);
                    return;
                }
            }

            snake.add(0, new int[]{nx, ny});
            if (ateFood) {
                score++;
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                if (score > bestScore) {
                    bestScore = score;
                    saveBestScore(wrapWalls, bestScore);
                }
                spawnFood();
                maybeSpawnBonus();
            } else if (ateBonus) {
                score += 3;
                hasBonus = false;
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                if (score > bestScore) {
                    bestScore = score;
                    saveBestScore(wrapWalls, bestScore);
                }
            } else {
                snake.remove(snake.size() - 1);
            }

            if (hasBonus && SystemClock.uptimeMillis() > bonusExpireMs) {
                hasBonus = false;
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            float tx = event.getX();
            float ty = event.getY();

            if (action == MotionEvent.ACTION_DOWN) {
                if (modeRect.contains(tx, ty)) {
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    wrapWalls = !wrapWalls;
                    prefs().edit().putBoolean("wrap_walls", wrapWalls).apply();
                    bestScore = getBestScore(wrapWalls);
                    if (started && !gameOver) {
                        resetGame();
                    } else {
                        invalidate();
                    }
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
                downX = tx;
                downY = ty;
                return true;
            } else if (action == MotionEvent.ACTION_MOVE) {
                if (started && !gameOver) {
                    float dx = tx - downX;
                    float dy = ty - downY;
                    float thresh = dp(18);
                    if (Math.abs(dx) > thresh || Math.abs(dy) > thresh) {
                        if (Math.abs(dx) > Math.abs(dy)) {
                            enqueueDir(dx > 0 ? 0 : 2);
                        } else {
                            enqueueDir(dy > 0 ? 1 : 3);
                        }
                        downX = tx;
                        downY = ty;
                    }
                }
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
                int topC = ColorUtils.blendARGB(isDark ? 0xFF0E1310 : 0xFFF4F8F5, accent, isDark ? 0.16f : 0.08f);
                int botC = ColorUtils.blendARGB(isDark ? 0xFF131B16 : 0xFFEAF2EC, accent, isDark ? 0.10f : 0.05f);
                bgPaint.setShader(new LinearGradient(0, 0, 0, h, topC, botC, Shader.TileMode.CLAMP));
            }
            canvas.drawRect(0, 0, w, h, bgPaint);

            // Top HUD bar
            hudBgPaint.setColor(ColorUtils.blendARGB(isDark ? 0xFF1A2220 : 0xFFFFFFFF, accent, isDark ? 0.16f : 0.07f));
            hudRect.set(dp(16), dp(12), w - dp(16), dp(66));
            canvas.drawRoundRect(hudRect, dp(20), dp(20), hudBgPaint);

            textPaint.setColor(textPri);
            textPaint.setTextSize(dp(18));
            canvas.drawText("Счёт: " + score, w * 0.22f, dp(45), textPaint);

            subPaint.setColor(accent);
            subPaint.setTextSize(dp(14.5f));
            canvas.drawText("Рекорд: " + bestScore, w * 0.52f, dp(44), subPaint);

            modeRect.set(w - dp(122), dp(20), w - dp(24), dp(58));
            pillPaint.setColor(wrapWalls ? accent : ColorUtils.setAlphaComponent(accent, isDark ? 45 : 30));
            canvas.drawRoundRect(modeRect, dp(16), dp(16), pillPaint);
            subPaint.setColor(wrapWalls ? onAccent : accent);
            subPaint.setTextSize(dp(12));
            canvas.drawText(wrapWalls ? "Без стен" : "Со стенами", modeRect.centerX(), modeRect.centerY() + dp(4.5f), subPaint);

            // Arena bounds
            float availTop = dp(78);
            float availW = w - dp(28);
            float availH = h - availTop - dp(20);
            float cell = Math.min(availW / COLS, availH / ROWS);
            float boardW = cell * COLS;
            float boardH = cell * ROWS;
            float bx = (w - boardW) * 0.5f;
            float by = availTop + (availH - boardH) * 0.5f;

            boardPaint.setColor(ColorUtils.blendARGB(isDark ? 0xFF151D19 : 0xFFE3ECE6, accent, isDark ? 0.12f : 0.07f));
            rectF.set(bx - dp(6), by - dp(6), bx + boardW + dp(6), by + boardH + dp(6));
            canvas.drawRoundRect(rectF, dp(22), dp(22), boardPaint);

            // Subtle dot grid
            gridPaint.setColor(ColorUtils.setAlphaComponent(isDark ? 0xFFFFFFFF : 0xFF000000, isDark ? 14 : 12));
            for (int r = 0; r < ROWS; r++) {
                for (int c = 0; c < COLS; c++) {
                    canvas.drawCircle(bx + (c + 0.5f) * cell, by + (r + 0.5f) * cell, dp(1.2f), gridPaint);
                }
            }

            float frac = 1f;
            if (started && !gameOver) {
                long now = SystemClock.uptimeMillis();
                long stepMs = getStepMs();
                while (now - lastTickMs >= stepMs && !gameOver) {
                    lastTickMs += stepMs;
                    step();
                    stepMs = getStepMs();
                }
                frac = Math.min(1f, Math.max(0f, (now - lastTickMs) / (float) stepMs));
            }

            // Draw kiwi food
            if (started) {
                float pulse = 1f + 0.10f * (float) Math.sin(SystemClock.uptimeMillis() * 0.008);
                float fx = bx + (foodX + 0.5f) * cell;
                float fy = by + (foodY + 0.5f) * cell;
                foodPaint.setColor(0xFF43A047);
                canvas.drawCircle(fx, fy, cell * 0.40f * pulse, foodPaint);
                foodPaint.setColor(0xFFC5E1A5);
                canvas.drawCircle(fx, fy, cell * 0.22f * pulse, foodPaint);

                if (hasBonus) {
                    float bfx = bx + (bonusX + 0.5f) * cell;
                    float bfy = by + (bonusY + 0.5f) * cell;
                    foodPaint.setColor(0xFFFFB300);
                    canvas.drawCircle(bfx, bfy, cell * 0.44f * pulse, foodPaint);
                    foodPaint.setColor(0xFFFFF8E1);
                    canvas.drawCircle(bfx, bfy, cell * 0.20f * pulse, foodPaint);
                }

                // Draw smoothly interpolated rounded snake
                int segCount = snake.size();
                int tailCol = ColorUtils.blendARGB(accent, isDark ? 0xFF80CBC4 : 0xFF2E7D32, 0.45f);
                for (int i = segCount - 1; i >= 0; i--) {
                    int[] cur = snake.get(i);
                    int[] prv = i < prevSnake.size() ? prevSnake.get(i) : cur;
                    float ix, iy;
                    if (Math.abs(cur[0] - prv[0]) > 1 || Math.abs(cur[1] - prv[1]) > 1) {
                        ix = cur[0];
                        iy = cur[1];
                    } else {
                        ix = prv[0] + (cur[0] - prv[0]) * frac;
                        iy = prv[1] + (cur[1] - prv[1]) * frac;
                    }
                    float cx = bx + (ix + 0.5f) * cell;
                    float cy = by + (iy + 0.5f) * cell;
                    float t = segCount <= 1 ? 0f : i / (float) (segCount - 1);
                    snakePaint.setColor(ColorUtils.blendARGB(accent, tailCol, t));
                    float rad = cell * (i == 0 ? 0.48f : (0.44f - 0.10f * t));
                    canvas.drawCircle(cx, cy, rad, snakePaint);

                    if (i == 0) {
                        // Cute eyes looking in movement direction
                        eyePaint.setColor(onAccent);
                        float ex = DX[dir] * cell * 0.14f;
                        float ey = DY[dir] * cell * 0.14f;
                        float px = -DY[dir] * cell * 0.16f;
                        float py = DX[dir] * cell * 0.16f;
                        canvas.drawCircle(cx + ex + px, cy + ey + py, cell * 0.09f, eyePaint);
                        canvas.drawCircle(cx + ex - px, cy + ey - py, cell * 0.09f, eyePaint);
                    }
                }
            }

            if (!started || gameOver) {
                float cy = h * 0.52f;
                hudRect.set(dp(34), cy - dp(108), w - dp(34), cy + dp(108));
                canvas.drawRoundRect(hudRect, dp(28), dp(28), hudBgPaint);

                textPaint.setColor(textPri);
                textPaint.setTextSize(dp(24));
                canvas.drawText(gameOver ? "Врезался! 🐍" : "Змейка M3 🐍", w * 0.5f, cy - dp(48), textPaint);

                subPaint.setColor(textSec);
                subPaint.setTextSize(dp(14));
                String desc = gameOver
                        ? ("Счёт: " + score + "  •  Рекорд: " + bestScore)
                        : "Свайпай в любую сторону, собирай киви";
                canvas.drawText(desc, w * 0.5f, cy - dp(12), subPaint);

                pillPaint.setColor(accent);
                btnRect.set(w * 0.5f - dp(96), cy + dp(22), w * 0.5f + dp(96), cy + dp(72));
                canvas.drawRoundRect(btnRect, dp(25), dp(25), pillPaint);

                textPaint.setColor(onAccent);
                textPaint.setTextSize(dp(16));
                canvas.drawText(gameOver ? "Ещё раз" : "Старт!", w * 0.5f, cy + dp(53), textPaint);
            } else {
                postInvalidateOnAnimation();
            }
        }
    }
}
