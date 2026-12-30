#!/usr/bin/env python3
"""
Reusable verifier and .lbook packager for LUMORA Hinglish batch translations.
Reads translation_pipeline/work_batch/<book_id>/segs/*.txt and <book_id>_part*.json.
Strictly verifies 100% coverage, zero duplicates, exact paragraph parity,
word-count ratio [0.85, 1.35], zero Devanagari, and zero disallowed non-ASCII chars.
Only writes app/src/main/assets/books_hinglish/<book_id>.lbook and updates manifests
when --integrate is passed AND every single check passes.
"""

from __future__ import annotations

import argparse
import glob
import gzip
import hashlib
import json
import os
import re
import sys
from pathlib import Path
from typing import Any, Dict, List, Tuple

ROOT = Path(__file__).resolve().parent.parent
MANIFEST_PATH = ROOT / "translation_pipeline" / "hinglish_translation_manifest.json"
ASSETS_DIR = ROOT / "app" / "src" / "main" / "assets"
APP_MANIFEST_PATH = ASSETS_DIR / "books_manifest.json"
HINGLISH_DIR = ASSETS_DIR / "books_hinglish"
WORK_BATCH_DIR = ROOT / "translation_pipeline" / "work_batch"

DEV_RE = re.compile(r"[\u0900-\u097F]")
BAD_RE = re.compile(r"[^\x00-\x7F\u2013\u2014\u2018\u2019\u201C\u201D\u2026]")
STRAY_PATS = [
    "\u2014 wait \u2014", "Wait\u2014", "Wait \u2014",
    "Note:", "TODO", "FIXME", "XXX", "TBD", "[NOTE",
]
PARA_SPLIT_RE = re.compile(r"\n{2,}")


def load_json(path: Path) -> Any:
    with path.open("r", encoding="utf-8") as f:
        return json.load(f)


def save_json_atomic(path: Path, data: Any, indent: int = 2) -> None:
    tmp = path.with_suffix(path.suffix + ".tmp")
    with tmp.open("w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=indent)
    os.replace(tmp, path)


def read_lbook(path: Path) -> Dict[str, Any]:
    raw = path.read_bytes()
    if raw[:2] == b"\x1f\x8b":
        raw = gzip.decompress(raw)
    return json.loads(raw.decode("utf-8"))


def write_lbook_gzip9(path: Path, payload: Dict[str, Any]) -> Tuple[int, str]:
    path.parent.mkdir(parents=True, exist_ok=True)
    minified = json.dumps(payload, ensure_ascii=False, separators=(",", ":")).encode("utf-8")
    compressed = gzip.compress(minified, compresslevel=9, mtime=0)
    tmp = path.with_suffix(path.suffix + ".tmp")
    tmp.write_bytes(compressed)
    os.replace(tmp, path)
    return len(compressed), hashlib.sha256(compressed).hexdigest()


def verify_and_collect(book_id: str) -> Tuple[bool, Dict[Tuple[int, int], str], Dict[str, Any], List[str]]:
    bdir = WORK_BATCH_DIR / book_id
    seg_dir = bdir / "segs"
    seg_files = sorted(glob.glob(str(seg_dir / "ch*_s*.txt")))
    expected: Dict[Tuple[int, int], Path] = {}
    for sf in seg_files:
        m = re.search(r"ch(\d+)_s(\d+)\.txt$", sf)
        if m:
            expected[(int(m.group(1)), int(m.group(2)))] = Path(sf)

    part_files = sorted(glob.glob(str(bdir / f"{book_id}_part*.json")))
    seen: Dict[Tuple[int, int], str] = {}
    texts: Dict[Tuple[int, int], str] = {}
    issues: List[str] = []
    tot_en_w = tot_hi_w = tot_en_p = tot_hi_p = 0

    for pf in part_files:
        pname = os.path.basename(pf)
        data = load_json(Path(pf))
        for item in data:
            key = (int(item["idx"]), int(item["seg"]))
            body = item["body"]
            if key in seen:
                issues.append(f"DUPLICATE {key} in {pname} (already in {seen[key]})")
            seen[key] = pname
            texts[key] = body
            if key not in expected:
                issues.append(f"EXTRA {key} in {pname}")
                continue
            en = expected[key].read_text(encoding="utf-8").strip()
            en_p = len([x for x in PARA_SPLIT_RE.split(en) if x.strip()])
            hi_p = len([x for x in PARA_SPLIT_RE.split(body) if x.strip()])
            en_w = len(en.split())
            hi_w = len(body.split())
            tot_en_w += en_w
            tot_hi_w += hi_w
            tot_en_p += en_p
            tot_hi_p += hi_p
            r = (hi_w / en_w) if en_w else 0.0
            dev = DEV_RE.findall(body)
            bad = BAD_RE.findall(body)
            strays = [sp for sp in STRAY_PATS if sp in body]
            if (en_p != hi_p) or not (0.85 <= r <= 1.35) or dev or bad or strays:
                issues.append(
                    f"{pname} {key}: EN={en_w} HI={hi_w} r={r:.3f} p={hi_p}/{en_p} "
                    f"dev={dev} bad={bad} strays={strays}"
                )

    missing = sorted(k for k in expected if k not in seen)
    ratio = (tot_hi_w / tot_en_w) if tot_en_w else 0.0
    stats = {
        "bookId": book_id,
        "partFiles": len(part_files),
        "doneSegs": len(seen),
        "totalSegs": len(expected),
        "missing": missing,
        "enWords": tot_en_w,
        "hiWords": tot_hi_w,
        "enParas": tot_en_p,
        "hiParas": tot_hi_p,
        "ratio": round(ratio, 3),
    }
    ok = (not issues) and (not missing) and (len(expected) > 0)
    return ok, texts, stats, issues


def integrate_book(book_id: str, texts: Dict[Tuple[int, int], str], stats: Dict[str, Any]) -> None:
    src = read_lbook(ASSETS_DIR / "books" / f"{book_id}.lbook")
    src_chapters = src["chapters"]
    out_chapters: List[Dict[str, Any]] = []
    completed_sections: Dict[str, int] = {}

    for idx, ch in enumerate(src_chapters):
        keys = sorted(k for k in texts if k[0] == idx)
        body = "\n\n".join(texts[k].strip() for k in keys)
        completed_sections[str(idx)] = len(keys)
        out_chapters.append({
            "title": ch.get("title", f"Chapter {idx + 1}"),
            "isSubchapter": bool(ch.get("isSubchapter", False)),
            "format": ch.get("format", "PLAIN_TEXT"),
            "body": body,
        })

    base_attr = src.get("attributionText", "").rstrip()
    if base_attr and not base_attr.endswith("."):
        base_attr += "."
    full_attr = (
        f"{base_attr} Complete Roman Hindi (Hinglish) translation bundled for LUMORA; "
        f"original text preserved unchanged."
    ).strip()

    payload = {
        "id": src["id"],
        "title": src["title"],
        "author": src["author"],
        "language": "Hinglish",
        "licenseName": src.get("licenseName", "Public Domain (US)"),
        "attributionText": full_attr,
        "sourceUrl": src.get("sourceUrl", ""),
        "chapters": out_chapters,
    }

    out_path = HINGLISH_DIR / f"{book_id}.lbook"
    size_bytes, sha256 = write_lbook_gzip9(out_path, payload)

    # Update app books_manifest.json
    app_manifest = load_json(APP_MANIFEST_PATH)
    for book in app_manifest:
        if book["id"] == book_id:
            book["hinglishAssetPath"] = f"books_hinglish/{book_id}.lbook"
            book["hinglishWordCount"] = stats["hiWords"]
            book["hinglishCompressedBytes"] = size_bytes
            book["hinglishSha256"] = sha256
            break
    save_json_atomic(APP_MANIFEST_PATH, app_manifest)

    # Update translation_pipeline/hinglish_translation_manifest.json
    t_manifest = load_json(MANIFEST_PATH)
    for b in t_manifest["books"]:
        if b["id"] == book_id:
            b["completedChapterCount"] = len(out_chapters)
            b["completedSections"] = completed_sections
            b["hinglishWordCount"] = stats["hiWords"]
            b["devanagariCharCount"] = 0
            b["verificationStatus"] = "VERIFIED_COMPLETE"
            b["finalTranslationFilePath"] = f"app/src/main/assets/books_hinglish/{book_id}.lbook"
            b["integrationStatus"] = "BUNDLED"
            b["sha256"] = sha256
            b["compressedBytes"] = size_bytes
            break
    t_manifest["completedBooks"] = sum(
        1 for b in t_manifest["books"] if b["verificationStatus"] == "VERIFIED_COMPLETE"
    )
    t_manifest["completedChapters"] = sum(
        b["completedChapterCount"] for b in t_manifest["books"]
    )
    save_json_atomic(MANIFEST_PATH, t_manifest)
    print(f"[INTEGRATED] {book_id} -> {out_path} ({size_bytes:,} bytes, sha256={sha256})")


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("book_id")
    ap.add_argument("--integrate", action="store_true")
    args = ap.parse_args()

    ok, texts, stats, issues = verify_and_collect(args.book_id)
    print(
        f"[{args.book_id}] parts={stats['partFiles']} segs={stats['doneSegs']}/{stats['totalSegs']} "
        f"missing={len(stats['missing'])} paras={stats['hiParas']}/{stats['enParas']} "
        f"words={stats['hiWords']:,}/{stats['enWords']:,} ratio={stats['ratio']}"
    )
    if issues:
        print(f"ISSUES ({len(issues)}):")
        for msg in issues[:20]:
            print(" ", msg)
    if args.integrate:
        if not ok:
            print("[REFUSED] Cannot integrate until 100% clean with zero missing segments.", file=sys.stderr)
            return 2
        integrate_book(args.book_id, texts, stats)
    return 0 if ok else 1


if __name__ == "__main__":
    raise SystemExit(main())
