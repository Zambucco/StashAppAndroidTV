#!/usr/bin/env python3
"""
gig-songid: free song recognition for GigVault live performances.

POST /identify {"path": "/data/(VIDEOS)/..."} or {"scene_id": "123"}
  1. (optional) Chromaprint fingerprint -> AcoustID, if ACOUSTID_KEY is set
  2. Transcribe a few windows of singing with faster-whisper, then search the lyric lines on Genius
Returns the best matches with a confidence score; never writes anything to Stash.
GET /health
"""
import gc
import json
import os
import re
import subprocess
import threading
import time
import urllib.parse
import urllib.request
from collections import defaultdict
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

from faster_whisper import WhisperModel

PORT = int(os.environ.get("SONGID_PORT", "9092"))
MODEL = os.environ.get("WHISPER_MODEL", "small")
THREADS = int(os.environ.get("WHISPER_THREADS", "6"))
IDLE_SECONDS = int(os.environ.get("WHISPER_IDLE_SECONDS", "600"))
MODELS_DIR = os.environ.get("WHISPER_MODELS_DIR", "/models")
DATA_ROOT = os.environ.get("DATA_ROOT", "/data")
STASH_URL = os.environ.get("STASH_URL", "http://192.168.1.172:10000").rstrip("/")
GENIUS_TOKEN = os.environ.get("GENIUS_TOKEN", "")
ACOUSTID_KEY = os.environ.get("ACOUSTID_KEY", "")
UA = "gig-songid/1.0 (GigVault)"

job_lock = threading.Lock()
model_lock = threading.Lock()
_model = None
_last_used = 0.0


def log(msg):
    print(f"[gig-songid] {msg}", flush=True)


def get_model():
    global _model, _last_used
    with model_lock:
        _last_used = time.monotonic()
        if _model is None:
            log(f"Loading whisper model={MODEL}")
            _model = WhisperModel(MODEL, device="cpu", compute_type="int8", cpu_threads=THREADS,
                                  num_workers=1, download_root=MODELS_DIR)
        return _model


def idle_reaper():
    global _model
    while True:
        time.sleep(30)
        with model_lock:
            if _model is not None and not job_lock.locked() and time.monotonic() - _last_used > IDLE_SECONDS:
                log("Unloading idle model")
                _model = None
                gc.collect()


def http_json(url, headers=None, data=None, timeout=20):
    req = urllib.request.Request(url, data=data, headers={"User-Agent": UA, **(headers or {})})
    with urllib.request.urlopen(req, timeout=timeout) as r:
        return json.loads(r.read().decode("utf-8"))


def scene_path(scene_id):
    q = {"query": "query($id: ID!){ findScene(id:$id){ files { path } } }", "variables": {"id": str(scene_id)}}
    res = http_json(f"{STASH_URL}/graphql", {"Content-Type": "application/json"}, json.dumps(q).encode())
    files = ((res.get("data") or {}).get("findScene") or {}).get("files") or []
    if not files:
        raise ValueError(f"Scene {scene_id} has no file")
    p = files[0]["path"]
    return p if p.startswith("/") else "/" + p


def duration_of(path):
    out = subprocess.run(["ffprobe", "-v", "quiet", "-show_entries", "format=duration", "-of", "csv=p=0", path],
                         capture_output=True, text=True, timeout=60).stdout.strip()
    try:
        return float(out)
    except ValueError:
        return 0.0


def transcribe_windows(path, duration):
    """Transcribe up to three ~50s windows spread through the clip (skipping intros/applause)."""
    model = get_model()
    if duration <= 0:
        starts = [0.0]
    elif duration < 120:
        starts = [max(0.0, duration * 0.15)]
    else:
        starts = [duration * f for f in (0.2, 0.45, 0.7)]
    lines = []
    for start in starts:
        wav = f"/tmp/songid_{os.getpid()}_{int(start)}.wav"
        subprocess.run(["ffmpeg", "-v", "quiet", "-y", "-ss", str(start), "-t", "50", "-i", path,
                        "-vn", "-ac", "1", "-ar", "16000", wav], timeout=120)
        if not os.path.exists(wav):
            continue
        try:
            segments, _ = model.transcribe(wav, language="en", task="transcribe", vad_filter=False,
                                           beam_size=3, condition_on_previous_text=False)
            for seg in segments:
                text = seg.text.strip()
                # singing over a band scores high no_speech; only drop near-certain silence and hallucinated filler
                if seg.no_speech_prob < 0.9 and len(text.split()) >= 4 and not re.search(r"(?i)thank(s| you) for watching|subscribe", text):
                    lines.append(text)
        finally:
            os.remove(wav)
    # de-duplicate (choruses repeat) keeping order
    seen, unique = set(), []
    for line in lines:
        key = re.sub(r"[^a-z ]", "", line.lower()).strip()
        if key and key not in seen:
            seen.add(key)
            unique.append(line)
    return unique


def genius_search(lines):
    if not GENIUS_TOKEN:
        return []
    scores = defaultdict(float)
    info, matched = {}, defaultdict(list)
    for line in lines[:12]:
        try:
            res = http_json("https://api.genius.com/search?q=" + urllib.parse.quote(line),
                            {"Authorization": f"Bearer {GENIUS_TOKEN}"})
        except Exception as e:
            log(f"Genius search failed: {e}")
            continue
        for rank, hit in enumerate(res.get("response", {}).get("hits", [])[:5]):
            r = hit.get("result") or {}
            key = (r.get("title", "").lower(), (r.get("primary_artist") or {}).get("name", "").lower())
            scores[key] += 1.0 / (rank + 1)
            matched[key].append(line)
            info.setdefault(key, {"title": r.get("title"), "artist": (r.get("primary_artist") or {}).get("name"),
                                  "url": r.get("url"), "source": "lyrics"})
    if not scores:
        return []
    searched = max(1, min(len(lines), 12))
    out = []
    for key, s in sorted(scores.items(), key=lambda kv: -kv[1])[:5]:
        hits = len(set(matched[key]))
        out.append({**info[key], "score": round(min(1.0, s / searched * 1.5), 2),
                    "matched_lines": hits, "lines_searched": searched, "example": matched[key][0]})
    return out


def acoustid_lookup(path):
    if not ACOUSTID_KEY:
        return []
    try:
        fp = json.loads(subprocess.run(["fpcalc", "-json", "-length", "120", path],
                                       capture_output=True, text=True, timeout=120).stdout)
        data = urllib.parse.urlencode({"client": ACOUSTID_KEY, "meta": "recordings", "format": "json",
                                       "duration": int(fp["duration"]), "fingerprint": fp["fingerprint"]}).encode()
        res = http_json("https://api.acoustid.org/v2/lookup", data=data)
    except Exception as e:
        log(f"AcoustID failed: {e}")
        return []
    out = []
    for r in res.get("results", [])[:3]:
        for rec in (r.get("recordings") or [])[:1]:
            out.append({"title": rec.get("title"), "artist": ", ".join(a["name"] for a in rec.get("artists", [])),
                        "url": f"https://musicbrainz.org/recording/{rec.get('id')}", "source": "fingerprint",
                        "score": round(float(r.get("score", 0)), 2)})
    return out


def identify(path):
    real_root, real = os.path.realpath(DATA_ROOT), os.path.realpath(path)
    if not real.startswith(real_root + os.sep) or not os.path.isfile(real):
        raise ValueError(f"File not found under {DATA_ROOT}: {path}")
    t0 = time.monotonic()
    matches = acoustid_lookup(real)
    lines = transcribe_windows(real, duration_of(real))
    matches += genius_search(lines)
    matches.sort(key=lambda m: -m["score"])
    return {"path": path, "matches": matches[:5], "lyrics": lines[:12],
            "seconds": round(time.monotonic() - t0, 1)}


class Handler(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def send(self, status, payload):
        body = json.dumps(payload).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_GET(self):
        if self.path == "/health":
            self.send(200, {"status": "ok", "genius": bool(GENIUS_TOKEN), "acoustid": bool(ACOUSTID_KEY),
                            "busy": job_lock.locked()})
        else:
            self.send(404, {"error": "Not found"})

    def do_POST(self):
        if self.path != "/identify":
            self.send(404, {"error": "Not found"})
            return
        try:
            req = json.loads(self.rfile.read(int(self.headers.get("Content-Length", "0") or 0)) or b"{}")
            path = req.get("path") or (scene_path(req["scene_id"]) if req.get("scene_id") else None)
            if not path:
                raise ValueError("Send 'path' or 'scene_id'")
            with job_lock:  # one at a time; whisper uses all the threads it is given
                self.send(200, identify(path))
        except Exception as e:
            log(f"Error: {e}")
            self.send(400, {"error": str(e)})


if __name__ == "__main__":
    threading.Thread(target=idle_reaper, daemon=True).start()
    log(f"Listening on :{PORT} genius={bool(GENIUS_TOKEN)} acoustid={bool(ACOUSTID_KEY)}")
    ThreadingHTTPServer(("0.0.0.0", PORT), Handler).serve_forever()
