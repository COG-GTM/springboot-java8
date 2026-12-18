#!/usr/bin/env python3
"""Start the app jar on a given JDK, replay parity/cases.json and write normalized responses.

Usage: parity/capture.py --java /usr/lib/jvm/java-8-openjdk-amd64/bin/java --jar target/shop-visit-quoting-0.1.0.jar --out parity/baseline

Both runs use the same fixture working directory (parity/fixture-cwd) so the shop-documents
report sees identical files, and the same local price-index stub so the startup feed fetch succeeds.
"""
import argparse
import http.server
import json
import os
import re
import shutil
import socket
import subprocess
import tempfile
import threading
import time
import urllib.error
import urllib.request

HERE = os.path.dirname(os.path.abspath(__file__))
ISO_DT = re.compile(r"\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(\.\d+)?([+-]\d{2}:\d{2})?")
PRICE_INDEX = {"type": "success", "value": {"id": 1, "catalog": "SYN-2026Q4 parity catalogue"}}


class PriceIndexStub(http.server.BaseHTTPRequestHandler):
    hits = []

    def do_GET(self):
        PriceIndexStub.hits.append(self.path)
        body = json.dumps(PRICE_INDEX).encode()
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def log_message(self, *args):
        pass


def free_port():
    with socket.socket() as s:
        s.bind(("127.0.0.1", 0))
        return s.getsockname()[1]


def normalize_json(value):
    if isinstance(value, dict):
        # Mask the timestamp value but keep its shape, so a format change still shows up as a diff.
        return {k: (re.sub(r"\d", "9", v) if k == "timestamp" and isinstance(v, str) else normalize_json(v))
                for k, v in sorted(value.items())}
    if isinstance(value, list):
        return [normalize_json(v) for v in value]
    return value


def normalize(status, content_type, raw):
    media_type = (content_type or "").split(";")[0].strip().lower()
    charset = None
    m = re.search(r"charset=([\w-]+)", content_type or "", re.I)
    if m:
        charset = m.group(1).upper()
    text = raw.decode("utf-8", "replace")
    if media_type.endswith("json") and text:
        body = normalize_json(json.loads(text))
    else:
        text = ISO_DT.sub("<datetime>", text)
        text = re.sub(r"<div id='created'>[^<]*</div>", "<div id='created'><timestamp></div>", text)
        text = re.sub(r"Leap year: (true|false)", "Leap year: <bool>", text)
        body = text
    return {"status": status, "mediaType": media_type, "charset": charset, "body": body}


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None


OPENER = urllib.request.build_opener(NoRedirect)


def request(base, case):
    headers = dict(case.get("headers", {}))
    data = None
    if "json" in case:
        data = json.dumps(case["json"]).encode()
        headers.setdefault("Content-Type", "application/json")
    elif "body" in case:
        data = case["body"].encode()
    req = urllib.request.Request(base + case["path"], data=data, method=case["method"], headers=headers)
    try:
        with OPENER.open(req, timeout=30) as resp:
            return resp.status, resp.headers.get("Content-Type"), resp.read()
    except urllib.error.HTTPError as e:
        return e.code, e.headers.get("Content-Type"), e.read()


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--java", required=True)
    ap.add_argument("--jar", required=True)
    ap.add_argument("--out", required=True)
    args = ap.parse_args()

    stub = http.server.HTTPServer(("127.0.0.1", 0), PriceIndexStub)
    threading.Thread(target=stub.serve_forever, daemon=True).start()
    feed_url = "http://127.0.0.1:%d/api/price-index" % stub.server_address[1]

    workdir = tempfile.mkdtemp(prefix="parity-cwd-")
    shutil.copytree(os.path.join(HERE, "fixture-cwd"), workdir, dirs_exist_ok=True)

    port = free_port()
    log_path = os.path.join(workdir, "app.log")
    with open(log_path, "w") as log:
        proc = subprocess.Popen([args.java, "-Duser.timezone=Etc/UTC", "-jar", os.path.abspath(args.jar), "--server.port=%d" % port, "--server.address=127.0.0.1",
                                 "--material.price-index.url=" + feed_url], cwd=workdir, stdout=log, stderr=subprocess.STDOUT)
    base = "http://127.0.0.1:%d" % port
    try:
        for _ in range(120):
            try:
                urllib.request.urlopen(base + "/shop-visits", timeout=2).read()
                break
            except Exception:
                if proc.poll() is not None:
                    raise SystemExit("app exited early, see " + log_path)
                time.sleep(0.5)
        else:
            raise SystemExit("app did not start, see " + log_path)

        # The readiness probe above is itself a GET /shop-visits; it does not change state.
        cases = json.load(open(os.path.join(HERE, "cases.json")))
        os.makedirs(args.out, exist_ok=True)
        for case in cases:
            status, ctype, raw = request(base, case)
            result = {"request": {k: case[k] for k in case if k != "name"}, "response": normalize(status, ctype, raw)}
            with open(os.path.join(args.out, case["name"] + ".json"), "w") as f:
                json.dump(result, f, indent=2, sort_keys=True)
                f.write("\n")
        # Startup runners log after the web server accepts requests; wait for both to finish.
        for _ in range(60):
            log_text = open(log_path).read()
            if "Querying engines by model" in log_text and ("Loaded material price index" in log_text or "Material price index unavailable" in log_text):
                break
            time.sleep(0.5)
        time.sleep(1)
        log_text = open(log_path).read()
        startup = {
            "priceIndexStubHits": PriceIndexStub.hits,
            "priceIndexLogged": "Loaded material price index: PriceIndex{type='success', value=PriceIndexEntry{id=1, catalog='SYN-2026Q4 parity catalogue'}}" in log_text,
            "engineRowsLogged": len(re.findall(r"Found engine id=\d+", log_text)),
        }
        with open(os.path.join(args.out, "00-startup.json"), "w") as f:
            json.dump(startup, f, indent=2, sort_keys=True)
            f.write("\n")
        print("captured %d cases into %s" % (len(cases), args.out))
    finally:
        proc.terminate()
        proc.wait(timeout=30)
        stub.shutdown()


if __name__ == "__main__":
    main()
