#!/usr/bin/env python3
"""
Overnight batch: identify songs for every GigVault performance still titled "♪ Unknown" (or tagged needs:song).

Runs inside the gig-songid container (docker exec -d gig-songid python /app/batch.py).
Writes reports only - nothing is changed in Stash:
  /reports/songid-<timestamp>.json   full results (lyrics heard, all matches) - easy to load into another site
  /reports/songid-<timestamp>.csv    one row per performance with the best suggestion
A suggestion is "confident" when its best match agrees on >= 2 lyric lines and clearly beats the runner-up.
"""
import csv
import json
import os
import sys
import time

sys.path.insert(0, "/app")
import server  # noqa: E402

REPORTS = os.environ.get("REPORTS_DIR", "/reports")
QUERY = """
query { findScenes(scene_filter: { OR: { title: { value: "♪", modifier: INCLUDES } },
                                    tags_filter: { name: { value: "needs:song", modifier: EQUALS } } },
                   filter: { per_page: -1, sort: "path" }) {
  scenes { id title custom_fields date files { path } performers { name } studio { name } groups { group { name } } }
} }
"""


def stash(query):
    res = server.http_json(f"{server.STASH_URL}/graphql", {"Content-Type": "application/json"},
                           json.dumps({"query": query}).encode(), timeout=60)
    if res.get("errors"):
        raise RuntimeError(res["errors"])
    return res["data"]


def confident(matches):
    if not matches:
        return False
    best = matches[0]
    runner = matches[1]["score"] if len(matches) > 1 else 0
    if best.get("source") == "fingerprint":
        return best["score"] >= 0.8
    return best.get("matched_lines", 0) >= 2 and best["score"] >= runner * 1.5


def main():
    os.makedirs(REPORTS, exist_ok=True)
    stamp = time.strftime("%Y%m%d-%H%M%S")
    json_path = os.path.join(REPORTS, f"songid-{stamp}.json")
    csv_path = os.path.join(REPORTS, f"songid-{stamp}.csv")
    scenes = stash(QUERY)["findScenes"]["scenes"]
    server.log(f"Batch: {len(scenes)} performances to identify -> {json_path}")
    results = []
    with open(csv_path, "w", newline="", encoding="utf-8") as fh:
        writer = csv.writer(fh)
        writer.writerow(["scene_id", "confident", "suggested_title", "suggested_artist", "score", "matched_lines",
                         "source", "url", "performers", "venue", "festival", "date", "original_title",
                         "lyrics_heard", "error"])
        for i, s in enumerate(scenes, 1):
            row = {"scene_id": s["id"], "performers": [p["name"] for p in s.get("performers") or []],
                   "venue": (s.get("studio") or {}).get("name"),
                   "festival": [g["group"]["name"] for g in s.get("groups") or []],
                   "date": s.get("date"), "original_title": (s.get("custom_fields") or {}).get("original_title"),
                   "matches": [], "lyrics": [], "error": None}
            try:
                files = s.get("files") or []
                if not files:
                    raise ValueError("no file")
                path = files[0]["path"]
                path = path if path.startswith("/") else "/" + path
                res = server.identify(path)
                row["matches"], row["lyrics"] = res["matches"], res["lyrics"]
            except Exception as e:  # keep going - one bad file must not stop the night
                row["error"] = str(e)
            row["confident"] = confident(row["matches"])
            results.append(row)
            best = row["matches"][0] if row["matches"] else {}
            writer.writerow([s["id"], row["confident"], best.get("title"), best.get("artist"), best.get("score"),
                             best.get("matched_lines"), best.get("source"), best.get("url"),
                             "; ".join(row["performers"]), row["venue"], "; ".join(row["festival"]), row["date"],
                             row["original_title"], " / ".join(row["lyrics"][:4]), row["error"]])
            fh.flush()
            with open(json_path, "w", encoding="utf-8") as jf:
                json.dump({"generated": stamp, "done": i, "total": len(scenes), "results": results}, jf,
                          ensure_ascii=False, indent=1)
            server.log(f"Batch {i}/{len(scenes)} scene {s['id']}: "
                       f"{'CONFIDENT ' if row['confident'] else ''}{best.get('title')} - {best.get('artist')}")
    server.log(f"Batch finished: {sum(r['confident'] for r in results)} confident of {len(results)}")


if __name__ == "__main__":
    main()
