class ParsedMessage:
    def __init__(self, text, entities=None):
        self.text = text
        self.entities = entities or []


def parse_markdown(text):
    return ParsedMessage(str(text) if text is not None else "", [])
