import os
import traceback
from base_plugin import BasePlugin, HookStrategy
from android_utils import log

_LOADED_PLUGINS = {}
CANCEL_SENTINEL = "__MINTGRAM_CANCEL__"


def load_plugin(plugin_id, file_path):
    unload_plugin(plugin_id)
    try:
        with open(file_path, "r", encoding="utf-8") as f:
            source = f.read()
        ns = {"__name__": f"plugin_{plugin_id}", "__file__": file_path}
        exec(compile(source, file_path, "exec"), ns)
        meta_id = ns.get("__id__", plugin_id)
        meta_name = ns.get("__name__", plugin_id)
        meta_desc = ns.get("__description__", "")
        meta_author = ns.get("__author__", "Unknown")
        meta_ver = ns.get("__version__", "1.0")
        instance = None
        for obj in ns.values():
            if isinstance(obj, type) and issubclass(obj, BasePlugin) and obj is not BasePlugin:
                instance = obj()
                break
        if instance is not None:
            if not getattr(instance, "id", ""):
                instance.id = meta_id
            if not getattr(instance, "name", ""):
                instance.name = meta_name
            if not getattr(instance, "description", ""):
                instance.description = meta_desc
            if not getattr(instance, "author", ""):
                instance.author = meta_author
            if not getattr(instance, "version", ""):
                instance.version = meta_ver
            instance.on_plugin_load()
            _LOADED_PLUGINS[plugin_id] = instance
            log(f"Loaded plugin: {instance.id} ({instance.name} v{instance.version})")
            return True
        else:
            log(f"Plugin {plugin_id} has no BasePlugin subclass")
            return False
    except Exception:
        log(f"Failed loading plugin {plugin_id}:\n{traceback.format_exc()}")
    return False


def unload_plugin(plugin_id):
    inst = _LOADED_PLUGINS.pop(plugin_id, None)
    if inst is not None:
        try:
            inst.on_plugin_unload()
        except Exception:
            pass
        try:
            inst.unhook_all()
        except Exception:
            pass


def dispatch_send_message(account, text, peer=0):
    class _Params:
        def __init__(self, msg, p):
            self.message = msg
            self.peer = p
            self.entities = None
            self.replyToMsg = None
            self.replyToTopMsg = None
            self.scheduleDate = 0
            self.notify = True

    params = _Params(text, peer)
    for inst in list(_LOADED_PLUGINS.values()):
        try:
            res = inst.on_send_message_hook(account, params)
            if res is not None:
                if res.strategy == HookStrategy.CANCEL:
                    return CANCEL_SENTINEL
                if res.strategy in (HookStrategy.MODIFY, HookStrategy.MODIFY_FINAL) and res.params is not None:
                    params = res.params
                    if res.strategy == HookStrategy.MODIFY_FINAL:
                        break
        except Exception:
            log(f"send_message_hook error in {inst.id}:\n{traceback.format_exc()}")
    return params.message


def get_plugin_settings_json(plugin_id):
    import json
    inst = _LOADED_PLUGINS.get(plugin_id)
    if inst is None:
        return "[]"
    try:
        items = inst.create_settings() or []
        out = []
        for item in items:
            cls_name = item.__class__.__name__.lower()
            if cls_name == "edittext":
                cls_name = "input"
            entry = {
                "type": cls_name,
                "key": getattr(item, "key", "") or "",
                "text": getattr(item, "text", "") or "",
                "subtext": getattr(item, "subtext", "") or "",
                "default": str(getattr(item, "default", "")),
                "items": [str(x) for x in (getattr(item, "items", None) or [])],
            }
            out.append(entry)
        return json.dumps(out)
    except Exception:
        log(f"create_settings error in {plugin_id}:\n{traceback.format_exc()}")
        return "[]"
