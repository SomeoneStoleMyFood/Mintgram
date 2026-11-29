from java import jclass, dynamic_proxy

AndroidUtilities = jclass("org.telegram.messenger.AndroidUtilities")
FileLog = jclass("org.telegram.messenger.FileLog")
Log = jclass("android.util.Log")
MintgramPlugins = jclass("org.telegram.messenger.MintgramPlugins")
Runnable = jclass("java.lang.Runnable")
R = jclass("org.telegram.messenger.R")


class _PyRunnable(dynamic_proxy(Runnable)):
    def __init__(self, fn):
        super().__init__()
        self.fn = fn

    def run(self):
        try:
            self.fn()
        except Exception as e:
            log(f"run_on_ui_thread error: {e}")


def run_on_ui_thread(fn, delay=0):
    r = _PyRunnable(fn)
    if delay and delay > 0:
        AndroidUtilities.runOnUIThread(r, int(delay))
    else:
        AndroidUtilities.runOnUIThread(r)


def dp(value):
    return AndroidUtilities.dp(float(value))


def log(msg):
    text = f"[MintgramPlugin] {msg}"
    try:
        Log.d("MintgramPlugin", str(msg))
        MintgramPlugins.appendLog(str(msg))
        FileLog.d(text)
    except Exception:
        print(text)
