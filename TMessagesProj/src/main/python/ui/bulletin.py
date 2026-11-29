from java import jclass
from android_utils import run_on_ui_thread, R
from client_utils import get_last_fragment

BulletinFactory = jclass("org.telegram.ui.Components.BulletinFactory")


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
    def show_error(message):
        def _show():
            frag = get_last_fragment()
            if frag is not None:
                BulletinFactory.of(frag).createErrorBulletin(str(message)).show()
        run_on_ui_thread(_show)
