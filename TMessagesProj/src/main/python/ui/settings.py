class Header:
    def __init__(self, text=""):
        self.text = text


class Switch:
    def __init__(self, key="", text="", default=False, subtext="", on_change=None, icon=None):
        self.key = key
        self.text = text
        self.default = default
        self.subtext = subtext
        self.on_change = on_change
        self.icon = icon


class Input:
    def __init__(self, key="", text="", default="", subtext="", on_change=None, icon=None):
        self.key = key
        self.text = text
        self.default = default
        self.subtext = subtext
        self.on_change = on_change
        self.icon = icon


class EditText(Input):
    pass


class Selector:
    def __init__(self, key="", text="", default=0, items=None, on_change=None, icon=None):
        self.key = key
        self.text = text
        self.default = default
        self.items = items or []
        self.on_change = on_change
        self.icon = icon


class Divider:
    def __init__(self, text=""):
        self.text = text


class Text:
    def __init__(self, text="", on_click=None, icon=None, accent=False, red=False):
        self.text = text
        self.on_click = on_click
        self.icon = icon
        self.accent = accent
        self.red = red


class Button(Text):
    pass


class Slider:
    def __init__(self, key="", text="", default=0, min_val=0, max_val=100, step=1, on_change=None):
        self.key = key
        self.text = text
        self.default = default
        self.min_val = min_val
        self.max_val = max_val
        self.step = step
        self.on_change = on_change


class ColorPicker:
    def __init__(self, key="", text="", default="#006B58", on_change=None):
        self.key = key
        self.text = text
        self.default = default
        self.on_change = on_change
