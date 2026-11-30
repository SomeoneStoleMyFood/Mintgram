from java import jclass, dynamic_proxy
from android_utils import run_on_ui_thread, R
from client_utils import get_last_fragment

BulletinFactory = jclass("org.telegram.ui.Components.BulletinFactory")
Runnable = jclass("java.lang.Runnable")


class _PyBulletinRunnable(dynamic_proxy(Runnable)):
    def __init__(self, fn):
        super().__init__()
        self.fn = fn

    def run(self):
        if self.fn is not None:
            self.fn()


class BulletinHelper:
    @staticmethod
    def show_info(message):
        def _show():
            frag = get_last_fragment()
            if frag is not None:
                BulletinFactory.of(frag).createSimpleBulletin(R.raw.info, str(message)).show()
        run_on_ui_thread(_show)

    @staticmethod
    def show_success(message):
        def _show():
            frag = get_last_fragment()
            if frag is not None:
                BulletinFactory.of(frag).createSimpleBulletin(R.raw.contact_check, str(message)).show()
        run_on_ui_thread(_show)

    @staticmethod
    def show_warning(message):
        def _show():
            frag = get_last_fragment()
            if frag is not None:
                BulletinFactory.of(frag).createSimpleBulletin(R.raw.info, str(message)).show()
        run_on_ui_thread(_show)

    @staticmethod
    def show_error(message):
        def _show():
            frag = get_last_fragment()
            if frag is not None:
                BulletinFactory.of(frag).createErrorBulletin(str(message)).show()
        run_on_ui_thread(_show)

    @staticmethod
    def show_with_button(message, button_text, on_click, icon_res=None):
        def _show():
            frag = get_last_fragment()
            if frag is not None:
                icon = icon_res if icon_res is not None else R.raw.info
                BulletinFactory.of(frag).createSimpleBulletin(icon, str(message), str(button_text), _PyBulletinRunnable(on_click)).show()
        run_on_ui_thread(_show)
