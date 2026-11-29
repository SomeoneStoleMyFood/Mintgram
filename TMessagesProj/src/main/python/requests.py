import json as _json
import urllib.request as _req
import urllib.parse as _parse
import urllib.error as _err


class RequestException(Exception):
    pass


class HTTPError(RequestException):
    pass


class Timeout(RequestException):
    pass


class ConnectionError(RequestException):
    pass


class Response:
    def __init__(self, status_code=200, content=b"", headers=None, url=""):
        self.status_code = status_code
        self.content = content or b""
        self.headers = headers or {}
        self.url = url
        self.ok = 200 <= status_code < 400

    @property
    def text(self):
        return self.content.decode("utf-8", errors="replace")

    def json(self):
        return _json.loads(self.text)

    def raise_for_status(self):
        if not self.ok:
            raise HTTPError(f"HTTP {self.status_code}")


def request(method, url, params=None, data=None, json=None, headers=None, timeout=15, **kwargs):
    if params:
        sep = "&" if "?" in url else "?"
        url = f"{url}{sep}{_parse.urlencode(params)}"
    hdrs = dict(headers or {})
    body = None
    if json is not None:
        body = _json.dumps(json).encode("utf-8")
        hdrs.setdefault("Content-Type", "application/json")
    elif data is not None:
        if isinstance(data, dict):
            body = _parse.urlencode(data).encode("utf-8")
            hdrs.setdefault("Content-Type", "application/x-www-form-urlencoded")
        elif isinstance(data, str):
            body = data.encode("utf-8")
        else:
            body = data
    r = _req.Request(url, data=body, headers=hdrs, method=method.upper())
    try:
        with _req.urlopen(r, timeout=timeout or 15) as resp:
            return Response(resp.status, resp.read(), dict(resp.headers), resp.geturl())
    except _err.HTTPError as e:
        return Response(e.code, e.read(), dict(e.headers or {}), url)
    except Exception as e:
        raise RequestException(str(e))


def get(url, params=None, **kwargs):
    return request("GET", url, params=params, **kwargs)


def post(url, data=None, json=None, **kwargs):
    return request("POST", url, data=data, json=json, **kwargs)


def put(url, data=None, **kwargs):
    return request("PUT", url, data=data, **kwargs)


def delete(url, **kwargs):
    return request("DELETE", url, **kwargs)


class Session:
    def __init__(self):
        self.headers = {}

    def request(self, method, url, **kwargs):
        merged = dict(self.headers)
        merged.update(kwargs.pop("headers", None) or {})
        return request(method, url, headers=merged, **kwargs)

    def get(self, url, **kwargs):
        return self.request("GET", url, **kwargs)

    def post(self, url, **kwargs):
        return self.request("POST", url, **kwargs)

    def put(self, url, **kwargs):
        return self.request("PUT", url, **kwargs)

    def delete(self, url, **kwargs):
        return self.request("DELETE", url, **kwargs)

    def close(self):
        pass
