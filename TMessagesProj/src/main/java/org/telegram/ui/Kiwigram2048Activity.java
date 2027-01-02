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

import java.util.ArrayList;
import java.util.Random;

/**
 * Kiwigram Material You 2048 with spring pop animations, 1-step undo,
 * classic numbers or Kiwi Evolution emoji mode, and persistent board saving.
 */
public class Kiwigram2048Activity extends BaseFragment {

    private Board2048View boardView;

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("kiwigram_2048", Context.MODE_PRIVATE);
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
        return false;
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("2048 Material You");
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
        boardView = new Board2048View(context);
        root.addView(boardView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = root;
        return fragmentView;
    }

    @Override
    public void onPause() {
        super.onPause();
        if (boardView != null) {
            boardView.saveState();
        }
    }

    private static final class Board2048View extends View {

        private static final int N = 4;
        private static final String[] KIWI_STAGES = {
                "", "🥚", "🐣", "🌱", "🥝", "🐦", "🦜", "🦚", "👑", "💎", "⚡", "🔥", "🌌"
        };

        private final int[][] grid = new int[N][N];
        private final int[][] prevGrid = new int[N][N];
        private final float[][] popScale = new float[N][N];
        private final Random random = new Random();

        private int score = 0;
        private int prevScore = 0;
        private int bestScore = getBestScore();
        private boolean hasUndo = false;
        private boolean gameOver = false;
        private boolean won2048 = false;
        private boolean kiwiMode = false;

        private float downX, downY;
        private boolean swiped = false;
        private long lastFrameMs = 0L;

        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint cellPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tilePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint btnPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        private final RectF rectF = new RectF();
        private final RectF undoRect = new RectF();
        private final RectF modeRect = new RectF();
        private final RectF resetRect = new RectF();
        private final RectF overBtnRect = new RectF();

        private int cachedH = -1;
        private boolean cachedDark = false;
        private int cachedAccent = 0;

        Board2048View(Context context) {
            super(context);
            textPaint.setTypeface(AndroidUtilities.bold());
            textPaint.setTextAlign(Paint.Align.CENTER);
            subPaint.setTextAlign(Paint.Align.CENTER);
            subPaint.setTypeface(AndroidUtilities.bold());
            kiwiMode = prefs().getBoolean("kiwi_mode", false);
            if (!loadState()) {
                startNewGame();
            }
        }

        private void startNewGame() {
            for (int r = 0; r < N; r++) {
                for (int c = 0; c < N; c++) {
                    grid[r][c] = 0;
                    popScale[r][c] = 1f;
                }
            }
            score = 0;
            hasUndo = false;
            gameOver = false;
            won2048 = false;
            spawnTile();
            spawnTile();
            saveState();
            invalidate();
        }

        void saveState() {
            StringBuilder sb = new StringBuilder();
            for (int r = 0; r < N; r++) {
                for (int c = 0; c < N; c++) {
                    if (sb.length() > 0) sb.append(',');
                    sb.append(grid[r][c]);
                }
            }
            prefs().edit()
                    .putString("board", sb.toString())
                    .putInt("score", score)
                    .putBoolean("kiwi_mode", kiwiMode)
                    .putBoolean("game_over", gameOver)
                    .apply();
        }

        private boolean loadState() {
            String saved = prefs().getString("board", null);
            if (saved == null || saved.isEmpty()) return false;
            String[] parts = saved.split(",");
            if (parts.length != N * N) return false;
            int nonZero = 0;
            try {
                for (int i = 0; i < N * N; i++) {
                    int val = Integer.parseInt(parts[i]);
                    grid[i / N][i % N] = val;
                    popScale[i / N][i % N] = 1f;
                    if (val > 0) nonZero++;
                }
                score = prefs().getInt("score", 0);
                gameOver = prefs().getBoolean("game_over", false);
                return nonZero > 0;
            } catch (Exception e) {
                return false;
            }
        }

        private void spawnTile() {
            ArrayList<Integer> empty = new ArrayList<>();
            for (int r = 0; r < N; r++) {
                for (int c = 0; c < N; c++) {
                    if (grid[r][c] == 0) empty.add(r * N + c);
                }
            }
            if (empty.isEmpty()) return;
            int pick = empty.get(random.nextInt(empty.size()));
            int r = pick / N, c = pick % N;
            grid[r][c] = random.nextFloat() < 0.9f ? 2 : 4;
            popScale[r][c] = 0.25f;
        }

        private void backupForUndo() {
            for (int r = 0; r < N; r++) {
                System.arraycopy(grid[r], 0, prevGrid[r], 0, N);
            }
            prevScore = score;
        }

        private void undo() {
            if (!hasUndo) return;
            for (int r = 0; r < N; r++) {
                System.arraycopy(prevGrid[r], 0, grid[r], 0, N);
                for (int c = 0; c < N; c++) popScale[r][c] = 1f;
            }
            score = prevScore;
            hasUndo = false;
            gameOver = false;
            saveState();
            invalidate();
        }

        private boolean canMove() {
            for (int r = 0; r < N; r++) {
                for (int c = 0; c < N; c++) {
                    if (grid[r][c] == 0) return true;
                    if (r + 1 < N && grid[r][c] == grid[r + 1][c]) return true;
                    if (c + 1 < N && grid[r][c] == grid[r][c + 1]) return true;
                }
            }
            return false;
        }

        // dir: 0=left, 1=right, 2=up, 3=down
        private void move(int dir) {
            if (gameOver) return;
            backupForUndo();
            boolean moved = false;
            boolean mergedAny = false;

            for (int i = 0; i < N; i++) {
                int[] line = new int[N];
                for (int j = 0; j < N; j++) {
                    int r = (dir == 0 || dir == 1) ? i : (dir == 2 ? j : N - 1 - j);
                    int c = (dir == 2 || dir == 3) ? i : (dir == 0 ? j : N - 1 - j);
                    line[j] = grid[r][c];
                }

                int[] out = new int[N];
                boolean[] mergedMask = new boolean[N];
                int write = 0;
                for (int j = 0; j < N; j++) {
                    if (line[j] == 0) continue;
                    if (write > 0 && out[write - 1] == line[j] && !mergedMask[write - 1]) {
                        out[write - 1] *= 2;
                        mergedMask[write - 1] = true;
                        score += out[write - 1];
                        if (out[write - 1] >= 2048) won2048 = true;
                        mergedAny = true;
                        moved = true;
                    } else {
                        if (write != j) moved = true;
                        out[write++] = line[j];
                    }
                }

                for (int j = 0; j < N; j++) {
                    int r = (dir == 0 || dir == 1) ? i : (dir == 2 ? j : N - 1 - j);
                    int c = (dir == 2 || dir == 3) ? i : (dir == 0 ? j : N - 1 - j);
                    if (grid[r][c] != out[j]) moved = true;
                    grid[r][c] = out[j];
                    if (mergedMask[j]) {
                        popScale[r][c] = 1.24f;
                    }
                }
            }

            if (moved) {
                hasUndo = true;
                if (score > bestScore) {
                    bestScore = score;
                    saveBestScore(bestScore);
                }
                spawnTile();
                performHapticFeedback(mergedAny ? HapticFeedbackConstants.KEYBOARD_TAP : HapticFeedbackConstants.CLOCK_TICK);
                if (!canMove()) {
                    gameOver = true;
                }
                saveState();
                invalidate();
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            float tx = event.getX();
            float ty = event.getY();

            if (action == MotionEvent.ACTION_DOWN) {
                if (getParent() != null) {
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                downX = tx;
                downY = ty;
                swiped = false;
                return true;
            } else if (action == MotionEvent.ACTION_MOVE) {
                if (!swiped && !gameOver) {
                    float dx = tx - downX;
                    float dy = ty - downY;
                    float thresh = dp(26);
                    if (Math.abs(dx) > thresh || Math.abs(dy) > thresh) {
                        swiped = true;
                        if (Math.abs(dx) > Math.abs(dy)) {
                            move(dx > 0 ? 1 : 0);
                        } else {
                            move(dy > 0 ? 3 : 2);
                        }
                    }
                }
                return true;
            } else if (action == MotionEvent.ACTION_UP) {
                if (!swiped) {
                    if (undoRect.contains(tx, ty)) {
                        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                        undo();
                    } else if (modeRect.contains(tx, ty)) {
                        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                        kiwiMode = !kiwiMode;
                        saveState();
                        invalidate();
                    } else if (resetRect.contains(tx, ty)) {
                        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                        startNewGame();
                    } else if (gameOver && overBtnRect.contains(tx, ty)) {
                        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                        startNewGame();
                    }
                }
                return true;
            }
            return super.onTouchEvent(event);
        }

        private int tileColor(int val, int accent, boolean isDark) {
            int exp = 0;
            int v = val;
            while (v > 1) {
                v >>= 1;
                exp++;
            }
            float t = Math.min(1f, (exp - 1) / 10f);
            int low = isDark ? 0xFF28322D : 0xFFE3ECE6;
            int mid = ColorUtils.blendARGB(low, accent, 0.55f);
            int high = isDark ? 0xFFFFB74D : 0xFFE65100;
            if (exp <= 6) {
                return ColorUtils.blendARGB(low, accent, Math.min(1f, exp / 6f));
            }
            return ColorUtils.blendARGB(mid, high, Math.min(1f, (exp - 5) / 6f));
        }

        private String tileLabel(int val) {
            if (!kiwiMode) return String.valueOf(val);
            int exp = 0;
            int v = val;
            while (v > 1) {
                v >>= 1;
                exp++;
            }
            return KIWI_STAGES[Math.min(KIWI_STAGES.length - 1, Math.max(1, exp))];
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
                int topC = ColorUtils.blendARGB(isDark ? 0xFF0E1310 : 0xFFF5F8F6, accent, isDark ? 0.16f : 0.08f);
                int botC = ColorUtils.blendARGB(isDark ? 0xFF141B17 : 0xFFECF3EE, accent, isDark ? 0.10f : 0.05f);
                bgPaint.setShader(new LinearGradient(0, 0, 0, h, topC, botC, Shader.TileMode.CLAMP));
            }
            canvas.drawRect(0, 0, w, h, bgPaint);

            // Animate tile scales smoothly
            long now = SystemClock.uptimeMillis();
            float dt = lastFrameMs == 0L ? 0.016f : Math.min(0.04f, Math.max(0.001f, (now - lastFrameMs) / 1000f));
            lastFrameMs = now;
            boolean animating = false;
            for (int r = 0; r < N; r++) {
                for (int c = 0; c < N; c++) {
                    if (Math.abs(popScale[r][c] - 1f) > 0.005f) {
                        popScale[r][c] += (1f - popScale[r][c]) * Math.min(1f, dt * 16f);
                        animating = true;
                    } else {
                        popScale[r][c] = 1f;
                    }
                }
            }

            int surfaceCard = ColorUtils.blendARGB(isDark ? 0xFF1C2420 : 0xFFFFFFFF, accent, isDark ? 0.14f : 0.06f);
            cardPaint.setColor(surfaceCard);

            // Score & Best cards
            float topY = dp(16);
            float cardW = (w - dp(44)) * 0.5f;
            rectF.set(dp(16), topY, dp(16) + cardW, topY + dp(68));
            canvas.drawRoundRect(rectF, dp(22), dp(22), cardPaint);
            subPaint.setColor(textSec);
            subPaint.setTextSize(dp(12));
            canvas.drawText("СЧЁТ", rectF.centerX(), topY + dp(23), subPaint);
            textPaint.setColor(textPri);
            textPaint.setTextSize(dp(22));
            canvas.drawText(String.valueOf(score), rectF.centerX(), topY + dp(52), textPaint);

            rectF.set(dp(28) + cardW, topY, w - dp(16), topY + dp(68));
            canvas.drawRoundRect(rectF, dp(22), dp(22), cardPaint);
            subPaint.setColor(accent);
            subPaint.setTextSize(dp(12));
            canvas.drawText("РЕКОРД", rectF.centerX(), topY + dp(23), subPaint);
            textPaint.setColor(accent);
            textPaint.setTextSize(dp(22));
            canvas.drawText(String.valueOf(bestScore), rectF.centerX(), topY + dp(52), textPaint);

            // Action pills row (Undo / Mode / Restart)
            float rowY = topY + dp(80);
            float pillGap = dp(10);
            float pillW = (w - dp(32) - pillGap * 2) / 3f;
            float pillH = dp(40);
            int pillBg = ColorUtils.setAlphaComponent(accent, isDark ? 42 : 28);

            undoRect.set(dp(16), rowY, dp(16) + pillW, rowY + pillH);
            btnPaint.setColor(hasUndo ? pillBg : ColorUtils.setAlphaComponent(textSec, 22));
            canvas.drawRoundRect(undoRect, dp(18), dp(18), btnPaint);
            subPaint.setColor(hasUndo ? accent : textSec);
            subPaint.setTextSize(dp(13));
            canvas.drawText("↩ Назад", undoRect.centerX(), undoRect.centerY() + dp(4.5f), subPaint);

            modeRect.set(undoRect.right + pillGap, rowY, undoRect.right + pillGap + pillW, rowY + pillH);
            btnPaint.setColor(kiwiMode ? accent : pillBg);
            canvas.drawRoundRect(modeRect, dp(18), dp(18), btnPaint);
            subPaint.setColor(kiwiMode ? onAccent : accent);
            canvas.drawText(kiwiMode ? "🥝 Эволюция" : "123 Цифры", modeRect.centerX(), modeRect.centerY() + dp(4.5f), subPaint);

            resetRect.set(modeRect.right + pillGap, rowY, w - dp(16), rowY + pillH);
            btnPaint.setColor(pillBg);
            canvas.drawRoundRect(resetRect, dp(18), dp(18), btnPaint);
            subPaint.setColor(accent);
            canvas.drawText("↻ Заново", resetRect.centerX(), resetRect.centerY() + dp(4.5f), subPaint);

            // Board container centered in remaining space
            float availTop = rowY + pillH + dp(18);
            float availH = h - availTop - dp(36);
            float boardSize = Math.min(w - dp(32), Math.max(dp(220), availH));
            float bx = (w - boardSize) * 0.5f;
            float by = availTop + Math.max(0f, (availH - boardSize) * 0.45f);

            int boardBg = ColorUtils.blendARGB(isDark ? 0xFF18201C : 0xFFDCE5DF, accent, isDark ? 0.14f : 0.10f);
            cardPaint.setColor(boardBg);
            rectF.set(bx, by, bx + boardSize, by + boardSize);
            canvas.drawRoundRect(rectF, dp(26), dp(26), cardPaint);

            float pad = dp(10);
            float gap = dp(9);
            float cellSize = (boardSize - pad * 2 - gap * (N - 1)) / N;
            int emptyCellColor = ColorUtils.setAlphaComponent(isDark ? 0xFFFFFFFF : 0xFF000000, isDark ? 16 : 14);
            cellPaint.setColor(emptyCellColor);

            for (int r = 0; r < N; r++) {
                for (int c = 0; c < N; c++) {
                    float cx = bx + pad + c * (cellSize + gap);
                    float cy = by + pad + r * (cellSize + gap);
                    rectF.set(cx, cy, cx + cellSize, cy + cellSize);
                    canvas.drawRoundRect(rectF, dp(16), dp(16), cellPaint);

                    int val = grid[r][c];
                    if (val > 0) {
                        int tc = tileColor(val, accent, isDark);
                        tilePaint.setColor(tc);
                        float sc = popScale[r][c];
                        canvas.save();
                        canvas.scale(sc, sc, cx + cellSize * 0.5f, cy + cellSize * 0.5f);
                        canvas.drawRoundRect(rectF, dp(16), dp(16), tilePaint);

                        String lbl = tileLabel(val);
                        int fg = ColorUtils.calculateLuminance(tc) > 0.48 ? 0xFF141916 : 0xFFFFFFFF;
                        textPaint.setColor(fg);
                        float ts = kiwiMode ? cellSize * 0.44f : (val >= 1024 ? cellSize * 0.28f : val >= 128 ? cellSize * 0.34f : cellSize * 0.40f);
                        textPaint.setTextSize(ts);
                        Paint.FontMetrics fm = textPaint.getFontMetrics();
                        float ty = cy + cellSize * 0.5f - (fm.ascent + fm.descent) * 0.5f;
                        canvas.drawText(lbl, cx + cellSize * 0.5f, ty, textPaint);
                        canvas.restore();
                    }
                }
            }

            if (won2048 && !gameOver) {
                subPaint.setColor(accent);
                subPaint.setTextSize(dp(13.5f));
                canvas.drawText("2048 собрано! Продолжай бить рекорд", w * 0.5f, by + boardSize + dp(24), subPaint);
            }

            if (gameOver) {
                cardPaint.setColor(ColorUtils.setAlphaComponent(surfaceCard, 236));
                rectF.set(bx, by, bx + boardSize, by + boardSize);
                canvas.drawRoundRect(rectF, dp(26), dp(26), cardPaint);

                textPaint.setColor(textPri);
                textPaint.setTextSize(dp(26));
                canvas.drawText("Ходов больше нет", bx + boardSize * 0.5f, by + boardSize * 0.40f, textPaint);

                subPaint.setColor(textSec);
                subPaint.setTextSize(dp(15));
                canvas.drawText("Счёт: " + score + "  •  Рекорд: " + bestScore, bx + boardSize * 0.5f, by + boardSize * 0.50f, subPaint);

                btnPaint.setColor(accent);
                overBtnRect.set(bx + boardSize * 0.5f - dp(90), by + boardSize * 0.58f, bx + boardSize * 0.5f + dp(90), by + boardSize * 0.58f + dp(48));
                canvas.drawRoundRect(overBtnRect, dp(24), dp(24), btnPaint);

                textPaint.setColor(onAccent);
                textPaint.setTextSize(dp(16));
                canvas.drawText("Новая игра", overBtnRect.centerX(), overBtnRect.centerY() + dp(5.5f), textPaint);
            }

            if (animating) {
                postInvalidateOnAnimation();
            }
        }
    }
}
