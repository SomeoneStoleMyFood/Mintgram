import os
import traceback
from base_plugin import BasePlugin, HookStrategy
from android_utils import log

_LOADED_PLUGINS = {}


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
            log(f"Loaded Python plugin: {instance.id} ({instance.name})")
            return True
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


def dispatch_send_message(account, text):
    class _Params:
        def __init__(self, msg):
            self.message = msg

    params = _Params(text)
    for inst in list(_LOADED_PLUGINS.values()):
        try:
            res = inst.on_send_message_hook(account, params)
            if res is not None:
                if res.strategy == HookStrategy.CANCEL:
                    return None
                if res.strategy in (HookStrategy.MODIFY, HookStrategy.MODIFY_FINAL) and res.params is not None:
                    params = res.params
                    if res.strategy == HookStrategy.MODIFY_FINAL:
                        break
        except Exception:
            log(f"send_message_hook error in {inst.id}:\n{traceback.format_exc()}")
    return params.message
