package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.KiwigramFeaturesConfig;
import org.telegram.messenger.KiwigramVisualGifts;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Manager for Kiwigram visual collectible NFT gifts shown around avatar and in profile showcase.
 */
public class KiwigramVisualGiftsActivity extends BaseFragment {

    private static final int ID_PREVIEW = 100;
    private static final int ID_ORBIT_TOGGLE = 1;
    private static final int ID_ADD_NFT = 2;
    private static final int ID_STARTER_PACK = 3;
    private static final int ID_CLEAR_ALL = 4;
    private static final int ID_ITEM_BASE = 2000;

    private UniversalRecyclerView listView;
    private LinearLayout previewContainer;
    private List<KiwigramVisualGifts.EquippedNft> itemsCache = new ArrayList<>();

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle("Визуальные NFT-подарки");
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
        ThemeBind.backgroundColor(root, Theme.key_windowBackgroundGray);

        previewContainer = new LinearLayout(context);
        previewContainer.setOrientation(LinearLayout.VERTICAL);
        previewContainer.setPadding(dp(12), dp(10), dp(12), dp(8));

        listView = new UniversalRecyclerView(this, this::fillItems, this::onClick, this::onLongClick);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        root.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = root;
        rebuildPreview();
        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    private void rebuildPreview() {
        Context ctx = getParentActivity();
        if (ctx == null || previewContainer == null) return;
        previewContainer.removeAllViews();
        itemsCache = KiwigramVisualGifts.getEquipped(currentAccount);

        HorizontalScrollView scroll = new HorizontalScrollView(ctx);
        scroll.setHorizontalScrollBarEnabled(false);

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(dp(2), dp(4), dp(2), dp(4));

        if (itemsCache.isEmpty()) {
            TextView empty = new TextView(ctx);
            empty.setText("Пока нет надетых NFT.\nНажмите «Добавить NFT» или «Быстрый сет: Топ-6»!");
            empty.setGravity(Gravity.CENTER);
            empty.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
            empty.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
            empty.setPadding(dp(16), dp(22), dp(16), dp(22));
            previewContainer.addView(empty, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            return;
        }

        for (KiwigramVisualGifts.EquippedNft nft : itemsCache) {
            KiwigramVisualGifts.NftModel model = nft.getModel();
            KiwigramVisualGifts.Backdrop bg = nft.getBackdrop();

            LinearLayout card = new LinearLayout(ctx);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER_HORIZONTAL);
            card.setPadding(dp(10), dp(10), dp(10), dp(10));
            GradientDrawable gd = new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    new int[]{bg.centerColor, bg.edgeColor});
            gd.setCornerRadius(dp(16));
            gd.setStroke(dp(1), Color.argb(120, Color.red(bg.accentColor), Color.green(bg.accentColor), Color.blue(bg.accentColor)));
            card.setBackground(gd);

            TextView numTv = new TextView(ctx);
            numTv.setText("#" + nft.number + (nft.pinnedToAvatar ? " ★" : ""));
            numTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10.5f);
            numTv.setTypeface(AndroidUtilities.bold());
            numTv.setTextColor(Color.WHITE);
            card.addView(numTv, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

            TextView emojiTv = new TextView(ctx);
            emojiTv.setText(model.emoji);
            emojiTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 32);
            emojiTv.setGravity(Gravity.CENTER);
            card.addView(emojiTv, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 0, 4, 0, 4));

            TextView nameTv = new TextView(ctx);
            nameTv.setText(model.title);
            nameTv.setSingleLine(true);
            nameTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f);
            nameTv.setTypeface(AndroidUtilities.bold());
            nameTv.setTextColor(Color.WHITE);
            card.addView(nameTv, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

            card.setOnClickListener(v -> showEditNftDialog(nft));
            row.addView(card, LayoutHelper.createLinear(104, 108, 0, 0, 8, 0));
        }

        scroll.addView(row);
        previewContainer.addView(scroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (KiwigramFeaturesConfig.isOneHandedMode()) {
            items.add(UItem.asSpace(dp(72)));
        }
        itemsCache = KiwigramVisualGifts.getEquipped(currentAccount);

        items.add(UItem.asHeader("Витрина вашего профиля"));
        if (previewContainer != null) {
            items.add(UItem.asCustomShadow(previewContainer, ID_PREVIEW));
        }
        items.add(UItem.asCheck(ID_ORBIT_TOGGLE, "Орбита NFT вокруг аватара в профиле")
                .setChecked(KiwigramVisualGifts.isOrbitEnabled(currentAccount)));
        items.add(UItem.asButton(ID_ADD_NFT, "Добавить NFT-подарок", "+ Выбрать"));
        items.add(UItem.asButton(ID_STARTER_PACK, "Быстрый сет: Топ-6 коллекционных NFT", "1 тап"));
        items.add(UItem.asShadow("Чисто визуальные коллекционные NFT-подарки Kiwigram на вашем устройстве. Не нарушают правила Telegram и не требуют Telegram Stars."));

        if (!itemsCache.isEmpty()) {
            items.add(UItem.asHeader("Ваши NFT (" + itemsCache.size() + ")"));
            for (int i = 0; i < itemsCache.size(); i++) {
                KiwigramVisualGifts.EquippedNft n = itemsCache.get(i);
                KiwigramVisualGifts.NftModel m = n.getModel();
                String title = m.emoji + " " + m.title + " #" + n.number;
                String val = n.getBackdrop().name + (n.pinnedToAvatar ? " • орбита" : "");
                items.add(UItem.asButton(ID_ITEM_BASE + i, title, val));
            }
            items.add(UItem.asButton(ID_CLEAR_ALL, "Снять все NFT-подарки", ""));
            items.add(UItem.asShadow("Нажмите на NFT для настройки номера, фона или удаления. До 6 NFT с отметкой ★ парят вокруг аватара."));
        }
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        Context ctx = getParentActivity();
        if (item.id == ID_ORBIT_TOGGLE) {
            KiwigramVisualGifts.setOrbitEnabled(currentAccount, !KiwigramVisualGifts.isOrbitEnabled(currentAccount));
            refresh();
            return;
        }
        if (item.id == ID_ADD_NFT) {
            showPickModelDialog();
            return;
        }
        if (item.id == ID_STARTER_PACK) {
            KiwigramVisualGifts.applyStarterPack(currentAccount);
            refresh();
            if (ctx != null) Toast.makeText(ctx, "Топ-6 NFT добавлены в профиль!", Toast.LENGTH_SHORT).show();
            return;
        }
        if (item.id == ID_CLEAR_ALL) {
            KiwigramVisualGifts.clearAll(currentAccount);
            refresh();
            if (ctx != null) Toast.makeText(ctx, "Все NFT сняты", Toast.LENGTH_SHORT).show();
            return;
        }
        if (item.id >= ID_ITEM_BASE && item.id < ID_ITEM_BASE + itemsCache.size()) {
            KiwigramVisualGifts.EquippedNft nft = itemsCache.get(item.id - ID_ITEM_BASE);
            showEditNftDialog(nft);
        }
    }

    private boolean onLongClick(UItem item, View view, int position, float x, float y) {
        if (item != null && item.id >= ID_ITEM_BASE && item.id < ID_ITEM_BASE + itemsCache.size()) {
            KiwigramVisualGifts.EquippedNft nft = itemsCache.get(item.id - ID_ITEM_BASE);
            KiwigramVisualGifts.remove(currentAccount, nft.uid);
            refresh();
            Context ctx = getParentActivity();
            if (ctx != null) Toast.makeText(ctx, "NFT удалён", Toast.LENGTH_SHORT).show();
            return true;
        }
        return false;
    }

    private void showPickModelDialog() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        String[] labels = new String[KiwigramVisualGifts.MODELS.length];
        for (int i = 0; i < KiwigramVisualGifts.MODELS.length; i++) {
            KiwigramVisualGifts.NftModel m = KiwigramVisualGifts.MODELS[i];
            labels[i] = m.emoji + "  " + m.title + " (" + m.rarityLabel + " • " + m.rarityPercent + ")";
        }
        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Выберите коллекционный NFT");
        b.setItems(labels, (d, which) -> {
            KiwigramVisualGifts.NftModel chosen = KiwigramVisualGifts.MODELS[which];
            int randNum = new Random().nextInt(999) + 1;
            KiwigramVisualGifts.EquippedNft draft = new KiwigramVisualGifts.EquippedNft(
                    "nft_" + System.currentTimeMillis(),
                    chosen.id,
                    randNum,
                    chosen.defaultBackdrop,
                    true
            );
            showEditNftDialog(draft);
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void showEditNftDialog(KiwigramVisualGifts.EquippedNft nft) {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        KiwigramVisualGifts.NftModel m = nft.getModel();

        final int[] selectedBg = new int[]{nft.backdropIndex};
        final boolean[] pinned = new boolean[]{nft.pinnedToAvatar};

        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(10), dp(20), dp(4));

        TextView numLbl = new TextView(ctx);
        numLbl.setText("Номер экземпляра (#):");
        numLbl.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        numLbl.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        box.addView(numLbl);

        EditText numEt = new EditText(ctx);
        numEt.setInputType(InputType.TYPE_CLASS_NUMBER);
        numEt.setText(String.valueOf(nft.number));
        numEt.setHint("Например: 1, 777, 1337");
        numEt.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        box.addView(numEt, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 10));

        TextView bgBtn = new TextView(ctx);
        bgBtn.setText("Фон: " + KiwigramVisualGifts.BACKDROPS[selectedBg[0]].name + "  ▸");
        bgBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f);
        bgBtn.setTypeface(AndroidUtilities.bold());
        bgBtn.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4));
        bgBtn.setPadding(0, dp(8), 0, dp(8));
        bgBtn.setOnClickListener(v -> {
            selectedBg[0] = (selectedBg[0] + 1) % KiwigramVisualGifts.BACKDROPS.length;
            bgBtn.setText("Фон: " + KiwigramVisualGifts.BACKDROPS[selectedBg[0]].name + "  ▸");
        });
        box.addView(bgBtn);

        TextView pinBtn = new TextView(ctx);
        pinBtn.setText("Орбита вокруг аватара: " + (pinned[0] ? "ДА ★" : "Нет"));
        pinBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f);
        pinBtn.setTypeface(AndroidUtilities.bold());
        pinBtn.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4));
        pinBtn.setPadding(0, dp(8), 0, dp(4));
        pinBtn.setOnClickListener(v -> {
            pinned[0] = !pinned[0];
            pinBtn.setText("Орбита вокруг аватара: " + (pinned[0] ? "ДА ★" : "Нет"));
        });
        box.addView(pinBtn);

        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle(m.emoji + " " + m.title);
        b.setView(box);
        b.setPositiveButton("Сохранить", (d, w) -> {
            int parsed = nft.number;
            try {
                parsed = Integer.parseInt(numEt.getText().toString().trim());
            } catch (Throwable ignore) {}
            KiwigramVisualGifts.EquippedNft updated = new KiwigramVisualGifts.EquippedNft(
                    nft.uid, nft.modelId, Math.max(1, parsed), selectedBg[0], pinned[0]
            );
            KiwigramVisualGifts.addOrUpdate(currentAccount, updated);
            refresh();
        });
        b.setNeutralButton("Удалить", (d, w) -> {
            KiwigramVisualGifts.remove(currentAccount, nft.uid);
            refresh();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void refresh() {
        rebuildPreview();
        if (fragmentView != null) {
            fragmentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        }
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
            listView.invalidateItemDecorations();
        }
    }
}
