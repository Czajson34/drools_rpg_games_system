#!/usr/bin/env python3
"""Downloads system covers listed in sources.csv into src/main/resources/images/covers."""
import argparse
import csv
import io
import json
import sys
import time
import urllib.parse
import urllib.error
import urllib.request
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
SOURCES = Path(__file__).resolve().parent / "sources.csv"
COVERS = ROOT / "src/main/resources/images/covers"
API = "https://en.wikipedia.org/w/api.php?action=query&prop=pageimages&piprop=original&pilicense=any&format=json&redirects=1&titles="
USER_AGENT = "drools-rpg-games-covers/1.0"
MAX_HEIGHT = 480
MAX_BYTES = 300 * 1024


def get(url, attempts=5):
    request = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
    for attempt in range(attempts):
        try:
            with urllib.request.urlopen(request, timeout=30) as response:
                return response.read()
        except urllib.error.HTTPError as e:
            if e.code != 429 or attempt == attempts - 1:
                raise
            time.sleep(int(e.headers.get("Retry-After") or 0) or 10 * (attempt + 1))


def wikipedia_images(titles):
    """Maps each requested title to its page image URL, 50 titles per API call."""
    images = {}
    titles = sorted(set(t for t in titles if t))
    for i in range(0, len(titles), 50):
        chunk = titles[i:i + 50]
        query = json.loads(get(API + urllib.parse.quote("|".join(chunk))))["query"]
        canonical = {t: t for t in chunk}
        for key in ("normalized", "redirects"):
            for step in query.get(key, []):
                for t, c in canonical.items():
                    if c == step["from"]:
                        canonical[t] = step["to"]
        by_title = {page["title"]: page.get("original", {}).get("source") for page in query["pages"].values()}
        for t in chunk:
            images[t] = by_title.get(canonical[t])
    return images


def to_jpeg(data):
    image = Image.open(io.BytesIO(data)).convert("RGB")
    if image.height > MAX_HEIGHT:
        image = image.resize((round(image.width * MAX_HEIGHT / image.height), MAX_HEIGHT), Image.LANCZOS)
    for quality in range(85, 0, -5):
        out = io.BytesIO()
        image.save(out, "JPEG", quality=quality, optimize=True)
        if out.tell() <= MAX_BYTES:
            return out.getvalue()
    raise ValueError("cannot fit in %d bytes" % MAX_BYTES)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--only", nargs="+", metavar="ID")
    parser.add_argument("--force", action="store_true")
    args = parser.parse_args()

    COVERS.mkdir(parents=True, exist_ok=True)
    with open(SOURCES, newline="", encoding="utf-8") as f:
        rows = [row for row in csv.DictReader(f)
                if (not args.only or row["system_id"] in args.only)
                and (args.force or not (COVERS / (row["system_id"] + ".jpg")).exists())]
    images = wikipedia_images(row["wikipedia_title"] for row in rows)
    missing = []
    for row in rows:
        system = row["system_id"]
        target = COVERS / (system + ".jpg")
        try:
            url = images.get(row["wikipedia_title"]) or row["direct_url"]
            if not url:
                raise ValueError("no image for " + repr(row["wikipedia_title"]))
            target.write_bytes(to_jpeg(get(url)))
            print("ok", system, url)
        except Exception as e:
            print(system, e, file=sys.stderr)
            missing.append(system)
        time.sleep(1)
    if missing:
        print("missing:", " ".join(missing), file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
