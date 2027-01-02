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
import android.view.ViewConfiguration;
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
import java.util.Random;

/**
 * Kiwigram Pixel Minesweeper (Material You):
 * First tap always safe, flood-fill reveal, chord-click on numbers,
 * long-press or bottom pill to flag, 3 difficulties, persistent best times.
 */
public class KiwigramMinesweeperActivity extends BaseFragment {

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("kiwigram_minesweeper", Context.MODE_PRIVATE);
    }

    public static int getBestTimeSec(int diff) {
        return prefs().getInt("best_time_" + diff, 0);
    }

    public static int getTotalWins() {
        return prefs().getInt("total_wins", 0);
    }

    private static void recordWin(int diff, int sec) {
        SharedPreferences p = prefs();
        SharedPreferences.Editor ed = p.edit();
        ed.putInt("total_wins", p.getInt("total_wins", 0) + 1);
        int prev = p.getInt("best_time_" + diff, 0);
        if (prev == 0 || sec < prev) {
            ed.putInt("best_time_" + diff, sec);
        }
        ed.apply();
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Сапёр 💣");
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
        MinesweeperView view = new MinesweeperView(context);
        root.addView(view, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = root;
        return fragmentView;
    }

    private static final class MinesweeperView extends View {

        private static final int[] DIFF_COLS = {9, 10, 12};
        private static final int[] DIFF_ROWS = {10, 13, 16};
        private static final int[] DIFF_MINES = {10, 22, 38};
        private static final String[] DIFF_NAMES = {"Новичок", "Любитель", "Профи"};

        private static final int[] NUM_COLORS_LIGHT = {
                0, 0xFF1976D2, 0xFF2E7D32, 0xFFD32F2F, 0xFF512DA8, 0xFF795548, 0xFF00838F, 0xFF37474F, 0xFF616161
        };
        private static final int[] NUM_COLORS_DARK = {
                0, 0xFF64B5F6, 0xFF81C784, 0xFFE57373, 0xFFB39DDB, 0xFFBCAAA4, 0xFF4DD0E1, 0xFFB0BEC5, 0xFFE0E0E0
        };

        private int diff = 0;
        private int cols, rows, mineCount;
        private boolean[][] mines;
        private boolean[][] revealed;
        private boolean[][] flagged;
        private int[][] adj;

        private boolean placedMines = false;
        private boolean gameOver = false;
        private boolean won = false;
        private boolean flagMode = false;
        private int explodedR = -1, explodedC = -1;
        private int flagsPlaced = 0;
        private int revealedCount = 0;
        private long startTimeMs = 0L;
        private int finalElapsedSec = 0;

        private float bx, by, cellSize, gapPx;
        private int pendingR = -1, pendingC = -1;
        private boolean longPressTriggered = false;
        private final Runnable longPressRunnable = () -> {
            if (pendingR >= 0 && pendingC >= 0 && !gameOver && !won) {
                longPressTriggered = true;
                toggleFlag(pendingR, pendingC);
            }
        };

        private final Random random = new Random();
        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tilePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        private final RectF rectF = new RectF();
        private final RectF diffRect = new RectF();
        private final RectF resetRect = new RectF();
        private final RectF modeRect = new RectF();

        private int cachedH = -1;
        private boolean cachedDark = false;
        private int cachedAccent = 0;

        MinesweeperView(Context context) {
            super(context);
            diff = prefs().getInt("diff", 0);
            textPaint.setTypeface(AndroidUtilities.bold());
            textPaint.setTextAlign(Paint.Align.CENTER);
            subPaint.setTypeface(AndroidUtilities.bold());
            subPaint.setTextAlign(Paint.Align.CENTER);
            newGame();
        }

        private void newGame() {
            cols = DIFF_COLS[diff];
            rows = DIFF_ROWS[diff];
            mineCount = DIFF_MINES[diff];
            mines = new boolean[rows][cols];
            revealed = new boolean[rows][cols];
            flagged = new boolean[rows][cols];
            adj = new int[rows][cols];
            placedMines = false;
            gameOver = false;
            won = false;
            explodedR = explodedC = -1;
            flagsPlaced = 0;
            revealedCount = 0;
            startTimeMs = 0L;
            finalElapsedSec = 0;
            invalidate();
        }

        private void placeMinesSafe(int safeR, int safeC) {
            int placed = 0;
            while (placed < mineCount) {
                int r = random.nextInt(rows);
                int c = random.nextInt(cols);
                if (mines[r][c]) continue;
                if (Math.abs(r - safeR) <= 1 && Math.abs(c - safeC) <= 1) continue;
                mines[r][c] = true;
                placed++;
            }
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    if (mines[r][c]) continue;
                    int cnt = 0;
                    for (int dr = -1; dr <= 1; dr++) {
                        for (int dc = -1; dc <= 1; dc++) {
                            int nr = r + dr, nc = c + dc;
                            if (nr >= 0 && nr < rows && nc >= 0 && nc < cols && mines[nr][nc]) cnt++;
                        }
                    }
                    adj[r][c] = cnt;
                }
            }
            placedMines = true;
            startTimeMs = SystemClock.uptimeMillis();
        }

        private void toggleFlag(int r, int c) {
            if (revealed[r][c] || gameOver || won) return;
            flagged[r][c] = !flagged[r][c];
            flagsPlaced += flagged[r][c] ? 1 : -1;
            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            invalidate();
        }

        private void revealCell(int r, int c) {
            if (r < 0 || r >= rows || c < 0 || c >= cols || gameOver || won) return;
            if (flagged[r][c]) return;

            if (!placedMines) {
                placeMinesSafe(r, c);
            }

            // Chord-reveal if tapping an already revealed numbered cell whose adjacent flags match its count
            if (revealed[r][c]) {
                int num = adj[r][c];
                if (num > 0) {
                    int fCount = 0;
                    for (int dr = -1; dr <= 1; dr++) {
                        for (int dc = -1; dc <= 1; dc++) {
                            int nr = r + dr, nc = c + dc;
                            if (nr >= 0 && nr < rows && nc >= 0 && nc < cols && flagged[nr][nc]) fCount++;
                        }
                    }
                    if (fCount == num) {
                        for (int dr = -1; dr <= 1; dr++) {
                            for (int dc = -1; dc <= 1; dc++) {
                                int nr = r + dr, nc = c + dc;
                                if (nr >= 0 && nr < rows && nc >= 0 && nc < cols && !revealed[nr][nc] && !flagged[nr][nc]) {
                                    revealSingleOrFlood(nr, nc);
                                }
                            }
                        }
                    }
                }
                checkWin();
                invalidate();
                return;
            }

            revealSingleOrFlood(r, c);
            checkWin();
            invalidate();
        }

        private void revealSingleOrFlood(int sr, int sc) {
            if (mines[sr][sc]) {
                revealed[sr][sc] = true;
                explodedR = sr;
                explodedC = sc;
                gameOver = true;
                finalElapsedSec = getElapsedSec();
                for (int r = 0; r < rows; r++) {
                    for (int c = 0; c < cols; c++) {
                        if (mines[r][c]) revealed[r][c] = true;
                    }
                }
                performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                return;
            }
            ArrayDeque<int[]> q = new ArrayDeque<>();
            q.add(new int[]{sr, sc});
            while (!q.isEmpty()) {
                int[] cur = q.poll();
                int r = cur[0], c = cur[1];
                if (revealed[r][c] || flagged[r][c] || mines[r][c]) continue;
                revealed[r][c] = true;
                revealedCount++;
                if (adj[r][c] == 0) {
                    for (int dr = -1; dr <= 1; dr++) {
                        for (int dc = -1; dc <= 1; dc++) {
                            int nr = r + dr, nc = c + dc;
                            if (nr >= 0 && nr < rows && nc >= 0 && nc < cols && !revealed[nr][nc]) {
                                q.add(new int[]{nr, nc});
                            }
                        }
                    }
                }
            }
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        }

        private void checkWin() {
            if (gameOver || won) return;
            if (revealedCount >= rows * cols - mineCount) {
                won = true;
                finalElapsedSec = getElapsedSec();
                recordWin(diff, Math.max(1, finalElapsedSec));
                for (int r = 0; r < rows; r++) {
                    for (int c = 0; c < cols; c++) {
                        if (mines[r][c]) flagged[r][c] = true;
                    }
                }
                flagsPlaced = mineCount;
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            }
        }

        private int getElapsedSec() {
            if (!placedMines) return 0;
            if (gameOver || won) return finalElapsedSec;
            return (int) Math.min(999, (SystemClock.uptimeMillis() - startTimeMs) / 1000L);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            float tx = event.getX();
            float ty = event.getY();

            if (action == MotionEvent.ACTION_DOWN) {
                longPressTriggered = false;
                pendingR = pendingC = -1;

                if (diffRect.contains(tx, ty)) {
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    diff = (diff + 1) % DIFF_NAMES.length;
                    prefs().edit().putInt("diff", diff).apply();
                    newGame();
                    return true;
                }
                if (resetRect.contains(tx, ty)) {
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    newGame();
                    return true;
                }
                if (modeRect.contains(tx, ty)) {
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    flagMode = !flagMode;
                    invalidate();
                    return true;
                }

                float step = cellSize + gapPx;
                int c = (int) Math.floor((tx - bx) / step);
                int r = (int) Math.floor((ty - by) / step);
                if (r >= 0 && r < rows && c >= 0 && c < cols && tx >= bx && ty >= by) {
                    pendingR = r;
                    pendingC = c;
                    removeCallbacks(longPressRunnable);
                    postDelayed(longPressRunnable, ViewConfiguration.getLongPressTimeout());
                }
                return true;
            } else if (action == MotionEvent.ACTION_UP) {
                removeCallbacks(longPressRunnable);
                if (!longPressTriggered && pendingR >= 0 && pendingC >= 0) {
                    if (gameOver || won) {
                        newGame();
                    } else if (flagMode && !revealed[pendingR][pendingC]) {
                        toggleFlag(pendingR, pendingC);
                    } else {
                        revealCell(pendingR, pendingC);
                    }
                }
                pendingR = pendingC = -1;
                return true;
            } else if (action == MotionEvent.ACTION_CANCEL) {
                removeCallbacks(longPressRunnable);
                pendingR = pendingC = -1;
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
                int topC = ColorUtils.blendARGB(isDark ? 0xFF0E1311 : 0xFFF4F7F5, accent, isDark ? 0.16f : 0.08f);
                int botC = ColorUtils.blendARGB(isDark ? 0xFF141B18 : 0xFFEAF1EC, accent, isDark ? 0.10f : 0.05f);
                bgPaint.setShader(new LinearGradient(0, 0, 0, h, topC, botC, Shader.TileMode.CLAMP));
            }
            canvas.drawRect(0, 0, w, h, bgPaint);

            // Top HUD card
            int surfaceCard = ColorUtils.blendARGB(isDark ? 0xFF1B2320 : 0xFFFFFFFF, accent, isDark ? 0.15f : 0.06f);
            cardPaint.setColor(surfaceCard);
            rectF.set(dp(14), dp(10), w - dp(14), dp(64));
            canvas.drawRoundRect(rectF, dp(20), dp(20), cardPaint);

            int elapsed = getElapsedSec();
            int minesLeft = mineCount - flagsPlaced;
            textPaint.setColor(textPri);
            textPaint.setTextSize(dp(16));
            canvas.drawText("💣 " + minesLeft, w * 0.17f, dp(43), textPaint);
            canvas.drawText("⏱ " + elapsed + "с", w * 0.42f, dp(43), textPaint);

            // Difficulty pill
            diffRect.set(w * 0.56f, dp(18), w - dp(68), dp(56));
            pillPaint.setColor(ColorUtils.setAlphaComponent(accent, isDark ? 45 : 28));
            canvas.drawRoundRect(diffRect, dp(16), dp(16), pillPaint);
            subPaint.setColor(accent);
            subPaint.setTextSize(dp(12.5f));
            canvas.drawText(DIFF_NAMES[diff], diffRect.centerX(), diffRect.centerY() + dp(4.5f), subPaint);

            // Restart circle button
            resetRect.set(w - dp(60), dp(18), w - dp(22), dp(56));
            pillPaint.setColor(won ? 0xFF43A047 : (gameOver ? 0xFFE53935 : ColorUtils.setAlphaComponent(accent, isDark ? 45 : 28)));
            canvas.drawRoundRect(resetRect, dp(19), dp(19), pillPaint);
            textPaint.setColor((won || gameOver) ? 0xFFFFFFFF : accent);
            textPaint.setTextSize(dp(17));
            canvas.drawText(won ? "😎" : (gameOver ? "😵" : "↻"), resetRect.centerX(), resetRect.centerY() + dp(6), textPaint);

            // Bottom Dig/Flag pill + best record text
            float bottomBarH = dp(64);
            modeRect.set(w * 0.5f - dp(92), h - dp(56), w * 0.5f + dp(92), h - dp(14));
            pillPaint.setColor(flagMode ? 0xFFFF8F00 : accent);
            canvas.drawRoundRect(modeRect, dp(21), dp(21), pillPaint);
            textPaint.setColor(flagMode ? 0xFFFFFFFF : onAccent);
            textPaint.setTextSize(dp(14.5f));
            canvas.drawText(flagMode ? "🚩 Режим: Флаг" : "⛏ Режим: Копать", modeRect.centerX(), modeRect.centerY() + dp(5), textPaint);

            // Status / best time banner above grid
            float topInfoY = dp(82);
            subPaint.setColor(won ? 0xFF43A047 : (gameOver ? 0xFFE53935 : textSec));
            subPaint.setTextSize(dp(12.5f));
            int bestT = getBestTimeSec(diff);
            String statusStr;
            if (won) {
                statusStr = "Победа за " + finalElapsedSec + "с! Тапни по полю для новой игры";
            } else if (gameOver) {
                statusStr = "Бум! Тапни по полю или ↻, чтобы попробовать снова";
            } else if (bestT > 0) {
                statusStr = "Рекорд (" + DIFF_NAMES[diff] + "): " + bestT + "с  •  Долгий тап = 🚩";
            } else {
                statusStr = "Долгий тап ставит флаг 🚩  •  Тап по цифре открывает вокруг";
            }
            canvas.drawText(statusStr, w * 0.5f, topInfoY, subPaint);

            // Grid layout
            float availTop = dp(92);
            float availW = w - dp(24);
            float availH = h - availTop - bottomBarH - dp(12);
            gapPx = dp(4);
            cellSize = Math.min((availW - gapPx * (cols - 1)) / cols, (availH - gapPx * (rows - 1)) / rows);
            float gridW = cellSize * cols + gapPx * (cols - 1);
            float gridH = cellSize * rows + gapPx * (rows - 1);
            bx = (w - gridW) * 0.5f;
            by = availTop + Math.max(0f, (availH - gridH) * 0.5f);

            int coveredCol = ColorUtils.blendARGB(isDark ? 0xFF27332E : 0xFFCFE0D5, accent, isDark ? 0.24f : 0.22f);
            int openCol = ColorUtils.blendARGB(isDark ? 0xFF171F1C : 0xFFF3F7F4, accent, isDark ? 0.06f : 0.03f);
            int[] numPalette = isDark ? NUM_COLORS_DARK : NUM_COLORS_LIGHT;
            float tileR = Math.min(dp(8), cellSize * 0.24f);

            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    float cx = bx + c * (cellSize + gapPx);
                    float cy = by + r * (cellSize + gapPx);
                    rectF.set(cx, cy, cx + cellSize, cy + cellSize);

                    if (revealed[r][c]) {
                        if (r == explodedR && c == explodedC) {
                            tilePaint.setColor(0xFFE53935);
                        } else {
                            tilePaint.setColor(openCol);
                        }
                        canvas.drawRoundRect(rectF, tileR, tileR, tilePaint);

                        if (mines[r][c]) {
                            textPaint.setColor(textPri);
                            textPaint.setTextSize(cellSize * 0.56f);
                            Paint.FontMetrics fm = textPaint.getFontMetrics();
                            canvas.drawText("💣", rectF.centerX(), rectF.centerY() - (fm.ascent + fm.descent) * 0.5f, textPaint);
                        } else if (adj[r][c] > 0) {
                            int n = adj[r][c];
                            textPaint.setColor(numPalette[Math.min(n, numPalette.length - 1)]);
                            textPaint.setTextSize(cellSize * 0.58f);
                            Paint.FontMetrics fm = textPaint.getFontMetrics();
                            canvas.drawText(String.valueOf(n), rectF.centerX(), rectF.centerY() - (fm.ascent + fm.descent) * 0.5f, textPaint);
                        }
                    } else {
                        tilePaint.setColor(flagged[r][c]
                                ? ColorUtils.blendARGB(coveredCol, 0xFFFF9800, 0.28f)
                                : coveredCol);
                        canvas.drawRoundRect(rectF, tileR, tileR, tilePaint);

                        if (flagged[r][c]) {
                            textPaint.setColor(0xFFFF6D00);
                            textPaint.setTextSize(cellSize * 0.52f);
                            Paint.FontMetrics fm = textPaint.getFontMetrics();
                            canvas.drawText("🚩", rectF.centerX(), rectF.centerY() - (fm.ascent + fm.descent) * 0.5f, textPaint);
                        }
                    }
                }
            }

            if (placedMines && !gameOver && !won) {
                postInvalidateDelayed(500);
            }
        }
    }
}
