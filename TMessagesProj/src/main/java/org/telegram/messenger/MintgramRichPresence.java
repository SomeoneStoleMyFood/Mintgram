package org.telegram.messenger;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.Build;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_account;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

public class MintgramRichPresence {

    private static final String PREFS = "mintgram_rpc";
    private static boolean initialized = false;
    private static String currentTrack = "";
    private static String currentArtist = "";
    private static boolean isPlaying = false;
    private static String lastSyncedBio = null;

    public static void init() {
        if (initialized || ApplicationLoader.applicationContext == null) {
            return;
        }
        initialized = true;
        MintgramConfig.ensureLoaded();
        IntentFilter filter = new IntentFilter();
        String[] actions = {
                "com.android.music.metachanged",
                "com.android.music.playstatechanged",
                "com.spotify.music.metadatachanged",
                "com.spotify.music.playbackstatechanged",
                "com.miui.player.metachanged",
                "com.samsung.sec.android.MusicPlayer.metachanged",
                "com.yandex.music.metachanged",
                "com.amazon.mp3.metachanged"
        };
        for (String a : actions) {
            filter.addAction(a);
        }
        BroadcastReceiver receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (intent == null) {
                    return;
                }
                String track = intent.getStringExtra("track");
                String artist = intent.getStringExtra("artist");
                boolean playing = intent.getBooleanExtra("playing", true);
                if (!TextUtils.isEmpty(track)) {
                    currentTrack = track;
                    currentArtist = artist == null ? "" : artist;
                }
                isPlaying = playing && !TextUtils.isEmpty(currentTrack);
                syncBioIfNeeded(UserConfig.selectedAccount);
            }
        };
        if (Build.VERSION.SDK_INT >= 33) {
            ApplicationLoader.applicationContext.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED);
        } else {
            ApplicationLoader.applicationContext.registerReceiver(receiver, filter);
        }
    }

    public static boolean isMusicPlaying() {
        init();
        MintgramConfig.ensureLoaded();
        if (!MintgramConfig.richPresenceMusic) {
            return false;
        }
        MessageObject playingMsg = MediaController.getInstance().getPlayingMessageObject();
        if (playingMsg != null && !MediaController.getInstance().isMessagePaused() && (playingMsg.isMusic() || !TextUtils.isEmpty(playingMsg.getMusicTitle()))) {
            return true;
        }
        if (isPlaying && !TextUtils.isEmpty(currentTrack)) {
            AudioManager am = (AudioManager) ApplicationLoader.applicationContext.getSystemService(Context.AUDIO_SERVICE);
            if (am == null || am.isMusicActive()) {
                return true;
            }
            isPlaying = false;
        }
        return false;
    }

    public static String getDisplayTitle() {
        init();
        MintgramConfig.ensureLoaded();
        if (MintgramConfig.richPresenceMusic) {
            MessageObject playingMsg = MediaController.getInstance().getPlayingMessageObject();
            if (playingMsg != null && !MediaController.getInstance().isMessagePaused() && (playingMsg.isMusic() || !TextUtils.isEmpty(playingMsg.getMusicTitle()))) {
                String title = playingMsg.getMusicTitle();
                String author = playingMsg.getMusicAuthor();
                if (TextUtils.isEmpty(title)) {
                    title = playingMsg.getDocumentName();
                }
                if (!TextUtils.isEmpty(title)) {
                    return !TextUtils.isEmpty(author) ? "🎵 " + author + " — " + title : "🎵 " + title;
                }
            }
            if (isMusicPlaying()) {
                return !TextUtils.isEmpty(currentArtist) ? "🎵 " + currentArtist + " — " + currentTrack : "🎵 " + currentTrack;
            }
        }
        if (!TextUtils.isEmpty(MintgramConfig.richPresenceCustomText)) {
            return MintgramConfig.richPresenceCustomText;
        }
        return "✨ В Mintgram";
    }

    public static String getDisplaySubtitle() {
        if (isMusicPlaying()) {
            MessageObject playingMsg = MediaController.getInstance().getPlayingMessageObject();
            if (playingMsg != null && !MediaController.getInstance().isMessagePaused()) {
                return "Слушает музыку в Mintgram";
            }
            return "Слушает музыку • Rich Presence";
        }
        return "Rich Presence • Mintgram";
    }

    public static FrameLayout createProfileCard(Context context, Theme.ResourcesProvider resourcesProvider) {
        FrameLayout wrapper = new FrameLayout(context);
        wrapper.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(6), AndroidUtilities.dp(16), AndroidUtilities.dp(6));

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(12), AndroidUtilities.dp(14), AndroidUtilities.dp(12));

        int accent = Theme.getColor(Theme.key_featuredStickers_addButton, resourcesProvider);
        int bg = Theme.getColor(Theme.key_windowBackgroundWhite, resourcesProvider);
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(bg);
        cardBg.setCornerRadius(AndroidUtilities.dp(18));
        cardBg.setStroke(AndroidUtilities.dp(1), Theme.multAlpha(accent, 0.25f));
        card.setBackground(cardBg);

        TextView iconView = new TextView(context);
        iconView.setText(isMusicPlaying() ? "🎵" : "✨");
        iconView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20);
        iconView.setGravity(Gravity.CENTER);
        GradientDrawable pillBg = new GradientDrawable();
        pillBg.setShape(GradientDrawable.OVAL);
        pillBg.setColor(Theme.multAlpha(accent, 0.16f));
        iconView.setBackground(pillBg);
        card.addView(iconView, LayoutHelper.createLinear(44, 44, Gravity.CENTER_VERTICAL, 0, 0, 12, 0));

        LinearLayout textCol = new LinearLayout(context);
        textCol.setOrientation(LinearLayout.VERTICAL);

        TextView titleView = new TextView(context);
        titleView.setText(getDisplayTitle());
        titleView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, resourcesProvider));
        titleView.setTypeface(AndroidUtilities.bold());
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        titleView.setSingleLine(true);
        titleView.setEllipsize(TextUtils.TruncateAt.END);
        textCol.addView(titleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        TextView subView = new TextView(context);
        subView.setText(getDisplaySubtitle());
        subView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, resourcesProvider));
        subView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        subView.setSingleLine(true);
        subView.setEllipsize(TextUtils.TruncateAt.END);
        textCol.addView(subView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0));

        card.addView(textCol, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
        wrapper.addView(card, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        return wrapper;
    }

    public static void syncBioIfNeeded(int currentAccount) {
        MintgramConfig.ensureLoaded();
        SharedPreferences prefs = ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (!MintgramConfig.richPresenceSyncBio) {
            String saved = prefs.getString("saved_bio", null);
            if (saved != null) {
                prefs.edit().remove("saved_bio").apply();
                updateBio(currentAccount, saved);
            }
            return;
        }
        if (isMusicPlaying()) {
            if (!prefs.contains("saved_bio")) {
                TLRPC.UserFull full = MessagesController.getInstance(currentAccount).getUserFull(UserConfig.getInstance(currentAccount).getClientUserId());
                String orig = full != null && full.about != null ? full.about : "";
                prefs.edit().putString("saved_bio", orig).apply();
            }
            String target = getDisplayTitle();
            if (target.length() > 70) {
                target = target.substring(0, 67) + "...";
            }
            if (!target.equals(lastSyncedBio)) {
                lastSyncedBio = target;
                updateBio(currentAccount, target);
            }
        } else {
            String saved = prefs.getString("saved_bio", null);
            if (saved != null) {
                prefs.edit().remove("saved_bio").apply();
                lastSyncedBio = null;
                updateBio(currentAccount, saved);
            }
        }
    }

    private static void updateBio(int currentAccount, String bio) {
        TL_account.updateProfile req = new TL_account.updateProfile();
        req.flags = 4;
        req.about = bio == null ? "" : bio;
        ConnectionsManager.getInstance(currentAccount).sendRequest(req, (res, err) -> {
            if (res instanceof TLRPC.User) {
                MessagesController.getInstance(currentAccount).putUser((TLRPC.User) res, false);
            }
        });
    }
}
