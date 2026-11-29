from java import jclass
from android_utils import _PyRunnable

LaunchActivity = jclass("org.telegram.ui.LaunchActivity")
UserConfig = jclass("org.telegram.messenger.UserConfig")
AccountInstance = jclass("org.telegram.messenger.AccountInstance")
MessagesController = jclass("org.telegram.messenger.MessagesController")
MessagesStorage = jclass("org.telegram.messenger.MessagesStorage")
ConnectionsManager = jclass("org.telegram.tgnet.ConnectionsManager")
SendMessagesHelper = jclass("org.telegram.messenger.SendMessagesHelper")
Utilities = jclass("org.telegram.messenger.Utilities")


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
