package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class MintgramConfig {

    private static final String PREFS_NAME = "mintgram_config";

    public static boolean ghostMode;
    public static boolean ghostDontReadMessages;
    public static boolean ghostDontSendTyping;
    public static boolean ghostDontSendOnline;
    public static boolean ghostDontReadStories;

    public static boolean saveDeletedMessages;
    public static boolean saveEditedMessages;
    public static boolean hidePhoneNumber;
    public static boolean hideStories;
    public static boolean showSecondsInTime;
    public static boolean squareAvatars;
    public static boolean confirmStickers;
    public static boolean disableCameraButton;
    public static boolean hideKeyboardOnScroll;
    public static boolean disableNextChannel;
    public static boolean doubleTapReply;
    public static boolean showIdInProfile;
    public static boolean confirmCalls;
    public static boolean disableProximitySensor;
    public static boolean disableArchiveSwipe;
    public static boolean keepScreenOnInChat;
    public static boolean pluginsSystemEnabled = true;
    public static boolean hideCameraFab;
    public static boolean hidePremiumPromo;
    public static boolean autoCheckUpdates10m = true;
    public static int updateCheckIntervalMinutes = 10;
    public static boolean disableVideoAutoPlay;
    public static boolean disableGifAutoPlay;
    public static boolean disableBlur;
    public static boolean disableVibration;
    public static boolean hideSponsoredMessages;
    public static boolean useSystemFont;
    public static boolean disableSwipeBack;
    public static boolean force24hTime;
    public static boolean showDcInProfile = true;
    public static boolean hideTypingInDialogs;
    public static int avatarRadiusPercent = 50;
    public static boolean hideGiftButton;
    public static boolean hideChannelShareButton;
    public static boolean confirmLinks;
    public static int deletedMessageAlpha = 55;
    public static boolean deletedMessageDim = true;
    public static String deletedMessageEmoji = "🗑";
    public static String editedMessageEmoji = "";
    public static boolean expressiveAnimations = true;
    public static boolean mintThemeEnabled;
    public static boolean chatCommandsEnabled = true;
    public static String syncGroupUsername = "";
    public static boolean autoSyncEnabled = true;

    public static boolean richPresenceEnabled;
    public static boolean richPresenceMusic;
    public static boolean richPresenceSyncBio;
    public static String richPresenceCustomText = "";
    public static String richPresenceDescription = "";
    public static String richPresenceIcon = "⚡";
    public static String richPresenceIconPath = "";
    public static String customAppTitle = "Mintgram";
    public static int sentMessagesCount;
    public static int encryptedMessagesCount;

    private static final Set<Long> deletedMessageIds = ConcurrentHashMap.newKeySet();
    private static boolean loaded = false;
    private static boolean forumPromptShownThisSession = false;

    public static void showForumInviteIfNeeded(android.app.Activity activity) {
        if (activity == null || forumPromptShownThisSession || ApplicationLoader.applicationContext == null) {
            return;
        }
        if (!UserConfig.getInstance(UserConfig.selectedAccount).isClientActivated()) {
            return;
        }
        SharedPreferences p = ApplicationLoader.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        if (p.getBoolean("forumInviteDismissed", false)) {
            return;
        }
        forumPromptShownThisSession = true;
        new org.telegram.ui.ActionBar.AlertDialog.Builder(activity)
                .setTitle("Форум Mintgram")
                .setMessage("Присоединяйтесь к нашему форуму @mintgramforum в Telegram — новости обновлений, плагины, паки иконок и общение с комьюнити.")
                .setPositiveButton("Вступить", (d, w) -> {
                    p.edit().putBoolean("forumInviteDismissed", true).apply();
                    org.telegram.messenger.browser.Browser.openUrl(activity, "https://t.me/mintgramforum");
                })
                .setNeutralButton("Напомнить позже", null)
                .setNegativeButton("Отказаться", (d, w) -> p.edit().putBoolean("forumInviteDismissed", true).apply())
                .show();
    }

    public static void ensureLoaded() {
        if (loaded) {
            return;
        }
        loaded = true;
        try {
            SharedPreferences p = ApplicationLoader.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            ghostMode = p.getBoolean("ghostMode", false);
            ghostDontReadMessages = p.getBoolean("ghostDontReadMessages", true);
            ghostDontSendTyping = p.getBoolean("ghostDontSendTyping", true);
            ghostDontSendOnline = p.getBoolean("ghostDontSendOnline", true);
            ghostDontReadStories = p.getBoolean("ghostDontReadStories", true);

            saveDeletedMessages = p.getBoolean("saveDeletedMessages", true);
            saveEditedMessages = p.getBoolean("saveEditedMessages", true);
            hidePhoneNumber = p.getBoolean("hidePhoneNumber", false);
            hideStories = p.getBoolean("hideStories", false);
            showSecondsInTime = p.getBoolean("showSecondsInTime", false);
            squareAvatars = p.getBoolean("squareAvatars", false);
            confirmStickers = p.getBoolean("confirmStickers", false);
            disableCameraButton = p.getBoolean("disableCameraButton", false);
            hideKeyboardOnScroll = p.getBoolean("hideKeyboardOnScroll", false);
            disableNextChannel = p.getBoolean("disableNextChannel", false);
            doubleTapReply = p.getBoolean("doubleTapReply", false);
            showIdInProfile = p.getBoolean("showIdInProfile", true);
            confirmCalls = p.getBoolean("confirmCalls", false);
            disableProximitySensor = p.getBoolean("disableProximitySensor", false);
            disableArchiveSwipe = p.getBoolean("disableArchiveSwipe", false);
            keepScreenOnInChat = p.getBoolean("keepScreenOnInChat", false);
            boolean isLite = BuildConfig.LITE_VERSION;
            pluginsSystemEnabled = !isLite && p.getBoolean("pluginsSystemEnabled", true);
            hideCameraFab = p.getBoolean("hideCameraFab", false);
            hidePremiumPromo = p.getBoolean("hidePremiumPromo", false);
            autoCheckUpdates10m = p.getBoolean("autoCheckUpdates10m", true);
            updateCheckIntervalMinutes = p.getInt("updateCheckIntervalMinutes", 10);
            disableVideoAutoPlay = p.getBoolean("disableVideoAutoPlay", isLite);
            disableGifAutoPlay = p.getBoolean("disableGifAutoPlay", isLite);
            disableBlur = p.getBoolean("disableBlur", isLite);
            disableVibration = p.getBoolean("disableVibration", false);
            hideSponsoredMessages = p.getBoolean("hideSponsoredMessages", false);
            useSystemFont = p.getBoolean("useSystemFont", false);
            disableSwipeBack = p.getBoolean("disableSwipeBack", false);
            force24hTime = p.getBoolean("force24hTime", false);
            showDcInProfile = p.getBoolean("showDcInProfile", true);
            hideTypingInDialogs = p.getBoolean("hideTypingInDialogs", false);
            avatarRadiusPercent = p.getInt("avatarRadiusPercent", 50);
            hideGiftButton = p.getBoolean("hideGiftButton", false);
            hideChannelShareButton = p.getBoolean("hideChannelShareButton", false);
            confirmLinks = p.getBoolean("confirmLinks", false);
            deletedMessageAlpha = p.getInt("deletedMessageAlpha", 55);
            deletedMessageDim = p.getBoolean("deletedMessageDim", true);
            deletedMessageEmoji = p.getString("deletedMessageEmoji", "🗑");
            editedMessageEmoji = p.getString("editedMessageEmoji", "");
            expressiveAnimations = p.getBoolean("expressiveAnimations", true);
            mintThemeEnabled = p.getBoolean("mintThemeEnabled", false);
            chatCommandsEnabled = p.getBoolean("chatCommandsEnabled", true);
            syncGroupUsername = p.getString("syncGroupUsername", "");
            autoSyncEnabled = p.getBoolean("autoSyncEnabled", true);

            richPresenceEnabled = p.getBoolean("richPresenceEnabled", true);
            richPresenceMusic = p.getBoolean("richPresenceMusic", true);
            richPresenceSyncBio = p.getBoolean("richPresenceSyncBio", false);
            richPresenceCustomText = p.getString("richPresenceCustomText", "");
            richPresenceDescription = p.getString("richPresenceDescription", "На связи");
            richPresenceIcon = p.getString("richPresenceIcon", "⚡");
            richPresenceIconPath = p.getString("richPresenceIconPath", "");
            customAppTitle = p.getString("customAppTitle", "Mintgram");
            sentMessagesCount = p.getInt("sentMessagesCount", 0);
            encryptedMessagesCount = p.getInt("encryptedMessagesCount", 0);

            Set<String> savedDeleted = p.getStringSet("deletedMessageIds", Collections.emptySet());
            for (String s : savedDeleted) {
                try {
                    deletedMessageIds.add(Long.parseLong(s));
                } catch (NumberFormatException ignore) {
                }
            }
        } catch (Throwable ignore) {
        }
    }

    private static SharedPreferences.Editor edit() {
        ensureLoaded();
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit();
    }

    public static void setBool(String key, boolean val) {
        edit().putBoolean(key, val).apply();
        switch (key) {
            case "ghostMode": ghostMode = val; break;
            case "ghostDontReadMessages": ghostDontReadMessages = val; break;
            case "ghostDontSendTyping": ghostDontSendTyping = val; break;
            case "ghostDontSendOnline": ghostDontSendOnline = val; break;
            case "ghostDontReadStories": ghostDontReadStories = val; break;
            case "saveDeletedMessages": saveDeletedMessages = val; break;
            case "saveEditedMessages": saveEditedMessages = val; break;
            case "hidePhoneNumber": hidePhoneNumber = val; break;
            case "hideStories": hideStories = val; break;
            case "showSecondsInTime": showSecondsInTime = val; break;
            case "squareAvatars": squareAvatars = val; break;
            case "confirmStickers": confirmStickers = val; break;
            case "disableCameraButton": disableCameraButton = val; break;
            case "hideKeyboardOnScroll": hideKeyboardOnScroll = val; break;
            case "disableNextChannel": disableNextChannel = val; break;
            case "doubleTapReply": doubleTapReply = val; break;
            case "showIdInProfile": showIdInProfile = val; break;
            case "confirmCalls": confirmCalls = val; break;
            case "disableProximitySensor": disableProximitySensor = val; break;
            case "disableArchiveSwipe": disableArchiveSwipe = val; break;
            case "keepScreenOnInChat": keepScreenOnInChat = val; break;
            case "pluginsSystemEnabled": pluginsSystemEnabled = val; break;
            case "hideCameraFab": hideCameraFab = val; break;
            case "hidePremiumPromo": hidePremiumPromo = val; break;
            case "autoCheckUpdates10m": autoCheckUpdates10m = val; break;
            case "disableVideoAutoPlay": disableVideoAutoPlay = val; break;
            case "disableGifAutoPlay": disableGifAutoPlay = val; break;
            case "disableBlur": disableBlur = val; break;
            case "disableVibration": disableVibration = val; break;
            case "hideSponsoredMessages": hideSponsoredMessages = val; break;
            case "useSystemFont": useSystemFont = val; break;
            case "disableSwipeBack": disableSwipeBack = val; break;
            case "force24hTime": force24hTime = val; break;
            case "showDcInProfile": showDcInProfile = val; break;
            case "hideTypingInDialogs": hideTypingInDialogs = val; break;
            case "hideGiftButton": hideGiftButton = val; break;
            case "hideChannelShareButton": hideChannelShareButton = val; break;
            case "confirmLinks": confirmLinks = val; break;
            case "deletedMessageDim": deletedMessageDim = val; break;
            case "expressiveAnimations": expressiveAnimations = val; break;
            case "mintThemeEnabled": mintThemeEnabled = val; break;
            case "chatCommandsEnabled": chatCommandsEnabled = val; break;
            case "autoSyncEnabled": autoSyncEnabled = val; break;
            case "richPresenceEnabled": richPresenceEnabled = val; break;
            case "richPresenceMusic": richPresenceMusic = val; break;
            case "richPresenceSyncBio": richPresenceSyncBio = val; break;
        }
    }

    public static void setAvatarRadiusPercent(int pct) {
        avatarRadiusPercent = Math.max(0, Math.min(50, pct));
        squareAvatars = avatarRadiusPercent < 50;
        edit().putInt("avatarRadiusPercent", avatarRadiusPercent).putBoolean("squareAvatars", squareAvatars).apply();
    }

    public static int getAvatarRadiusPx(int defaultRadiusPx) {
        ensureLoaded();
        if (avatarRadiusPercent >= 50) {
            return defaultRadiusPx;
        }
        return Math.round(defaultRadiusPx * (avatarRadiusPercent / 50f));
    }

    public static void setUpdateIntervalMinutes(int minutes) {
        updateCheckIntervalMinutes = minutes;
        autoCheckUpdates10m = minutes > 0;
        edit().putInt("updateCheckIntervalMinutes", minutes).putBoolean("autoCheckUpdates10m", autoCheckUpdates10m).apply();
    }

    public static void setString(String key, String val) {
        String safe = val == null ? "" : val;
        edit().putString(key, safe).apply();
        if ("richPresenceCustomText".equals(key)) {
            richPresenceCustomText = safe;
            MintgramSync.publishRichPresence(UserConfig.getInstance(UserConfig.selectedAccount).getClientUserId(), richPresenceCustomText, richPresenceDescription, richPresenceIcon);
        } else if ("richPresenceDescription".equals(key)) {
            richPresenceDescription = safe;
            MintgramSync.publishRichPresence(UserConfig.getInstance(UserConfig.selectedAccount).getClientUserId(), richPresenceCustomText, richPresenceDescription, richPresenceIcon);
        } else if ("richPresenceIcon".equals(key)) {
            richPresenceIcon = safe;
            MintgramSync.publishRichPresence(UserConfig.getInstance(UserConfig.selectedAccount).getClientUserId(), richPresenceCustomText, richPresenceDescription, richPresenceIcon);
        } else if ("richPresenceIconPath".equals(key)) {
            richPresenceIconPath = safe;
        } else if ("customAppTitle".equals(key)) {
            customAppTitle = safe;
        } else if ("deletedMessageEmoji".equals(key)) {
            deletedMessageEmoji = safe.isEmpty() ? "🗑" : safe;
        } else if ("editedMessageEmoji".equals(key)) {
            editedMessageEmoji = safe;
        } else if ("syncGroupUsername".equals(key)) {
            syncGroupUsername = safe.trim();
        }
    }

    public static void setDeletedMessageAlpha(int pct) {
        deletedMessageAlpha = Math.max(15, Math.min(100, pct));
        edit().putInt("deletedMessageAlpha", deletedMessageAlpha).apply();
    }

    public static String getAppTitle() {
        ensureLoaded();
        return android.text.TextUtils.isEmpty(customAppTitle) ? "Mintgram" : customAppTitle;
    }

    public static void incrementStat(String key) {
        ensureLoaded();
        if ("sent".equals(key)) {
            sentMessagesCount++;
            edit().putInt("sentMessagesCount", sentMessagesCount).apply();
        } else if ("encrypted".equals(key)) {
            encryptedMessagesCount++;
            edit().putInt("encryptedMessagesCount", encryptedMessagesCount).apply();
        }
    }

    public static boolean isGhostReadBlocked() {
        ensureLoaded();
        return ghostMode && ghostDontReadMessages;
    }

    public static boolean isGhostTypingBlocked() {
        ensureLoaded();
        return ghostMode && ghostDontSendTyping;
    }

    public static boolean isGhostOnlineBlocked() {
        ensureLoaded();
        return ghostMode && ghostDontSendOnline;
    }

    public static boolean isGhostStoriesBlocked() {
        ensureLoaded();
        return ghostMode && ghostDontReadStories;
    }

    public static boolean isSaveDeletedEnabled() {
        ensureLoaded();
        return saveDeletedMessages;
    }

    public static void markMessageDeleted(long dialogId, int msgId) {
        long key = (dialogId << 24) ^ (msgId & 0xFFFFFFL);
        if (deletedMessageIds.add(key)) {
            if (deletedMessageIds.size() > 2000) {
                deletedMessageIds.clear();
                deletedMessageIds.add(key);
            }
            Set<String> set = new HashSet<>();
            for (Long id : deletedMessageIds) {
                set.add(String.valueOf(id));
            }
            edit().putStringSet("deletedMessageIds", set).apply();
        }
    }

    public static boolean isMessageDeleted(long dialogId, int msgId) {
        ensureLoaded();
        if (!saveDeletedMessages) {
            return false;
        }
        long key = (dialogId << 24) ^ (msgId & 0xFFFFFFL);
        return deletedMessageIds.contains(key);
    }

    public static boolean isSaveEditedEnabled() {
        ensureLoaded();
        return saveEditedMessages;
    }

    public static void recordEditedMessage(long dialogId, int msgId, String oldText, int oldDate) {
        if (android.text.TextUtils.isEmpty(oldText) || ApplicationLoader.applicationContext == null) {
            return;
        }
        try {
            SharedPreferences p = ApplicationLoader.applicationContext.getSharedPreferences("mintgram_edits", Context.MODE_PRIVATE);
            String key = "edit_" + dialogId + "_" + msgId;
            org.json.JSONArray arr = new org.json.JSONArray(p.getString(key, "[]"));
            if (arr.length() > 0) {
                org.json.JSONObject last = arr.optJSONObject(arr.length() - 1);
                if (last != null && oldText.equals(last.optString("t"))) {
                    return;
                }
            }
            org.json.JSONObject entry = new org.json.JSONObject();
            entry.put("t", oldText);
            entry.put("d", oldDate);
            arr.put(entry);
            p.edit().putString(key, arr.toString()).apply();
        } catch (Throwable ignore) {
        }
    }

    public static boolean hasEditHistory(long dialogId, int msgId) {
        ensureLoaded();
        if (!saveEditedMessages || ApplicationLoader.applicationContext == null) {
            return false;
        }
        SharedPreferences p = ApplicationLoader.applicationContext.getSharedPreferences("mintgram_edits", Context.MODE_PRIVATE);
        return p.contains("edit_" + dialogId + "_" + msgId);
    }

    public static java.util.List<String> getEditHistory(long dialogId, int msgId) {
        java.util.List<String> list = new java.util.ArrayList<>();
        if (ApplicationLoader.applicationContext == null) {
            return list;
        }
        try {
            SharedPreferences p = ApplicationLoader.applicationContext.getSharedPreferences("mintgram_edits", Context.MODE_PRIVATE);
            org.json.JSONArray arr = new org.json.JSONArray(p.getString("edit_" + dialogId + "_" + msgId, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                org.json.JSONObject obj = arr.optJSONObject(i);
                if (obj != null) {
                    String t = obj.optString("t", "");
                    long d = obj.optLong("d", 0);
                    String timeStr = d > 0 ? LocaleController.getInstance().getFormatterDay().format(d * 1000L) : "";
                    list.add((timeStr.isEmpty() ? "" : "[" + timeStr + "] ") + t);
                }
            }
        } catch (Throwable ignore) {
        }
        return list;
    }
}
