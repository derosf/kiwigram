package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.KiwigramJumpingKiwis;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

/**
 * Dedicated Kiwigram settings page for Jumping & App-Wide Roaming Kiwis:
 * Count (1–10), Roam across entire app, Gravity (0% Zero-G .. 250%),
 * Accelerometer tilt gravity, Bounciness, Speed, Size, and Custom sprite.
 */
public class KiwigramKiwisSettingsActivity extends BaseFragment {

    private static final int ID_ENABLED = 1;
    private static final int ID_INPUT_BAR = 2;
    private static final int ID_ROAM_EVERYWHERE = 3;
    private static final int ID_COUNT = 4;
    private static final int ID_GRAVITY = 5;
    private static final int ID_TILT_GRAVITY = 6;
    private static final int ID_BOUNCINESS = 7;
    private static final int ID_SPEED = 8;
    private static final int ID_SIZE = 9;
    private static final int ID_CUSTOM_IMAGE = 10;
    private static final int ID_RESET_IMAGE = 11;
    private static final int ID_RESET_ALL = 12;
    private static final int ID_SHAKE_BOOST = 13;
    private static final int ID_MINI_GAME = 14;

    private static final int REQ_PICK_KIWI = 7610;

    private UniversalRecyclerView listView;
    private FrameLayout gravityPresetsCard;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Киви и физика");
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
        org.telegram.ui.ActionBar.ThemeBind.backgroundColor(root, Theme.key_windowBackgroundGray);

        gravityPresetsCard = buildGravityPresetsCard(context);

        listView = new UniversalRecyclerView(this, this::fillItems, this::onClick, null);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        androidx.recyclerview.widget.DefaultItemAnimator anim = new androidx.recyclerview.widget.DefaultItemAnimator();
        anim.setSupportsChangeAnimations(false);
        listView.setItemAnimator(anim);
        root.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = root;
        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        boolean enabled = KiwigramJumpingKiwis.isActive();

        items.add(UItem.asHeader("Основное"));
        items.add(UItem.asCheck(ID_ENABLED, "Включить киви").setChecked(enabled));
        if (enabled) {
            items.add(UItem.asCheck(ID_INPUT_BAR, "Прыгать на панели ввода в чатах").setChecked(KiwigramJumpingKiwis.isShowOnInputBar()));
            items.add(UItem.asCheck(ID_ROAM_EVERYWHERE, "Бегать по всему приложению").setChecked(KiwigramJumpingKiwis.isRoamEverywhere()));
        }
        items.add(UItem.asShadow("Киви не перехватывают нажатия и полностью отключаются при выключении — без нагрузки на батарею."));

        if (enabled) {
            items.add(UItem.asHeader("Количество и физика"));
            items.add(UItem.asButton(ID_COUNT, "Количество киви", KiwigramJumpingKiwis.count() + " из " + KiwigramJumpingKiwis.MAX_BIRDS));
            items.add(UItem.asButton(ID_GRAVITY, "Сила гравитации", KiwigramJumpingKiwis.getGravityLabel(KiwigramJumpingKiwis.getGravityPercent())));
            if (gravityPresetsCard != null) {
                items.add(UItem.asCustomShadow(gravityPresetsCard, LayoutHelper.WRAP_CONTENT));
            }
            if (KiwigramJumpingKiwis.isRoamEverywhere()) {
                items.add(UItem.asCheck(ID_TILT_GRAVITY, "Гравитация от наклона телефона").setChecked(KiwigramJumpingKiwis.isTiltGravity()));
                items.add(UItem.asCheck(ID_SHAKE_BOOST, "Встряска телефона (подброс киви)").setChecked(KiwigramJumpingKiwis.isShakeBoost()));
            }
            items.add(UItem.asButton(ID_BOUNCINESS, "Прыгучесть (отскок)", KiwigramJumpingKiwis.getBouncinessPercent() + "%"));
            items.add(UItem.asButton(ID_SPEED, "Скорость бега", KiwigramJumpingKiwis.getSpeedPercent() + "%"));
            items.add(UItem.asButton(ID_SIZE, "Размер киви", KiwigramJumpingKiwis.getSizeDp() + " dp"));
            items.add(UItem.asShadow("Встряхните телефон, чтобы подбросить киви, а при отправке сообщений они делают сальто!"));

            items.add(UItem.asHeader("Мини-игра и спрайт"));
            int best = KiwigramKiwiGameActivity.getBestScore();
            items.add(UItem.asButton(ID_MINI_GAME, "Мини-игра: Не урони киви 🥝", best > 0 ? ("Рекорд: " + best) : "Играть"));
            items.add(UItem.asButton(ID_CUSTOM_IMAGE, "Своя картинка", KiwigramJumpingKiwis.hasCustom() ? "Выбрана" : "Стандартный киви"));
            if (KiwigramJumpingKiwis.hasCustom()) {
                items.add(UItem.asButton(ID_RESET_IMAGE, "Вернуть стандартного киви"));
            }
            items.add(UItem.asButton(ID_RESET_ALL, "Сбросить настройки киви"));
            items.add(UItem.asShadow(null));
        }
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        switch (item.id) {
            case ID_ENABLED:
                KiwigramJumpingKiwis.setActive(!KiwigramJumpingKiwis.isActive());
                refresh();
                break;
            case ID_INPUT_BAR:
                KiwigramJumpingKiwis.setShowOnInputBar(!KiwigramJumpingKiwis.isShowOnInputBar());
                refresh();
                break;
            case ID_ROAM_EVERYWHERE:
                KiwigramJumpingKiwis.setRoamEverywhere(!KiwigramJumpingKiwis.isRoamEverywhere());
                refresh();
                break;
            case ID_COUNT:
                showSliderDialog(
                        "Количество киви",
                        KiwigramJumpingKiwis.MIN_BIRDS,
                        KiwigramJumpingKiwis.MAX_BIRDS,
                        KiwigramJumpingKiwis.count(),
                        2,
                        " шт.",
                        "От 1 до 10 киви на строке ввода и по всему экрану",
                        val -> {
                            KiwigramJumpingKiwis.setCount(val);
                            refresh();
                        }
                );
                break;
            case ID_GRAVITY:
                showSliderDialog(
                        "Сила гравитации",
                        KiwigramJumpingKiwis.MIN_GRAVITY,
                        KiwigramJumpingKiwis.MAX_GRAVITY,
                        KiwigramJumpingKiwis.getGravityPercent(),
                        100,
                        "%",
                        "0% — невесомость • 35% — Луна • 100% — Земля • 200% — тяжёлая",
                        val -> {
                            KiwigramJumpingKiwis.setGravityPercent(val);
                            refresh();
                        }
                );
                break;
            case ID_TILT_GRAVITY:
                KiwigramJumpingKiwis.setTiltGravity(!KiwigramJumpingKiwis.isTiltGravity());
                refresh();
                break;
            case ID_SHAKE_BOOST:
                KiwigramJumpingKiwis.setShakeBoost(!KiwigramJumpingKiwis.isShakeBoost());
                refresh();
                break;
            case ID_MINI_GAME:
                presentFragment(new KiwigramKiwiGameActivity());
                break;
            case ID_BOUNCINESS:
                showSliderDialog(
                        "Прыгучесть (отскок)",
                        KiwigramJumpingKiwis.MIN_BOUNCINESS,
                        KiwigramJumpingKiwis.MAX_BOUNCINESS,
                        KiwigramJumpingKiwis.getBouncinessPercent(),
                        55,
                        "%",
                        "0% — мягкое приземление • 100% — супер-мячик",
                        val -> {
                            KiwigramJumpingKiwis.setBouncinessPercent(val);
                            refresh();
                        }
                );
                break;
            case ID_SPEED:
                showSliderDialog(
                        "Скорость бега",
                        KiwigramJumpingKiwis.MIN_SPEED,
                        KiwigramJumpingKiwis.MAX_SPEED,
                        KiwigramJumpingKiwis.getSpeedPercent(),
                        100,
                        "%",
                        "Регулирует скорость перемещения и ритм прыжков",
                        val -> {
                            KiwigramJumpingKiwis.setSpeedPercent(val);
                            refresh();
                        }
                );
                break;
            case ID_SIZE:
                showSliderDialog(
                        "Размер киви",
                        KiwigramJumpingKiwis.MIN_SIZE_DP,
                        KiwigramJumpingKiwis.MAX_SIZE_DP,
                        KiwigramJumpingKiwis.getSizeDp(),
                        34,
                        " dp",
                        "20 dp — мини • 34 dp — стандарт • 64 dp — гигант",
                        val -> {
                            KiwigramJumpingKiwis.setSizeDp(val);
                            refresh();
                        }
                );
                break;
            case ID_CUSTOM_IMAGE:
                Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
                pick.setType("image/*");
                try {
                    startActivityForResult(pick, REQ_PICK_KIWI);
                } catch (Exception e) {
                    org.telegram.messenger.FileLog.e(e);
                }
                break;
            case ID_RESET_IMAGE:
                KiwigramJumpingKiwis.removeCustom();
                refresh();
                break;
            case ID_RESET_ALL:
                KiwigramJumpingKiwis.reset();
                KiwigramJumpingKiwis.setActive(true);
                refresh();
                if (getParentActivity() != null) {
                    Toast.makeText(getParentActivity(), "Параметры физики киви сброшены", Toast.LENGTH_SHORT).show();
                }
                break;
        }
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        super.onActivityResultFragment(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_KIWI && resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
            if (KiwigramJumpingKiwis.importCustom(data.getData())) {
                refresh();
            } else if (getParentActivity() != null) {
                Toast.makeText(getParentActivity(), "Не удалось загрузить картинку", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private FrameLayout buildGravityPresetsCard(Context context) {
        FrameLayout outer = new FrameLayout(context);
        outer.setPadding(dp(16), dp(2), dp(16), dp(8));

        FrameLayout card = new FrameLayout(context);
        card.setTag("g_card");
        card.setPadding(dp(10), dp(10), dp(10), dp(10));

        LinearLayout row = new LinearLayout(context);
        row.setTag("g_row");
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        card.addView(row, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        outer.addView(card, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        updateGravityPresetsCard(outer);
        return outer;
    }

    private void updateGravityPresetsCard(FrameLayout outer) {
        if (outer == null) return;
        Context ctx = outer.getContext();
        boolean isDark = Theme.isCurrentThemeDark();
        int surface = Theme.getColor(Theme.key_windowBackgroundWhite);
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        int textPrimary = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        int cur = KiwigramJumpingKiwis.getGravityPercent();

        View card = outer.findViewWithTag("g_card");
        if (card != null) {
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(20));
            bg.setColor(surface);
            card.setBackground(bg);
        }

        LinearLayout row = outer.findViewWithTag("g_row");
        if (row != null) {
            row.removeAllViews();
            final String[] names = new String[]{"Космос", "Луна", "Земля", "Юпитер"};
            final int[] vals = new int[]{0, 35, 100, 210};
            for (int i = 0; i < names.length; i++) {
                final int v = vals[i];
                boolean sel = Math.abs(cur - v) <= 6;
                TextView chip = new TextView(ctx);
                chip.setText(names[i]);
                chip.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
                chip.setTypeface(AndroidUtilities.bold());
                chip.setGravity(Gravity.CENTER);
                chip.setPadding(dp(8), dp(9), dp(8), dp(9));
                GradientDrawable cbg = new GradientDrawable();
                cbg.setCornerRadius(dp(15));
                cbg.setColor(sel ? accent : ColorUtils.setAlphaComponent(textPrimary, isDark ? 24 : 14));
                chip.setBackground(cbg);
                chip.setTextColor(sel ? KiwigramThemeConfig.getOnAccentColor(accent) : textPrimary);
                chip.setOnClickListener(view -> {
                    KiwigramJumpingKiwis.setGravityPercent(v);
                    refresh();
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LayoutHelper.WRAP_CONTENT, 1f);
                lp.setMargins(dp(3), 0, dp(3), 0);
                row.addView(chip, lp);
            }
        }
    }

    private interface IntCallback {
        void onSelected(int value);
    }

    private void showSliderDialog(String title, int min, int max, int initial, int defVal, String suffix, String hintText, IntCallback callback) {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(14), dp(20), dp(8));

        final int[] val = new int[]{Math.max(min, Math.min(max, initial))};
        TextView label = new TextView(ctx);
        label.setText(val[0] + suffix);
        label.setTypeface(AndroidUtilities.bold());
        label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17);
        label.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        label.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(label, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

        SeekBar sb = new SeekBar(ctx);
        sb.setMax(max - min);
        sb.setProgress(val[0] - min);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                val[0] = min + progress;
                label.setText(val[0] + suffix);
                if (fromUser) {
                    callback.onSelected(val[0]);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        root.addView(sb, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

        if (hintText != null) {
            TextView hint = new TextView(ctx);
            hint.setText(hintText);
            hint.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
            hint.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
            hint.setGravity(Gravity.CENTER_HORIZONTAL);
            root.addView(hint, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        }

        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle(title);
        b.setView(root);
        b.setPositiveButton("Готово", (d, w) -> callback.onSelected(val[0]));
        b.setNeutralButton("Стандарт (" + defVal + suffix + ")", (d, w) -> callback.onSelected(defVal));
        showDialog(b.create());
    }

    private void refresh() {
        updateGravityPresetsCard(gravityPresetsCard);
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }
}
