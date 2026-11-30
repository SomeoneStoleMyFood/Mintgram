import os
import json
from java import jclass

ApplicationLoader = jclass("org.telegram.messenger.ApplicationLoader")


def get_plugins_dir():
    try:
        ctx = ApplicationLoader.applicationContext
        d = os.path.join(str(ctx.getFilesDir().getAbsolutePath()), "mintgram_plugins")
        os.makedirs(d, exist_ok=True)
        return d
    except Exception:
        return "."


def get_plugin_data_dir(plugin_id):
    safe_id = "".join(c if c.isalnum() or c in ("-", "_", ".") else "_" for c in str(plugin_id))
    d = os.path.join(get_plugins_dir(), "data", safe_id)
    os.makedirs(d, exist_ok=True)
    return d


def ensure_dir_exists(path):
    os.makedirs(str(path), exist_ok=True)
    return str(path)


def file_exists(path):
    return os.path.exists(str(path))


def read_file(path, default=""):
    try:
        with open(str(path), "r", encoding="utf-8") as f:
            return f.read()
    except Exception:
        return default


def write_file(path, content):
    p = str(path)
    parent = os.path.dirname(p)
    if parent:
        os.makedirs(parent, exist_ok=True)
    with open(p, "w", encoding="utf-8") as f:
        f.write(str(content))
    return True


def read_json(path, default=None):
    try:
        with open(str(path), "r", encoding="utf-8") as f:
            return json.load(f)
    except Exception:
        return default


def write_json(path, data):
    p = str(path)
    parent = os.path.dirname(p)
    if parent:
        os.makedirs(parent, exist_ok=True)
    with open(p, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
    return True


def delete_file(path):
    try:
        p = str(path)
        if os.path.exists(p):
            os.remove(p)
            return True
    except Exception:
        pass
    return False
