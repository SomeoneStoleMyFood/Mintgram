from java import jclass, dynamic_proxy
from android_utils import run_on_ui_thread, log
from client_utils import get_last_fragment

AlertDialog = jclass("org.telegram.ui.ActionBar.AlertDialog")
ApplicationLoader = jclass("org.telegram.messenger.ApplicationLoader")
OnClickListener = jclass("android.content.DialogInterface$OnClickListener")
OnClickListenerView = jclass("org.telegram.ui.ActionBar.AlertDialog$OnButtonClickListener")


class _PyButtonClickListener(dynamic_proxy(OnClickListenerView)):
    def __init__(self, fn, builder):
        super().__init__()
        self.fn = fn
        self.builder = builder

    def onClick(self, dialog, which):
        if self.fn is not None:
            try:
                self.fn(self.builder, which)
            except TypeError:
                try:
                    self.fn(which)
                except TypeError:
                    self.fn()
            except Exception as e:
                log(f"AlertDialog button click error: {e}")


class _PyItemsClickListener(dynamic_proxy(OnClickListener)):
    def __init__(self, fn, builder):
        super().__init__()
        self.fn = fn
        self.builder = builder

    def onClick(self, dialog, which):
        if self.fn is not None:
            try:
                self.fn(self.builder, which)
            except TypeError:
                try:
                    self.fn(which)
                except TypeError:
                    self.fn()
            except Exception as e:
                log(f"AlertDialog item click error: {e}")


class AlertDialogBuilder:
    ALERT_TYPE_MESSAGE = 0
    ALERT_TYPE_LOADING = 1
    ALERT_TYPE_SPINNER = 2

    def __init__(self, context=None, alert_type=0):
        ctx = context
        if ctx is None:
            frag = get_last_fragment()
            if frag is not None:
                ctx = frag.getParentActivity()
        if ctx is None:
            ctx = ApplicationLoader.applicationContext
        self._context = ctx
        self._alert_type = alert_type
        self._builder = AlertDialog.Builder(ctx) if alert_type == 0 else AlertDialog.Builder(ctx, alert_type)
        self._dialog = None

    def set_title(self, title):
        self._builder.setTitle(str(title))
        return self

    def set_message(self, message):
        self._builder.setMessage(str(message))
        return self

    def set_positive_button(self, text, listener=None):
        l = _PyButtonClickListener(listener, self) if listener is not None else None
        self._builder.setPositiveButton(str(text), l)
        return self

    def set_negative_button(self, text, listener=None):
        l = _PyButtonClickListener(listener, self) if listener is not None else None
        self._builder.setNegativeButton(str(text), l)
        return self

    def set_neutral_button(self, text, listener=None):
        l = _PyButtonClickListener(listener, self) if listener is not None else None
        self._builder.setNeutralButton(str(text), l)
        return self

    def set_items(self, items, listener=None):
        str_items = [str(i) for i in items]
        l = _PyItemsClickListener(listener, self) if listener is not None else None
        self._builder.setItems(str_items, l)
        return self

    def set_cancelable(self, cancelable):
        self._builder.setCancelable(bool(cancelable))
        return self

    def set_view(self, view):
        self._builder.setView(view)
        return self

    def create(self):
        self._dialog = self._builder.create()
        return self._dialog

    def show(self):
        def _show():
            try:
                if self._dialog is None:
                    self._dialog = self._builder.create()
                self._dialog.show()
            except Exception as e:
                log(f"AlertDialog show error: {e}")
        run_on_ui_thread(_show)
        return self

    def dismiss(self):
        def _dismiss():
            try:
                if self._dialog is not None:
                    self._dialog.dismiss()
            except Exception:
                pass
        run_on_ui_thread(_dismiss)
        return self

    def get_dialog(self):
        return self._dialog
