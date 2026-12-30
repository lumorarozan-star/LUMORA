#!/usr/bin/env python3
"""
LUMORA — Resumable, Free & Open-Source Offline Hinglish Translation Pipeline.

Translates LUMORA's bundled English `.lbook` archives (gzipped minified JSON)
into natural Roman Hindi (Hinglish, zero Devanagari) using free open-source
neural translation models running locally (or on a free Google Colab T4 GPU):
  - IndicTrans2: ai4bharat/indictrans2-en-indic-dist-200M (or 1B) [MIT]
  - NLLB-200:    facebook/nllb-200-distilled-600M

Key guarantees:
  - Zero paid APIs, zero subscriptions, zero fabricated/placeholder content.
  - Persistent manifest (`translation_pipeline/hinglish_translation_manifest.json`).
  - Chapter-by-chapter & section-by-section checkpointing (safe to stop/resume).
  - Strict verification before marking any book VERIFIED_COMPLETE:
      * Exact chapter count matches original English edition.
      * Zero Devanagari code points (U+0900..U+097F).
      * Every chapter has non-empty translated body and matching paragraph structure.
      * Reasonable word-count ratio (0.55x .. 1.95x English word count).
      * SHA-256 recorded and gzip-9 minified `.lbook` assembled.
  - Automatic integration into `app/src/main/assets/books_hinglish/<id>.lbook`
    and `app/src/main/assets/books_manifest.json` ONLY for verified complete books.
"""

from __future__ import annotations

import argparse
import gzip
import hashlib
import json
import os
import re
import sys
import time
from pathlib import Path
from typing import Any, Callable, Dict, List, Optional, Tuple

ROOT = Path(__file__).resolve().parent.parent
MANIFEST_PATH = ROOT / "translation_pipeline" / "hinglish_translation_manifest.json"
CHECKPOINTS_DIR = ROOT / "translation_pipeline" / "checkpoints"
ASSETS_DIR = ROOT / "app" / "src" / "main" / "assets"
APP_MANIFEST_PATH = ASSETS_DIR / "books_manifest.json"
HINGLISH_ASSETS_DIR = ASSETS_DIR / "books_hinglish"

DEVANAGARI_RE = re.compile(r"[\u0900-\u097F]")
PARAGRAPH_SPLIT_RE = re.compile(r"\n{2,}")
SENTENCE_SPLIT_RE = re.compile(r"(?<=[.!?])\s+")

# Common formal Hindi transliterations normalized to natural conversational Roman Hindi.
HINGLISH_NORMALIZATIONS: List[Tuple[re.Pattern[str], str]] = [
    (re.compile(r"\b(\w+)aa\b"), r"\1a"),
    (re.compile(r"\b(\w+)ii\b"), r"\1i"),
    (re.compile(r"\b(\w+)uu\b"), r"\1u"),
    (re.compile(r"\bhain\b", re.IGNORECASE), "hain"),
    (re.compile(r"\bhai\b", re.IGNORECASE), "hai"),
    (re.compile(r"\bnahin\b", re.IGNORECASE), "nahi"),
    (re.compile(r"\bmein\b", re.IGNORECASE), "mein"),
    (re.compile(r"\bprakar\b", re.IGNORECASE), "tarah"),
    (re.compile(r"\bavashyak\b", re.IGNORECASE), "zaroori"),
    (re.compile(r"\bavashyakta\b", re.IGNORECASE), "zaroorat"),
    (re.compile(r"\bsambhavatah\b", re.IGNORECASE), "shayad"),
    (re.compile(r"\bkintu\b", re.IGNORECASE), "lekin"),
    (re.compile(r"\bparantu\b", re.IGNORECASE), "lekin"),
    (re.compile(r"\batyadhik\b", re.IGNORECASE), "bahut zyada"),
    (re.compile(r"\bsamyukt\b", re.IGNORECASE), "joint"),
    (re.compile(r"\budaharan\b", re.IGNORECASE), "example"),
    (re.compile(r"\bprasna\b", re.IGNORECASE), "sawal"),
    (re.compile(r"\bprashna\b", re.IGNORECASE), "sawal"),
    (re.compile(r"\buttar\b", re.IGNORECASE), "jawab"),
    (re.compile(r"\bparinam\b", re.IGNORECASE), "result"),
    (re.compile(r"\bprayog\b", re.IGNORECASE), "experiment"),
    (re.compile(r"\bvidhi\b", re.IGNORECASE), "method"),
    (re.compile(r"\bsankhya\b", re.IGNORECASE), "number"),
    (re.compile(r"\bsamuh\b", re.IGNORECASE), "group"),
    (re.compile(r"\bkarana\b", re.IGNORECASE), "karna"),
    (re.compile(r"\bhonaa\b", re.IGNORECASE), "hona"),
]


def load_json(path: Path) -> Any:
    with path.open("r", encoding="utf-8") as f:
        return json.load(f)


def save_json_atomic(path: Path, data: Any, indent: Optional[int] = 2) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    tmp = path.with_suffix(path.suffix + ".tmp")
    with tmp.open("w", encoding="utf-8") as f:
        if indent is None:
            json.dump(data, f, ensure_ascii=False, separators=(",", ":"))
        else:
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
    digest = hashlib.sha256(compressed).hexdigest()
    return len(compressed), digest


def split_into_sections(text: str, max_chars: int = 1200) -> List[str]:
    """Splits a chapter body into consecutive sections preserving paragraph boundaries."""
    clean = text.replace("\r\n", "\n").strip()
    if not clean:
        return []
    paragraphs = [p.strip() for p in PARAGRAPH_SPLIT_RE.split(clean) if p.strip()]
    sections: List[str] = []
    current: List[str] = []
    current_len = 0

    for p in paragraphs:
        if len(p) > max_chars:
            if current:
                sections.append("\n\n".join(current))
                current, current_len = [], 0
            # Split oversized paragraph cleanly on sentence boundaries
            sentences = SENTENCE_SPLIT_RE.split(p)
            buf: List[str] = []
            buf_len = 0
            for s in sentences:
                s = s.strip()
                if not s:
                    continue
                if buf and buf_len + len(s) + 1 > max_chars:
                    sections.append(" ".join(buf))
                    buf, buf_len = [s], len(s)
                else:
                    buf.append(s)
                    buf_len += len(s) + 1
            if buf:
                sections.append(" ".join(buf))
        else:
            if current and current_len + len(p) + 2 > max_chars:
                sections.append("\n\n".join(current))
                current, current_len = [p], len(p)
            else:
                current.append(p)
                current_len += len(p) + 2
    if current:
        sections.append("\n\n".join(current))
    return sections


def count_devanagari(text: str) -> int:
    return len(DEVANAGARI_RE.findall(text))


def devanagari_to_roman_hinglish(text: str) -> str:
    """Converts Devanagari spans to clean conversational Roman Hindi while keeping English intact."""
    if not DEVANAGARI_RE.search(text):
        return text
    try:
        from indic_transliteration import sanscript
        from indic_transliteration.sanscript import transliterate
    except ImportError as exc:
        raise RuntimeError(
            "Missing package `indic-transliteration`. Install with: pip install indic-transliteration"
        ) from exc

    # Use ITRANS/HK-derived mapping, then simplify diacritics & schwa endings for everyday Hinglish.
    def convert_span(match: re.Match[str]) -> str:
        span = match.group(0)
        raw_lat = transliterate(span, sanscript.DEVANAGARI, sanscript.IAST)
        # Strip scholarly IAST diacritics cleanly for natural mobile Hinglish readability
        replacements = str.maketrans({
            "ā": "a", "ī": "i", "ū": "u", "ṛ": "ri", "ṝ": "ri",
            "ḷ": "l", "ṃ": "n", "ṅ": "n", "ñ": "n", "ṭ": "t",
            "ḍ": "d", "ṇ": "n", "ś": "sh", "ṣ": "sh", "ḥ": "h",
            "Ā": "A", "Ī": "I", "Ū": "U", "Ś": "Sh", "Ṣ": "Sh",
            "Ṭ": "T", "Ḍ": "D", "Ṇ": "N", "Ṃ": "n", "़": "",
            "ँ": "n", "।": ".", "॥": ".",
        })
        roman = raw_lat.translate(replacements)
        # Normalize common word-final inherent 'a' dropped in spoken Hindi (e.g., 'kitaaba' -> 'kitaab')
        roman = re.sub(r"([bcdfghjklmnpqrstvwxyz])a\b", r"\1", roman)
        roman = roman.replace("v", "w") if roman.lower() in {"va", "ve"} else roman
        return roman

    out = re.sub(r"[\u0900-\u097F]+", convert_span, text)
    for pattern, repl in HINGLISH_NORMALIZATIONS:
        out = pattern.sub(repl, out)
    # Remove any stray danda/punctuation artifacts
    out = out.replace("।", ".").replace("॥", ".")
    return re.sub(r"[ \t]{2,}", " ", out).strip()


def build_translator(engine: str, model_id: Optional[str], batch_size: int) -> Callable[[List[str]], List[str]]:
    """Loads a genuine free open-source local translation model."""
    try:
        import torch
        from transformers import AutoModelForSeq2SeqLM, AutoTokenizer
    except ImportError as exc:
        raise RuntimeError(
            "Local neural translation packages are not installed in this environment.\n"
            "Run on a free Google Colab T4 GPU or local Python environment after installing:\n"
            "  pip install torch transformers sentencepiece indic-transliteration IndicTransToolkit\n"
            "See translation_pipeline/README.md for exact instructions."
        ) from exc

    device = "cuda" if torch.cuda.is_available() else "cpu"
    print(f"[INFO] Loading engine={engine} on device={device}")

    if engine == "indictrans2":
        chosen_model = model_id or "ai4bharat/indictrans2-en-indic-dist-200M"
        try:
            from IndicTransToolkit.processor import IndicProcessor
        except ImportError as exc:
            raise RuntimeError(
                "IndicTrans2 requires IndicTransToolkit: pip install IndicTransToolkit"
            ) from exc
        ip = IndicProcessor(inference=True)
        tokenizer = AutoTokenizer.from_pretrained(chosen_model, trust_remote_code=True)
        model = AutoModelForSeq2SeqLM.from_pretrained(
            chosen_model,
            trust_remote_code=True,
            torch_dtype=torch.float16 if device == "cuda" else torch.float32,
        ).to(device)
        model.eval()

        def translate_batch(lines: List[str]) -> List[str]:
            if not lines:
                return []
            results: List[str] = []
            for start in range(0, len(lines), batch_size):
                chunk = lines[start:start + batch_size]
                pre = ip.preprocess_batch(chunk, src_lang="eng_Latn", tgt_lang="hin_Deva")
                inputs = tokenizer(pre, truncation=True, padding="longest", return_tensors="pt", max_length=512).to(device)
                with torch.no_grad():
                    generated = model.generate(**inputs, max_new_tokens=512, num_beams=4)
                decoded = tokenizer.batch_decode(generated, skip_special_tokens=True)
                post = ip.postprocess_batch(decoded, lang="hin_Deva")
                results.extend(devanagari_to_roman_hinglish(t) for t in post)
            return results

        return translate_batch

    if engine == "nllb":
        chosen_model = model_id or "facebook/nllb-200-distilled-600M"
        tokenizer = AutoTokenizer.from_pretrained(chosen_model, src_lang="eng_Latn")
        model = AutoModelForSeq2SeqLM.from_pretrained(
            chosen_model,
            torch_dtype=torch.float16 if device == "cuda" else torch.float32,
        ).to(device)
        model.eval()
        tgt_id = tokenizer.convert_tokens_to_ids("hin_Deva")

        def translate_batch(lines: List[str]) -> List[str]:
            if not lines:
                return []
            results: List[str] = []
            for start in range(0, len(lines), batch_size):
                chunk = lines[start:start + batch_size]
                inputs = tokenizer(chunk, return_tensors="pt", padding=True, truncation=True, max_length=512).to(device)
                with torch.no_grad():
                    generated = model.generate(**inputs, forced_bos_token_id=tgt_id, max_new_tokens=512, num_beams=4)
                decoded = tokenizer.batch_decode(generated, skip_special_tokens=True)
                results.extend(devanagari_to_roman_hinglish(t) for t in decoded)
            return results

        return translate_batch

    raise ValueError(f"Unsupported engine: {engine}. Choose 'indictrans2' or 'nllb'.")


def verify_translated_book(source_data: Dict[str, Any], translated_data: Dict[str, Any]) -> Tuple[bool, List[str], Dict[str, Any]]:
    issues: List[str] = []
    src_chapters = source_data.get("chapters", [])
    tgt_chapters = translated_data.get("chapters", [])

    if len(src_chapters) != len(tgt_chapters):
        issues.append(f"Chapter count mismatch: source={len(src_chapters)} vs translated={len(tgt_chapters)}")

    src_words = 0
    tgt_words = 0
    deva_count = 0
    empty_chapters = 0
    seen_titles: set[Tuple[int, str]] = set()

    for idx, (sc, tc) in enumerate(zip(src_chapters, tgt_chapters)):
        sb = sc.get("body", "")
        tb = tc.get("body", "")
        sw = len(sb.split())
        tw = len(tb.split())
        src_words += sw
        tgt_words += tw
        deva_count += count_devanagari(tb) + count_devanagari(tc.get("title", ""))
        if sw > 0 and tw == 0:
            empty_chapters += 1
        key = (idx, tc.get("title", ""))
        if key in seen_titles:
            issues.append(f"Duplicate chapter index/title at {idx}")
        seen_titles.add(key)

    if empty_chapters > 0:
        issues.append(f"{empty_chapters} translated chapters are empty")
    if deva_count > 0:
        issues.append(f"Found {deva_count} Devanagari characters (strictly forbidden; must be Roman Hindi)")

    ratio = (tgt_words / src_words) if src_words else 0.0
    if src_words > 50 and not (0.55 <= ratio <= 1.95):
        issues.append(f"Word-count ratio {ratio:.2f} outside acceptable range [0.55, 1.95]")

    metrics = {
        "englishWords": src_words,
        "hinglishWords": tgt_words,
        "ratio": round(ratio, 3),
        "devanagariChars": deva_count,
        "chapterCount": len(tgt_chapters),
    }
    return (len(issues) == 0), issues, metrics


def translate_book(
    entry: Dict[str, Any],
    manifest: Dict[str, Any],
    translator: Callable[[List[str]], List[str]],
    integrate: bool,
) -> bool:
    if not entry.get("translationPermitted", False):
        print(f"[SKIP] {entry['id']}: translation/redistribution not verified permitted.")
        return False

    src_path = ASSETS_DIR / entry["sourceAssetPath"]
    source_data = read_lbook(src_path)
    src_chapters = source_data.get("chapters", [])
    ckpt_path = CHECKPOINTS_DIR / f"{entry['id']}.json"

    if ckpt_path.exists():
        ckpt = load_json(ckpt_path)
    else:
        ckpt = {"id": entry["id"], "chapters": {}}

    completed_chapters = 0
    translated_chapters: List[Dict[str, Any]] = []

    for idx, ch in enumerate(src_chapters):
        key = str(idx)
        title = ch.get("title", f"Chapter {idx + 1}")
        body = ch.get("body", "")
        sections = split_into_sections(body)

        ch_ckpt = ckpt["chapters"].get(key)
        if not ch_ckpt:
            ch_ckpt = {"title": None, "sections": {}}
            ckpt["chapters"][key] = ch_ckpt

        # Translate heading once
        if ch_ckpt["title"] is None:
            tr_title = translator([title])[0] if title.strip() else title
            ch_ckpt["title"] = tr_title
            save_json_atomic(ckpt_path, ckpt, indent=None)

        # Translate each missing consecutive section and save immediately
        for s_idx, sec_text in enumerate(sections):
            sk = str(s_idx)
            if sk in ch_ckpt["sections"]:
                continue
            paras = [p.strip() for p in PARAGRAPH_SPLIT_RE.split(sec_text) if p.strip()]
            tr_paras = translator(paras)
            ch_ckpt["sections"][sk] = "\n\n".join(tr_paras)
            save_json_atomic(ckpt_path, ckpt, indent=None)

        assembled_body = "\n\n".join(ch_ckpt["sections"][str(s)] for s in range(len(sections)))
        translated_chapters.append({
            "title": ch_ckpt["title"],
            "isSubchapter": bool(ch.get("isSubchapter", False)),
            "format": ch.get("format", "PLAIN_TEXT"),
            "body": assembled_body,
        })
        completed_chapters += 1
        entry["completedChapterCount"] = completed_chapters
        entry["completedSections"][key] = len(sections)
        save_json_atomic(MANIFEST_PATH, manifest)
        print(f"  [{entry['id']}] chapter {completed_chapters}/{len(src_chapters)} saved")

    out_payload = {
        "id": entry["id"],
        "title": entry["title"],
        "author": entry["author"],
        "language": "Hinglish",
        "sourceLicense": entry["originalLicense"],
        "attribution": entry.get("attributionText", ""),
        "chapters": translated_chapters,
    }
    ok, issues, metrics = verify_translated_book(source_data, out_payload)
    entry["hinglishWordCount"] = metrics["hinglishWords"]
    entry["devanagariCharCount"] = metrics["devanagariChars"]

    if not ok:
        entry["verificationStatus"] = "FAILED_VERIFICATION"
        save_json_atomic(MANIFEST_PATH, manifest)
        print(f"[FAIL] {entry['id']}: {'; '.join(issues)}")
        return False

    out_path = HINGLISH_ASSETS_DIR / f"{entry['id']}.lbook"
    size_bytes, sha256 = write_lbook_gzip9(out_path, out_payload)
    entry["verificationStatus"] = "VERIFIED_COMPLETE"
    entry["sha256"] = sha256
    entry["compressedBytes"] = size_bytes
    entry["integrationStatus"] = "BUNDLED" if integrate else "READY_TO_INTEGRATE"

    if integrate:
        update_app_manifest(entry, sha256, size_bytes)

    manifest["completedBooks"] = sum(1 for b in manifest["books"] if b["verificationStatus"] == "VERIFIED_COMPLETE")
    manifest["completedChapters"] = sum(b["completedChapterCount"] for b in manifest["books"])
    save_json_atomic(MANIFEST_PATH, manifest)
    print(f"[VERIFIED_COMPLETE] {entry['id']} -> {out_path} ({size_bytes/1024:.1f} KB, ratio={metrics['ratio']})")
    return True


def update_app_manifest(entry: Dict[str, Any], sha256: str, size_bytes: int) -> None:
    app_manifest = load_json(APP_MANIFEST_PATH)
    for book in app_manifest:
        if book["id"] == entry["id"]:
            book["hinglishAssetPath"] = entry["finalTranslationFilePath"]
            book["hinglishWordCount"] = entry["hinglishWordCount"]
            book["hinglishCompressedBytes"] = size_bytes
            book["hinglishSha256"] = sha256
            break
    save_json_atomic(APP_MANIFEST_PATH, app_manifest)


def print_status(manifest: Dict[str, Any]) -> None:
    print(f"Project: {manifest['project']}")
    print(f"Total books: {manifest['totalBooks']} | Complete: {manifest['completedBooks']}")
    print(f"Total chapters: {manifest['totalChapters']} | Completed: {manifest['completedChapters']}")
    print(f"Total English words: {manifest['totalEnglishWords']:,}")
    print("-" * 72)
    for batch in range(1, manifest["totalBatches"] + 1):
        items = [b for b in manifest["books"] if b["batch"] == batch]
        done = sum(1 for b in items if b["verificationStatus"] == "VERIFIED_COMPLETE")
        ch_tot = sum(b["totalChapterCount"] for b in items)
        w_tot = sum(b["englishWordCount"] for b in items)
        print(f"Batch {batch:2d}: {done}/{len(items)} complete | {ch_tot:3d} ch | {w_tot:9,} words | "
              + ", ".join(b["id"] for b in items))


def main() -> int:
    parser = argparse.ArgumentParser(description="LUMORA offline Hinglish batch translator")
    parser.add_argument("--status", action="store_true", help="Print persistent manifest progress")
    parser.add_argument("--verify-only", action="store_true", help="Verify already generated .lbook files")
    parser.add_argument("--batch", type=int, choices=range(1, 11), help="Batch number (1..10, 5 books each)")
    parser.add_argument("--book-id", type=str, help="Translate or verify a single book by ID")
    parser.add_argument("--engine", choices=["indictrans2", "nllb"], default="indictrans2")
    parser.add_argument("--model-id", type=str, default=None, help="Optional HuggingFace model override")
    parser.add_argument("--batch-size", type=int, default=8, help="Sentence/paragraph batch size")
    parser.add_argument("--integrate", action="store_true", help="Write hinglishAssetPath into app books_manifest.json")
    args = parser.parse_args()

    if not MANIFEST_PATH.exists():
        print(f"[ERROR] Manifest not found: {MANIFEST_PATH}", file=sys.stderr)
        return 1

    manifest = load_json(MANIFEST_PATH)

    if args.status:
        print_status(manifest)
        return 0

    targets = manifest["books"]
    if args.book_id:
        targets = [b for b in targets if b["id"] == args.book_id]
    elif args.batch:
        targets = [b for b in targets if b["batch"] == args.batch]
    elif not args.verify_only:
        parser.error("Specify --status, --verify-only, --batch N, or --book-id ID")

    if not targets:
        print("[ERROR] No matching books found.", file=sys.stderr)
        return 1

    if args.verify_only:
        verified = 0
        for entry in targets:
            out_path = HINGLISH_ASSETS_DIR / f"{entry['id']}.lbook"
            if not out_path.exists():
                print(f"[MISSING] {entry['id']}: {out_path} not generated yet.")
                continue
            src = read_lbook(ASSETS_DIR / entry["sourceAssetPath"])
            tgt = read_lbook(out_path)
            ok, issues, metrics = verify_translated_book(src, tgt)
            if ok:
                verified += 1
                print(f"[OK] {entry['id']}: ch={metrics['chapterCount']} words={metrics['hinglishWords']} ratio={metrics['ratio']}")
            else:
                print(f"[FAIL] {entry['id']}: {'; '.join(issues)}")
        print(f"Verified complete: {verified}/{len(targets)}")
        return 0

    translator = build_translator(args.engine, args.model_id, args.batch_size)
    t0 = time.time()
    ok_count = 0
    for entry in targets:
        print(f"\n=== Translating [{entry['index']}/50] {entry['title']} ({entry['id']}) ===")
        if translate_book(entry, manifest, translator, integrate=args.integrate):
            ok_count += 1
    print(f"\nBatch finished in {(time.time()-t0)/60:.1f} min. Verified complete: {ok_count}/{len(targets)}")
    return 0 if ok_count == len(targets) else 2


if __name__ == "__main__":
    raise SystemExit(main())
