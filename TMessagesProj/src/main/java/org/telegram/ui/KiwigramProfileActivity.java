package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.PorterDuffXfermode;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.graphics.ColorUtils;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.telegram.PhoneFormat.PhoneFormat;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.Emoji;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.KiwigramAvatarShape;
import org.telegram.ui.ActionBar.KiwigramProfileBanner;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.AudioPlayerAlert;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.MediaActivity;
import org.telegram.ui.Components.ProfileBalanceView;
import org.telegram.ui.Components.SharedMediaLayout;
import org.telegram.ui.Components.ProfileMusicView;
import org.telegram.ui.Components.voip.VoIPHelper;
import org.telegram.ui.Wallet.GramWallet;
import org.telegram.ui.Wallet.ProfileWalletCardDialog;
import org.telegram.ui.Components.KiwigramNewYear;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.QrShare.QrShareActivity;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Profile screen in Material 3 Expressive style (no Liquid Glass). It is both the own profile (the "Профиль" tab) and
 * the profile of any other user: Kiwigram swaps the stock profile for this screen when a user is opened.
 *
 * Top to bottom: a banner with the avatar in the chosen shape, the name and the last-seen time, the saved music and
 * the wallet balance (only when there are any), two big buttons, rounded info cards (phone, username, ID, bio) and a
 * menu (gifts, posts, post archive, ...).
 *
 * The own screen has no back arrow, because it lives in the main tabs and keeps a gap for the floating navigation
 * panel. The own banner is chosen in
 * Settings → Kiwigram → Внешний вид → «Баннер профиля».
 */
public class KiwigramProfileActivity extends BaseFragment implements NotificationCenter.NotificationCenterDelegate, MainTabsActivity.TabFragmentDelegate {

    private static final int POS_SINGLE = 0;
    private static final int POS_FIRST = 1;
    private static final int POS_MIDDLE = 2;
    private static final int POS_LAST = 3;

    private static final int SIDE_LEFT = 0;
    private static final int SIDE_RIGHT = 1;
    private static final int SIDE_SINGLE = 2;

    private static final int BIG_RADIUS = 28;
    private static final int SMALL_RADIUS = 8;

    /** Arguments of the stock profile that may be replaced by this screen; anything else needs the stock one. */
    private static final Set<String> SUBSTITUTE_KEYS = new HashSet<>(Arrays.asList("user_id", "hasMainTabs", "show_add_to_contacts"));
    public static final String ARG_STOCK = "kiwigram_stock";

    private long userId;
    private boolean isSelf;
    private boolean hasMainTabs;
    private MessagesController.SavedMusicList savedMusicList;
    private ProfileBalanceView balanceAnchor;

    private FrameLayout root;
    private ScrollView scrollView;
    private LinearLayout content;
    private View statusScrim;
    private KiwigramNewYear.SnowView snowView;
    private boolean newYear;

    private ImageView backButton;
    /** Counts of shared media by type (photo/video, files, voice, links, music, gifs); null until loaded. */
    private int[] mediaCounts;
    private BackupImageView avatarImage;
    private ShapeFrame avatarContainer;

    private int topInset = AndroidUtilities.statusBarHeight;
    private int bottomInset;
    private String lastSignature;
    private boolean resumed;

    private final Runnable bannerListener = () -> AndroidUtilities.runOnUIThread(() -> checkUpdate(true));
    private final Runnable statusTicker = new Runnable() {
        @Override
        public void run() {
            checkUpdate(false);
            if (resumed) {
                AndroidUtilities.runOnUIThread(this, 30000);
            }
        }
    };

    public KiwigramProfileActivity(Bundle args) {
        super(args);
    }

    /**
     * Called for every fragment that is about to be shown: a plain profile of a normal user becomes this screen.
     * Bots, deleted accounts, the own profile opened from settings and profiles opened with special arguments
     * (gifts, secret chats, reports, ...) stay stock.
     */
    public static BaseFragment substitute(BaseFragment fragment) {
        try {
            if (fragment == null || fragment.getClass() != ProfileActivity.class) {
                return fragment;
            }
            final Bundle args = fragment.getArguments();
            if (args == null || args.getBoolean(ARG_STOCK, false) || args.getBoolean("expandPhoto", false)) {
                return fragment;
            }
            final long uid = args.getLong("user_id", 0);
            if (uid == 0 || args.getLong("chat_id", 0) != 0) {
                return fragment;
            }
            for (String key : args.keySet()) {
                if (!SUBSTITUTE_KEYS.contains(key)) {
                    return fragment;
                }
            }
            final int account = fragment.getCurrentAccount();
            final TLRPC.User user = MessagesController.getInstance(account).getUser(uid);
            if (user == null || UserObject.isBot(user) || UserObject.isDeleted(user) || UserObject.isReplyUser(user)
                    || uid == org.telegram.messenger.UserConfig.getInstance(account).getClientUserId()) {
                return fragment;
            }
            return new KiwigramProfileActivity(new Bundle(args));
        } catch (Throwable e) {
            FileLog.e(e);
            return fragment;
        }
    }

    @Override
    public boolean onFragmentCreate() {
        final long selfId = getUserConfig().getClientUserId();
        userId = arguments != null ? arguments.getLong("user_id", 0) : 0;
        if (userId == 0) {
            userId = selfId;
        }
        isSelf = userId == selfId;
        if (arguments != null) {
            hasMainTabs = arguments.getBoolean("hasMainTabs", false);
        }
        if (!isSelf) {
            if (getMessagesController().getUser(userId) == null) {
                return false;
            }
        }
        getNotificationCenter().addObserver(this, NotificationCenter.updateInterfaces);
        getNotificationCenter().addObserver(this, NotificationCenter.userInfoDidLoad);
        getNotificationCenter().addObserver(this, NotificationCenter.mediaCountsDidLoad);
        getNotificationCenter().addObserver(this, NotificationCenter.mainUserInfoChanged);
        NotificationCenter.getGlobalInstance().addObserver(this, NotificationCenter.didSetNewTheme);
        KiwigramProfileBanner.addListener(bannerListener);
        getMediaDataController().getMediaCounts(userId, 0L, classGuid);
        final TLRPC.User user = getMessagesController().getUser(userId);
        if (user != null) {
            getMessagesController().loadFullUser(user, classGuid, true);
        }
        return super.onFragmentCreate();
    }

    @Override
    public void onFragmentDestroy() {
        super.onFragmentDestroy();
        getNotificationCenter().removeObserver(this, NotificationCenter.updateInterfaces);
        getNotificationCenter().removeObserver(this, NotificationCenter.userInfoDidLoad);
        getNotificationCenter().removeObserver(this, NotificationCenter.mediaCountsDidLoad);
        getNotificationCenter().removeObserver(this, NotificationCenter.mainUserInfoChanged);
        NotificationCenter.getGlobalInstance().removeObserver(this, NotificationCenter.didSetNewTheme);
        KiwigramProfileBanner.removeListener(bannerListener);
        AndroidUtilities.cancelRunOnUIThread(statusTicker);
    }

    @Override
    public ActionBar createActionBar(Context context) {
        return null;
    }

    @Override
    public boolean isSupportEdgeToEdge() {
        return true;
    }

    @Override
    public boolean drawEdgeNavigationBar() {
        return false;
    }

    @Override
    public boolean isLightStatusBar() {
        // the banner is dark under the status bar (there is a scrim), so the icons stay light
        return false;
    }

    @Override
    public boolean canParentTabsSlide(MotionEvent ev, boolean forward) {
        return true;
    }

    @Override
    public void onParentScrollToTop() {
        if (scrollView != null) {
            scrollView.smoothScrollTo(0, 0);
        }
    }

    @Override
    public View createView(Context context) {
        hasOwnBackground = true;

        root = new FrameLayout(context);
        scrollView = new ScrollView(context);
        scrollView.setVerticalScrollBarEnabled(false);
        scrollView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scrollView.setFillViewport(true);
        root.addView(scrollView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        scrollView.addView(content, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        snowView = new KiwigramNewYear.SnowView(context, () -> resumed && newYear);
        root.addView(snowView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        statusScrim = new View(context);
        root.addView(statusScrim, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 10, Gravity.TOP));

        if (!hasMainTabs) {
            // a profile of another user lives in the usual stack and needs a way back
            backButton = new ImageView(context);
            backButton.setScaleType(ImageView.ScaleType.CENTER);
            backButton.setImageResource(R.drawable.ic_ab_back);
            backButton.setColorFilter(new PorterDuffColorFilter(0xFFFFFFFF, PorterDuff.Mode.SRC_IN));
            final GradientDrawable backShape = new GradientDrawable();
            backShape.setShape(GradientDrawable.OVAL);
            backShape.setColor(0x66000000);
            final GradientDrawable backMask = new GradientDrawable();
            backMask.setShape(GradientDrawable.OVAL);
            backMask.setColor(0xFFFFFFFF);
            backButton.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), backShape, backMask));
            backButton.setOnClickListener(v -> finishFragment());
            backButton.setContentDescription("Назад");
            root.addView(backButton, LayoutHelper.createFrame(44, 44, Gravity.TOP | Gravity.LEFT, 12, 8, 0, 0));
        }

        ViewCompat.setOnApplyWindowInsetsListener(root, this::onApplyWindowInsets);

        fragmentView = root;
        rebuild();
        return root;
    }

    @NonNull
    private WindowInsetsCompat onApplyWindowInsets(@NonNull View v, @NonNull WindowInsetsCompat insets) {
        final Insets systemInsets = AndroidUtilities.getDefaultWindowInsets(insets, false);
        applyInsets(systemInsets.top, systemInsets.bottom);
        return WindowInsetsCompat.CONSUMED;
    }

    @Override
    public void onInsets(int left, int top, int right, int bottom) {
        applyInsets(top, bottom);
    }

    private void applyInsets(int top, int bottom) {
        if (top != topInset || bottom != bottomInset) {
            topInset = top;
            bottomInset = bottom;
            if (backButton != null) {
                final FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) backButton.getLayoutParams();
                lp.topMargin = top + dp(8);
                backButton.setLayoutParams(lp);
            }
            checkUpdate(true);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        resumed = true;
        checkUpdate(false);
        invalidateEffects();
        AndroidUtilities.cancelRunOnUIThread(statusTicker);
        AndroidUtilities.runOnUIThread(statusTicker, 30000);
    }

    @Override
    public void onPause() {
        super.onPause();
        resumed = false;
        AndroidUtilities.cancelRunOnUIThread(statusTicker);
    }

    @Override
    public void onParentTabAppear() {
        checkUpdate(false);
        invalidateEffects();
    }

    private void invalidateEffects() {
        if (root != null) {
            root.invalidate();
            snowView.invalidate();
            if (content != null && content.getChildCount() > 0 && content.getChildAt(0) instanceof ViewGroup) {
                final ViewGroup header = (ViewGroup) content.getChildAt(0);
                for (int i = 0; i < header.getChildCount(); i++) {
                    header.getChildAt(i).invalidate();
                }
            }
        }
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.userInfoDidLoad) {
            if (args.length > 0 && args[0] instanceof Long && (Long) args[0] != userId) {
                return;
            }
        }
        if (id == NotificationCenter.mediaCountsDidLoad) {
            if (args.length > 2 && args[0] instanceof Long && (Long) args[0] == userId
                    && args[1] instanceof Long && (Long) args[1] == 0L && args[2] instanceof int[]) {
                mediaCounts = (int[]) args[2];
                checkUpdate(false);
            }
            return;
        }
        if (id == NotificationCenter.didSetNewTheme) {
            checkUpdate(true);
            return;
        }
        checkUpdate(false);
    }

    // ---------------------------------------------------------------------------------------------------------------

    private TLRPC.User getUser() {
        TLRPC.User user = getMessagesController().getUser(userId);
        if (user == null && isSelf) {
            user = getUserConfig().getCurrentUser();
        }
        return user;
    }

    private String getAbout() {
        final TLRPC.UserFull full = getMessagesController().getUserFull(userId);
        return full != null && !TextUtils.isEmpty(full.about) ? full.about : null;
    }

    private String getPhone(TLRPC.User user) {
        if (user == null || TextUtils.isEmpty(user.phone)) {
            return null;
        }
        try {
            return PhoneFormat.getInstance().format("+" + user.phone);
        } catch (Exception e) {
            return "+" + user.phone;
        }
    }

    /** "в сети" while online, else the exact time of the last visit. */
    private String getStatusText(TLRPC.User user) {
        if (user == null) {
            return isSelf ? "в сети" : "";
        }
        final boolean[] online = new boolean[1];
        final String formatted = org.telegram.messenger.LocaleController.formatUserStatus(currentAccount, user, online);
        if (online[0] || isSelf && (user.status == null || user.status instanceof TLRPC.TL_userStatusEmpty)) {
            return "в сети";
        }
        if (user.status == null || user.status instanceof TLRPC.TL_userStatusEmpty) {
            return formatted;
        }
        if (user.status.expires > 0) {
            try {
                final SimpleDateFormat format = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault());
                return "был(а) " + format.format(new Date(user.status.expires * 1000L));
            } catch (Exception e) {
                FileLog.e(e);
            }
        }
        return formatted;
    }

    private String buildSignature() {
        final TLRPC.User user = getUser();
        final StringBuilder sb = new StringBuilder();
        if (user != null) {
            sb.append(UserObject.getUserName(user)).append('|');
            sb.append(user.phone).append('|');
            sb.append(UserObject.getPublicUsername(user)).append('|');
            sb.append(user.photo != null ? user.photo.photo_id : 0).append('|');
            sb.append(getStatusText(user)).append('|');
        }
        sb.append(getAbout()).append('|');
        final TLRPC.UserFull full = getMessagesController().getUserFull(userId);
        if (full != null) {
            sb.append(full.saved_music != null ? full.saved_music.id : 0).append('|');
            sb.append(full.wallet_card != null ? full.wallet_card.balance : -1).append('|');
            sb.append(full.stargifts_count).append('|').append(full.stories_pinned_available).append('|');
            sb.append(full.common_chats_count).append('|');
        }
        sb.append(mediaCounts != null ? Arrays.toString(mediaCounts) : "-").append('|');
        sb.append(getAvatarShape()).append('|');
        sb.append(KiwigramProfileBanner.getVersion()).append('|');
        sb.append(KiwigramProfileBanner.isNewYearMode()).append('|');
        sb.append(Theme.getColor(Theme.key_featuredStickers_addButton)).append('|');
        sb.append(Theme.getColor(Theme.key_windowBackgroundWhite)).append('|');
        sb.append(Theme.getColor(Theme.key_windowBackgroundGray)).append('|');
        sb.append(topInset).append('|').append(bottomInset);
        return sb.toString();
    }

    private void checkUpdate(boolean force) {
        if (root == null) {
            return;
        }
        final String signature = buildSignature();
        if (force || !signature.equals(lastSignature)) {
            rebuild();
        }
    }

    // ---------------------------------------------------------------------------------------------------------------

    private boolean dark;
    private int accent;
    private int pageColor;
    private int cardColor;
    private int textColor;
    private int subTextColor;
    private int primaryContainer;
    private int secondaryContainer;
    private int tertiaryContainer;
    private int neutralContainer;

    private void computeColors() {
        dark = Theme.isCurrentThemeDark();
        accent = Theme.getColor(Theme.key_featuredStickers_addButton) | 0xFF000000;
        pageColor = Theme.getColor(Theme.key_windowBackgroundGray);
        cardColor = Theme.getColor(Theme.key_windowBackgroundWhite);
        textColor = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        subTextColor = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2);
        primaryContainer = ColorUtils.blendARGB(pageColor, accent, dark ? 0.5f : 0.24f);
        secondaryContainer = ColorUtils.blendARGB(pageColor, accent, dark ? 0.2f : 0.1f);
        final float[] hsv = new float[3];
        Color.colorToHSV(accent, hsv);
        hsv[0] = (hsv[0] + 60f) % 360f;
        final int tertiary = Color.HSVToColor(hsv);
        tertiaryContainer = ColorUtils.blendARGB(cardColor, tertiary, dark ? 0.5f : 0.28f);
        neutralContainer = ColorUtils.blendARGB(cardColor, textColor, dark ? 0.16f : 0.1f);
    }

    private void rebuild() {
        if (root == null) {
            return;
        }
        final Context context = root.getContext();
        final int scrollY = scrollView.getScrollY();
        computeColors();
        lastSignature = buildSignature();

        newYear = KiwigramProfileBanner.isNewYearMode();
        snowView.setSnowColor(dark ? 0xCCFFFFFF : 0xCC9FB4D0);
        snowView.setVisibility(newYear ? View.VISIBLE : View.GONE);
        snowView.invalidate();

        root.setBackgroundColor(pageColor);
        final GradientDrawable scrim = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0x66000000, 0x00000000});
        statusScrim.setBackground(scrim);
        final FrameLayout.LayoutParams scrimParams = (FrameLayout.LayoutParams) statusScrim.getLayoutParams();
        scrimParams.height = topInset + dp(16);
        statusScrim.setLayoutParams(scrimParams);

        content.removeAllViews();
        final TLRPC.User user = getUser();

        content.addView(buildHeader(context, user), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        final TLRPC.UserFull full = getMessagesController().getUserFull(userId);

        // big buttons
        final LinearLayout buttons = new LinearLayout(context);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        if (isSelf) {
            final View favorites = buildActionButton(context, R.drawable.msg_saved, "Избранное", primaryContainer, SIDE_LEFT);
            favorites.setOnClickListener(v -> {
                final Bundle args = new Bundle();
                args.putLong("user_id", getUserConfig().getClientUserId());
                presentFragment(new ChatActivity(args));
            });
            final View edit = buildActionButton(context, R.drawable.msg_edit, "Изменить", secondaryContainer, SIDE_RIGHT);
            edit.setOnClickListener(v -> presentFragment(new UserInfoActivity()));
            buttons.addView(favorites, LayoutHelper.createLinear(0, 80, 1f, 0, 0, 2, 0));
            buttons.addView(edit, LayoutHelper.createLinear(0, 80, 1f, 2, 0, 0, 0));
        } else {
            final boolean canCall = user != null && full != null && full.phone_calls_available;
            final View write = buildActionButton(context, R.drawable.msg_message, "Написать", primaryContainer, canCall ? SIDE_LEFT : SIDE_SINGLE);
            write.setOnClickListener(v -> {
                final Bundle args = new Bundle();
                args.putLong("user_id", userId);
                presentFragment(new ChatActivity(args));
            });
            buttons.addView(write, LayoutHelper.createLinear(0, 80, 1f, 0, 0, canCall ? 2 : 0, 0));
            if (canCall) {
                final View call = buildActionButton(context, R.drawable.msg_calls, "Позвонить", secondaryContainer, SIDE_RIGHT);
                call.setOnClickListener(v -> {
                    final TLRPC.User target = getUser();
                    if (target != null && getParentActivity() != null) {
                        final TLRPC.UserFull info = getMessagesController().getUserFull(userId);
                        VoIPHelper.startCall(target, false, info != null && info.video_calls_available, getParentActivity(), info, getAccountInstance());
                    }
                });
                buttons.addView(call, LayoutHelper.createLinear(0, 80, 1f, 2, 0, 0, 0));
            }
        }
        content.addView(buttons, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 12, 0, 12, 8));

        // info cards
        final String phone = getPhone(user);
        final String username = user != null ? UserObject.getPublicUsername(user) : null;
        final String about = getAbout();
        final int count = (phone != null ? 1 : 0) + (!TextUtils.isEmpty(username) ? 1 : 0) + 1 + (about != null ? 1 : 0);
        int index = 0;

        if (phone != null) {
            final String copyPhone = phone;
            content.addView(buildCard(context, R.drawable.msg_calls, primaryContainer, copyPhone, "Телефон",
                    positionFor(index++, count), v -> copyText(copyPhone, "Номер скопирован"), 0, null), cardParams());
        }
        if (!TextUtils.isEmpty(username)) {
            final String handle = "@" + username;
            content.addView(buildCard(context, R.drawable.msg_mention, tertiaryContainer, handle, "Имя пользователя",
                    positionFor(index++, count), v -> copyText(handle, "Имя пользователя скопировано"),
                    isSelf ? R.drawable.msg_qrcode : 0, isSelf ? v -> presentFragment(QrShareActivity.self(currentAccount)) : null), cardParams());
        }
        final String idText = String.valueOf(userId);
        content.addView(buildCard(context, R.drawable.menu_hashtag, neutralContainer, idText, "ID",
                positionFor(index++, count), v -> copyText(idText, "ID скопирован"), 0, null), cardParams());
        if (about != null) {
            content.addView(buildCard(context, R.drawable.msg_info, secondaryContainer, about, "О себе",
                    positionFor(index++, count), v -> copyText(about, "Текст скопирован"), 0, null), cardParams());
        }

        // menu: gifts, posts, archive of posts, ...
        // everything the Telegram profile has: gifts, posts, media tabs and common groups (only what is not empty)
        final ArrayList<MenuEntry> menu = new ArrayList<>();
        if (isSelf || full != null && full.stargifts_count > 0) {
            menu.add(new MenuEntry(R.drawable.menu_gift, primaryContainer, "Подарки", full != null ? full.stargifts_count : 0, v -> openGifts()));
        }
        if (isSelf || full != null && full.stories_pinned_available) {
            menu.add(new MenuEntry(R.drawable.msg_stories_saved, tertiaryContainer, "Публикации", 0, v -> openStories(false)));
        }
        if (isSelf) {
            menu.add(new MenuEntry(R.drawable.msg_stories_archive, secondaryContainer, "Архив публикаций", 0, v -> openStories(true)));
        }
        addMediaEntry(menu, R.drawable.msg_media, primaryContainer, "Фото и видео", 0, SharedMediaLayout.TAB_PHOTOVIDEO);
        addMediaEntry(menu, R.drawable.msg_filled_data_files, secondaryContainer, "Файлы", 1, SharedMediaLayout.TAB_FILES);
        addMediaEntry(menu, R.drawable.msg_link, tertiaryContainer, "Ссылки", 3, SharedMediaLayout.TAB_LINKS);
        addMediaEntry(menu, R.drawable.files_music, primaryContainer, "Музыка", 4, SharedMediaLayout.TAB_AUDIO);
        addMediaEntry(menu, R.drawable.msg_filled_data_voice, secondaryContainer, "Голосовые сообщения", 2, SharedMediaLayout.TAB_VOICE);
        addMediaEntry(menu, R.drawable.msg_gif, tertiaryContainer, "GIF", 5, SharedMediaLayout.TAB_GIF);
        if (!isSelf && full != null && full.common_chats_count > 0) {
            menu.add(new MenuEntry(R.drawable.msg_groups, primaryContainer, "Общие группы", full.common_chats_count, v -> openCommonGroups()));
        }
        if (!isSelf) {
            menu.add(new MenuEntry(R.drawable.msg_openprofile, neutralContainer, "Полный профиль Telegram", 0, v -> openStockProfile()));
        }
        for (int i = 0; i < menu.size(); i++) {
            final MenuEntry entry = menu.get(i);
            final LinearLayout.LayoutParams lp = LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 12, i == 0 ? 12 : 0, 12, 2);
            content.addView(buildMenuRow(context, entry, positionFor(i, menu.size())), lp);
        }

        // a gap for the floating navigation panel
        final View spacer = new View(context);
        final int panel = hasMainTabs ? dp(DialogsActivity.MAIN_TABS_HEIGHT_WITH_MARGINS) : 0;
        content.addView(spacer, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 0));
        spacer.getLayoutParams().height = panel + bottomInset + dp(24);

        scrollView.post(() -> scrollView.scrollTo(0, scrollY));
    }

    private int positionFor(int index, int count) {
        if (count == 1) {
            return POS_SINGLE;
        }
        if (index == 0) {
            return POS_FIRST;
        }
        return index == count - 1 ? POS_LAST : POS_MIDDLE;
    }

    private LinearLayout.LayoutParams cardParams() {
        return LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 12, 0, 12, 2);
    }

    private int getAvatarShape() {
        return KiwigramThemeConfig.getAvatarShape();
    }

    private static class MenuEntry {
        final int icon;
        final int iconBg;
        final String title;
        final int count;
        final View.OnClickListener onClick;

        MenuEntry(int icon, int iconBg, String title, int count, View.OnClickListener onClick) {
            this.icon = icon;
            this.iconBg = iconBg;
            this.title = title;
            this.count = count;
            this.onClick = onClick;
        }
    }

    /** Gifts open on the gifts tab of the stock profile: the gift grid lives inside it. */
    private void openGifts() {
        final Bundle args = new Bundle();
        args.putLong("user_id", userId);
        args.putBoolean("open_gifts", true);
        args.putBoolean(ARG_STOCK, true);
        if (isSelf) {
            args.putBoolean("my_profile", true);
        }
        presentFragment(new ProfileActivity(args));
    }

    private void openStories(boolean archive) {
        final Bundle args = new Bundle();
        args.putInt("type", MediaActivity.TYPE_STORIES);
        args.putLong("dialog_id", userId);
        if (archive) {
            args.putInt("start_from", SharedMediaLayout.TAB_ARCHIVED_STORIES);
        }
        presentFragment(new MediaActivity(args, null));
    }

    private void addMediaEntry(ArrayList<MenuEntry> menu, int icon, int iconBg, String title, int countIndex, int tab) {
        final int count = mediaCounts != null && countIndex < mediaCounts.length ? mediaCounts[countIndex] : 0;
        if (count > 0) {
            menu.add(new MenuEntry(icon, iconBg, title, count, v -> openMediaTab(tab)));
        }
    }

    /** The shared media screen opened on the given tab (photos and videos, files, links, music, voice, GIF). */
    private void openMediaTab(int tab) {
        final Bundle args = new Bundle();
        args.putLong("dialog_id", userId);
        args.putInt("start_from", tab);
        presentFragment(new MediaActivity(args, null));
    }

    private void openCommonGroups() {
        final Bundle args = new Bundle();
        args.putLong("user_id", userId);
        args.putBoolean("open_common", true);
        args.putBoolean(ARG_STOCK, true);
        presentFragment(new ProfileActivity(args));
    }

    /** Block, report, secret chat and everything else that only the stock profile knows. */
    private void openStockProfile() {
        final Bundle args = arguments != null ? new Bundle(arguments) : new Bundle();
        args.putLong("user_id", userId);
        args.putBoolean(ARG_STOCK, true);
        presentFragment(new ProfileActivity(args));
    }

    private void copyText(String text, String message) {
        AndroidUtilities.addToClipboard(text);
        BulletinFactory.of(this).createCopyBulletin(message).show();
    }

    // ---------------------------------------------------------------------------------------------------------------

    private View buildHeader(Context context, TLRPC.User user) {
        final FrameLayout header = new FrameLayout(context);
        final TLRPC.UserFull full = getMessagesController().getUserFull(userId);
        final CharSequence musicText = full != null && full.saved_music != null ? getMusicText(full.saved_music) : null;
        final boolean hasBalance = full != null && full.wallet_card != null;
        final boolean hasPills = musicText != null || hasBalance;
        final int shape = getAvatarShape();
        final int height = topInset + dp(314) + (hasPills ? dp(46) : 0);

        final Drawable bannerDrawable = isSelf
                ? KiwigramProfileBanner.createDrawable(accent)
                : KiwigramProfileBanner.createAutoDrawable(accent);
        header.addView(new BannerView(context, height, bannerDrawable), LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        if (newYear) {
            final FrameLayout.LayoutParams garlandParams = LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP);
            garlandParams.topMargin = topInset;
            header.addView(new KiwigramNewYear.GarlandView(context, () -> resumed && newYear), garlandParams);
        }

        // avatar in the shape chosen in Внешний вид → Форма аватарки (circle, squircle, cookie or star)
        final int avatarColor = ColorUtils.blendARGB(accent, 0xFF000000, dark ? 0.45f : 0.1f);
        avatarContainer = new ShapeFrame(context, avatarColor, shape);
        avatarImage = new BackupImageView(context);
        avatarContainer.addView(avatarImage, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        final AvatarDrawable avatarDrawable = new AvatarDrawable();
        avatarDrawable.setInfo(currentAccount, user);
        avatarDrawable.setColor(avatarColor);
        avatarImage.setForUserOrChat(user, avatarDrawable);
        avatarContainer.setOnClickListener(v -> openAvatar());
        final FrameLayout.LayoutParams avatarParams = LayoutHelper.createFrame(128, 128, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        avatarParams.topMargin = topInset + dp(66);
        header.addView(avatarContainer, avatarParams);

        if (newYear) {
            // the hat sits on the outline of the avatar and follows its shape
            final int pad = dp(72);
            final int hatSize = dp(128) + pad * 2;
            final FrameLayout.LayoutParams hatParams = new FrameLayout.LayoutParams(hatSize, hatSize, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
            hatParams.topMargin = topInset + dp(66) - pad;
            header.addView(new KiwigramNewYear.HatView(context, dp(128), -62f, shape), hatParams);
        }

        // name
        final TextView name = new TextView(context);
        name.setTextColor(0xFFFFFFFF);
        name.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 28);
        name.setTypeface(AndroidUtilities.bold());
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        name.setGravity(Gravity.CENTER);
        name.setShadowLayer(dp(4), 0, dp(1), 0x66000000);
        final String userName = user != null ? UserObject.getUserName(user) : "";
        name.setText(Emoji.replaceEmoji(userName, name.getPaint().getFontMetricsInt(), false));
        final FrameLayout.LayoutParams nameParams = LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP, 24, 0, 24, 0);
        nameParams.topMargin = topInset + dp(66 + 128 + 12);
        header.addView(name, nameParams);

        // last seen
        final TextView status = new TextView(context);
        status.setTextColor(0xFFFFFFFF);
        status.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        status.setTypeface(AndroidUtilities.bold());
        status.setSingleLine(true);
        status.setGravity(Gravity.CENTER);
        status.setPadding(dp(18), 0, dp(18), 0);
        final String statusText = getStatusText(user);
        status.setText(statusText);
        final GradientDrawable pill = new GradientDrawable();
        pill.setCornerRadius(dp(16));
        pill.setColor(0x66000000);
        status.setBackground(pill);
        status.setVisibility(TextUtils.isEmpty(statusText) ? View.GONE : View.VISIBLE);
        final FrameLayout.LayoutParams statusParams = LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, 32, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        statusParams.topMargin = topInset + dp(66 + 128 + 12 + 42);
        header.addView(status, statusParams);

        // saved music and wallet balance under the signature; nothing is shown when there is neither
        if (hasPills) {
            final LinearLayout pills = new LinearLayout(context);
            pills.setOrientation(LinearLayout.HORIZONTAL);
            pills.setGravity(Gravity.CENTER);
            final int screenWidth = AndroidUtilities.displaySize.x;
            final int balanceWidthReserve = hasBalance ? dp(168) : 0;
            if (musicText != null) {
                final int maxText = Math.max(dp(80), screenWidth - dp(24) - dp(8) - balanceWidthReserve - dp(16 + 6 + 14 + 24));
                pills.addView(buildMusicPill(context, musicText, maxText), LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, 32, 0, 0, hasBalance ? 8 : 0, 0));
            }
            if (hasBalance) {
                pills.addView(buildBalancePill(context, user, full.wallet_card.balance), LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, 32));
            }
            final FrameLayout.LayoutParams pillsParams = LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 32, Gravity.TOP, 12, 0, 12, 0);
            pillsParams.topMargin = topInset + dp(66 + 128 + 12 + 42 + 32 + 10);
            header.addView(pills, pillsParams);
        }

        return header;
    }

    private CharSequence getMusicText(TLRPC.Document document) {
        final CharSequence author = ProfileMusicView.getAuthor(document);
        final CharSequence title = ProfileMusicView.getTitle(document);
        final boolean hasAuthor = !TextUtils.isEmpty(author);
        final boolean hasTitle = !TextUtils.isEmpty(title);
        if (hasAuthor && hasTitle) {
            return author + " - " + title;
        }
        if (hasAuthor || hasTitle) {
            return hasAuthor ? author : title;
        }
        return "Музыка";
    }

    private LinearLayout buildPillBase(Context context) {
        final LinearLayout pill = new LinearLayout(context);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(dp(12), 0, dp(8), 0);
        final GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(dp(16));
        shape.setColor(0x66000000);
        final GradientDrawable mask = new GradientDrawable();
        mask.setCornerRadius(dp(16));
        mask.setColor(0xFFFFFFFF);
        pill.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), shape, mask));
        return pill;
    }

    private ImageView pillIcon(Context context, int res, boolean tint, int sizeDp) {
        final ImageView icon = new ImageView(context);
        icon.setImageResource(res);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        if (tint) {
            icon.setColorFilter(new PorterDuffColorFilter(0xFFFFFFFF, PorterDuff.Mode.SRC_IN));
        }
        return icon;
    }

    private View buildMusicPill(Context context, CharSequence text, int maxTextWidth) {
        final LinearLayout pill = buildPillBase(context);
        pill.addView(pillIcon(context, R.drawable.files_music, true, 16), LayoutHelper.createLinear(16, 16, Gravity.CENTER_VERTICAL, 0, 0, 6, 0));
        final TextView title = new TextView(context);
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        title.setTypeface(AndroidUtilities.bold());
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setMaxWidth(maxTextWidth);
        title.setText(text);
        pill.addView(title, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL));
        pill.addView(pillIcon(context, R.drawable.arrow_more, true, 14), LayoutHelper.createLinear(14, 14, Gravity.CENTER_VERTICAL, 4, 0, 0, 0));
        pill.setOnClickListener(v -> playSavedMusic());
        return pill;
    }

    private View buildBalancePill(Context context, TLRPC.User user, long nanograms) {
        final FrameLayout holder = new FrameLayout(context);
        final LinearLayout pill = buildPillBase(context);
        final TextView label = new TextView(context);
        label.setTextColor(0xCCFFFFFF);
        label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        label.setSingleLine(true);
        label.setText("Баланс:");
        pill.addView(label, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL, 0, 0, 6, 0));
        pill.addView(pillIcon(context, R.drawable.profile_balance_gram_color, false, 16), LayoutHelper.createLinear(16, 16, Gravity.CENTER_VERTICAL, 0, 0, 4, 0));
        final TextView amount = new TextView(context);
        amount.setTextColor(0xFFFFFFFF);
        amount.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        amount.setTypeface(AndroidUtilities.bold());
        amount.setSingleLine(true);
        amount.setText(formatBalance(nanograms));
        pill.addView(amount, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL));
        pill.addView(pillIcon(context, R.drawable.arrow_more, true, 14), LayoutHelper.createLinear(14, 14, Gravity.CENTER_VERTICAL, 4, 0, 0, 0));
        holder.addView(pill, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.MATCH_PARENT));

        // the wallet card flies out of an invisible stock balance view that lies exactly under the pill
        balanceAnchor = new ProfileBalanceView(context, getResourceProvider());
        balanceAnchor.setBalance(nanograms);
        balanceAnchor.setAlpha(0f);
        holder.addView(balanceAnchor, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        pill.setOnClickListener(v -> {
            final TLRPC.UserFull info = getMessagesController().getUserFull(userId);
            final TLRPC.User target = getUser();
            if (info != null && info.wallet_card != null && getParentActivity() != null && balanceAnchor != null) {
                showDialog(new ProfileWalletCardDialog(this, balanceAnchor, target, info.wallet_card));
            }
        });
        return holder;
    }

    private String formatBalance(long nanograms) {
        final String raw = GramWallet.formatGramsBalance(nanograms, false);
        try {
            return new DecimalFormat("#,##0.#########", new DecimalFormatSymbols(Locale.US)).format(new BigDecimal(raw));
        } catch (Exception e) {
            return raw;
        }
    }

    private void playSavedMusic() {
        final TLRPC.UserFull info = getMessagesController().getUserFull(userId);
        if (info == null || info.saved_music == null || getParentActivity() == null) {
            return;
        }
        final long dialogId = userId;
        if (savedMusicList == null) {
            if (MediaController.getInstance().currentSavedMusicList != null
                    && MediaController.getInstance().currentSavedMusicList.currentAccount == currentAccount
                    && MediaController.getInstance().currentSavedMusicList.dialogId == dialogId) {
                savedMusicList = MediaController.getInstance().currentSavedMusicList;
            } else {
                savedMusicList = new MessagesController.SavedMusicList(currentAccount, dialogId);
                savedMusicList.setup(info.saved_music);
            }
        }
        if (!savedMusicList.list.isEmpty()) {
            boolean sameList = false;
            if (MediaController.getInstance().currentSavedMusicList != savedMusicList
                    || !MediaController.getInstance().isPlayingMessage(savedMusicList.list.get(0))) {
                MediaController.getInstance().cleanup();
            } else {
                sameList = true;
            }
            MediaController.getInstance().currentSavedMusicList = savedMusicList;
            MediaController.getInstance().getPlaylist().clear();
            MediaController.getInstance().getPlaylist().addAll(savedMusicList.list);
            if (!sameList) {
                MediaController.getInstance().playMessage(savedMusicList.list.get(0));
            }
            showDialog(new AudioPlayerAlert(getContext(), getResourceProvider()));
        }
    }

    private void openAvatar() {
        final TLRPC.User user = getUser();
        if (user == null || user.photo == null || user.photo.photo_big == null) {
            presentFragment(new UserInfoActivity());
            return;
        }
        PhotoViewer.getInstance().setParentActivity(this);
        if (user.photo.dc_id != 0) {
            user.photo.photo_big.dc_id = user.photo.dc_id;
        }
        PhotoViewer.getInstance().openPhoto(user.photo.photo_big, photoProvider);
    }

    private final PhotoViewer.PhotoViewerProvider photoProvider = new PhotoViewer.EmptyPhotoViewerProvider() {
        @Override
        public PhotoViewer.PlaceProviderObject getPlaceForPhoto(MessageObject messageObject, TLRPC.FileLocation fileLocation, int index, boolean needPreview, boolean closing) {
            if (fileLocation == null || avatarImage == null) {
                return null;
            }
            final TLRPC.User user = getUser();
            if (user == null || user.photo == null || user.photo.photo_big == null) {
                return null;
            }
            final TLRPC.FileLocation big = user.photo.photo_big;
            if (big.local_id == fileLocation.local_id && big.volume_id == fileLocation.volume_id && big.dc_id == fileLocation.dc_id) {
                final int[] coords = new int[2];
                avatarImage.getLocationInWindow(coords);
                final PhotoViewer.PlaceProviderObject object = new PhotoViewer.PlaceProviderObject();
                object.viewX = coords[0];
                object.viewY = coords[1];
                object.parentView = avatarImage;
                object.imageReceiver = avatarImage.getImageReceiver();
                object.dialogId = userId;
                object.thumb = object.imageReceiver.getBitmapSafe();
                object.size = -1;
                object.radius = avatarImage.getImageReceiver().getRoundRadius(true);
                object.scale = avatarContainer.getScaleX();
                object.canEdit = true;
                return object;
            }
            return null;
        }

        @Override
        public void willHidePhotoViewer() {
            if (avatarImage != null) {
                avatarImage.getImageReceiver().setVisible(true, true);
            }
        }
    };

    // ---------------------------------------------------------------------------------------------------------------

    private float[] radii(float tl, float tr, float br, float bl) {
        return new float[]{dp(tl), dp(tl), dp(tr), dp(tr), dp(br), dp(br), dp(bl), dp(bl)};
    }

    private Drawable rippleBackground(int color, float[] radii) {
        final GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadii(radii);
        final GradientDrawable mask = new GradientDrawable();
        mask.setColor(0xFFFFFFFF);
        mask.setCornerRadii(radii);
        return new RippleDrawable(ColorStateList.valueOf(dark ? 0x22FFFFFF : 0x1F000000), shape, mask);
    }

    private View buildActionButton(Context context, int iconRes, String label, int color, int side) {
        final LinearLayout button = new LinearLayout(context);
        button.setOrientation(LinearLayout.VERTICAL);
        button.setGravity(Gravity.CENTER);
        if (side == SIDE_SINGLE) {
            button.setBackground(rippleBackground(color, radii(40, 40, 40, 40)));
        } else {
            button.setBackground(side == SIDE_LEFT
                    ? rippleBackground(color, radii(40, SMALL_RADIUS, SMALL_RADIUS, 40))
                    : rippleBackground(color, radii(SMALL_RADIUS, 40, 40, SMALL_RADIUS)));
        }

        final ImageView icon = new ImageView(context);
        icon.setImageResource(iconRes);
        icon.setColorFilter(new PorterDuffColorFilter(textColor, PorterDuff.Mode.SRC_IN));
        icon.setScaleType(ImageView.ScaleType.CENTER);
        button.addView(icon, LayoutHelper.createLinear(28, 28, Gravity.CENTER_HORIZONTAL, 0, 0, 0, 4));

        final TextView text = new TextView(context);
        text.setText(label);
        text.setTextColor(textColor);
        text.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        text.setTypeface(AndroidUtilities.bold());
        text.setSingleLine(true);
        button.addView(text, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));
        return button;
    }

    /** A row of the menu under the info cards: icon, title, an optional counter and a chevron. */
    private View buildMenuRow(Context context, MenuEntry entry, int position) {
        final LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(64));
        row.setPadding(dp(20), dp(10), dp(16), dp(10));

        final float top = position == POS_SINGLE || position == POS_FIRST ? BIG_RADIUS : SMALL_RADIUS;
        final float bottom = position == POS_SINGLE || position == POS_LAST ? BIG_RADIUS : SMALL_RADIUS;
        row.setBackground(rippleBackground(cardColor, radii(top, top, bottom, bottom)));
        row.setOnClickListener(entry.onClick);

        final FrameLayout circle = new FrameLayout(context);
        final GradientDrawable circleBg = new GradientDrawable();
        circleBg.setShape(GradientDrawable.OVAL);
        circleBg.setColor(entry.iconBg);
        circle.setBackground(circleBg);
        final ImageView icon = new ImageView(context);
        icon.setImageResource(entry.icon);
        icon.setColorFilter(new PorterDuffColorFilter(textColor, PorterDuff.Mode.SRC_IN));
        icon.setScaleType(ImageView.ScaleType.CENTER);
        circle.addView(icon, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        row.addView(circle, LayoutHelper.createLinear(40, 40, Gravity.CENTER_VERTICAL, 0, 0, 16, 0));

        final TextView title = new TextView(context);
        title.setTextColor(textColor);
        title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17);
        title.setTypeface(AndroidUtilities.bold());
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setText(entry.title);
        row.addView(title, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, Gravity.CENTER_VERTICAL));

        if (entry.count > 0) {
            final TextView counter = new TextView(context);
            counter.setTextColor(subTextColor);
            counter.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
            counter.setText(String.valueOf(entry.count));
            row.addView(counter, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL, 8, 0, 4, 0));
        }
        final ImageView chevron = new ImageView(context);
        chevron.setImageResource(R.drawable.arrow_more);
        chevron.setColorFilter(new PorterDuffColorFilter(subTextColor, PorterDuff.Mode.SRC_IN));
        chevron.setScaleType(ImageView.ScaleType.CENTER);
        row.addView(chevron, LayoutHelper.createLinear(20, 20, Gravity.CENTER_VERTICAL, 4, 0, 0, 0));
        return row;
    }

    private View buildCard(Context context, int iconRes, int iconBg, CharSequence title, CharSequence subtitle, int position,
                           View.OnClickListener onClick, int trailingIconRes, View.OnClickListener onTrailingClick) {
        final LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setMinimumHeight(dp(76));
        card.setPadding(dp(20), dp(12), dp(16), dp(12));

        final float top = position == POS_SINGLE || position == POS_FIRST ? BIG_RADIUS : SMALL_RADIUS;
        final float bottom = position == POS_SINGLE || position == POS_LAST ? BIG_RADIUS : SMALL_RADIUS;
        card.setBackground(rippleBackground(cardColor, radii(top, top, bottom, bottom)));
        card.setOnClickListener(onClick);

        final FrameLayout circle = new FrameLayout(context);
        final GradientDrawable circleBg = new GradientDrawable();
        circleBg.setShape(GradientDrawable.OVAL);
        circleBg.setColor(iconBg);
        circle.setBackground(circleBg);
        final ImageView icon = new ImageView(context);
        icon.setImageResource(iconRes);
        icon.setColorFilter(new PorterDuffColorFilter(textColor, PorterDuff.Mode.SRC_IN));
        icon.setScaleType(ImageView.ScaleType.CENTER);
        circle.addView(icon, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        card.addView(circle, LayoutHelper.createLinear(44, 44, Gravity.CENTER_VERTICAL, 0, 0, 16, 0));

        final LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(LinearLayout.VERTICAL);
        final TextView titleView = new TextView(context);
        titleView.setTextColor(textColor);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18);
        titleView.setTypeface(AndroidUtilities.bold());
        titleView.setText(title);
        if ("О себе".contentEquals(subtitle)) {
            titleView.setMaxLines(8);
            titleView.setEllipsize(TextUtils.TruncateAt.END);
        } else {
            titleView.setSingleLine(true);
            titleView.setEllipsize(TextUtils.TruncateAt.END);
        }
        texts.addView(titleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        final TextView subtitleView = new TextView(context);
        subtitleView.setTextColor(subTextColor);
        subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        subtitleView.setSingleLine(true);
        subtitleView.setText(subtitle);
        texts.addView(subtitleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0));
        card.addView(texts, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));

        if (trailingIconRes != 0) {
            final ImageView trailing = new ImageView(context);
            trailing.setImageResource(trailingIconRes);
            trailing.setColorFilter(new PorterDuffColorFilter(accent, PorterDuff.Mode.SRC_IN));
            trailing.setScaleType(ImageView.ScaleType.CENTER);
            final GradientDrawable mask = new GradientDrawable();
            mask.setShape(GradientDrawable.OVAL);
            mask.setColor(0xFFFFFFFF);
            trailing.setBackground(new RippleDrawable(ColorStateList.valueOf(dark ? 0x22FFFFFF : 0x1F000000), null, mask));
            trailing.setOnClickListener(onTrailingClick);
            card.addView(trailing, LayoutHelper.createLinear(44, 44, Gravity.CENTER_VERTICAL, 8, 0, 0, 0));
        }
        return card;
    }

    // ---------------------------------------------------------------------------------------------------------------

    /** Banner under the avatar: the chosen picture or gradient, a scrim for the status bar and a fade into the page. */
    private class BannerView extends View {
        private final Drawable banner;
        private final Paint bottomPaint = new Paint();
        private final Paint topPaint = new Paint();
        private final int fadeHeight;

        BannerView(Context context, int height, Drawable banner) {
            super(context);
            this.banner = banner;
            fadeHeight = dp(150);
            setMinimumHeight(height);
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), getMinimumHeight());
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            final int clear = pageColor & 0x00FFFFFF;
            bottomPaint.setShader(new LinearGradient(0, h - fadeHeight, 0, h, clear, pageColor | 0xFF000000, Shader.TileMode.CLAMP));
            topPaint.setShader(new LinearGradient(0, 0, 0, topInset + dp(90), 0x66000000, 0x00000000, Shader.TileMode.CLAMP));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            final int w = getWidth();
            final int h = getHeight();
            banner.setBounds(0, 0, w, h);
            banner.draw(canvas);
            canvas.drawRect(0, 0, w, topInset + dp(90), topPaint);
            // darkens the lower part a bit so the name and the pill stay readable on bright pictures
            canvas.drawRect(0, h - dp(190), w, h, dimPaint(h));
            canvas.drawRect(0, h - fadeHeight, w, h, bottomPaint);
        }

        private Paint dim;

        private Paint dimPaint(int h) {
            if (dim == null) {
                dim = new Paint();
                dim.setShader(new LinearGradient(0, h - dp(190), 0, h, 0x00000000, 0x55000000, Shader.TileMode.CLAMP));
            }
            return dim;
        }
    }

    /** A frame in the shape of the avatar (circle, squircle, cookie or star): the content is cut and filled by it. */
    private static class ShapeFrame extends FrameLayout {
        private final Path path = new Path();
        private final RectF bounds = new RectF();
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mask = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int shape;

        ShapeFrame(Context context, int fillColor, int shape) {
            super(context);
            this.shape = KiwigramAvatarShape.sanitize(shape);
            fill.setColor(fillColor);
            mask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
            setWillNotDraw(false);
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            bounds.set(0, 0, w, h);
            KiwigramAvatarShape.buildPath(path, bounds, shape);
        }

        @Override
        protected void dispatchDraw(Canvas canvas) {
            final int save = canvas.saveLayer(0, 0, getWidth(), getHeight(), null);
            canvas.drawPath(path, fill);
            super.dispatchDraw(canvas);
            canvas.drawPath(path, mask);
            canvas.restoreToCount(save);
        }
    }

}
