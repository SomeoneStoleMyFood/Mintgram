from java import jclass

Theme = jclass("org.telegram.ui.ActionBar.Theme")
MintgramTheme = jclass("org.telegram.messenger.MintgramTheme")
ApplicationLoader = jclass("org.telegram.messenger.ApplicationLoader")


def get_color(key):
    try:
        return int(Theme.getColor(str(key)))
    except Exception:
        return 0


def set_color(key, color):
    try:
        Theme.setColor(str(key), int(color), False)
        return True
    except Exception:
        return False


def apply_mint_theme(dark=False):
    try:
        return bool(MintgramTheme.applyMintTheme(ApplicationLoader.applicationContext, bool(dark)))
    except Exception:
        return False
