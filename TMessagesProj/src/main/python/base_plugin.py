from enum import Enum


class HookStrategy(Enum):
    DEFAULT = 0
    CANCEL = 1
    MODIFY = 2
    MODIFY_FINAL = 3


class HookResult:
    def __init__(self, strategy=HookStrategy.DEFAULT, params=None, response=None, error=None):
        self.strategy = strategy
        self.params = params
        self.response = response
        self.error = error


class MenuItemType(Enum):
    CHAT_ACTION_MENU = 0
    MESSAGE_CONTEXT_MENU = 1
    DRAWER_MENU = 2
    PROFILE_ACTION_MENU = 3


class MenuItemData:
    def __init__(self, menu_type=None, text="", on_click=None, icon=None, subtext=None, item_id=None, condition=None):
        self.menu_type = menu_type
        self.text = text
        self.on_click = on_click
        self.icon = icon
        self.subtext = subtext
        self.item_id = item_id
        self.condition = condition


class AppEvent(Enum):
    START = 0
    STOP = 1
    PAUSE = 2
    RESUME = 3


class MethodHook:
    def before_hooked_method(self, param):
        pass

    def after_hooked_method(self, param):
        pass


class MethodReplacement(MethodHook):
    def replace_hooked_method(self, param):
        return None


class BasePlugin:
    id = ""
    name = ""
    description = ""
    author = ""
    version = "1.0"
    min_version = "11.0.0"

    def __init__(self):
        self._hooks = []
        self._menu_items = []
        self._send_message_hook_enabled = False
        self._send_message_response_hook_enabled = False
        self._update_hooks = set()

    def on_plugin_load(self):
        pass

    def on_plugin_unload(self):
        pass

    def on_app_event(self, event):
        pass

    def create_settings(self):
        return []

    def on_send_message_hook(self, account, params):
        return HookResult(HookStrategy.DEFAULT)

    def on_send_message_response(self, account, params, response, error):
        pass

    def on_update_hook(self, update_name, account, update):
        return HookResult(HookStrategy.DEFAULT)

    def add_on_send_message_hook(self, priority=0):
        self._send_message_hook_enabled = True

    def remove_on_send_message_hook(self):
        self._send_message_hook_enabled = False

    def add_on_send_message_response_hook(self):
        self._send_message_response_hook_enabled = True

    def remove_on_send_message_response_hook(self):
        self._send_message_response_hook_enabled = False

    def add_on_update_hook(self):
        self._update_hooks.add("*")

    def add_hook(self, name, match_substring=False, priority=0):
        self._update_hooks.add(str(name))

    def remove_hook(self, name):
        self._update_hooks.discard(str(name))

    def add_menu_item(self, menu_item):
        self._menu_items.append(menu_item)
        return getattr(menu_item, "item_id", None)

    def remove_menu_item(self, item_id):
        self._menu_items = [m for m in self._menu_items if getattr(m, "item_id", None) != item_id]

    def log(self, msg):
        from android_utils import log
        log(f"[{self.id or self.name or 'plugin'}] {msg}")

    def get_setting(self, key, default=None):
        from java import jclass
        MintgramPlugins = jclass("org.telegram.messenger.MintgramPlugins")
        if isinstance(default, bool):
            return bool(MintgramPlugins.getPluginSettingBool(self.id, str(key), default))
        if isinstance(default, int):
            return int(MintgramPlugins.getPluginSettingInt(self.id, str(key), default))
        return str(MintgramPlugins.getPluginSettingString(self.id, str(key), "" if default is None else str(default)))

    def set_setting(self, key, value):
        from java import jclass
        MintgramPlugins = jclass("org.telegram.messenger.MintgramPlugins")
        if isinstance(value, bool):
            MintgramPlugins.setPluginSettingBool(self.id, str(key), value)
        elif isinstance(value, int):
            MintgramPlugins.setPluginSettingInt(self.id, str(key), value)
        else:
            MintgramPlugins.setPluginSettingString(self.id, str(key), "" if value is None else str(value))

    def hook_method(self, method, hook):
        from hook_utils import hook_java_method
        unhook = hook_java_method(method, hook)
        if unhook is not None:
            self._hooks.append(unhook)
        return unhook

    def hook_all_methods(self, cls, method_name, hook):
        from hook_utils import hook_all_methods
        unhooks = hook_all_methods(cls, method_name, hook)
        self._hooks.extend(unhooks)
        return unhooks

    def hook_constructor(self, cls, *args):
        from hook_utils import find_and_hook_constructor
        unhook = find_and_hook_constructor(cls, *args)
        if unhook is not None:
            self._hooks.append(unhook)
        return unhook

    def replace_method(self, cls, method_name, *args):
        from hook_utils import replace_method
        unhook = replace_method(cls, method_name, *args)
        if unhook is not None:
            self._hooks.append(unhook)
        return unhook

    def call_java(self, obj, method_name, *args):
        from hook_utils import call_method
        return call_method(obj, method_name, *args)

    def unhook_all(self):
        for h in self._hooks:
            try:
                h.unhook()
            except Exception:
                pass
        self._hooks.clear()
        self._menu_items.clear()


from hook_utils import find_class, XposedHelpers
