package org.telegram.messenger;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.Build;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.audioinfo.AudioInfo;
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

    public static String getSongTitle() {
        MessageObject playingMsg = MediaController.getInstance().getPlayingMessageObject();
        if (playingMsg != null && !MediaController.getInstance().isMessagePaused()) {
            String title = playingMsg.getMusicTitle();
            if (TextUtils.isEmpty(title)) {
                title = playingMsg.getDocumentName();
            }
            if (!TextUtils.isEmpty(title)) {
                return title;
            }
        }
        return !TextUtils.isEmpty(currentTrack) ? currentTrack : getDisplayTitle();
    }

    public static String getSongArtist() {
        MessageObject playingMsg = MediaController.getInstance().getPlayingMessageObject();
        if (playingMsg != null && !MediaController.getInstance().isMessagePaused()) {
            String author = playingMsg.getMusicAuthor();
            if (!TextUtils.isEmpty(author)) {
                return author;
            }
        }
        return !TextUtils.isEmpty(currentArtist) ? currentArtist : "Неизвестный исполнитель";
    }

    public static String getDisplaySubtitle() {
        if (isMusicPlaying()) {
            return getSongArtist();
        }
        if (!TextUtils.isEmpty(MintgramConfig.richPresenceDescription)) {
            return MintgramConfig.richPresenceDescription;
        }
        return "На связи";
    }

    public static FrameLayout createProfileCard(Context context, Theme.ResourcesProvider resourcesProvider) {
        FrameLayout wrapper = new FrameLayout(context);
        wrapper.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(6), AndroidUtilities.dp(16), AndroidUtilities.dp(6));

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.LEFT);
        card.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(12), AndroidUtilities.dp(14), AndroidUtilities.dp(12));

        int accent = Theme.getColor(Theme.key_featuredStickers_addButton, resourcesProvider);
        int bg = Theme.getColor(Theme.key_windowBackgroundWhite, resourcesProvider);
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(bg);
        cardBg.setCornerRadius(AndroidUtilities.dp(18));
        card.setBackground(cardBg);

        LinearLayout topRow = new LinearLayout(context);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);

        boolean playingMusic = isMusicPlaying();
        if (playingMusic) {
            AudioInfo audioInfo = MediaController.getInstance().getAudioInfo();
            Bitmap cover = audioInfo != null ? (audioInfo.getCover() != null ? audioInfo.getCover() : audioInfo.getSmallCover()) : null;
            if (cover != null && !cover.isRecycled()) {
                ImageView coverView = new ImageView(context);
                coverView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                coverView.setImageBitmap(cover);
                coverView.setClipToOutline(true);
                coverView.setOutlineProvider(new android.view.ViewOutlineProvider() {
                    @Override
                    public void getOutline(View view, android.graphics.Outline outline) {
                        outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), AndroidUtilities.dp(14));
                    }
                });
                topRow.addView(coverView, LayoutHelper.createLinear(64, 64, Gravity.LEFT | Gravity.CENTER_VERTICAL, 0, 0, 14, 0));
            } else {
                TextView iconView = new TextView(context);
                iconView.setText("🎵");
                iconView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 26);
                iconView.setGravity(Gravity.CENTER);
                GradientDrawable pillBg = new GradientDrawable();
                pillBg.setShape(GradientDrawable.RECTANGLE);
                pillBg.setCornerRadius(AndroidUtilities.dp(14));
                pillBg.setColor(Theme.multAlpha(accent, 0.14f));
                iconView.setBackground(pillBg);
                topRow.addView(iconView, LayoutHelper.createLinear(64, 64, Gravity.LEFT | Gravity.CENTER_VERTICAL, 0, 0, 14, 0));
            }
        } else {
            boolean drewCustomImg = false;
            if (!TextUtils.isEmpty(MintgramConfig.richPresenceIconPath)) {
                java.io.File imgFile = new java.io.File(MintgramConfig.richPresenceIconPath);
                if (imgFile.exists()) {
                    Bitmap bmp = android.graphics.BitmapFactory.decodeFile(imgFile.getAbsolutePath());
                    if (bmp != null) {
                        ImageView imgView = new ImageView(context);
                        imgView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                        imgView.setImageBitmap(bmp);
                        imgView.setClipToOutline(true);
                        imgView.setOutlineProvider(new android.view.ViewOutlineProvider() {
                            @Override
                            public void getOutline(View view, android.graphics.Outline outline) {
                                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), AndroidUtilities.dp(14));
                            }
                        });
                        topRow.addView(imgView, LayoutHelper.createLinear(64, 64, Gravity.LEFT | Gravity.CENTER_VERTICAL, 0, 0, 14, 0));
                        drewCustomImg = true;
                    }
                }
            }
            if (!drewCustomImg) {
                TextView iconView = new TextView(context);
                String customIcon = TextUtils.isEmpty(MintgramConfig.richPresenceIcon) ? "⚡" : MintgramConfig.richPresenceIcon;
                iconView.setText(customIcon);
                iconView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 26);
                iconView.setGravity(Gravity.CENTER);
                GradientDrawable pillBg = new GradientDrawable();
                pillBg.setShape(GradientDrawable.RECTANGLE);
                pillBg.setCornerRadius(AndroidUtilities.dp(14));
                pillBg.setColor(Theme.multAlpha(accent, 0.14f));
                iconView.setBackground(pillBg);
                topRow.addView(iconView, LayoutHelper.createLinear(64, 64, Gravity.LEFT | Gravity.CENTER_VERTICAL, 0, 0, 14, 0));
            }
        }

        LinearLayout textCol = new LinearLayout(context);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setGravity(Gravity.LEFT);

        TextView titleView = new TextView(context);
        if (playingMusic) {
            titleView.setText(getSongTitle());
        } else {
            titleView.setText(!TextUtils.isEmpty(MintgramConfig.richPresenceCustomText) ? MintgramConfig.richPresenceCustomText : "В Mintgram");
        }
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

        topRow.addView(textCol, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));

        if (playingMusic) {
            String trackKey = "rate_" + (getSongTitle() + "_" + getSongArtist()).hashCode();
            SharedPreferences prefs = ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);

            TextView likeBtn = new TextView(context);
            TextView dislikeBtn = new TextView(context);
            likeBtn.setText("👍");
            dislikeBtn.setText("👎");
            likeBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
            dislikeBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
            likeBtn.setGravity(Gravity.CENTER);
            dislikeBtn.setGravity(Gravity.CENTER);

            Runnable refreshRate = () -> {
                int r = prefs.getInt(trackKey, 0);
                GradientDrawable lBg = new GradientDrawable();
                lBg.setShape(GradientDrawable.OVAL);
                lBg.setColor(r == 1 ? Theme.multAlpha(accent, 0.24f) : Theme.multAlpha(accent, 0.08f));
                likeBtn.setBackground(lBg);
                likeBtn.setAlpha(r == -1 ? 0.45f : 1f);

                GradientDrawable dBg = new GradientDrawable();
                dBg.setShape(GradientDrawable.OVAL);
                dBg.setColor(r == -1 ? Theme.multAlpha(0xFFE53935, 0.24f) : Theme.multAlpha(accent, 0.08f));
                dislikeBtn.setBackground(dBg);
                dislikeBtn.setAlpha(r == 1 ? 0.45f : 1f);
            };
            refreshRate.run();

            likeBtn.setOnClickListener(v -> {
                AndroidUtilities.vibrateClick(v);
                int cur = prefs.getInt(trackKey, 0);
                prefs.edit().putInt(trackKey, cur == 1 ? 0 : 1).apply();
                refreshRate.run();
            });
            dislikeBtn.setOnClickListener(v -> {
                AndroidUtilities.vibrateClick(v);
                int cur = prefs.getInt(trackKey, 0);
                prefs.edit().putInt(trackKey, cur == -1 ? 0 : -1).apply();
                refreshRate.run();
            });

            topRow.addView(likeBtn, LayoutHelper.createLinear(34, 34, Gravity.CENTER_VERTICAL, 6, 0, 4, 0));
            topRow.addView(dislikeBtn, LayoutHelper.createLinear(34, 34, Gravity.CENTER_VERTICAL, 0, 0, 0, 0));
        }

        card.addView(topRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        if (playingMusic) {
            FrameLayout barTrack = new FrameLayout(context);
            GradientDrawable trackBg = new GradientDrawable();
            trackBg.setColor(Theme.multAlpha(accent, 0.18f));
            trackBg.setCornerRadius(AndroidUtilities.dp(2));
            barTrack.setBackground(trackBg);

            View barFill = new View(context);
            GradientDrawable fillBg = new GradientDrawable();
            fillBg.setColor(accent);
            fillBg.setCornerRadius(AndroidUtilities.dp(2));
            barFill.setBackground(fillBg);
            barTrack.addView(barFill, LayoutHelper.createFrame(0, LayoutHelper.MATCH_PARENT));

            card.addView(barTrack, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 4, 0, 10, 0, 0));

            Runnable updater = new Runnable() {
                @Override
                public void run() {
                    if (!barTrack.isAttachedToWindow()) {
                        return;
                    }
                    MessageObject m = MediaController.getInstance().getPlayingMessageObject();
                    float p = m != null ? m.audioProgress : 0f;
                    int tw = barTrack.getWidth();
                    if (tw > 0) {
                        barFill.getLayoutParams().width = Math.max(AndroidUtilities.dp(4), Math.round(tw * Math.max(0f, Math.min(1f, p))));
                        barFill.requestLayout();
                    }
                    if (isMusicPlaying()) {
                        barTrack.postDelayed(this, 400);
                    }
                }
            };
            barTrack.post(updater);
        }

        wrapper.addView(card, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        MintgramTheme.applyExpressiveEntrance(card);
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
