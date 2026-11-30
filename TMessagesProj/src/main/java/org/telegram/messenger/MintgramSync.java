package org.telegram.messenger;

import android.text.TextUtils;

import org.json.JSONObject;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;

import java.util.concurrent.ConcurrentHashMap;

public class MintgramSync {

    private static final String PREFIX = "#mintgram_sync ";
    private static final String SYNC_GROUP_USERNAME = "mintgram_sync";
    private static final ConcurrentHashMap<Long, String> syncedBanners = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Long, String[]> syncedRichPresence = new ConcurrentHashMap<>();
    private static volatile long lastSyncAt = 0L;
    private static volatile long resolvedPeerId = 0L;

    public static String getSyncedBanner(long userId) {
        return syncedBanners.get(userId);
    }

    public static String[] getSyncedRichPresence(long userId) {
        return syncedRichPresence.get(userId);
    }

    public static void publishBanner(long userId, String url) {
        MintgramConfig.ensureLoaded();
        if (!MintgramConfig.autoSyncEnabled || TextUtils.isEmpty(url)) {
            return;
        }
        try {
            JSONObject obj = new JSONObject();
            obj.put("t", "banner");
            obj.put("u", userId);
            obj.put("v", url);
            sendToSyncGroup(PREFIX + obj.toString());
            syncedBanners.put(userId, url);
        } catch (Throwable ignore) {
        }
    }

    public static void publishRichPresence(long userId, String title, String subtitle, String icon) {
        MintgramConfig.ensureLoaded();
        if (!MintgramConfig.autoSyncEnabled) {
            return;
        }
        try {
            JSONObject obj = new JSONObject();
            obj.put("t", "rp");
            obj.put("u", userId);
            obj.put("title", title == null ? "" : title);
            obj.put("sub", subtitle == null ? "" : subtitle);
            obj.put("icon", icon == null ? "" : icon);
            sendToSyncGroup(PREFIX + obj.toString());
            syncedRichPresence.put(userId, new String[]{title, subtitle, icon});
        } catch (Throwable ignore) {
        }
    }

    public static void syncIfNeeded() {
        MintgramConfig.ensureLoaded();
        long now = System.currentTimeMillis();
        if (now - lastSyncAt < 60_000L) {
            return;
        }
        lastSyncAt = now;
        syncNow(null);
    }

    public static void syncNow(Runnable onDone) {
        MintgramConfig.ensureLoaded();
        int account = UserConfig.selectedAccount;
        resolveGroupPeer(account, peerId -> {
            if (peerId == 0) {
                if (onDone != null) AndroidUtilities.runOnUIThread(onDone);
                return;
            }
            TLRPC.TL_messages_getHistory req = new TLRPC.TL_messages_getHistory();
            req.peer = MessagesController.getInstance(account).getInputPeer(peerId);
            req.limit = 50;
            ConnectionsManager.getInstance(account).sendRequest(req, (resp, err) -> {
                if (resp instanceof TLRPC.messages_Messages) {
                    TLRPC.messages_Messages msgs = (TLRPC.messages_Messages) resp;
                    for (int i = msgs.messages.size() - 1; i >= 0; i--) {
                        TLRPC.Message m = msgs.messages.get(i);
                        if (m != null && m.message != null && m.message.startsWith(PREFIX)) {
                            parseSyncLine(m.message.substring(PREFIX.length()).trim());
                        }
                    }
                }
                if (onDone != null) {
                    AndroidUtilities.runOnUIThread(onDone);
                }
            });
        });
    }

    private static void parseSyncLine(String json) {
        try {
            JSONObject obj = new JSONObject(json);
            String type = obj.optString("t", "");
            long uid = obj.optLong("u", 0);
            if (uid == 0) return;
            if ("banner".equals(type)) {
                String url = obj.optString("v", "");
                if (!url.isEmpty()) {
                    syncedBanners.put(uid, url);
                }
            } else if ("rp".equals(type)) {
                syncedRichPresence.put(uid, new String[]{
                        obj.optString("title", ""),
                        obj.optString("sub", ""),
                        obj.optString("icon", "")
                });
            }
        } catch (Throwable ignore) {
        }
    }

    private static void sendToSyncGroup(String text) {
        int account = UserConfig.selectedAccount;
        resolveGroupPeer(account, peerId -> {
            if (peerId == 0) return;
            TLRPC.Chat chat = MessagesController.getInstance(account).getChat(-peerId);
            if (chat != null && (chat.left || chat.kicked)) {
                AndroidUtilities.runOnUIThread(() -> promptJoinAndSend(account, chat, peerId, text));
                return;
            }
            AndroidUtilities.runOnUIThread(() -> {
                SendMessagesHelper.SendMessageParams p = new SendMessagesHelper.SendMessageParams();
                p.peer = peerId;
                p.message = text;
                p.notify = false;
                SendMessagesHelper.getInstance(account).sendMessage(p);
            });
        });
    }

    private static volatile boolean joinPromptShowing = false;

    private static void promptJoinAndSend(int account, TLRPC.Chat chat, long peerId, String pendingText) {
        if (joinPromptShowing) return;
        org.telegram.ui.ActionBar.BaseFragment frag = org.telegram.ui.LaunchActivity.getSafeLastFragment();
        android.app.Activity act = frag != null ? frag.getParentActivity() : null;
        if (act == null || act.isFinishing()) return;
        joinPromptShowing = true;
        new org.telegram.ui.ActionBar.AlertDialog.Builder(act)
                .setTitle("Синхронизация Mintgram")
                .setMessage("Вы не состоите в группе @" + SYNC_GROUP_USERNAME + ". Вступить в группу, чтобы отправлять и синхронизировать баннеры и Rich Presence?")
                .setPositiveButton("Вступить", (d, w) -> {
                    joinPromptShowing = false;
                    TLRPC.TL_channels_joinChannel joinReq = new TLRPC.TL_channels_joinChannel();
                    joinReq.channel = MessagesController.getInstance(account).getInputChannel(chat.id);
                    ConnectionsManager.getInstance(account).sendRequest(joinReq, (resp, err) -> AndroidUtilities.runOnUIThread(() -> {
                        if (err == null) {
                            chat.left = false;
                            SendMessagesHelper.SendMessageParams p = new SendMessagesHelper.SendMessageParams();
                            p.peer = peerId;
                            p.message = pendingText;
                            p.notify = false;
                            SendMessagesHelper.getInstance(account).sendMessage(p);
                        }
                    }));
                })
                .setNegativeButton("Отмена", (d, w) -> joinPromptShowing = false)
                .show();
    }

    private interface PeerCallback {
        void onPeer(long peerId);
    }

    private static void resolveGroupPeer(int account, PeerCallback cb) {
        if (resolvedPeerId != 0) {
            cb.onPeer(resolvedPeerId);
            return;
        }
        TLRPC.TL_contacts_resolveUsername req = new TLRPC.TL_contacts_resolveUsername();
        req.username = SYNC_GROUP_USERNAME;
        ConnectionsManager.getInstance(account).sendRequest(req, (resp, err) -> {
            if (resp instanceof TLRPC.TL_contacts_resolvedPeer) {
                TLRPC.TL_contacts_resolvedPeer rp = (TLRPC.TL_contacts_resolvedPeer) resp;
                MessagesController.getInstance(account).putUsers(rp.users, false);
                MessagesController.getInstance(account).putChats(rp.chats, false);
                long did = 0;
                if (rp.peer instanceof TLRPC.TL_peerChannel) {
                    did = -rp.peer.channel_id;
                } else if (rp.peer instanceof TLRPC.TL_peerChat) {
                    did = -rp.peer.chat_id;
                }
                resolvedPeerId = did;
                cb.onPeer(did);
            } else {
                cb.onPeer(0);
            }
        });
    }
}
