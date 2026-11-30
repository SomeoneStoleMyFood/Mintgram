from java import jclass, dynamic_proxy

XposedHelpers = jclass("de.robv.android.xposed.XposedHelpers")
XposedBridge = jclass("de.robv.android.xposed.XposedBridge")
MintgramPlugins = jclass("org.telegram.messenger.MintgramPlugins")
ApplicationLoader = jclass("org.telegram.messenger.ApplicationLoader")


def find_class(class_name):
    try:
        cl = ApplicationLoader.applicationContext.getClassLoader()
        return XposedHelpers.findClass(class_name, cl)
    except Exception:
        return None


def get_private_field(obj, field_name):
    try:
        return XposedHelpers.getObjectField(obj, field_name)
    except Exception:
        return None


def set_private_field(obj, field_name, value):
    try:
        XposedHelpers.setObjectField(obj, field_name, value)
    except Exception:
        pass


class _PyMethodHookProxy(dynamic_proxy(MintgramPlugins.PyMethodHookCallback)):
    def __init__(self, py_hook):
        super().__init__()
        self.py_hook = py_hook

    def beforeHookedMethod(self, param):
        try:
            if hasattr(self.py_hook, "replace_hooked_method"):
                res = self.py_hook.replace_hooked_method(param)
                param.setResult(res)
            elif hasattr(self.py_hook, "before_hooked_method"):
                self.py_hook.before_hooked_method(param)
        except Exception as e:
            from android_utils import log
            log(f"Hook before error: {e}")

    def afterHookedMethod(self, param):
        try:
            if not hasattr(self.py_hook, "replace_hooked_method") and hasattr(self.py_hook, "after_hooked_method"):
                self.py_hook.after_hooked_method(param)
        except Exception as e:
            from android_utils import log
            log(f"Hook after error: {e}")


def hook_java_method(method, py_hook):
    if method is None or py_hook is None:
        return None
    try:
        return MintgramPlugins.hookMethodWithCallback(method, _PyMethodHookProxy(py_hook))
    except Exception as e:
        from android_utils import log
        log(f"hook_java_method error: {e}")
        return None


def hook_all_methods(class_or_name, method_name, py_hook):
    cls = find_class(class_or_name) if isinstance(class_or_name, str) else class_or_name
    if cls is None or py_hook is None:
        return []
    unhooks = []
    try:
        for m in cls.getDeclaredMethods():
            if m.getName() == method_name:
                u = hook_java_method(m, py_hook)
                if u is not None:
                    unhooks.append(u)
    except Exception as e:
        from android_utils import log
        log(f"hook_all_methods error: {e}")
    return unhooks


def find_and_hook_method(class_or_name, method_name, *args):
    cls = find_class(class_or_name) if isinstance(class_or_name, str) else class_or_name
    if cls is None or not args:
        return None
    py_hook = args[-1]
    param_types = list(args[:-1])
    try:
        method = XposedHelpers.findMethodExact(cls, method_name, param_types)
        return hook_java_method(method, py_hook)
    except Exception as e:
        from android_utils import log
        log(f"find_and_hook_method error: {e}")
        return None


def find_and_hook_constructor(class_or_name, *args):
    cls = find_class(class_or_name) if isinstance(class_or_name, str) else class_or_name
    if cls is None or not args:
        return None
    py_hook = args[-1]
    param_types = list(args[:-1])
    try:
        ctor = XposedHelpers.findConstructorExact(cls, param_types)
        return hook_java_method(ctor, py_hook)
    except Exception as e:
        from android_utils import log
        log(f"find_and_hook_constructor error: {e}")
        return None


def hook_all_constructors(class_or_name, py_hook):
    cls = find_class(class_or_name) if isinstance(class_or_name, str) else class_or_name
    if cls is None or py_hook is None:
        return []
    unhooks = []
    try:
        for c in cls.getDeclaredConstructors():
            u = hook_java_method(c, py_hook)
            if u is not None:
                unhooks.append(u)
    except Exception as e:
        from android_utils import log
        log(f"hook_all_constructors error: {e}")
    return unhooks


def find_and_hook_all_methods(class_or_name, method_name, py_hook):
    return hook_all_methods(class_or_name, method_name, py_hook)


def replace_method(class_or_name, method_name, *args):
    cls = find_class(class_or_name) if isinstance(class_or_name, str) else class_or_name
    if cls is None or not args:
        return None
    fn = args[-1]
    param_types = list(args[:-1])
    class _FnReplace:
        def replace_hooked_method(self, param):
            return fn(param)
    return find_and_hook_method(cls, method_name, *param_types, _FnReplace())


def call_method(obj, method_name, *args):
    return XposedHelpers.callMethod(obj, method_name, list(args))


def call_static_method(class_or_name, method_name, *args):
    cls = find_class(class_or_name) if isinstance(class_or_name, str) else class_or_name
    return XposedHelpers.callStaticMethod(cls, method_name, list(args))


def new_instance(class_or_name, *args):
    cls = find_class(class_or_name) if isinstance(class_or_name, str) else class_or_name
    return XposedHelpers.newInstance(cls, list(args))


def get_static_field(class_or_name, field_name):
    cls = find_class(class_or_name) if isinstance(class_or_name, str) else class_or_name
    return XposedHelpers.getStaticObjectField(cls, field_name)


def set_static_field(class_or_name, field_name, value):
    cls = find_class(class_or_name) if isinstance(class_or_name, str) else class_or_name
    XposedHelpers.setStaticObjectField(cls, field_name, value)


def get_int_field(obj, field_name):
    return int(XposedHelpers.getIntField(obj, field_name))


def set_int_field(obj, field_name, value):
    XposedHelpers.setIntField(obj, field_name, int(value))


def get_boolean_field(obj, field_name):
    return bool(XposedHelpers.getBooleanField(obj, field_name))


def set_boolean_field(obj, field_name, value):
    XposedHelpers.setBooleanField(obj, field_name, bool(value))


def get_long_field(obj, field_name):
    return int(XposedHelpers.getLongField(obj, field_name))


def set_long_field(obj, field_name, value):
    XposedHelpers.setLongField(obj, field_name, int(value))


def get_string_field(obj, field_name):
    v = XposedHelpers.getObjectField(obj, field_name)
    return str(v) if v is not None else ""


def set_string_field(obj, field_name, value):
    XposedHelpers.setObjectField(obj, field_name, str(value))


def load_dex(dex_path, optimized_dir=None):
    try:
        DexClassLoader = jclass("dalvik.system.DexClassLoader")
        ctx = ApplicationLoader.applicationContext
        opt = optimized_dir or str(ctx.getCodeCacheDir().getAbsolutePath())
        return DexClassLoader(str(dex_path), opt, None, ctx.getClassLoader())
    except Exception as e:
        from android_utils import log
        log(f"load_dex error: {e}")
        return None
