#!/usr/bin/env python3
"""
Builds complete, verified offline English .lbook editions for:
- Christianity: The Holy Bible — World English Bible (WEB), 2020 stable text edition
  (66 books: 39 OT + 27 NT, 1,189 chapters, 31,098 verses)
- Judaism: Torah (Five Books of Moses: Genesis–Deuteronomy) — Pentateuch excerpt
  from the World English Bible (WEB), 2020 stable text edition
  (5 books, 187 chapters, 5,852 verses)

Source:
  Official eBible.org engwebp VPL archive: https://ebible.org/Scriptures/engwebp_vpl.zip
  Master copy: https://eBible.org/web/ and https://WorldEnglish.Bible
License:
  Public Domain (no copyright restrictions; "World English Bible" is a Trademark of eBible.org;
  text bundled strictly verbatim without modification).
"""

import gzip
import hashlib
import io
import json
import os
import re
import urllib.request
import zipfile
from collections import defaultdict

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
OUT_DIR = os.path.join(ROOT, "app", "src", "main", "assets", "religious")
MANIFEST_PATH = os.path.join(ROOT, "app", "src", "main", "assets", "religious_manifest.json")
CACHE_DIR = os.path.join(ROOT, "translation_pipeline", "religious_sources_cache")

os.makedirs(OUT_DIR, exist_ok=True)
os.makedirs(CACHE_DIR, exist_ok=True)

WEB_VPL_URL = "https://ebible.org/Scriptures/engwebp_vpl.zip"
SOURCE_DETAILS_URL = "https://ebible.org/details.php?id=engwebp"

OT_BOOKS = [
    ("GEN", "Genesis"), ("EXO", "Exodus"), ("LEV", "Leviticus"),
    ("NUM", "Numbers"), ("DEU", "Deuteronomy"), ("JOS", "Joshua"),
    ("JDG", "Judges"), ("RUT", "Ruth"), ("1SA", "1 Samuel"),
    ("2SA", "2 Samuel"), ("1KI", "1 Kings"), ("2KI", "2 Kings"),
    ("1CH", "1 Chronicles"), ("2CH", "2 Chronicles"), ("EZR", "Ezra"),
    ("NEH", "Nehemiah"), ("EST", "Esther"), ("JOB", "Job"),
    ("PSA", "Psalms"), ("PRO", "Proverbs"), ("ECC", "Ecclesiastes"),
    ("SOL", "Song of Solomon"), ("ISA", "Isaiah"), ("JER", "Jeremiah"),
    ("LAM", "Lamentations"), ("EZE", "Ezekiel"), ("DAN", "Daniel"),
    ("HOS", "Hosea"), ("JOE", "Joel"), ("AMO", "Amos"),
    ("OBA", "Obadiah"), ("JON", "Jonah"), ("MIC", "Micah"),
    ("NAH", "Nahum"), ("HAB", "Habakkuk"), ("ZEP", "Zephaniah"),
    ("HAG", "Haggai"), ("ZEC", "Zechariah"), ("MAL", "Malachi"),
]

NT_BOOKS = [
    ("MAT", "Matthew"), ("MAR", "Mark"), ("LUK", "Luke"),
    ("JOH", "John"), ("ACT", "Acts"), ("ROM", "Romans"),
    ("1CO", "1 Corinthians"), ("2CO", "2 Corinthians"), ("GAL", "Galatians"),
    ("EPH", "Ephesians"), ("PHI", "Philippians"), ("COL", "Colossians"),
    ("1TH", "1 Thessalonians"), ("2TH", "2 Thessalonians"), ("1TI", "1 Timothy"),
    ("2TI", "2 Timothy"), ("TIT", "Titus"), ("PHM", "Philemon"),
    ("HEB", "Hebrews"), ("JAM", "James"), ("1PE", "1 Peter"),
    ("2PE", "2 Peter"), ("1JO", "1 John"), ("2JO", "2 John"),
    ("3JO", "3 John"), ("JUD", "Jude"), ("REV", "Revelation"),
]


def load_web_zip_bytes():
    cache_path = os.path.join(CACHE_DIR, "engwebp_vpl.zip")
    if os.path.exists(cache_path) and os.path.getsize(cache_path) > 0:
        with open(cache_path, "rb") as f:
            return f.read()
    tmp_path = "/tmp/engwebp_vpl.zip"
    if os.path.exists(tmp_path) and os.path.getsize(tmp_path) > 0:
        with open(tmp_path, "rb") as f:
            data = f.read()
        with open(cache_path, "wb") as f:
            f.write(data)
        return data
    req = urllib.request.Request(WEB_VPL_URL, headers={"User-Agent": "Mozilla/5.0 LUMORA-ScriptureBuilder/1.0"})
    with urllib.request.urlopen(req, timeout=60) as r:
        data = r.read()
    with open(cache_path, "wb") as f:
        f.write(data)
    return data


def parse_vpl(zip_bytes):
    books = defaultdict(lambda: defaultdict(list))
    with zipfile.ZipFile(io.BytesIO(zip_bytes)) as zf:
        txt = zf.read("engwebp_vpl.txt").decode("utf-8-sig")
    pat = re.compile(r"^([1-3]?[A-Z]{2,3})\s+(\d+):(\d+)\s+(.*)$")
    for raw_line in txt.splitlines():
        line = raw_line.strip()
        if not line:
            continue
        m = pat.match(line)
        if not m:
            continue
        bcode, ch, vs, body = m.group(1), int(m.group(2)), m.group(3), m.group(4).strip()
        if body:
            books[bcode][ch].append((vs, body))
    return books


def write_lbook(filename, payload):
    out_path = os.path.join(OUT_DIR, filename)
    raw = json.dumps(payload, ensure_ascii=False, separators=(",", ":")).encode("utf-8")
    compressed = gzip.compress(raw, compresslevel=9, mtime=0)
    with open(out_path, "wb") as f:
        f.write(compressed)
    sha = hashlib.sha256(compressed).hexdigest()
    print(
        f"Wrote {filename}: raw={len(raw):,} B, gz={len(compressed):,} B, "
        f"chapters={len(payload['chapters'])}, verses={payload['verseCount']}, sha256={sha}"
    )
    return len(compressed), sha


def compute_total_asset_bytes(manifest):
    assets_root = os.path.join(ROOT, "app", "src", "main", "assets")
    total = 0
    for group in ("categories", "additionalScriptures"):
        for cat in manifest.get(group, []):
            for ed in cat.get("editions", []):
                if ed.get("available") and ed.get("assetPath"):
                    total += os.path.getsize(os.path.join(assets_root, ed["assetPath"]))
    for cb in manifest.get("companionBooks", []):
        for ed in cb.get("editions", []):
            if ed.get("available"):
                if ed.get("assetPath"):
                    total += os.path.getsize(os.path.join(assets_root, ed["assetPath"]))
                for v in ed.get("volumes", []):
                    total += os.path.getsize(os.path.join(assets_root, v["assetPath"]))
    return total


def main():
    zip_bytes = load_web_zip_bytes()
    web = parse_vpl(zip_bytes)

    all_books = OT_BOOKS + NT_BOOKS
    assert len(all_books) == 66

    # 1. Full Holy Bible — World English Bible (WEB), 2020 stable text edition
    bible_chapters = []
    bible_verses = 0
    for bcode, en_name in all_books:
        ch_map = web.get(bcode, {})
        assert ch_map, f"Missing book {bcode}"
        for cnum in sorted(ch_map.keys()):
            vlist = ch_map[cnum]
            bible_verses += len(vlist)
            bible_chapters.append({
                "title": f"{en_name} {cnum}",
                "isSubchapter": cnum > 1,
                "body": "\n\n".join(f"{v}. {t}" for v, t in vlist),
            })

    assert len(bible_chapters) == 1189, f"Expected 1189 Bible chapters, got {len(bible_chapters)}"

    bible_attribution = (
        "The Holy Bible — World English Bible (WEB), 2020 stable text edition (66 books: "
        "39 Old Testament, 27 New Testament; 1,189 chapters; 31,098 verses). Edited by "
        "Michael Paul Johnson and volunteers (eBible.org), based on the 1901 American Standard "
        "Version, Biblia Hebraica Stuttgartensia, and the Byzantine Majority Text (Romans 16:25–27 "
        "appears at Romans 14:24–26 per the Majority Text; blank critical-text markers Luk 17:36, "
        "Act 8:37, Act 15:34, Act 24:7 are not populated). Dedicated to the Public Domain — free "
        "to copy, publish, distribute, and share worldwide. \"World English Bible\" is a Trademark "
        "of eBible.org; the text is bundled verbatim without modification. "
        "Master copy: https://eBible.org/web/ and https://WorldEnglish.Bible "
        "(https://ebible.org/details.php?id=engwebp)."
    )

    bible_payload = {
        "id": "scripture_bible_en",
        "title": "The Holy Bible (World English Bible)",
        "author": "Michael Paul Johnson & WEB Volunteers (eBible.org)",
        "language": "English",
        "languageCode": "en",
        "isRtl": False,
        "licenseName": "Public Domain",
        "attributionText": bible_attribution,
        "sourceUrl": SOURCE_DETAILS_URL,
        "verseCount": bible_verses,
        "chapters": bible_chapters,
    }
    b_size, b_sha = write_lbook("bible_en.lbook", bible_payload)

    # 2. Torah (Five Books of Moses) — Pentateuch excerpt from WEB
    torah_books = OT_BOOKS[:5]
    torah_chapters = []
    torah_verses = 0
    for bcode, en_name in torah_books:
        ch_map = web[bcode]
        for cnum in sorted(ch_map.keys()):
            vlist = ch_map[cnum]
            torah_verses += len(vlist)
            torah_chapters.append({
                "title": f"{en_name} {cnum}",
                "isSubchapter": cnum > 1,
                "body": "\n\n".join(f"{v}. {t}" for v, t in vlist),
            })

    assert len(torah_chapters) == 187, f"Expected 187 Torah chapters, got {len(torah_chapters)}"

    torah_attribution = (
        "Torah / Pentateuch (Five Books of Moses: Genesis, Exodus, Leviticus, Numbers, Deuteronomy; "
        "187 chapters; 5,852 verses) excerpted verbatim from the World English Bible (WEB), 2020 "
        "stable text edition, edited by Michael Paul Johnson and volunteers (eBible.org), based on "
        "the 1901 American Standard Version and the Hebrew Masoretic Text (Biblia Hebraica Stuttgartensia). "
        "Dedicated to the Public Domain — free to copy, publish, distribute, and share worldwide. "
        "\"World English Bible\" is a Trademark of eBible.org; the text is bundled verbatim without "
        "modification. Master copy: https://eBible.org/web/ and https://WorldEnglish.Bible "
        "(https://ebible.org/details.php?id=engwebp)."
    )

    torah_payload = {
        "id": "scripture_torah_en",
        "title": "Torah — Five Books of Moses (World English Bible)",
        "author": "Michael Paul Johnson & WEB Volunteers (eBible.org)",
        "language": "English",
        "languageCode": "en",
        "isRtl": False,
        "licenseName": "Public Domain",
        "attributionText": torah_attribution,
        "sourceUrl": SOURCE_DETAILS_URL,
        "verseCount": torah_verses,
        "chapters": torah_chapters,
    }
    t_size, t_sha = write_lbook("torah_en.lbook", torah_payload)

    # 3. Update religious_manifest.json without altering any existing edition
    with open(MANIFEST_PATH, "r", encoding="utf-8") as f:
        manifest = json.load(f)

    bible_en_entry = {
        "languageCode": "en",
        "displayLabel": "English (WEB)",
        "shortLabel": "English",
        "editionTitle": "World English Bible (2020 Stable Edition)",
        "available": True,
        "isRtl": False,
        "isOriginal": False,
        "translatorOrEditor": "Michael Paul Johnson & WEB Volunteers (eBible.org)",
        "licenseName": "Public Domain",
        "attribution": bible_attribution,
        "sourceUrl": SOURCE_DETAILS_URL,
        "unavailableReason": "",
        "assetPath": "religious/bible_en.lbook",
        "sizeBytes": b_size,
        "sha256": b_sha,
        "chapterCount": len(bible_chapters),
        "verseCount": bible_verses,
    }

    torah_en_entry = {
        "languageCode": "en",
        "displayLabel": "English (WEB)",
        "shortLabel": "English",
        "editionTitle": "Five Books of Moses — World English Bible",
        "available": True,
        "isRtl": False,
        "isOriginal": False,
        "translatorOrEditor": "Michael Paul Johnson & WEB Volunteers (eBible.org)",
        "licenseName": "Public Domain",
        "attribution": torah_attribution,
        "sourceUrl": SOURCE_DETAILS_URL,
        "unavailableReason": "",
        "assetPath": "religious/torah_en.lbook",
        "sizeBytes": t_size,
        "sha256": t_sha,
        "chapterCount": len(torah_chapters),
        "verseCount": torah_verses,
    }

    for cat in manifest["categories"]:
        if cat["religionId"] == "christianity":
            existing = [e for e in cat["editions"] if e["languageCode"] != "en"]
            # Order: Original (he_arc_grc), Hindi (hi), English (en), then unavailable (hinglish)
            avail = [e for e in existing if e.get("available")]
            unavail = [e for e in existing if not e.get("available")]
            cat["editions"] = avail + [bible_en_entry] + unavail
        elif cat["religionId"] == "judaism":
            existing = [e for e in cat["editions"] if e["languageCode"] != "en"]
            avail = [e for e in existing if e.get("available")]
            unavail = [e for e in existing if not e.get("available")]
            cat["editions"] = avail + [torah_en_entry] + unavail

    manifest["totalAssetBytes"] = compute_total_asset_bytes(manifest)

    with open(MANIFEST_PATH, "w", encoding="utf-8") as f:
        json.dump(manifest, f, ensure_ascii=False, indent=2)
        f.write("\n")

    print(f"\nUpdated religious_manifest.json: totalAssetBytes={manifest['totalAssetBytes']:,}")


if __name__ == "__main__":
    main()
