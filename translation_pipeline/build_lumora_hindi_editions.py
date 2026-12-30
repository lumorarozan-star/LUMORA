#!/usr/bin/env python3
"""
Build complete LUMORA original Hindi `.lbook` editions for:
  1. Bhagavad Gita (18 chapters, 701 verses) from PD Sanskrit (github.com/gita/gita)
  2. Dhammapada (26 vaggas, 423 verses) from CC0 1.0 Mahasangiti Pali (SuttaCentral)

NOTE: Both are newly authored, AI-assisted, meaning-based Hindi translations pending
independent scholarly review. Dhammapada Hindi was translated strictly from the CC0 1.0
Pali root text and NOT derived from Bhikkhu Sujato's English translation.
"""

import glob
import gzip
import hashlib
import json
import os
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
WORK = ROOT / "translation_pipeline" / "work_religious"
REL_DIR = ROOT / "app" / "src" / "main" / "assets" / "religious"
MANIFEST_PATH = ROOT / "app" / "src" / "main" / "assets" / "religious_manifest.json"

DEVANAGARI_RE = re.compile(r"[\u0900-\u097F]")
BAD_PLACEHOLDERS = ("TODO", "TBD", "PLACEHOLDER", "Lorem", "[summary]", "सार:")


def write_lbook_gz(path: Path, payload: dict) -> tuple[int, str]:
    raw = json.dumps(payload, ensure_ascii=False, separators=(",", ":")).encode("utf-8")
    with open(path, "wb") as f_out:
        with gzip.GzipFile(filename="", mode="wb", fileobj=f_out, compresslevel=9, mtime=0) as gz:
            gz.write(raw)
    data = path.read_bytes()
    return len(data), hashlib.sha256(data).hexdigest()


def sha256_file(path: Path) -> tuple[int, str]:
    data = path.read_bytes()
    return len(data), hashlib.sha256(data).hexdigest()


def build_gita_hi() -> tuple[int, str, int, int]:
    with open(WORK / "gita_sa_verses.json", "r", encoding="utf-8") as f:
        sa_verses = json.load(f)
    with gzip.open(REL_DIR / "gita_sa.lbook", "rt", encoding="utf-8") as f:
        sa_book = json.load(f)

    hi_map = {}
    for p in sorted(glob.glob(str(WORK / "gita_hi_parts" / "part*.json"))):
        with open(p, "r", encoding="utf-8") as f:
            part = json.load(f)
        dup = set(hi_map).intersection(part)
        if dup:
            raise ValueError(f"Duplicate Gita keys: {sorted(dup)}")
        hi_map.update(part)

    expected_keys = [f"{x['c']}.{x['v']}" for x in sa_verses]
    missing = [k for k in expected_keys if k not in hi_map]
    extra = [k for k in hi_map if k not in set(expected_keys)]
    if missing or extra:
        raise ValueError(f"Gita key mismatch: missing={missing[:10]}, extra={extra[:10]}")

    by_chapter: dict[int, list[tuple[int, str]]] = {}
    for x in sa_verses:
        c, v = int(x["c"]), int(x["v"])
        k = f"{c}.{v}"
        text = hi_map[k].strip()
        if len(text) < 12 or not DEVANAGARI_RE.search(text):
            raise ValueError(f"Invalid Gita Hindi text at {k}: {text!r}")
        for bad in BAD_PLACEHOLDERS:
            if bad in text:
                raise ValueError(f"Forbidden placeholder {bad!r} at {k}")
        by_chapter.setdefault(c, []).append((v, text))

    chapters = []
    total_verses = 0
    for c in range(1, 19):
        entries = sorted(by_chapter[c], key=lambda pair: pair[0])
        title = sa_book["chapters"][c - 1]["title"]
        body_parts = [f"श्लोक {c}.{v}\n{text}" for v, text in entries]
        chapters.append({
            "title": title,
            "isSubchapter": False,
            "body": "\n\n".join(body_parts),
        })
        total_verses += len(entries)

    assert len(chapters) == 18 and total_verses == 701, f"Bad Gita counts: {len(chapters)}, {total_verses}"

    payload = {
        "id": "scripture_gita_hi",
        "title": "श्रीमद्भगवद्गीता — हिंदी अनुवाद (LUMORA)",
        "author": "LUMORA Original Translation (Editorial Review Pending)",
        "language": "Hindi",
        "languageCode": "hi",
        "isRtl": False,
        "licenseName": "LUMORA Original (CC BY 4.0)",
        "attributionText": (
            "Original meaning-based Hindi translation produced for LUMORA directly from the "
            "Public Domain Sanskrit text of the Bhagavad Gita (18 chapters, 701 verses; source: "
            "https://github.com/gita/gita, Unlicense). Editorial/review status: AI-assisted original "
            "translation pending independent scholarly review; NOT a reprint of any copyrighted "
            "print edition (such as Gita Press, Swami Ramsukhdas, or Swami Tejomayananda). "
            "Released under CC BY 4.0."
        ),
        "sourceUrl": "https://github.com/gita/gita",
        "verseCount": total_verses,
        "chapters": chapters,
    }
    out_path = REL_DIR / "gita_hi.lbook"
    size, sha = write_lbook_gz(out_path, payload)
    print(f"Built {out_path.name}: {len(chapters)} ch, {total_verses} v, {size} bytes, sha256={sha}")
    return size, sha, len(chapters), total_verses


def build_dhammapada_hi() -> tuple[int, str, int, int]:
    with open(WORK / "dhammapada_pi_verses.json", "r", encoding="utf-8") as f:
        pi_verses = json.load(f)
    with gzip.open(REL_DIR / "dhammapada_pi.lbook", "rt", encoding="utf-8") as f:
        pi_book = json.load(f)

    hi_map = {}
    for p in sorted(glob.glob(str(WORK / "dhp_hi_parts" / "part*.json"))):
        with open(p, "r", encoding="utf-8") as f:
            part = json.load(f)
        dup = set(hi_map).intersection(part)
        if dup:
            raise ValueError(f"Duplicate Dhammapada keys: {sorted(dup)}")
        hi_map.update(part)

    expected_keys = [str(x["v"]) for x in pi_verses]
    missing = [k for k in expected_keys if k not in hi_map]
    extra = [k for k in hi_map if k not in set(expected_keys)]
    if missing or extra:
        raise ValueError(f"Dhammapada key mismatch: missing={missing[:10]}, extra={extra[:10]}")

    vagga_hi_names = {
        1: "यमकवर्ग",
        2: "अप्रमादवर्ग",
        3: "चित्तवर्ग",
        4: "पुष्पवर्ग",
        5: "बालवर्ग",
        6: "पंडितवर्ग",
        7: "अर्हतवर्ग",
        8: "सहस्रवर्ग",
        9: "पापवर्ग",
        10: "दंडवर्ग",
        11: "जरावर्ग",
        12: "आत्मवर्ग",
        13: "लोकवर्ग",
        14: "बुद्धवर्ग",
        15: "सुखवर्ग",
        16: "प्रियवर्ग",
        17: "क्रोधवर्ग",
        18: "मलवर्ग",
        19: "धर्मस्थवर्ग",
        20: "मार्गवर्ग",
        21: "प्रकीर्णकवर्ग",
        22: "नरकवर्ग",
        23: "नागवर्ग",
        24: "तृष्णावर्ग",
        25: "भिक्षुवर्ग",
        26: "ब्राह्मणवर्ग",
    }

    by_vagga: dict[int, list[tuple[int, str]]] = {}
    for x in pi_verses:
        vagga, v = int(x["vagga"]), int(x["v"])
        k = str(v)
        text = hi_map[k].strip()
        if len(text) < 15 or not DEVANAGARI_RE.search(text):
            raise ValueError(f"Invalid Dhammapada Hindi text at {k}: {text!r}")
        if "vatthu" in text.lower():
            raise ValueError(f"Vatthu heading leaked into verse {k}: {text!r}")
        for bad in BAD_PLACEHOLDERS:
            if bad in text:
                raise ValueError(f"Forbidden placeholder {bad!r} at {k}")
        by_vagga.setdefault(vagga, []).append((v, text))

    chapters = []
    total_verses = 0
    for vg in range(1, 27):
        entries = sorted(by_vagga[vg], key=lambda pair: pair[0])
        pi_title = pi_book["chapters"][vg - 1]["title"]
        # Keep Pali vagga name so diacritic-insensitive search (e.g. "Appamadavagga") works in Hindi too
        hi_name = vagga_hi_names[vg]
        title = f"{pi_title.split('(')[0].strip()} ({hi_name})"
        body_parts = [f"{v}.\n{text}" for v, text in entries]
        chapters.append({
            "title": title,
            "isSubchapter": False,
            "body": "\n\n".join(body_parts),
        })
        total_verses += len(entries)

    assert len(chapters) == 26 and total_verses == 423, f"Bad DHP counts: {len(chapters)}, {total_verses}"

    payload = {
        "id": "scripture_dhammapada_hi",
        "title": "धम्मपद — हिंदी अनुवाद (LUMORA)",
        "author": "LUMORA Original Translation (Editorial Review Pending)",
        "language": "Hindi",
        "languageCode": "hi",
        "isRtl": False,
        "licenseName": "LUMORA Original (CC BY 4.0)",
        "attributionText": (
            "Original meaning-based Hindi translation produced for LUMORA strictly from the "
            "CC0 1.0 Mahāsaṅgīti Tipiṭaka Pāḷi root text (26 vaggas, 423 verses; source: "
            "https://suttacentral.net/dhp / SuttaCentral bilara-data). Not derived from Bhikkhu "
            "Sujato's English translation. Editorial/review status: AI-assisted original translation "
            "pending independent Pāḷi scholarly review; NOT a reprint of any copyrighted edition "
            "(such as Bhadant Anand Kausalyayan or VRI). Released under CC BY 4.0."
        ),
        "sourceUrl": "https://suttacentral.net/dhp",
        "verseCount": total_verses,
        "chapters": chapters,
    }
    out_path = REL_DIR / "dhammapada_hi.lbook"
    size, sha = write_lbook_gz(out_path, payload)
    print(f"Built {out_path.name}: {len(chapters)} ch, {total_verses} v, {size} bytes, sha256={sha}")
    return size, sha, len(chapters), total_verses


def update_manifest(gita_meta, dhp_meta):
    gita_size, gita_sha, gita_ch, gita_v = gita_meta
    dhp_size, dhp_sha, dhp_ch, dhp_v = dhp_meta

    with open(MANIFEST_PATH, "r", encoding="utf-8") as f:
        manifest = json.load(f)

    for cat in manifest["categories"]:
        if cat["religionId"] == "islam":
            cat["summary"] = (
                "Two primary books: The Holy Quran (114 surahs, 6,236 ayahs in Arabic, Hindi, Urdu, and English) "
                "and Tafsir Ibn Kathir (original Arabic commentary in 8 classical volumes, 1,911 sections)."
            )
        elif cat["religionId"] == "hinduism":
            cat["summary"] = (
                "The revered 18-chapter philosophical dialogue from the Mahabharata, presented in its original "
                "Public Domain Sanskrit Devanagari verse text, a complete LUMORA original Hindi translation "
                "(editorial review pending), and Annie Wood Besant's 1922 English translation."
            )
            sa = next(e for e in cat["editions"] if e["languageCode"] == "sa")
            en = next(e for e in cat["editions"] if e["languageCode"] == "en")
            hinglish = next(e for e in cat["editions"] if e["languageCode"] == "hinglish")
            hi = {
                "languageCode": "hi",
                "displayLabel": "Hindi (हिंदी)",
                "shortLabel": "Hindi",
                "editionTitle": "श्रीमद्भगवद्गीता — हिंदी अनुवाद (LUMORA, समीक्षाधीन)",
                "available": True,
                "isRtl": False,
                "isOriginal": False,
                "translatorOrEditor": "LUMORA Original Translation (AI-assisted, Editorial Review Pending)",
                "licenseName": "LUMORA Original (CC BY 4.0)",
                "attribution": (
                    "Original meaning-based Hindi translation created for LUMORA directly from the Public Domain "
                    "Sanskrit text (https://github.com/gita/gita, Unlicense; 18 chapters, 701 verses). "
                    "Editorial/review status: AI-assisted original translation pending independent scholarly review. "
                    "Does not reproduce copyrighted editions (Swami Ramsukhdas, Swami Tejomayananda, Gita Society). "
                    "Licensed under CC BY 4.0."
                ),
                "sourceUrl": "https://github.com/gita/gita",
                "unavailableReason": "",
                "assetPath": "religious/gita_hi.lbook",
                "sizeBytes": gita_size,
                "sha256": gita_sha,
                "chapterCount": gita_ch,
                "verseCount": gita_v,
            }
            cat["editions"] = [sa, hi, en, hinglish]

        elif cat["religionId"] == "buddhism":
            cat["summary"] = (
                "The classic collection of 423 verses across 26 vaggas from the Khuddaka Nikaya, presented in "
                "SuttaCentral's CC0 Mahasangiti Pali Tipitaka text, a complete LUMORA original Hindi translation "
                "from Pali (editorial review pending), and Bhikkhu Sujato's CC0 English translation."
            )
            pi = next(e for e in cat["editions"] if e["languageCode"] == "pi")
            en = next(e for e in cat["editions"] if e["languageCode"] == "en")
            hinglish = next(e for e in cat["editions"] if e["languageCode"] == "hinglish")
            hi = {
                "languageCode": "hi",
                "displayLabel": "Hindi (हिंदी)",
                "shortLabel": "Hindi",
                "editionTitle": "धम्मपद — हिंदी अनुवाद (LUMORA, समीक्षाधीन)",
                "available": True,
                "isRtl": False,
                "isOriginal": False,
                "translatorOrEditor": "LUMORA Original Translation (AI-assisted, Editorial Review Pending)",
                "licenseName": "LUMORA Original (CC BY 4.0)",
                "attribution": (
                    "Original meaning-based Hindi translation created for LUMORA strictly from SuttaCentral's "
                    "CC0 1.0 Mahāsaṅgīti Pāḷi root text (https://suttacentral.net/dhp; 26 vaggas, 423 verses). "
                    "Explicitly NOT derived from Bhikkhu Sujato's English translation. "
                    "Editorial/review status: AI-assisted original translation pending independent Pāḷi scholarly review. "
                    "Does not reproduce copyrighted editions (Bhadant Anand Kausalyayan, VRI). "
                    "Licensed under CC BY 4.0."
                ),
                "sourceUrl": "https://suttacentral.net/dhp",
                "unavailableReason": "",
                "assetPath": "religious/dhammapada_hi.lbook",
                "sizeBytes": dhp_size,
                "sha256": dhp_sha,
                "chapterCount": dhp_ch,
                "verseCount": dhp_v,
            }
            cat["editions"] = [pi, hi, en, hinglish]

    # Recompute exact totalAssetBytes from actual files on disk
    total_bytes = 0
    for cat in manifest["categories"]:
        for ed in cat["editions"]:
            if ed["available"] and ed["assetPath"]:
                fp = ROOT / "app" / "src" / "main" / "assets" / ed["assetPath"]
                sz, sha = sha256_file(fp)
                assert sz == ed["sizeBytes"] and sha == ed["sha256"], f"Checksum mismatch on {fp}"
                total_bytes += sz
    for cb in manifest.get("companionBooks", []):
        for ed in cb["editions"]:
            if ed["available"]:
                vol_sum = 0
                for vol in ed.get("volumes", []):
                    fp = ROOT / "app" / "src" / "main" / "assets" / vol["assetPath"]
                    sz, sha = sha256_file(fp)
                    assert sz == vol["sizeBytes"] and sha == vol["sha256"], f"Checksum mismatch on {fp}"
                    vol_sum += sz
                total_bytes += vol_sum

    manifest["totalAssetBytes"] = total_bytes
    with open(MANIFEST_PATH, "w", encoding="utf-8") as f:
        json.dump(manifest, f, ensure_ascii=False, indent=2)
        f.write("\n")

    print(f"Updated religious_manifest.json: totalAssetBytes={total_bytes}")


def main():
    gita_meta = build_gita_hi()
    dhp_meta = build_dhammapada_hi()
    update_manifest(gita_meta, dhp_meta)


if __name__ == "__main__":
    main()
