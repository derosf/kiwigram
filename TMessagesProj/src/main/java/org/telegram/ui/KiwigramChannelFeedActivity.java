package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

import java.util.ArrayList;
import java.util.Collections;

/**
 * Unified Kiwigram Channel Feed: shows posts from all subscribed broadcast
 * channels sorted newest-first in Material You card tiles.
 */
public class KiwigramChannelFeedActivity extends BaseFragment {

    private static final int MENU_REFRESH = 1;

    private static class FeedItem {
        long dialogId;
        int messageId;
        TLRPC.Chat chat;
        String channelTitle;
        String text;
        int date;
    }

    private final ArrayList<FeedItem> items = new ArrayList<>();
    private final ArrayList<TLRPC.Chat> subscribedChannels = new ArrayList<>();
    private RecyclerListView listView;
    private FeedAdapter adapter;
    private TextView emptyView;
    private boolean loading = false;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle("Лента каналов");
        actionBar.setAllowOverlayTitle(true);
        ActionBarMenu menu = actionBar.createMenu();
        menu.addItem(MENU_REFRESH, R.drawable.msg_retry);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                } else if (id == MENU_REFRESH) {
                    loadFeed(true);
                }
            }
        });

        FrameLayout root = new FrameLayout(context);
        org.telegram.ui.ActionBar.ThemeBind.backgroundColor(root, Theme.key_windowBackgroundGray);

        listView = new RecyclerListView(context);
        listView.setLayoutManager(new LinearLayoutManager(context));
        listView.setPadding(0, dp(8), 0, dp(16));
        listView.setClipToPadding(false);
        adapter = new FeedAdapter(context);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((view, position) -> {
            if (position < 0 || position >= items.size()) return;
            FeedItem item = items.get(position);
            Bundle args = new Bundle();
            args.putLong("chat_id", -item.dialogId);
            if (item.messageId > 0) {
                args.putInt("message_id", item.messageId);
            }
            presentFragment(new ChatActivity(args));
        });
        root.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        emptyView = new TextView(context);
        emptyView.setText("Подпишитесь на каналы, чтобы видеть их посты в одной ленте");
        emptyView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        emptyView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        emptyView.setGravity(Gravity.CENTER);
        emptyView.setPadding(dp(32), 0, dp(32), 0);
        emptyView.setVisibility(View.GONE);
        root.addView(emptyView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = root;
        loadFeed(true);
        return fragmentView;
    }

    private void loadFeed(boolean fetchHistory) {
        items.clear();
        subscribedChannels.clear();

        ArrayList<TLRPC.Dialog> dialogs = getMessagesController().getAllDialogs();
        if (dialogs != null) {
            for (int i = 0; i < dialogs.size(); i++) {
                TLRPC.Dialog d = dialogs.get(i);
                if (d == null || d.id >= 0) continue;
                TLRPC.Chat chat = getMessagesController().getChat(-d.id);
                if (chat == null || !ChatObject.isChannelAndNotMegaGroup(chat)) continue;
                subscribedChannels.add(chat);

                ArrayList<MessageObject> list = getMessagesController().dialogMessage.get(d.id);
                if (list != null && !list.isEmpty()) {
                    FeedItem fi = fromMessageObject(d.id, chat, list.get(0));
                    if (fi != null) {
                        items.add(fi);
                    }
                }
            }
        }
        sortAndRefresh();

        if (fetchHistory && !loading && !subscribedChannels.isEmpty()) {
            loading = true;
            int limitChannels = Math.min(12, subscribedChannels.size());
            final int[] remaining = new int[]{limitChannels};
            for (int i = 0; i < limitChannels; i++) {
                TLRPC.Chat chat = subscribedChannels.get(i);
                long dialogId = -chat.id;
                TLRPC.TL_messages_getHistory req = new TLRPC.TL_messages_getHistory();
                req.peer = getMessagesController().getInputPeer(dialogId);
                req.limit = 5;
                getConnectionsManager().sendRequest(req, (response, error) -> AndroidUtilities.runOnUIThread(() -> {
                    if (error == null && response instanceof TLRPC.messages_Messages) {
                        TLRPC.messages_Messages res = (TLRPC.messages_Messages) response;
                        for (int m = 0; m < res.messages.size(); m++) {
                            TLRPC.Message msg = res.messages.get(m);
                            if (msg == null || msg instanceof TLRPC.TL_messageService) continue;
                            if (!containsMessage(dialogId, msg.id)) {
                                FeedItem fi = new FeedItem();
                                fi.dialogId = dialogId;
                                fi.messageId = msg.id;
                                fi.chat = chat;
                                fi.channelTitle = chat.title != null ? chat.title : "Канал";
                                fi.text = describeMessage(msg);
                                fi.date = msg.date;
                                items.add(fi);
                            }
                        }
                        sortAndRefresh();
                    }
                    remaining[0]--;
                    if (remaining[0] <= 0) {
                        loading = false;
                    }
                }));
            }
        }
    }

    private boolean containsMessage(long dialogId, int msgId) {
        for (int i = 0; i < items.size(); i++) {
            FeedItem fi = items.get(i);
            if (fi.dialogId == dialogId && fi.messageId == msgId) {
                return true;
            }
        }
        return false;
    }

    private FeedItem fromMessageObject(long dialogId, TLRPC.Chat chat, MessageObject mo) {
        if (mo == null || mo.messageOwner == null) return null;
        FeedItem fi = new FeedItem();
        fi.dialogId = dialogId;
        fi.messageId = mo.getId();
        fi.chat = chat;
        fi.channelTitle = chat.title != null ? chat.title : "Канал";
        fi.text = describeMessage(mo.messageOwner);
        fi.date = mo.messageOwner.date;
        return fi;
    }

    private String describeMessage(TLRPC.Message msg) {
        if (!TextUtils.isEmpty(msg.message)) {
            return msg.message.trim();
        }
        if (msg.media instanceof TLRPC.TL_messageMediaPhoto) {
            return "📷 Фото";
        }
        if (msg.media instanceof TLRPC.TL_messageMediaDocument) {
            return "📎 Медиа / файл";
        }
        if (msg.media instanceof TLRPC.TL_messageMediaPoll) {
            return "📊 Опрос";
        }
        if (msg.media instanceof TLRPC.TL_messageMediaGeo || msg.media instanceof TLRPC.TL_messageMediaVenue) {
            return "📍 Геопозиция";
        }
        return "Сообщение";
    }

    private void sortAndRefresh() {
        Collections.sort(items, (a, b) -> Integer.compare(b.date, a.date));
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
        if (emptyView != null) {
            emptyView.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }

    private class FeedAdapter extends RecyclerListView.SelectionAdapter {
        private final Context context;

        FeedAdapter(Context context) {
            this.context = context;
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            return true;
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LinearLayout card = new LinearLayout(context);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(14), dp(12), dp(14), dp(12));
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(26));
            bg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            card.setBackground(bg);

            LinearLayout header = new LinearLayout(context);
            header.setOrientation(LinearLayout.HORIZONTAL);
            header.setGravity(Gravity.CENTER_VERTICAL);

            BackupImageView avatar = new BackupImageView(context);
            avatar.setRoundRadius(dp(18));
            avatar.setTag("avatar");
            header.addView(avatar, LayoutHelper.createLinear(36, 36, 0, 0, 10, 0));

            LinearLayout titleCol = new LinearLayout(context);
            titleCol.setOrientation(LinearLayout.VERTICAL);

            TextView title = new TextView(context);
            title.setTag("title");
            title.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
            title.setTypeface(AndroidUtilities.bold());
            title.setSingleLine(true);
            title.setEllipsize(TextUtils.TruncateAt.END);
            titleCol.addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

            TextView date = new TextView(context);
            date.setTag("date");
            date.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
            date.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
            titleCol.addView(date, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

            header.addView(titleCol, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
            card.addView(header, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

            TextView body = new TextView(context);
            body.setTag("body");
            body.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            body.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            body.setMaxLines(6);
            body.setEllipsize(TextUtils.TruncateAt.END);
            card.addView(body, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

            FrameLayout wrapper = new FrameLayout(context);
            wrapper.setPadding(dp(10), dp(4), dp(10), dp(4));
            wrapper.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            wrapper.addView(card, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            return new RecyclerListView.Holder(wrapper);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            FeedItem item = items.get(position);
            FrameLayout wrapper = (FrameLayout) holder.itemView;
            LinearLayout card = (LinearLayout) wrapper.getChildAt(0);
            if (card.getBackground() instanceof GradientDrawable) {
                ((GradientDrawable) card.getBackground()).setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            }
            BackupImageView avatar = card.findViewWithTag("avatar");
            AvatarDrawable ad = new AvatarDrawable();
            ad.setInfo(currentAccount, item.chat);
            avatar.setForUserOrChat(item.chat, ad);

            TextView title = card.findViewWithTag("title");
            title.setText(item.channelTitle);
            title.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));

            TextView date = card.findViewWithTag("date");
            date.setText(LocaleController.formatDateTime(item.date, true));
            date.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));

            TextView body = card.findViewWithTag("body");
            body.setText(item.text);
            body.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        }
    }
}
