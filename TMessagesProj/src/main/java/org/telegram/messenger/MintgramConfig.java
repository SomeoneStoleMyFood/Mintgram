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

    public static boolean richPresenceEnabled;
    public static boolean richPresenceMusic;
    public static boolean richPresenceSyncBio;
    public static String richPresenceCustomText = "";

    private static final Set<Long> deletedMessageIds = ConcurrentHashMap.newKeySet();
    private static boolean loaded = false;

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

            richPresenceEnabled = p.getBoolean("richPresenceEnabled", true);
            richPresenceMusic = p.getBoolean("richPresenceMusic", true);
            richPresenceSyncBio = p.getBoolean("richPresenceSyncBio", false);
            richPresenceCustomText = p.getString("richPresenceCustomText", "");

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
            case "richPresenceEnabled": richPresenceEnabled = val; break;
            case "richPresenceMusic": richPresenceMusic = val; break;
            case "richPresenceSyncBio": richPresenceSyncBio = val; break;
        }
    }

    public static void setString(String key, String val) {
        String safe = val == null ? "" : val;
        edit().putString(key, safe).apply();
        if ("richPresenceCustomText".equals(key)) {
            richPresenceCustomText = safe;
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
}
