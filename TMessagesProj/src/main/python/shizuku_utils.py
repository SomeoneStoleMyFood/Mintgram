from java import jclass

MintgramShizuku = jclass("org.telegram.messenger.MintgramShizuku")


def is_available():
    return bool(MintgramShizuku.isAvailable())


def has_permission():
    return bool(MintgramShizuku.hasPermission())


def request_permission():
    MintgramShizuku.requestPermission()


def exec_command(command):
    return str(MintgramShizuku.exec(str(command)))
