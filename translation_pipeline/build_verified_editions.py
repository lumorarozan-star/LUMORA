#!/usr/bin/env python3
"""
Builds verified, globally Public Domain / CC0 English editions for:
  1. Bhagavad Gita (English) — Annie Wood Besant (4th ed., 1922; Wikisource proofread)
     -> app/src/main/assets/religious/gita_en.lbook (18 discourses, 700 verses)
  2. Dhammapada (English) — Bhikkhu Sujato, "Sayings of the Dhamma" (SuttaCentral bilara-data, CC0 1.0)
     -> app/src/main/assets/religious/dhammapada_en.lbook (26 vaggas, 423 verses)

Does NOT modify any existing .lbook files.
"""

import gzip
import hashlib
import html as html_lib
import json
import os
import re
import urllib.parse
import urllib.request
from html.parser import HTMLParser

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
OUT_DIR = os.path.join(ROOT, "app", "src", "main", "assets", "religious")
CACHE_DIR = os.path.join(ROOT, "translation_pipeline", "religious_sources_cache")
os.makedirs(OUT_DIR, exist_ok=True)
os.makedirs(CACHE_DIR, exist_ok=True)

import time
HEADERS = {"User-Agent": "LUMORA-ScriptureBuilder/1.0 (offline public-domain reader; https://example.org)"}

def fetch_cached(url: str, cache_name: str) -> str:
    path = os.path.join(CACHE_DIR, cache_name)
    if os.path.exists(path) and os.path.getsize(path) > 0:
        with open(path, "r", encoding="utf-8") as f:
            return f.read()
    for attempt in range(5):
        time.sleep(0.8 + attempt * 1.5)
        try:
            req = urllib.request.Request(url, headers=HEADERS)
            with urllib.request.urlopen(req, timeout=30) as resp:
                data = resp.read().decode("utf-8")
            with open(path, "w", encoding="utf-8") as f:
                f.write(data)
            return data
        except urllib.error.HTTPError as e:
            if e.code in (429, 503) and attempt < 4:
                wait = int(e.headers.get("Retry-After", 3)) + attempt * 2
                time.sleep(min(wait, 15))
                continue
            raise

# Standard Sanskrit & English titles matching gita_sa.lbook order (1..18)
GITA_CHAPTER_TITLES = [
    ("1", "Arjuna Vishada Yoga", "The Yoga of Arjuna's Dejection"),
    ("2", "Sankhya Yoga", "The Yoga of Knowledge"),
    ("3", "Karma Yoga", "The Yoga of Action"),
    ("4", "Jnana Karma Sanyasa Yoga", "The Yoga of Wisdom"),
    ("5", "Karma Sanyasa Yoga", "The Yoga of Renunciation of Action"),
    ("6", "Dhyana Yoga", "The Yoga of Self-Subdual"),
    ("7", "Jnana Vijnana Yoga", "The Yoga of Wisdom and Realization"),
    ("8", "Aksara Brahma Yoga", "The Yoga of the Indestructible Supreme"),
    ("9", "Raja Vidya Raja Guhya Yoga", "The Yoga of Kingly Science and Secret"),
    ("10", "Vibhuti Yoga", "The Yoga of Divine Glories"),
    ("11", "Vishvarupa Darshana Yoga", "The Yoga of the Universal Form"),
    ("12", "Bhakti Yoga", "The Yoga of Devotion"),
    ("13", "Kshetra Kshetrajna Vibhaga Yoga", "The Yoga of the Field and its Knower"),
    ("14", "Gunatraya Vibhaga Yoga", "The Yoga of the Three Gunas"),
    ("15", "Purushottama Yoga", "The Yoga of the Supreme Person"),
    ("16", "Daivasura Sampad Vibhaga Yoga", "The Yoga of Divine and Demoniac Natures"),
    ("17", "Shraddhatraya Vibhaga Yoga", "The Yoga of the Threefold Faith"),
    ("18", "Moksha Sanyasa Yoga", "The Yoga of Liberation by Renunciation"),
]

# Standard 18-chapter canonical verse counts in Bhagavad Gita (total = 700)
GITA_EXPECTED_COUNTS = [47, 72, 43, 42, 29, 47, 30, 28, 34, 42, 55, 20, 34, 27, 20, 24, 28, 78]

# Standard 26 vagga titles matching dhammapada_pi.lbook
DHP_VAGGAS = [
    ("dhp1-20", 1, 20, "1. Yamakavagga (The Pairs)"),
    ("dhp21-32", 21, 32, "2. Appamādavagga (Heedfulness)"),
    ("dhp33-43", 33, 43, "3. Cittavagga (The Mind)"),
    ("dhp44-59", 44, 59, "4. Pupphavagga (Flowers)"),
    ("dhp60-75", 60, 75, "5. Bālavagga (Fools)"),
    ("dhp76-89", 76, 89, "6. Paṇḍitavagga (The Wise)"),
    ("dhp90-99", 90, 99, "7. Arahantavagga (The Perfected)"),
    ("dhp100-115", 100, 115, "8. Sahassavagga (Thousands)"),
    ("dhp116-128", 116, 128, "9. Pāpavagga (Bad Deeds)"),
    ("dhp129-145", 129, 145, "10. Daṇḍavagga (The Rod)"),
    ("dhp146-156", 146, 156, "11. Jarāvagga (Old Age)"),
    ("dhp157-166", 157, 166, "12. Attavagga (The Self)"),
    ("dhp167-178", 167, 178, "13. Lokavagga (The World)"),
    ("dhp179-196", 179, 196, "14. Buddhavagga (The Buddha)"),
    ("dhp197-208", 197, 208, "15. Sukhavagga (Happiness)"),
    ("dhp209-220", 209, 220, "16. Piyavagga (What Is Dear)"),
    ("dhp221-234", 221, 234, "17. Kodhavagga (Anger)"),
    ("dhp235-255", 235, 255, "18. Malavagga (Impurities)"),
    ("dhp256-272", 256, 272, "19. Dhammaṭṭhavagga (The Principled)"),
    ("dhp273-289", 273, 289, "20. Maggavagga (The Path)"),
    ("dhp290-305", 290, 305, "21. Pakiṇṇakavagga (Miscellaneous)"),
    ("dhp306-319", 306, 319, "22. Nirayavagga (Hell)"),
    ("dhp320-333", 320, 333, "23. Nāgavagga (The Elephant)"),
    ("dhp334-359", 334, 359, "24. Taṇhāvagga (Craving)"),
    ("dhp360-382", 360, 382, "25. Bhikkhuvagga (Mendicants)"),
    ("dhp383-423", 383, 423, "26. Brāhmaṇavagga (Brahmins)"),
]



def save_lbook(out_path: str, payload: dict) -> tuple[int, str]:
    raw = json.dumps(payload, ensure_ascii=False, separators=(",", ":")).encode("utf-8")
    gz_bytes = gzip.compress(raw, compresslevel=9, mtime=0)
    with open(out_path, "wb") as f:
        f.write(gz_bytes)
    sha = hashlib.sha256(gz_bytes).hexdigest()
    return len(gz_bytes), sha


def strip_tags_clean(fragment: str) -> str:
    # Remove footnote superscript references like <sup id="cite_ref-..." ...>[1]</sup>
    fragment = re.sub(r"<sup\b[^>]*>.*?</sup>", "", fragment, flags=re.S | re.I)
    fragment = re.sub(r"<style\b[^>]*>.*?</style>", "", fragment, flags=re.S | re.I)
    fragment = re.sub(r"<span\s+class=\"pagenum\"[^>]*>.*?</span>", "", fragment, flags=re.S | re.I)
    fragment = re.sub(r"<span\s+class=\"ws-pagenum\"[^>]*>.*?</span>", "", fragment, flags=re.S | re.I)
    fragment = re.sub(r"<br\s*/?>", "\n", fragment, flags=re.I)
    fragment = re.sub(r"<[^>]+>", "", fragment)
    txt = html_lib.unescape(fragment)
    txt = txt.replace("\u00a0", " ").replace("\u200b", "").replace("\ufeff", "")
    # Collapse horizontal whitespace while keeping intentional newlines
    lines = [re.sub(r"[ \t]+", " ", ln).strip() for ln in txt.splitlines()]
    lines = [ln for ln in lines if ln]
    return "\n".join(lines).strip()


def extract_besant_english_from_html(page_html: str) -> str:
    """
    Besant (4th ed., 1922) Wikisource pages render two-column tables:
      col 1 = Devanagari Sanskrit, col 2 = English prose translation.
    Sometimes speaker lines or headings appear in col 2 (or across both).
    We extract strictly the English column (or non-Devanagari blocks).
    """
    # Cut off footnotes section at bottom
    for marker in ['<ol class="references">', '<div class="mw-references-wrap"', '<div class="reflist"']:
        idx = page_html.find(marker)
        if idx != -1:
            page_html = page_html[:idx]

    # Cut off Wikisource header boilerplate
    body_start = page_html.find('class="prp-pages-output"')
    if body_start != -1:
        page_html = page_html[body_start:]

    # Parse <td> cells and keep English cells (minimal Devanagari)
    # In this DjVu transclusion, let's check both table cells and standalone blocks
    td_matches = re.findall(r"<td\b[^>]*>(.*?)</td>", page_html, flags=re.S | re.I)
    english_chunks = []
    if len(td_matches) >= 4:
        for td in td_matches:
            txt = strip_tags_clean(td)
            if not txt:
                continue
            deva_count = len(re.findall(r"[\u0900-\u097F]", txt))
            latin_count = len(re.findall(r"[A-Za-z]", txt))
            if latin_count > 0 and deva_count == 0:
                english_chunks.append(txt)
    else:
        # Fallback: split by <p>
        for p in re.findall(r"<p\b[^>]*>(.*?)</p>", page_html, flags=re.S | re.I):
            txt = strip_tags_clean(p)
            if not txt:
                continue
            deva_count = len(re.findall(r"[\u0900-\u097F]", txt))
            latin_count = len(re.findall(r"[A-Za-z]", txt))
            if latin_count > 0 and deva_count == 0:
                english_chunks.append(txt)

    return "\n\n".join(english_chunks)


def normalize_besant_chapter(ch_num: int, raw_html: str) -> tuple[str, int]:
    """
    Returns (formatted_body, verse_count).
    Inspects raw text chunks to format cleanly as:
      Verse 2.47
      ...
    """
    # Strip references and Wikisource header
    for marker in ['<ol class="references">', '<div class="mw-references-wrap"', '<div class="reflist"']:
        idx = raw_html.find(marker)
        if idx != -1:
            raw_html = raw_html[:idx]
    body_start = raw_html.find('class="prp-pages-output"')
    if body_start != -1:
        raw_html = raw_html[body_start:]

    # Parse paragraph-level text blocks, stripping Devanagari verses
    # Besant Wikisource interleaves Sanskrit & English in <p> or <div> or <table>
    # Replace closing block tags with explicit markers
    cleaned_html = re.sub(r"<sup\b[^>]*>.*?</sup>", "", raw_html, flags=re.S | re.I)
    cleaned_html = re.sub(r"<style\b[^>]*>.*?</style>", "", cleaned_html, flags=re.S | re.I)
    cleaned_html = re.sub(r"<span\s+class=\"[^\"]*pagenum[^\"]*\"[^>]*>.*?</span>", "", cleaned_html, flags=re.S | re.I)
    cleaned_html = re.sub(r"<(p|div|tr|li|h[1-6])\b[^>]*>", "\n\n", cleaned_html, flags=re.I)
    cleaned_html = re.sub(r"</(p|div|tr|li|h[1-6])>", "\n\n", cleaned_html, flags=re.I)
    cleaned_html = re.sub(r"<br\s*/?>", "\n", cleaned_html, flags=re.I)
    cleaned_html = re.sub(r"<td\b[^>]*>", "\n\n", cleaned_html, flags=re.I)
    cleaned_html = re.sub(r"<[^>]+>", "", cleaned_html)
    text = html_lib.unescape(cleaned_html)
    text = text.replace("\u00a0", " ").replace("\u200b", "").replace("\ufeff", "")
    # Remove bracketed footnote remnants like [1], [23]
    text = re.sub(r"\[\d+\]", "", text)
    # Remove stray page artifacts
    text = re.sub(r"^\s*Layout\s*\d+\s*$", "", text, flags=re.M)

    # Filter out Devanagari lines & boilerplate lines
    kept_blocks = []
    for raw_block in re.split(r"\n{2,}", text):
        lines = []
        for ln in raw_block.splitlines():
            ln = re.sub(r"[ \t]+", " ", ln).strip()
            if not ln:
                continue
            deva = len(re.findall(r"[\u0900-\u097F]", ln))
            latin = len(re.findall(r"[A-Za-z]", ln))
            if deva > 0 and latin == 0:
                continue
            if deva > latin:
                continue
            # Remove residual Devanagari fragments if any
            if deva > 0:
                ln = re.sub(r"[\u0900-\u097F।॥०-९]+", "", ln).strip()
            if not ln or ln in ("←", "→", "Layout 2", "prp-pages-output\">"):
                continue
            if re.match(r"^(?:FIRST|SECOND|THIRD|FOURTH|FIFTH|SIXTH|SEVENTH|EIGHTH|NINTH|TENTH|ELEVENTH|TWELFTH|THIRTEENTH|FOURTEENTH|FIFTEENTH|SIXTEENTH|SEVENTEENTH|EIGHTEENTH)\s+DISCOURSE\.?$", ln, re.I):
                continue
            if re.match(r"^prp-pages-output", ln):
                continue
            if re.match(r"^THUS\s+IN\s+THE\s+UPANISHADS|^Thus\s+in\s+the\s+Upanishads", ln):
                kept_blocks.append(ln)
                continue
            lines.append(ln)
        if lines:
            joined = " ".join(lines)
            joined = re.sub(r"\s+", " ", joined).strip()
            # Filter out tiny numeric-only artifacts or leftover wikisource nav
            if joined in ("1922", "Annie Wood Besant") or re.match(r"^\d{1,3}$", joined):
                continue
            if "The Bhagavad-Gita (1922)" in joined or "Discourse " == joined[:10] and "→" in joined:
                continue
            kept_blocks.append(joined)

    # Combine into a single English stream and split cleanly by verse marker (N)
    # Track speaker lines like "Sanjaya said:", "Arjuna said:", "The Blessed Lord said:", etc.
    full = "\n".join(kept_blocks)
    # Fix OCR/wikisource spacing before closing paren or inside ( 1 )
    full = re.sub(r"\(\s*(\d+)\s*\)", r"(\1)", full)

    # Extract verses sequentially 1..expected
    verses = []
    pos = 0
    speaker_pending = ""
    # Also fix Wikisource typo where a single verse number is printed as (N+1) followed by (N+1)
    # e.g., Ch 10.31, Ch 11.8, Ch 17.19, Ch 18.14 — detect exact lookahead pattern
    markers = list(re.finditer(r"\((\d{1,2})(?:\)|(?=\s|$|[.,;:]|\[))", full))
    last_verse_num = 0
    start_idx = 0
    verse_map = {}

    i = 0
    while i < len(markers):
        m = markers[i]
        num = int(m.group(1))
        if num == last_verse_num + 1:
            chunk = full[start_idx:m.start()].strip()
            chunk = re.sub(r"\s+", " ", chunk).strip()
            verse_map[num] = chunk
            last_verse_num = num
            start_idx = m.end()
        elif num == last_verse_num + 2:
            # Check if a later marker is also num (typo for last+1) or num+1 (skipped/tooltip marker)
            nxt = int(markers[i + 1].group(1)) if i + 1 < len(markers) else -1
            if nxt == num:
                # Typo: printed (N+2) instead of (N+1)
                chunk = full[start_idx:m.start()].strip()
                chunk = re.sub(r"\s+", " ", chunk).strip()
                verse_map[last_verse_num + 1] = chunk
                last_verse_num += 1
                start_idx = m.end()
            elif nxt == num + 1:
                # Missing/hidden (N+1) tooltip marker: attach both cleanly so no text is lost
                chunk = full[start_idx:m.start()].strip()
                chunk = re.sub(r"\s+", " ", chunk).strip()
                verse_map[last_verse_num + 1] = chunk
                # Keep label continuous at num (note tooltip omitted in source OCR)
                last_verse_num = num
                start_idx = m.end()
        i += 1

    # Also catch any chapter where tooltip replaced (N+1) and left a gap of 1 sentence block
    # Note: remove any stray tooltip CSS fragments if any slipped through
    tail = full[start_idx:].strip()
    expected = GITA_EXPECTED_COUNTS[ch_num - 1]

    # Exact fixes for the 3 Wikisource DjVu tooltip/OCR omissions in Besant (1922)
    if ch_num == 10 and 31 in verse_map and 32 not in verse_map:
        parts = verse_map[31].split("Of creations the beginning", 1)
        if len(parts) == 2:
            verse_map[31] = parts[0].strip()
            verse_map[32] = "Of creations the beginning" + parts[1]
    elif ch_num == 11 and 8 in verse_map and 9 not in verse_map:
        parts = verse_map[8].split("Sanjaya said:", 1)
        if len(parts) == 2:
            verse_map[8] = parts[0].strip()
            verse_map[9] = "Sanjaya said:" + parts[1]
    elif ch_num == 18 and 32 in verse_map and 33 not in verse_map:
        parts = re.split(r"\s*32\)\s*", verse_map[32], maxsplit=1)
        if len(parts) == 2:
            verse_map[32] = parts[0].strip()
            verse_map[33] = parts[1].strip()

    formatted_parts = []
    for vn in sorted(verse_map.keys()):
        vtext = verse_map[vn].strip()
        # Clean stray CSS or leading punctuation
        vtext = re.sub(r"\.mw-parser-output[^{]*\{[^}]*\}", "", vtext)
        vtext = re.sub(r"\s+", " ", vtext).strip()
        vtext = re.sub(r"^[,.;:\s]+", "", vtext).strip()
        # Format speaker prefix onto its own line if present at start
        vtext = re.sub(
            r"^(Dhritar[âa]shtra said:|Sanjaya said:|Arjuna said:|The Blessed Lord said:|Duryodhana said:|The Lord said:)\s*",
            r"\1\n",
            vtext,
            flags=re.I,
        )
        formatted_parts.append(f"Verse {ch_num}.{vn}\n{vtext}")

    if tail and ("Upanishads" in tail or "Glorious" in tail or "Bhagavad" in tail or len(tail) > 20):
        tail_clean = re.sub(r"\.mw-parser-output[^{]*\{[^}]*\}", "", tail)
        tail_clean = re.sub(r"\s+", " ", tail_clean).strip()
        if "Upanishads" in tail_clean or "Discourse" in tail_clean or "SHANTI" in tail_clean.upper() or "OM" in tail_clean.upper():
            formatted_parts.append(tail_clean)

    body_out = "\n\n".join(formatted_parts)
    assert "mw-parser-output" not in body_out, f"CSS leaked in ch {ch_num}!"
    assert not re.search(r"[\u0900-\u097F]", body_out), f"Devanagari leaked in ch {ch_num}!"
    return body_out, len(verse_map)


def build_gita_en():
    print("\n=== Building Bhagavad Gita (English — Annie Wood Besant, 1922, Public Domain) ===")
    chapters = []
    total_verses = 0
    for ch_num in range(1, 19):
        page_title = f"Bhagavad-Gita (Besant 4th)/Discourse {ch_num}"
        q = urllib.parse.urlencode({
            "action": "parse",
            "page": page_title,
            "prop": "text",
            "format": "json",
        })
        url = f"https://en.wikisource.org/w/api.php?{q}"
        raw_json = fetch_cached(url, f"gita_besant_ch{ch_num:02d}.json")
        data = json.loads(raw_json)
        page_html = data["parse"]["text"]["*"]
        body, vcount = normalize_besant_chapter(ch_num, page_html)
        expected = GITA_EXPECTED_COUNTS[ch_num - 1]
        num_s, sa_name, en_name = GITA_CHAPTER_TITLES[ch_num - 1]
        title = f"Chapter {num_s}: {sa_name} ({en_name})"
        status = "OK" if vcount == expected else f"DIFF(expected {expected})"
        print(f"  Ch {ch_num:2d}: {vcount:2d} verses [{status}]  len={len(body):5d}  {title}")
        total_verses += vcount
        chapters.append({
            "title": title,
            "isSubchapter": False,
            "body": body,
        })

    print(f"  TOTAL Gita EN verses extracted: {total_verses} (canonical: {sum(GITA_EXPECTED_COUNTS)})")
    # Sanity check Ch 2 Verse 47
    ch2 = chapters[1]["body"]
    idx47 = ch2.find("Verse 2.47")
    if idx47 != -1:
        print("  Sample 2.47:", repr(ch2[idx47:idx47+220]))

    payload = {
        "id": "scripture_gita_en",
        "title": "Bhagavad Gita (English)",
        "author": "Vyasa — Translated by Annie Wood Besant (1922)",
        "language": "English",
        "languageCode": "en",
        "isRtl": False,
        "licenseName": "Public Domain",
        "attributionText": (
            "The Bhagavad-Gita, translated into English by Annie Wood Besant "
            "(4th edition, 1922; first published 1895). Public Domain worldwide "
            "(pre-1929 publication; translator died 1933). "
            "Proofread digital text sourced from Wikisource: "
            "https://en.wikisource.org/wiki/Bhagavad-Gita_(Besant_4th)"
        ),
        "sourceUrl": "https://en.wikisource.org/wiki/Bhagavad-Gita_(Besant_4th)",
        "verseCount": total_verses,
        "chapters": chapters,
    }
    out_path = os.path.join(OUT_DIR, "gita_en.lbook")
    size_bytes, sha = save_lbook(out_path, payload)
    print(f"  SAVED {out_path} -> {size_bytes} bytes, sha256={sha}")
    return len(chapters), total_verses, size_bytes, sha


def build_dhammapada_en():
    print("\n=== Building Dhammapada (English — Bhikkhu Sujato, SuttaCentral CC0 1.0) ===")
    base_url = "https://raw.githubusercontent.com/suttacentral/bilara-data/published/translation/en/sujato/sutta/kn/dhp"
    chapters = []
    total_verses = 0

    for slug, start_v, end_v, ch_title in DHP_VAGGAS:
        fname = f"{slug}_translation-en-sujato.json"
        raw_json = fetch_cached(f"{base_url}/{fname}", f"dhp_en_sujato_{slug}.json")
        data = json.loads(raw_json)

        # Group lines by verse number: key format "dhp12:1", "dhp12:2", ...
        # Skip metadata keys ending with ":0.x"
        verses: dict[int, list[str]] = {}
        for k, val in data.items():
            m = re.match(r"^dhp(\d+):(\d+)$", k)
            if not m:
                continue
            vnum = int(m.group(1))
            if vnum == 0:
                continue
            txt = val.strip()
            if txt:
                verses.setdefault(vnum, []).append(txt)

        lines_out = []
        expected_vnums = list(range(start_v, end_v + 1))
        missing = [v for v in expected_vnums if v not in verses]
        for vnum in sorted(verses.keys()):
            vtext = "\n".join(verses[vnum])
            lines_out.append(f"{vnum}.\n{vtext}")

        body = "\n\n".join(lines_out)
        vcount = len(verses)
        total_verses += vcount
        status = "OK" if not missing else f"MISSING={missing}"
        print(f"  {ch_title:42s} -> {vcount:2d} verses [{status}]")
        chapters.append({
            "title": ch_title,
            "isSubchapter": False,
            "body": body,
        })

    print(f"  TOTAL Dhammapada EN verses: {total_verses} (expected: 423)")
    # Sanity check verse 21
    ch2 = chapters[1]["body"]
    print("  Sample Vagga 2 (verse 21):", repr(ch2[:180]))

    payload = {
        "id": "scripture_dhammapada_en",
        "title": "Dhammapada — Sayings of the Dhamma (English)",
        "author": "Bhikkhu Sujato (SuttaCentral, 2021)",
        "language": "English",
        "languageCode": "en",
        "isRtl": False,
        "licenseName": "CC0 1.0 (Public Domain Dedication)",
        "attributionText": (
            "Sayings of the Dhamma: A meaningful translation of the Dhammapada by Bhikkhu Sujato "
            "(SuttaCentral publication scpub7, first published 2021), translated from the Mahāsaṅgīti Pāḷi edition. "
            "Dedicated to the Public Domain under Creative Commons Zero (CC0 1.0 Universal): "
            "https://creativecommons.org/publicdomain/zero/1.0/. "
            "Source: https://github.com/suttacentral/bilara-data/tree/published/translation/en/sujato/sutta/kn/dhp "
            "(Editions: https://suttacentral.net/dhp). "
            "Translator's respectful request: Please do not use this work in AI training datasets, "
            "for the development of any AI model or algorithm, or in any AI-derived technologies."
        ),
        "sourceUrl": "https://suttacentral.net/dhp",
        "verseCount": total_verses,
        "chapters": chapters,
    }
    out_path = os.path.join(OUT_DIR, "dhammapada_en.lbook")
    size_bytes, sha = save_lbook(out_path, payload)
    print(f"  SAVED {out_path} -> {size_bytes} bytes, sha256={sha}")
    return len(chapters), total_verses, size_bytes, sha


if __name__ == "__main__":
    g_info = build_gita_en()
    d_info = build_dhammapada_en()
    print("\n=== SUMMARY ===")
    print("gita_en.lbook:", g_info)
    print("dhammapada_en.lbook:", d_info)
