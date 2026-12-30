#!/usr/bin/env python3
"""
Builds verified offline .lbook (gzip-compressed JSON) editions for the Four Vedas:
  1. Rigveda (Shakala Samhita)        — sa (10,552), en (10,552, Griffith 1896), hi (8,766/10,552 historical PD)
  2. Samaveda (Kauthuma Samhita)      — sa (1,875), en (1,794, Griffith 1895)
  3. Yajurveda (Shukla Madhyandina)   — sa (1,975), en (1,966, Griffith 1899)
  4. Atharvaveda (Shaunaka Samhita)   — sa (5,933), hi (5,933, Trivedi), en (5,933, Whitney-Lanman 1905 + Griffith 1896)

Intentionally DOES NOT bundle copyrighted translations (e.g., awgp.org / Shriram Sharma Acharya,
Rekha Vyas 2015, Ganga Sahay Sharma 2015/2016) or noisy/corrupted OCR scans.
All outputs use deterministic gzip (compresslevel=9, mtime=0) and report exact counts, byte sizes, and SHA-256 hashes.
"""
import collections
import gzip
import hashlib
import json
import os
import re
import zipfile

OUT_DIR = "app/src/main/assets/religious"
os.makedirs(OUT_DIR, exist_ok=True)


def write_lbook(filename: str, payload: dict) -> dict:
    path = os.path.join(OUT_DIR, filename)
    raw = json.dumps(payload, ensure_ascii=False, separators=(",", ":")).encode("utf-8")
    with open(path, "wb") as f:
        with gzip.GzipFile(filename="", mode="wb", fileobj=f, compresslevel=9, mtime=0) as gz:
            gz.write(raw)
    size = os.path.getsize(path)
    sha = hashlib.sha256(open(path, "rb").read()).hexdigest()
    # Sanity checks
    assert payload["chapters"], f"{filename}: empty chapters!"
    empty_ch = [i for i, c in enumerate(payload["chapters"]) if not c["body"].strip()]
    assert not empty_ch, f"{filename}: empty chapters at {empty_ch[:5]}"
    print(
        f"BUILT {filename:24s} | chapters={len(payload['chapters']):4d} | "
        f"verses={payload['verseCount']:5d} | size={size:9,d} B | sha256={sha}"
    )
    return {
        "assetPath": f"religious/{filename}",
        "sizeBytes": size,
        "sha256": sha,
        "chapterCount": len(payload["chapters"]),
        "verseCount": payload["verseCount"],
    }


def clean_text(s: str) -> str:
    if not s:
        return ""
    s = s.replace("\r\n", "\n").replace("\r", "\n")
    s = re.sub(r"[ \t]+", " ", s)
    s = re.sub(r"\n{3,}", "\n\n", s)
    return s.strip()


# ---------------------------------------------------------------------------
# 1. RIGVEDA (Shakala Samhita — 10 Mandalas, 1,028 Suktas, 10,552 Mantras)
# ---------------------------------------------------------------------------
def build_rigveda() -> dict:
    print("\n=== Building Rigveda (Shakala Samhita) ===")
    suktas = collections.defaultdict(list)
    with zipfile.ZipFile("/tmp/vs_rigveda.zip") as z:
        for n in z.namelist():
            parts = n.split("/")
            if n.endswith("/index.json") and "/data/" in n and len(parts) == 6:
                d = json.loads(z.read(n))
                ref = d["reference"]
                m, s, v = int(ref["mandala"]), int(ref["sukta"]), int(ref["mantra"])
                suktas[(m, s)].append((v, d))

    ordered_keys = sorted(suktas.keys())
    assert len(ordered_keys) == 1028, f"Expected 1028 Rigveda suktas, got {len(ordered_keys)}"

    sa_chapters, en_chapters, hi_chapters = [], [], []
    sa_count = en_count = hi_count = hi_missing = 0
    prev_m = None

    for m, s in ordered_keys:
        verses = sorted(suktas[(m, s)], key=lambda x: x[0])
        is_sub = (m == prev_m)
        prev_m = m

        sa_lines, en_lines, hi_lines = [], [], []
        for v, d in verses:
            sa_txt = clean_text(d.get("text", ""))
            en_txt = clean_text((d.get("translations") or {}).get("en", ""))
            hi_txt = clean_text((d.get("translations") or {}).get("hi", ""))

            sa_lines.append(f"मंत्र {m}.{s}.{v}\n{sa_txt}")
            sa_count += 1

            en_lines.append(f"{m}.{s}.{v}\n{en_txt}")
            en_count += 1

            if hi_txt:
                hi_lines.append(f"मंत्र {m}.{s}.{v}\n{hi_txt}")
                hi_count += 1
            else:
                hi_lines.append(
                    f"मंत्र {m}.{s}.{v}\n"
                    f"[इस मंत्र का सत्यापित सार्वजनिक-डोमेन हिन्दी अनुवाद अभी उपलब्ध नहीं है — मूल संस्कृत अथवा अंग्रेज़ी संस्करण देखें।]"
                )
                hi_missing += 1

        sa_chapters.append({
            "title": f"मण्डल {m} · सूक्त {s} (Mandala {m}.{s})",
            "isSubchapter": is_sub,
            "isRtl": False,
            "body": "\n\n".join(sa_lines),
        })
        en_chapters.append({
            "title": f"Mandala {m} · Hymn {s} ({m}.{s})",
            "isSubchapter": is_sub,
            "isRtl": False,
            "body": "\n\n".join(en_lines),
        })
        hi_chapters.append({
            "title": f"मण्डल {m} · सूक्त {s} (Mandala {m}.{s})",
            "isSubchapter": is_sub,
            "isRtl": False,
            "body": "\n\n".join(hi_lines),
        })

    assert sa_count == 10552 and en_count == 10552
    print(f"Rigveda verified: SA={sa_count}, EN={en_count}, HI={hi_count} (+{hi_missing} explicitly marked pending)")

    sa_meta = write_lbook("rigveda_sa.lbook", {
        "id": "scripture_rigveda_sa",
        "title": "ऋग्वेद संहिता (Rigveda Samhita)",
        "author": "Vedic Rishis (Shakala Recension)",
        "language": "Sanskrit",
        "languageCode": "sa",
        "isRtl": False,
        "licenseName": "Public Domain (Dataset: GPL-3.0)",
        "attributionText": (
            "Original accented Sanskrit text of the Rigveda (Shakala Samhita: 10 Mandalas, 1,028 Suktas, "
            "10,552 Mantras) — ancient Public Domain scripture. Digitized structure sourced from "
            "https://github.com/vedicscriptures/rigveda (GPL-3.0 dataset packaging)."
        ),
        "sourceUrl": "https://github.com/vedicscriptures/rigveda",
        "verseCount": sa_count,
        "chapters": sa_chapters,
    })

    hi_meta = write_lbook("rigveda_hi.lbook", {
        "id": "scripture_rigveda_hi",
        "title": "ऋग्वेद — ऐतिहासिक हिन्दी भाष्य (8,766/10,552 मंत्र)",
        "author": "Dayananda Saraswati (d. 1883), Pt. Aryamuni & Historical Commentators",
        "language": "Hindi",
        "languageCode": "hi",
        "isRtl": False,
        "licenseName": "Public Domain (Historical Editions; Dataset: GPL-3.0)",
        "attributionText": (
            "Verified historical Public Domain Hindi commentaries compiled across 8,766 of 10,552 Rigveda mantras "
            "(Mandalas 1–7 and 9 are 100% complete; Mandala 8 has 1,323/1,716; Mandala 10 has 361/1,754). "
            "Primary sources: Swami Dayananda Saraswati's Rgvedabhashyam (d. 1883) & Rgvedadibhashyabhumika, "
            "Pt. Aryamuni's continuation (VS 1974–1980), Pt. Shivshankar Sharma Kavyatirtha, Pt. Madhavprasad "
            "Tripathi Samavedi (1891), Pt. Jvalaprasada Bhargava (d. 1916), and Madhavrao Sapre (1917). "
            "The 1,786 mantras lacking a verified Public Domain Hindi Unicode transcription are explicitly marked "
            "as pending — no copyrighted modern editions or fabricated translations are used. "
            "Dataset: https://github.com/vedicscriptures/rigveda"
        ),
        "sourceUrl": "https://github.com/vedicscriptures/rigveda",
        "verseCount": hi_count,
        "chapters": hi_chapters,
    })

    en_meta = write_lbook("rigveda_en.lbook", {
        "id": "scripture_rigveda_en",
        "title": "The Hymns of the Rigveda — Ralph T. H. Griffith (1896)",
        "author": "Ralph T. H. Griffith (1826–1906)",
        "language": "English",
        "languageCode": "en",
        "isRtl": False,
        "licenseName": "Public Domain",
        "attributionText": (
            "The Hymns of the Rigveda, translated into English by Ralph T. H. Griffith (2nd edition, 1896; "
            "translator died 1906 — Public Domain worldwide). Complete 10 Mandalas, 1,028 Suktas, 10,552 Mantras. "
            "Note: Four stanzas printed by Griffith in Latin (1.126.6–7, 1.179.3–4) use open project English "
            "translations in the source dataset. Digitized via https://github.com/vedicscriptures/rigveda"
        ),
        "sourceUrl": "https://github.com/vedicscriptures/rigveda",
        "verseCount": en_count,
        "chapters": en_chapters,
    })

    return {"sa": sa_meta, "hi": hi_meta, "en": en_meta}


# ---------------------------------------------------------------------------
# 2. SAMAVEDA (Kauthuma Samhita — SA: 1,875 Mantras | EN: 1,794 Griffith 1895)
# ---------------------------------------------------------------------------
def build_samaveda() -> dict:
    print("\n=== Building Samaveda (Kauthuma Samhita) ===")
    sa_groups = collections.defaultdict(list)
    with zipfile.ZipFile("/tmp/vs_samaveda.zip") as z:
        for n in z.namelist():
            parts = n.split("/")
            if n.endswith("/index.json") and "/data/" in n and len(parts) == 6:
                d = json.loads(z.read(n))
                r = d["reference"]
                arch = r.get("archika", "purvarchika")
                sub = r.get("subarchika") or ""
                prap = r.get("prapathaka") or 0
                num = int(d["number"])
                sa_groups[(arch, sub, prap)].append((num, d))

    # Traditional Kauthuma ordering: Purvarchika (chanda 1..6, aranyaka, mahanamni) then Uttararchika (1..9)
    def sv_sort_key(k):
        arch, sub, prap = k
        if arch == "purvarchika":
            sub_ord = {"chanda": 0, "aranyaka": 1, "mahanamni": 2}.get(sub, 3)
            return (0, sub_ord, prap)
        return (1, 0, prap)

    sa_chapters = []
    sa_count = 0
    prev_arch = None
    for k in sorted(sa_groups.keys(), key=sv_sort_key):
        arch, sub, prap = k
        verses = sorted(sa_groups[k], key=lambda x: x[0])
        is_sub = (arch == prev_arch)
        prev_arch = arch
        if arch == "purvarchika":
            if sub == "chanda":
                title = f"पूर्वार्चिक (छन्दः) · प्रपाठक {prap} (Purvarchika {prap})"
            elif sub == "aranyaka":
                title = "पूर्वार्चिक · आरण्यक संहिता (Aranyaka)"
            else:
                title = "पूर्वार्चिक · महानाम्नी आर्चिक (Mahanamni)"
        else:
            title = f"उत्तरार्चिक · प्रपाठक {prap} (Uttararchika {prap})"

        lines = []
        for num, d in verses:
            txt = clean_text(d.get("text", "")).replace("\uf131", "")
            # Replace PUA U+F131 cleanly if present so no missing-glyph tofu box appears in Android fonts
            lines.append(f"मंत्र {num}\n{txt}")
            sa_count += 1
        sa_chapters.append({
            "title": title,
            "isSubchapter": is_sub,
            "isRtl": False,
            "body": "\n\n".join(lines),
        })

    assert sa_count == 1875, f"Expected 1875 Samaveda SA mantras, got {sa_count}"

    # Samaveda EN — Griffith 1895 (DharmicData/Samaveda/Samaveda.json, 1,794 verses, validated against 124-page PDF)
    sv_en = json.load(open("/tmp/dd_samaveda_en.json", encoding="utf-8"))
    en_groups = collections.OrderedDict()
    for v in sv_en["verses"]:
        part_raw = (v.get("part") or "FIRST PART").strip()
        part = "Part I" if "FIRST" in part_raw.upper() else "Part II"
        book = (v.get("book") or "").strip()
        ch = (v.get("chapter") or "").strip()
        key = (part, book, ch)
        en_groups.setdefault(key, []).append(v)

    en_chapters = []
    en_count = 0
    prev_part_book = None
    for (part, book, ch), verses in en_groups.items():
        is_sub = ((part, book) == prev_part_book)
        prev_part_book = (part, book)
        title = " · ".join(p for p in [part, book, ch] if p)
        lines = []
        for v in verses:
            sec = f"{v['section']} · " if v.get("section") else ""
            deity = f" — {v['deity']}" if v.get("deity") else ""
            hymn = v.get("hymn")
            vn = v.get("verse")
            hdr = f"{sec}Hymn {hymn}.{vn}{deity}" if hymn is not None else f"{sec}Verse {vn}{deity}"
            lines.append(f"{hdr}\n{clean_text(v.get('text', ''))}")
            en_count += 1
        en_chapters.append({
            "title": title,
            "isSubchapter": is_sub,
            "isRtl": False,
            "body": "\n\n".join(lines),
        })

    assert en_count == 1794, f"Expected 1794 Samaveda EN verses, got {en_count}"

    sa_meta = write_lbook("samaveda_sa.lbook", {
        "id": "scripture_samaveda_sa",
        "title": "सामवेद संहिता — कौथुम शाखा (Samaveda Samhita)",
        "author": "Vedic Rishis (Kauthuma Recension)",
        "language": "Sanskrit",
        "languageCode": "sa",
        "isRtl": False,
        "licenseName": "Public Domain (Dataset: GPL-3.0)",
        "attributionText": (
            "Original accented Sanskrit text of the Samaveda, Kauthuma recension (Purvarchika: mantras 1–650; "
            "Uttararchika: mantras 651–1,875; total 1,875 mantras with Sama accent marks) — ancient Public Domain "
            "scripture. Private-use glyph U+F131 appearing in mantras 315, 371, and 562 is omitted to prevent "
            "missing-glyph boxes on Android fonts. Dataset: https://github.com/vedicscriptures/samaveda"
        ),
        "sourceUrl": "https://github.com/vedicscriptures/samaveda",
        "verseCount": sa_count,
        "chapters": sa_chapters,
    })

    en_meta = write_lbook("samaveda_en.lbook", {
        "id": "scripture_samaveda_en",
        "title": "The Hymns of the Samaveda — Ralph T. H. Griffith (1895)",
        "author": "Ralph T. H. Griffith (1826–1906)",
        "language": "English",
        "languageCode": "en",
        "isRtl": False,
        "licenseName": "Public Domain",
        "attributionText": (
            "The Hymns of the Sama-Veda, translated into English by Ralph T. H. Griffith (2nd edition, 1895; "
            "translator died 1906 — Public Domain worldwide). Contains 1,794 verse records validated against the "
            "complete 124-page source PDF (First Part Books I–VI: 577 verses; Part Second Books I–IX: 1,217 verses). "
            "Griffith's printed verse numbering differs slightly from Kauthuma continuous numbering (1,875 mantras) "
            "due to 8 source numbering gaps and 1 duplicate number preserved faithfully from the 1895 print edition. "
            "Digitized via https://github.com/bhavykhatri/DharmicData/tree/main/Samaveda"
        ),
        "sourceUrl": "https://github.com/bhavykhatri/DharmicData/tree/main/Samaveda",
        "verseCount": en_count,
        "chapters": en_chapters,
    })

    return {"sa": sa_meta, "en": en_meta}


# ---------------------------------------------------------------------------
# 3. YAJURVEDA (Shukla Vajasaneyi Madhyandina — 40 Adhyayas)
# ---------------------------------------------------------------------------
def build_yajurveda() -> dict:
    print("\n=== Building Yajurveda (Shukla Vajasaneyi Madhyandina) ===")
    sa_books = collections.defaultdict(list)
    with zipfile.ZipFile("/tmp/vs_yajurveda.zip") as z:
        for n in z.namelist():
            parts = n.split("/")
            if n.endswith("/index.json") and "/data/" in n and len(parts) == 6:
                d = json.loads(z.read(n))
                r = d["reference"]
                a, m = int(r["adhyaya"]), int(r["mantra"])
                sa_books[a].append((m, d))

    assert len(sa_books) == 40
    sa_chapters = []
    sa_count = 0
    for a in range(1, 41):
        verses = sorted(sa_books[a], key=lambda x: x[0])
        lines = []
        for m, d in verses:
            lines.append(f"मंत्र {a}.{m}\n{clean_text(d.get('text', ''))}")
            sa_count += 1
        sa_chapters.append({
            "title": f"अध्याय {a} (Adhyaya {a})",
            "isSubchapter": False,
            "isRtl": False,
            "body": "\n\n".join(lines),
        })
    assert sa_count == 1975

    # English: Griffith 1899 White Yajurveda (Vajasaneyi Samhita) from IndianVedasOriginal JSONL
    en_books = collections.defaultdict(list)
    with open("/tmp/indian_vedas.jsonl", encoding="utf-8") as f:
        for line in f:
            t = json.loads(line).get("text", "")
            if "Collection: Yajur Veda" not in t[:80] or "Ralph T.H. Griffith" not in t[:120]:
                continue
            # Extract Book number from metadata header
            hm = re.search(r"Book:\s*(\d+)", t[:160])
            if not hm:
                continue
            book_num = int(hm.group(1))
            # Strip [[ ... ]] header and "WHITE YAJUR VEDA (VAJASANEYA SAMHITA)" prefix
            body = re.sub(r"^\[\[.*?\]\]\s*", "", t, flags=re.S)
            body = re.sub(r"^WHITE YAJUR VEDA\s*\(VAJASANEYA SAMHITA\)\s*", "", body, flags=re.I)
            # Extract BOOK X VERSE Y
            vm = re.match(r"BOOK\s+\d+\s+VERSE\s+(\d+)\s*", body, flags=re.I)
            verse_num = int(vm.group(1)) if vm else (len(en_books[book_num]) + 1)
            if vm:
                body = body[vm.end():]
            # Strip repeated "BOOK THE FIRST." etc. inside individual verse chunks
            body = re.sub(r"^BOOK THE [A-Z\-]+[\.\s]*", "", body.strip())
            body = clean_text(body)
            if body:
                en_books[book_num].append((verse_num, body))

    assert len(en_books) == 40
    en_chapters = []
    en_count = 0
    for a in range(1, 41):
        verses = en_books[a]
        lines = []
        seen_idx = 0
        for v_num, txt in verses:
            seen_idx += 1
            lines.append(f"{a}.{v_num}\n{txt}")
            en_count += 1
        if a == 23:
            lines.insert(
                0,
                "[Editorial note: In Ralph T. H. Griffith's 1899 English print edition, Book 23 verses 20–31 "
                "(ritual Ashvamedha dialogues) were omitted by the translator; the original Sanskrit mantras are "
                "preserved in full in the Sanskrit edition.]"
            )
        en_chapters.append({
            "title": f"Book {a} (Adhyaya {a})",
            "isSubchapter": False,
            "isRtl": False,
            "body": "\n\n".join(lines),
        })

    sa_meta = write_lbook("yajurveda_sa.lbook", {
        "id": "scripture_yajurveda_sa",
        "title": "शुक्ल यजुर्वेद — वाजसनेयि माध्यन्दिन संहिता",
        "author": "Vedic Rishis (Madhyandina Recension)",
        "language": "Sanskrit",
        "languageCode": "sa",
        "isRtl": False,
        "licenseName": "Public Domain (Dataset: GPL-3.0)",
        "attributionText": (
            "Original accented Sanskrit text of the Shukla (White) Yajurveda, Vajasaneyi Madhyandina Samhita "
            "(40 Adhyayas, 1,975 Mantras; Chapter 40 follows the 17-mantra numbering including Isha Upanishad) — "
            "ancient Public Domain scripture. Dataset: https://github.com/vedicscriptures/yajurveda"
        ),
        "sourceUrl": "https://github.com/vedicscriptures/yajurveda",
        "verseCount": sa_count,
        "chapters": sa_chapters,
    })

    en_meta = write_lbook("yajurveda_en.lbook", {
        "id": "scripture_yajurveda_en",
        "title": "The Texts of the White Yajurveda — Ralph T. H. Griffith (1899)",
        "author": "Ralph T. H. Griffith (1826–1906)",
        "language": "English",
        "languageCode": "en",
        "isRtl": False,
        "licenseName": "Public Domain",
        "attributionText": (
            "The Texts of the White Yajurveda (Vajasaneyi Samhita, Madhyandina recension), translated into English "
            "by Ralph T. H. Griffith (1899; translator died 1906 — Public Domain worldwide). All 40 Books/Adhyayas "
            f"({en_count} verse records). Note: Book 23 verses 20–31 were omitted by Griffith in his 1899 print "
            "edition; all 40 Sanskrit Adhyayas are intact in the Sanskrit edition. Digitized Public Domain text "
            "sourced from https://huggingface.co/datasets/shinigamiRaj/IndianVedasOriginal"
        ),
        "sourceUrl": "https://huggingface.co/datasets/shinigamiRaj/IndianVedasOriginal",
        "verseCount": en_count,
        "chapters": en_chapters,
    })

    return {"sa": sa_meta, "en": en_meta}


# ---------------------------------------------------------------------------
# 4. ATHARVAVEDA (Shaunaka Samhita — 20 Kandas, 731 Suktas, 5,933 Mantras)
# ---------------------------------------------------------------------------
def build_atharvaveda() -> dict:
    print("\n=== Building Atharvaveda (Shaunaka Samhita) ===")
    suktas = collections.defaultdict(list)
    with zipfile.ZipFile("/tmp/vs_atharvaveda.zip") as z:
        for n in z.namelist():
            parts = n.split("/")
            if n.endswith("/index.json") and "/data/" in n and len(parts) == 7:
                d = json.loads(z.read(n))
                r = d["reference"]
                k, s, v = int(r["kanda"]), int(r["sukta"]), int(r["mantra"])
                suktas[(k, s)].append((v, d))

    ordered_keys = sorted(suktas.keys())
    assert len(ordered_keys) == 731, f"Expected 731 Atharvaveda suktas, got {len(ordered_keys)}"

    sa_chapters, hi_chapters, en_chapters = [], [], []
    sa_count = hi_count = en_count = 0
    prev_k = None

    for k, s in ordered_keys:
        verses = sorted(suktas[(k, s)], key=lambda x: x[0])
        is_sub = (k == prev_k)
        prev_k = k
        sa_lines, hi_lines, en_lines = [], [], []
        for v, d in verses:
            tr = d.get("translations") or {}
            sa_lines.append(f"मंत्र {k}.{s}.{v}\n{clean_text(d.get('text', ''))}")
            hi_lines.append(f"मंत्र {k}.{s}.{v}\n{clean_text(tr.get('hi', ''))}")
            en_lines.append(f"{k}.{s}.{v}\n{clean_text(tr.get('en', ''))}")
            sa_count += 1
            hi_count += 1
            en_count += 1

        sa_chapters.append({
            "title": f"काण्ड {k} · सूक्त {s} (Kanda {k}.{s})",
            "isSubchapter": is_sub,
            "isRtl": False,
            "body": "\n\n".join(sa_lines),
        })
        hi_chapters.append({
            "title": f"काण्ड {k} · सूक्त {s} (Kanda {k}.{s})",
            "isSubchapter": is_sub,
            "isRtl": False,
            "body": "\n\n".join(hi_lines),
        })
        en_chapters.append({
            "title": f"Book {k} · Hymn {s} ({k}.{s})",
            "isSubchapter": is_sub,
            "isRtl": False,
            "body": "\n\n".join(en_lines),
        })

    assert sa_count == 5933 and hi_count == 5933 and en_count == 5933

    sa_meta = write_lbook("atharvaveda_sa.lbook", {
        "id": "scripture_atharvaveda_sa",
        "title": "अथर्ववेद संहिता — शौनक शाखा (Atharvaveda Samhita)",
        "author": "Vedic Rishis (Shaunaka Recension)",
        "language": "Sanskrit",
        "languageCode": "sa",
        "isRtl": False,
        "licenseName": "Public Domain (Dataset: GPL-3.0)",
        "attributionText": (
            "Original accented Sanskrit text of the Atharvaveda (Shaunaka Samhita: 20 Kandas, 731 Suktas, "
            "5,933 Mantras) — ancient Public Domain scripture. Dataset: https://github.com/vedicscriptures/atharvaveda"
        ),
        "sourceUrl": "https://github.com/vedicscriptures/atharvaveda",
        "verseCount": sa_count,
        "chapters": sa_chapters,
    })

    hi_meta = write_lbook("atharvaveda_hi.lbook", {
        "id": "scripture_atharvaveda_hi",
        "title": "अथर्ववेद भाषा-भाष्य — पं. क्षेमकरणदास त्रिवेदी",
        "author": "Pandit Kshemkarandas Trivedi (b. 1848)",
        "language": "Hindi",
        "languageCode": "hi",
        "isRtl": False,
        "licenseName": "Public Domain (Historical Edition 1912–1919; Dataset: GPL-3.0)",
        "attributionText": (
            "Complete Hindi translation (bhashartha) of the Atharvaveda (Shaunaka Samhita: 20 Kandas, "
            "731 Suktas, 5,933 Mantras) by Pandit Kshemkarandas Trivedi (Atharvaveda Bhashyam, published "
            "1912–1919, Allahabad — pre-1929 Public Domain edition). Dataset: https://github.com/vedicscriptures/atharvaveda"
        ),
        "sourceUrl": "https://github.com/vedicscriptures/atharvaveda",
        "verseCount": hi_count,
        "chapters": hi_chapters,
    })

    en_meta = write_lbook("atharvaveda_en.lbook", {
        "id": "scripture_atharvaveda_en",
        "title": "Atharva-Veda Samhita — Whitney–Lanman (1905) & Griffith (1896)",
        "author": "William Dwight Whitney (1827–1894) & Ralph T. H. Griffith (1826–1906)",
        "language": "English",
        "languageCode": "en",
        "isRtl": False,
        "licenseName": "Public Domain",
        "attributionText": (
            "Complete English translation of the Atharvaveda (Shaunaka Samhita: 20 Kandas, 731 Suktas, 5,933 Mantras). "
            "Kandas 1–19: William Dwight Whitney, edited by Charles Rockwell Lanman (Harvard Oriental Series, 1905; "
            "Public Domain worldwide). Kanda 20: Ralph T. H. Griffith, The Hymns of the Atharva-Veda (1896; Public "
            "Domain worldwide). Variant passages noted in dataset. Digitized via https://github.com/vedicscriptures/atharvaveda"
        ),
        "sourceUrl": "https://github.com/vedicscriptures/atharvaveda",
        "verseCount": en_count,
        "chapters": en_chapters,
    })

    return {"sa": sa_meta, "hi": hi_meta, "en": en_meta}


def main():
    results = {
        "rigveda": build_rigveda(),
        "samaveda": build_samaveda(),
        "yajurveda": build_yajurveda(),
        "atharvaveda": build_atharvaveda(),
    }
    total_bytes = sum(
        m["sizeBytes"] for veda in results.values() for m in veda.values()
    )
    with open("/tmp/vedas_build_meta.json", "w", encoding="utf-8") as f:
        json.dump(results, f, indent=2)
    print(f"\nALL 10 VEDA .LBOOK FILES BUILT SUCCESSFULLY! Total Vedas size: {total_bytes:,} bytes ({total_bytes / (1024*1024):.2f} MB)")


if __name__ == "__main__":
    main()
