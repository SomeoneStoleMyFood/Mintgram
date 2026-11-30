from java import jclass, dynamic_proxy
from android_utils import _PyRunnable, log

LaunchActivity = jclass("org.telegram.ui.LaunchActivity")
UserConfig = jclass("org.telegram.messenger.UserConfig")
AccountInstance = jclass("org.telegram.messenger.AccountInstance")
MessagesController = jclass("org.telegram.messenger.MessagesController")
MessagesStorage = jclass("org.telegram.messenger.MessagesStorage")
ConnectionsManager = jclass("org.telegram.tgnet.ConnectionsManager")
SendMessagesHelper = jclass("org.telegram.messenger.SendMessagesHelper")
Utilities = jclass("org.telegram.messenger.Utilities")
RequestDelegate = jclass("org.telegram.tgnet.RequestDelegate")
TLRPC = jclass("org.telegram.tgnet.TLRPC")
ArrayList = jclass("java.util.ArrayList")
Integer = jclass("java.lang.Integer")


def get_last_fragment():
    try:
        return LaunchActivity.getSafeLastFragment()
    except Exception:
        return None


def get_account_instance():
    return AccountInstance.getInstance(UserConfig.selectedAccount)


def get_user_config():
    return UserConfig.getInstance(UserConfig.selectedAccount)


def get_messages_controller():
    return MessagesController.getInstance(UserConfig.selectedAccount)


def get_messages_storage():
    return MessagesStorage.getInstance(UserConfig.selectedAccount)


def get_connections_manager():
    return ConnectionsManager.getInstance(UserConfig.selectedAccount)


def get_send_messages_helper():
    return SendMessagesHelper.getInstance(UserConfig.selectedAccount)


def run_on_queue(fn, queue_name="globalQueue", delay=0):
    r = _PyRunnable(fn)
    q = getattr(Utilities, queue_name, Utilities.globalQueue)
    if delay and delay > 0:
        q.postRunnable(r, int(delay))
    else:
        q.postRunnable(r)


def send_message(params, text=None):
    helper = get_send_messages_helper()
    if text is not None and not isinstance(params, dict):
        p = SendMessagesHelper.SendMessageParams()
        p.peer = int(params)
        p.message = str(text)
        helper.sendMessage(p)
        return
    if isinstance(params, dict):
        p = SendMessagesHelper.SendMessageParams()
        p.message = params.get("message", "")
        p.peer = int(params.get("peer", 0))
        if "replyToMsg" in params and params["replyToMsg"] is not None:
            p.replyToMsg = params["replyToMsg"]
        if "replyToTopMsg" in params and params["replyToTopMsg"] is not None:
            p.replyToTopMsg = params["replyToTopMsg"]
        if "entities" in params and params["entities"] is not None:
            p.entities = params["entities"]
        helper.sendMessage(p)
    else:
        helper.sendMessage(params)


class RequestCallback:
    def __init__(self, on_complete=None):
        self.on_complete = on_complete

    def run(self, response, error):
        if self.on_complete is not None:
            try:
                self.on_complete(response, error)
            except Exception as e:
                log(f"RequestCallback error: {e}")


class _PyRequestDelegate(dynamic_proxy(RequestDelegate)):
    def __init__(self, callback):
        super().__init__()
        self.callback = callback

    def run(self, response, error):
        if self.callback is None:
            return
        try:
            if callable(self.callback):
                self.callback(response, error)
            elif hasattr(self.callback, "run"):
                self.callback.run(response, error)
        except Exception as e:
            log(f"send_request callback error: {e}")


def send_request(request, callback=None):
    cm = get_connections_manager()
    delegate = _PyRequestDelegate(callback) if callback is not None else _PyRequestDelegate(None)
    return cm.sendRequest(request, delegate)


def edit_message(peer, msg_id, text, entities=None):
    req = TLRPC.TL_messages_editMessage()
    req.peer = get_messages_controller().getInputPeer(int(peer))
    req.id = int(msg_id)
    req.message = str(text)
    req.flags |= 2048
    if entities is not None:
        req.entities = entities
        req.flags |= 8
    return send_request(req)


def delete_messages(peer, msg_ids, revoke=True):
    mc = get_messages_controller()
    ids_list = ArrayList()
    if isinstance(msg_ids, (list, tuple, set)):
        for mid in msg_ids:
            ids_list.add(Integer(int(mid)))
    else:
        ids_list.add(Integer(int(msg_ids)))
    mc.deleteMessages(ids_list, None, None, int(peer), 0, bool(revoke), 0)


def get_current_user():
    return get_user_config().getCurrentUser()


def get_user(user_id):
    return get_messages_controller().getUser(int(user_id))


def get_chat(chat_id):
    return get_messages_controller().getChat(int(chat_id))


def get_dialog(dialog_id):
    return get_messages_controller().getDialog(int(dialog_id))


def join_chat(username, callback=None):
    req = TLRPC.TL_contacts_resolveUsername()
    req.username = str(username).lstrip("@")
    def _on_res(resp, err):
        if resp is not None and hasattr(resp, "chats") and resp.chats.size() > 0:
            chat = resp.chats.get(0)
            join_req = TLRPC.TL_channels_joinChannel()
            join_req.channel = get_messages_controller().getInputChannel(chat.id)
            send_request(join_req, callback)
        elif callback is not None:
            callback(None, err)
    return send_request(req, _on_res)


def leave_chat(chat_id, callback=None):
    req = TLRPC.TL_channels_leaveChannel()
    req.channel = get_messages_controller().getInputChannel(abs(int(chat_id)))
    return send_request(req, callback)


def get_messages_history(peer, limit=20, offset_id=0, callback=None):
    req = TLRPC.TL_messages_getHistory()
    req.peer = get_messages_controller().getInputPeer(int(peer))
    req.limit = int(limit)
    req.offset_id = int(offset_id)
    return send_request(req, callback)
