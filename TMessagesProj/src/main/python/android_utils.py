from java import jclass, dynamic_proxy

AndroidUtilities = jclass("org.telegram.messenger.AndroidUtilities")
ApplicationLoader = jclass("org.telegram.messenger.ApplicationLoader")
FileLog = jclass("org.telegram.messenger.FileLog")
Log = jclass("android.util.Log")
Toast = jclass("android.widget.Toast")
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


def copy_to_clipboard(text):
    try:
        AndroidUtilities.addToClipboard(str(text))
        return True
    except Exception as e:
        log(f"copy_to_clipboard error: {e}")
        return False


def get_clipboard_text():
    try:
        ctx = ApplicationLoader.applicationContext
        if ctx is None:
            return ""
        cm = ctx.getSystemService("clipboard")
        if cm is not None and cm.hasPrimaryClip():
            clip = cm.getPrimaryClip()
            if clip is not None and clip.getItemCount() > 0:
                t = clip.getItemAt(0).coerceToText(ctx)
                return str(t) if t is not None else ""
    except Exception as e:
        log(f"get_clipboard_text error: {e}")
    return ""


def open_url(url):
    def _open():
        try:
            ctx = ApplicationLoader.applicationContext
            if ctx is not None:
                Intent = jclass("android.content.Intent")
                Uri = jclass("android.net.Uri")
                intent = Intent(Intent.ACTION_VIEW, Uri.parse(str(url)))
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                ctx.startActivity(intent)
        except Exception as e:
            log(f"open_url error: {e}")
    run_on_ui_thread(_open)


def vibrate(duration=50):
    try:
        ctx = ApplicationLoader.applicationContext
        if ctx is not None:
            vib = ctx.getSystemService("vibrator")
            if vib is not None and vib.hasVibrator():
                vib.vibrate(int(duration))
    except Exception:
        pass


def show_toast(message, long_duration=False):
    def _t():
        try:
            ctx = ApplicationLoader.applicationContext
            if ctx is not None:
                dur = Toast.LENGTH_LONG if long_duration else Toast.LENGTH_SHORT
                Toast.makeText(ctx, str(message), dur).show()
        except Exception:
            pass
    run_on_ui_thread(_t)


def log(msg):
    text = f"[MintgramPlugin] {msg}"
    try:
        Log.d("MintgramPlugin", str(msg))
        MintgramPlugins.appendLog(str(msg))
        FileLog.d(text)
    except Exception:
        print(text)
