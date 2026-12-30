#!/usr/bin/env python3
"""
Builds verified, legally redistributable offline .lbook files and
app/src/main/assets/religious_manifest.json for LUMORA's Religious Library.

Sources (every license verified directly against source headers/pages):
- Islam / The Holy Quran:
  * Original Arabic: Tanzil Project Uthmani Text (CC BY 3.0, © 2007-2021 Tanzil Project)
  * Hindi (Devanagari): QuranEnc.com hindi_omari v1.1.5 by Azizul Haq Al-Omari (Open redistribution verbatim)
- Christianity / The Holy Bible:
  * Original OT (Hebrew & Aramaic, 39 books): Westminster Leningrad Codex via eBible.org/hboWLC (Public Domain)
  * Original NT (Koine Greek, 27 books): SBLGNT via eBible.org/grcsbl (CC BY 4.0, © 2010 SBL & Logos)
  * Hindi (Devanagari, 66 books): IRV Hindi 2019 via eBible.org/hin2017 (CC BY-SA 4.0, © 2017-2019 Bridge Connectivity Solutions)
- Hinduism / Bhagavad Gita:
  * Original Sanskrit (Devanagari, 18 ch): Ancient Public Domain text via github.com/gita/gita (Unlicense)
- Buddhism / Dhammapada:
  * Original Pali (26 vaggas, 423 verses): Mahasangiti Pali Tipitaka via SuttaCentral bilara-data (CC0 1.0)
- Judaism / Torah (Five Books of Moses):
  * Original Biblical Hebrew (5 books, 187 ch): Westminster Leningrad Codex via eBible.org/hboWLC (Public Domain)
  * Hindi (Devanagari, 5 books, 187 ch): Pentateuch of IRV Hindi 2019 via eBible.org/hin2017 (CC BY-SA 4.0)
"""

import csv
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

HEADERS = {"User-Agent": "Mozilla/5.0 LUMORA-ScriptureBuilder/1.0"}

# Standard 114 Surah names (transliteration + Arabic)
SURAH_NAMES = [
    ("Al-Fatihah", "الفاتحة"), ("Al-Baqarah", "البقرة"), ("Ali 'Imran", "آل عمران"),
    ("An-Nisa", "النساء"), ("Al-Ma'idah", "المائدة"), ("Al-An'am", "الأنعام"),
    ("Al-A'raf", "الأعراف"), ("Al-Anfal", "الأنفال"), ("At-Tawbah", "التوبة"),
    ("Yunus", "يونس"), ("Hud", "هود"), ("Yusuf", "يوسف"),
    ("Ar-Ra'd", "الرعد"), ("Ibrahim", "إبراهيم"), ("Al-Hijr", "الحجر"),
    ("An-Nahl", "النحل"), ("Al-Isra", "الإسراء"), ("Al-Kahf", "الكهف"),
    ("Maryam", "مريم"), ("Taha", "طه"), ("Al-Anbiya", "الأنبياء"),
    ("Al-Hajj", "الحج"), ("Al-Mu'minun", "المؤمنون"), ("An-Nur", "النور"),
    ("Al-Furqan", "الفرقان"), ("Ash-Shu'ara", "الشعراء"), ("An-Naml", "النمل"),
    ("Al-Qasas", "القصص"), ("Al-'Ankabut", "العنكبوت"), ("Ar-Rum", "الروم"),
    ("Luqman", "لقمان"), ("As-Sajdah", "السجدة"), ("Al-Ahzab", "الأحزاب"),
    ("Saba", "سبأ"), ("Fatir", "فاطر"), ("Ya-Sin", "يس"),
    ("As-Saffat", "الصافات"), ("Sad", "ص"), ("Az-Zumar", "الزمر"),
    ("Ghafir", "غافر"), ("Fussilat", "فصلت"), ("Ash-Shuraa", "الشورى"),
    ("Az-Zukhruf", "الزخرف"), ("Ad-Dukhan", "الدخان"), ("Al-Jathiyah", "الجاثية"),
    ("Al-Ahqaf", "الأحقاف"), ("Muhammad", "محمد"), ("Al-Fath", "الفتح"),
    ("Al-Hujurat", "الحجرات"), ("Qaf", "ق"), ("Adh-Dhariyat", "الذاريات"),
    ("At-Tur", "الطور"), ("An-Najm", "النجم"), ("Al-Qamar", "القمر"),
    ("Ar-Rahman", "الرحمن"), ("Al-Waqi'ah", "الواقعة"), ("Al-Hadid", "الحديد"),
    ("Al-Mujadila", "المجادلة"), ("Al-Hashr", "الحشر"), ("Al-Mumtahanah", "الممتحنة"),
    ("As-Saf", "الصف"), ("Al-Jumu'ah", "الجمعة"), ("Al-Munafiqun", "المنافقون"),
    ("At-Taghabun", "التغابن"), ("At-Talaq", "الطلاق"), ("At-Tahrim", "التحريم"),
    ("Al-Mulk", "الملك"), ("Al-Qalam", "القلم"), ("Al-Haqqah", "الحاقة"),
    ("Al-Ma'arij", "المعارج"), ("Nuh", "نوح"), ("Al-Jinn", "الجن"),
    ("Al-Muzzammil", "المزمل"), ("Al-Muddaththir", "المدثر"), ("Al-Qiyamah", "القيامة"),
    ("Al-Insan", "الإنسان"), ("Al-Mursalat", "المرسلات"), ("An-Naba", "النبأ"),
    ("An-Nazi'at", "النازعات"), ("'Abasa", "عبس"), ("At-Takwir", "التكوير"),
    ("Al-Infitar", "الانفطار"), ("Al-Mutaffifin", "المطففين"), ("Al-Inshiqaq", "الانشقاق"),
    ("Al-Buruj", "البروج"), ("At-Tariq", "الطارق"), ("Al-A'la", "الأعلى"),
    ("Al-Ghashiyah", "الغاشية"), ("Al-Fajr", "الفجر"), ("Al-Balad", "البلد"),
    ("Ash-Shams", "الشمس"), ("Al-Layl", "الليل"), ("Ad-Duhaa", "الضحى"),
    ("Ash-Sharh", "الشرح"), ("At-Tin", "التين"), ("Al-'Alaq", "العلق"),
    ("Al-Qadr", "القدر"), ("Al-Bayyinah", "البينة"), ("Az-Zalzalah", "الزلزلة"),
    ("Al-'Adiyat", "العاديات"), ("Al-Qari'ah", "القارعة"), ("At-Takathur", "التكاثر"),
    ("Al-'Asr", "العصر"), ("Al-Humazah", "الهمزة"), ("Al-Fil", "الفيل"),
    ("Quraysh", "قريش"), ("Al-Ma'un", "الماعون"), ("Al-Kawthar", "الكوثر"),
    ("Al-Kafirun", "الكافرون"), ("An-Nasr", "النصر"), ("Al-Masad", "المسد"),
    ("Al-Ikhlas", "الإخلاص"), ("Al-Falaq", "الفلق"), ("An-Nas", "الناس"),
]

# Canonical Protestant/Hebrew+Greek 66 books (eBible VPL book codes)
OT_BOOKS = [
    ("GEN", "Genesis", "Bereshit (בראשית)", "उत्पत्ति"),
    ("EXO", "Exodus", "Shemot (שמות)", "निर्गमन"),
    ("LEV", "Leviticus", "Vayikra (ויקרא)", "लैव्यव्यवस्था"),
    ("NUM", "Numbers", "Bamidbar (במדבר)", "गिनती"),
    ("DEU", "Deuteronomy", "Devarim (דברים)", "व्यवस्थाविवरण"),
    ("JOS", "Joshua", "Yehoshua (יהושע)", "यहोशू"),
    ("JDG", "Judges", "Shofetim (שופטים)", "न्यायियों"),
    ("RUT", "Ruth", "Rut (רות)", "रूत"),
    ("1SA", "1 Samuel", "Shmuel Alef (שמואל א)", "1 शमूएल"),
    ("2SA", "2 Samuel", "Shmuel Bet (שמואל ב)", "2 शमूएल"),
    ("1KI", "1 Kings", "Melakhim Alef (מלכים א)", "1 राजा"),
    ("2KI", "2 Kings", "Melakhim Bet (מלכים ב)", "2 राजा"),
    ("1CH", "1 Chronicles", "Divrei HaYamim Alef", "1 इतिहास"),
    ("2CH", "2 Chronicles", "Divrei HaYamim Bet", "2 इतिहास"),
    ("EZR", "Ezra", "Ezra (עזרא)", "एज्रा"),
    ("NEH", "Nehemiah", "Nehemyah (נחמיה)", "नहेम्याह"),
    ("EST", "Esther", "Ester (אסתר)", "एस्तेर"),
    ("JOB", "Job", "Iyov (איוב)", "अय्यूब"),
    ("PSA", "Psalms", "Tehillim (תהלים)", "भजन संहिता"),
    ("PRO", "Proverbs", "Mishlei (משלי)", "नीतिवचन"),
    ("ECC", "Ecclesiastes", "Kohelet (קהלת)", "सभोपदेशक"),
    ("SOL", "Song of Solomon", "Shir HaShirim (שיר השירים)", "श्रेष्ठगीत"),
    ("ISA", "Isaiah", "Yeshayahu (ישעיהו)", "यशायाह"),
    ("JER", "Jeremiah", "Yirmeyahu (ירמיהו)", "यिर्मयाह"),
    ("LAM", "Lamentations", "Eikhah (איכה)", "विलापगीत"),
    ("EZE", "Ezekiel", "Yechezkel (יחזקאל)", "यहेजकेल"),
    ("DAN", "Daniel", "Daniel (דניאל)", "दानिय्येल"),
    ("HOS", "Hosea", "Hoshea (הושע)", "होशे"),
    ("JOE", "Joel", "Yoel (יואל)", "योएल"),
    ("AMO", "Amos", "Amos (עמוס)", "आमोस"),
    ("OBA", "Obadiah", "Ovadyah (עבדיה)", "ओबद्याह"),
    ("JON", "Jonah", "Yonah (יונה)", "योना"),
    ("MIC", "Micah", "Mikhah (מיכה)", "मीका"),
    ("NAH", "Nahum", "Nachum (נחום)", "नहूम"),
    ("HAB", "Habakkuk", "Chavakuk (חבקוק)", "हबक्कूक"),
    ("ZEP", "Zephaniah", "Tzefanyah (צפניה)", "सपन्याह"),
    ("HAG", "Haggai", "Chaggai (חגי)", "हाग्गै"),
    ("ZEC", "Zechariah", "Zekharyah (זכריה)", "जकर्याह"),
    ("MAL", "Malachi", "Malakhi (מלאכי)", "मलाकी"),
]

NT_BOOKS = [
    ("MAT", "Matthew", "Κατὰ Μαθθαῖον", "मत्ती"),
    ("MAR", "Mark", "Κατὰ Μᾶρκον", "मरकुस"),
    ("LUK", "Luke", "Κατὰ Λουκᾶν", "लूका"),
    ("JOH", "John", "Κατὰ Ἰωάννην", "यूहन्ना"),
    ("ACT", "Acts", "Πράξεις Ἀποστόλων", "प्रेरितों के काम"),
    ("ROM", "Romans", "Πρὸς Ῥωμαίους", "रोमियों"),
    ("1CO", "1 Corinthians", "Πρὸς Κορινθίους Αʹ", "1 कुरिन्थियों"),
    ("2CO", "2 Corinthians", "Πρὸς Κορινθίους Βʹ", "2 कुरिन्थियों"),
    ("GAL", "Galatians", "Πρὸς Γαλάτας", "गलातियों"),
    ("EPH", "Ephesians", "Πρὸς Ἐφεσίους", "इफिसियों"),
    ("PHI", "Philippians", "Πρὸς Φιλιππησίους", "फिलिप्पियों"),
    ("COL", "Colossians", "Πρὸς Κολοσσαεῖς", "कुलुस्सियों"),
    ("1TH", "1 Thessalonians", "Πρὸς Θεσσαλονικεῖς Αʹ", "1 थिस्सलुनीकियों"),
    ("2TH", "2 Thessalonians", "Πρὸς Θεσσαλονικεῖς Βʹ", "2 थिस्सलुनीकियों"),
    ("1TI", "1 Timothy", "Πρὸς Τιμόθεον Αʹ", "1 तीमुथियुस"),
    ("2TI", "2 Timothy", "Πρὸς Τιμόθεον Βʹ", "2 तीमुथियुस"),
    ("TIT", "Titus", "Πρὸς Τίτον", "तीतुस"),
    ("PHM", "Philemon", "Πρὸς Φιλήμονα", "फिलेमोन"),
    ("HEB", "Hebrews", "Πρὸς Ἑβραίους", "इब्रानियों"),
    ("JAM", "James", "Ἰακώβου", "याकूब"),
    ("1PE", "1 Peter", "Πέτρου Αʹ", "1 पतरस"),
    ("2PE", "2 Peter", "Πέτρου Βʹ", "2 पतरस"),
    ("1JO", "1 John", "Ἰωάννου Αʹ", "1 यूहन्ना"),
    ("2JO", "2 John", "Ἰωάννου Βʹ", "2 यूहन्ना"),
    ("3JO", "3 John", "Ἰωάννου Γʹ", "3 यूहन्ना"),
    ("JUD", "Jude", "Ἰούδα", "यहूदा"),
    ("REV", "Revelation", "Ἀποκάλυψις Ἰωάννου", "प्रकाशितवाक्य"),
]

# Dhammapada 26 vagga titles (Pali)
DHP_VAGGA_TITLES = [
    ("dhp1-20", "1. Yamakavagga (The Pairs)"),
    ("dhp21-32", "2. Appamādavagga (Heedfulness)"),
    ("dhp33-43", "3. Cittavagga (The Mind)"),
    ("dhp44-59", "4. Pupphavagga (Flowers)"),
    ("dhp60-75", "5. Bālavagga (The Fool)"),
    ("dhp76-89", "6. Paṇḍitavagga (The Wise)"),
    ("dhp90-99", "7. Arahantavagga (The Perfected)"),
    ("dhp100-115", "8. Sahassavagga (The Thousands)"),
    ("dhp116-128", "9. Pāpavagga (Evil)"),
    ("dhp129-145", "10. Daṇḍavagga (Violence)"),
    ("dhp146-156", "11. Jarāvagga (Aging)"),
    ("dhp157-166", "12. Attavagga (The Self)"),
    ("dhp167-178", "13. Lokavagga (The World)"),
    ("dhp179-196", "14. Buddhavagga (The Buddha)"),
    ("dhp197-208", "15. Sukhavagga (Happiness)"),
    ("dhp209-220", "16. Piyavagga (Affection)"),
    ("dhp221-234", "17. Kodhavagga (Anger)"),
    ("dhp235-255", "18. Malavagga (Impurities)"),
    ("dhp256-272", "19. Dhammaṭṭhavagga (The Just)"),
    ("dhp273-289", "20. Maggavagga (The Path)"),
    ("dhp290-305", "21. Pakiṇṇakavagga (Miscellaneous)"),
    ("dhp306-319", "22. Nirayavagga (Hell)"),
    ("dhp320-333", "23. Nāgavagga (The Elephant)"),
    ("dhp334-359", "24. Taṇhāvagga (Craving)"),
    ("dhp360-382", "25. Bhikkhuvagga (The Mendicant)"),
    ("dhp383-423", "26. Brāhmaṇavagga (The Brahmin)"),
]


def download_cached(filename, url):
    path = os.path.join(CACHE_DIR, filename)
    if os.path.exists(path) and os.path.getsize(path) > 0:
        with open(path, "rb") as f:
            return f.read()
    print(f"Downloading {filename} from {url} ...")
    req = urllib.request.Request(url, headers=HEADERS)
    with urllib.request.urlopen(req, timeout=60) as r:
        data = r.read()
    with open(path, "wb") as f:
        f.write(data)
    print(f"  -> saved {len(data):,} bytes")
    return data


def write_lbook(filename, payload):
    out_path = os.path.join(OUT_DIR, filename)
    raw = json.dumps(payload, ensure_ascii=False, separators=(",", ":")).encode("utf-8")
    compressed = gzip.compress(raw, compresslevel=9)
    with open(out_path, "wb") as f:
        f.write(compressed)
    sha = hashlib.sha256(compressed).hexdigest()
    print(
        f"Wrote {filename}: raw={len(raw):,} B, gz={len(compressed):,} B, "
        f"chapters={len(payload['chapters'])}, verses={payload.get('verseCount', 0)}, sha256={sha[:12]}..."
    )
    return len(compressed), sha


def parse_ebible_vpl(zip_bytes):
    """Parses eBible VPL text file -> dict[book_code][chapter_int] -> list[(verse_str, text)]."""
    books = defaultdict(lambda: defaultdict(list))
    with zipfile.ZipFile(io.BytesIO(zip_bytes)) as zf:
        txt_files = [n for n in zf.namelist() if n.endswith("_vpl.txt")]
        if not txt_files:
            txt_files = [n for n in zf.namelist() if n.endswith(".txt") and "readme" not in n.lower()]
        txt_name = sorted(txt_files, key=lambda n: -zf.getinfo(n).file_size)[0]
        content = zf.read(txt_name).decode("utf-8-sig", errors="replace")
    # VPL format: GEN 1:1 In the beginning...
    pat = re.compile(r"^([1-3]?[A-Z]{2,3})\s+(\d+):(\d+)\s+(.*)$")
    for line in content.splitlines():
        line = line.strip()
        if not line:
            continue
        m = pat.match(line)
        if not m:
            continue
        bcode, ch, vs, txt = m.group(1), int(m.group(2)), m.group(3), m.group(4).strip()
        if txt:
            books[bcode][ch].append((vs, txt))
    return books


def build_quran_arabic():
    raw = download_cached(
        "quran-uthmani.txt",
        "https://tanzil.net/pub/download/index.php?quranType=uthmani&outType=txt&agree=true",
    ).decode("utf-8-sig")
    # Remove Tanzil copyright footer comments after text, keep all verse lines verbatim!
    # Format with outType=txt: one line per ayah (6,236 ayahs total, no surah prefixes)
    # Better: fetch outType=txt-2 which gives sura|aya|text verbatim!
    raw2 = download_cached(
        "quran-uthmani-numbered.txt",
        "https://tanzil.net/pub/download/index.php?quranType=uthmani&outType=txt-2&agree=true",
    ).decode("utf-8-sig")

    suras = defaultdict(list)
    for line in raw2.splitlines():
        line = line.strip("\r\n")
        if not line or line.startswith("#"):
            continue
        parts = line.split("|", 2)
        if len(parts) == 3 and parts[0].isdigit() and parts[1].isdigit():
            suras[int(parts[0])].append((parts[1], parts[2]))

    assert len(suras) == 114, f"Expected 114 surahs, got {len(suras)}"
    total_verses = sum(len(v) for v in suras.values())
    assert total_verses == 6236, f"Expected 6236 ayahs, got {total_verses}"

    chapters = []
    for snum in range(1, 115):
        en_name, ar_name = SURAH_NAMES[snum - 1]
        lines = [f"{aya_num}. {text}" for aya_num, text in suras[snum]]
        chapters.append({
            "title": f"Surah {snum}: {en_name} ({ar_name})",
            "isSubchapter": False,
            "body": "\n\n".join(lines),
        })

    payload = {
        "id": "scripture_quran_ar",
        "title": "The Holy Quran (القرآن الكريم)",
        "author": "Tanzil Project (Uthmani Script)",
        "language": "Arabic",
        "languageCode": "ar",
        "isRtl": True,
        "licenseName": "CC BY 3.0",
        "attributionText": (
            "Quranic Arabic Text (Uthmani, verbatim) © 2007–2021 Tanzil Project. "
            "Licensed under Creative Commons Attribution 3.0 (CC BY 3.0). Source: https://tanzil.net"
        ),
        "sourceUrl": "https://tanzil.net",
        "verseCount": total_verses,
        "chapters": chapters,
    }
    gz_size, sha = write_lbook("quran_ar.lbook", payload)
    return {
        "assetPath": "religious/quran_ar.lbook",
        "sizeBytes": gz_size,
        "sha256": sha,
        "chapterCount": len(chapters),
        "verseCount": total_verses,
    }


def build_quran_hindi():
    raw = download_cached(
        "quran_hindi_omari_v1.1.5.csv",
        "https://quranenc.com/downloads/csv/hindi_omari_v1.1.5-csv.1.csv",
    ).decode("utf-8-sig")

    lines = raw.splitlines()
    # Skip header comment lines until CSV header row "id,sura,aya,translation,footnotes"
    start_idx = 0
    for idx, ln in enumerate(lines):
        if ln.startswith("id,sura,aya,"):
            start_idx = idx
            break

    suras = defaultdict(list)
    reader = csv.DictReader(lines[start_idx:])
    for row in reader:
        sura_str = (row.get("sura") or "").strip()
        aya_str = (row.get("aya") or "").strip()
        text = (row.get("translation") or "").strip()
        fn = (row.get("footnotes") or "").strip()
        if not (sura_str.isdigit() and aya_str.isdigit()):
            continue
        entry = f"{aya_str}. {text}"
        if fn:
            entry += f"\n[टिप्पणी: {fn}]"
        suras[int(sura_str)].append((aya_str, entry))

    assert len(suras) == 114, f"Expected 114 surahs in Hindi Quran, got {len(suras)}"
    total_verses = sum(len(v) for v in suras.values())
    assert total_verses == 6236, f"Expected 6236 ayahs in Hindi Quran, got {total_verses}"

    chapters = []
    for snum in range(1, 115):
        en_name, ar_name = SURAH_NAMES[snum - 1]
        body = "\n\n".join(item[1] for item in suras[snum])
        chapters.append({
            "title": f"सूरह {snum}: {en_name} ({ar_name})",
            "isSubchapter": False,
            "body": body,
        })

    payload = {
        "id": "scripture_quran_hi",
        "title": "क़ुरआन मजीद (हिंदी अनुवाद)",
        "author": "Azizul Haq Al-Omari (via QuranEnc.com)",
        "language": "Hindi",
        "languageCode": "hi",
        "isRtl": False,
        "licenseName": "QuranEnc Open Redistribution Terms (v1.1.5)",
        "attributionText": (
            "Hindi Translation of the meanings of the Noble Qur'an by Azizul Haq Al-Omari "
            "(Translation ID: hindi_omari, Version: v1.1.5, updated 2025-08-05). "
            "Source: https://quranenc.com/en/browse/hindi_omari — verbatim unaltered copy, "
            "no advertisements."
        ),
        "sourceUrl": "https://quranenc.com/en/browse/hindi_omari",
        "verseCount": total_verses,
        "chapters": chapters,
    }
    gz_size, sha = write_lbook("quran_hi.lbook", payload)
    return {
        "assetPath": "religious/quran_hi.lbook",
        "sizeBytes": gz_size,
        "sha256": sha,
        "chapterCount": len(chapters),
        "verseCount": total_verses,
    }


def build_bible_and_torah():
    wlc_zip = download_cached("hboWLC_vpl.zip", "https://ebible.org/Scriptures/hboWLC_vpl.zip")
    sbl_zip = download_cached("grcsbl_vpl.zip", "https://ebible.org/Scriptures/grcsbl_vpl.zip")
    hin_zip = download_cached("hin2017_vpl.zip", "https://ebible.org/Scriptures/hin2017_vpl.zip")

    wlc = parse_ebible_vpl(wlc_zip)
    sbl = parse_ebible_vpl(sbl_zip)
    hin = parse_ebible_vpl(hin_zip)

    # 1) Full Bible — Original Languages (Hebrew/Aramaic OT + Koine Greek NT)
    bible_orig_chapters = []
    bible_orig_verses = 0
    for bcode, en_name, orig_name, _ in OT_BOOKS:
        ch_map = wlc.get(bcode, {})
        if not ch_map:
            raise ValueError(f"Missing OT book {bcode} in WLC")
        for cnum in sorted(ch_map.keys()):
            vlist = ch_map[cnum]
            bible_orig_verses += len(vlist)
            bible_orig_chapters.append({
                "title": f"{en_name} {cnum} ({orig_name})",
                "isSubchapter": cnum > 1,
                "isRtl": True,
                "body": "\n\n".join(f"{v}. {t}" for v, t in vlist),
            })

    for bcode, en_name, orig_name, _ in NT_BOOKS:
        ch_map = sbl.get(bcode, {})
        if not ch_map:
            raise ValueError(f"Missing NT book {bcode} in SBLGNT")
        for cnum in sorted(ch_map.keys()):
            vlist = ch_map[cnum]
            bible_orig_verses += len(vlist)
            bible_orig_chapters.append({
                "title": f"{en_name} {cnum} ({orig_name})",
                "isSubchapter": cnum > 1,
                "isRtl": False,
                "body": "\n\n".join(f"{v}. {t}" for v, t in vlist),
            })

    bible_orig_payload = {
        "id": "scripture_bible_orig",
        "title": "The Holy Bible (Hebrew, Aramaic & Greek)",
        "author": "Westminster Leningrad Codex (OT) & SBLGNT (NT)",
        "language": "Hebrew, Aramaic & Greek",
        "languageCode": "he_arc_grc",
        "isRtl": False,  # Per-chapter isRtl used (true for OT Hebrew/Aramaic, false for NT Greek)
        "licenseName": "OT: Public Domain | NT: CC BY 4.0",
        "attributionText": (
            "Old Testament (Hebrew & Aramaic): Westminster Leningrad Codex (WLC), Public Domain, "
            "via eBible.org (https://ebible.org/details.php?id=hboWLC). "
            "New Testament (Koine Greek): The Greek New Testament: SBL Edition (SBLGNT), "
            "© 2010 Society of Biblical Literature and Logos Bible Software, "
            "licensed under CC BY 4.0 (https://sblgnt.com; https://ebible.org/details.php?id=grcsbl)."
        ),
        "sourceUrl": "https://ebible.org/details.php?id=hboWLC",
        "verseCount": bible_orig_verses,
        "chapters": bible_orig_chapters,
    }
    b_orig_size, b_orig_sha = write_lbook("bible_orig.lbook", bible_orig_payload)

    # 2) Full Bible — Hindi (IRV Hindi 2019, CC BY-SA 4.0)
    bible_hi_chapters = []
    bible_hi_verses = 0
    for bcode, en_name, _, hi_name in OT_BOOKS + NT_BOOKS:
        ch_map = hin.get(bcode, {})
        if not ch_map:
            raise ValueError(f"Missing book {bcode} in IRV Hindi")
        for cnum in sorted(ch_map.keys()):
            vlist = ch_map[cnum]
            bible_hi_verses += len(vlist)
            bible_hi_chapters.append({
                "title": f"{hi_name} ({en_name}) {cnum}",
                "isSubchapter": cnum > 1,
                "body": "\n\n".join(f"{v}. {t}" for v, t in vlist),
            })

    bible_hi_payload = {
        "id": "scripture_bible_hi",
        "title": "पवित्र बाइबल (IRV हिंदी - 2019)",
        "author": "Bridge Connectivity Solutions Pvt. Ltd.",
        "language": "Hindi",
        "languageCode": "hi",
        "isRtl": False,
        "licenseName": "CC BY-SA 4.0",
        "attributionText": (
            "The Indian Revised Version (IRV) Holy Bible in Hindi — 2019. "
            "Copyright © 2017, 2018, 2019 Bridge Connectivity Solutions Pvt. Ltd. "
            "Licensed under Creative Commons Attribution-ShareAlike 4.0 International (CC BY-SA 4.0). "
            "Source: https://ebible.org/details.php?id=hin2017"
        ),
        "sourceUrl": "https://ebible.org/details.php?id=hin2017",
        "verseCount": bible_hi_verses,
        "chapters": bible_hi_chapters,
    }
    b_hi_size, b_hi_sha = write_lbook("bible_hi.lbook", bible_hi_payload)

    # 3) Torah (Five Books of Moses) — Original Biblical Hebrew (WLC, Public Domain)
    torah_books = OT_BOOKS[:5]
    torah_he_chapters = []
    torah_he_verses = 0
    for bcode, en_name, orig_name, _ in torah_books:
        ch_map = wlc[bcode]
        for cnum in sorted(ch_map.keys()):
            vlist = ch_map[cnum]
            torah_he_verses += len(vlist)
            torah_he_chapters.append({
                "title": f"{orig_name} — {en_name} {cnum}",
                "isSubchapter": cnum > 1,
                "isRtl": True,
                "body": "\n\n".join(f"{v}. {t}" for v, t in vlist),
            })

    torah_he_payload = {
        "id": "scripture_torah_he",
        "title": "Torah — תּוֹרָה (Five Books of Moses)",
        "author": "Westminster Leningrad Codex",
        "language": "Biblical Hebrew",
        "languageCode": "he",
        "isRtl": True,
        "licenseName": "Public Domain",
        "attributionText": (
            "Torah (Genesis–Deuteronomy) from the Westminster Leningrad Codex (WLC), Public Domain. "
            "Source: https://ebible.org/details.php?id=hboWLC"
        ),
        "sourceUrl": "https://ebible.org/details.php?id=hboWLC",
        "verseCount": torah_he_verses,
        "chapters": torah_he_chapters,
    }
    t_he_size, t_he_sha = write_lbook("torah_he.lbook", torah_he_payload)

    # 4) Torah — Hindi (Pentateuch extract of IRV Hindi 2019, CC BY-SA 4.0)
    torah_hi_chapters = []
    torah_hi_verses = 0
    for bcode, en_name, _, hi_name in torah_books:
        ch_map = hin[bcode]
        for cnum in sorted(ch_map.keys()):
            vlist = ch_map[cnum]
            torah_hi_verses += len(vlist)
            torah_hi_chapters.append({
                "title": f"{hi_name} ({en_name}) {cnum}",
                "isSubchapter": cnum > 1,
                "body": "\n\n".join(f"{v}. {t}" for v, t in vlist),
            })

    torah_hi_payload = {
        "id": "scripture_torah_hi",
        "title": "तोराह — मूसा की पाँच पुस्तकें (IRV हिंदी)",
        "author": "Bridge Connectivity Solutions Pvt. Ltd.",
        "language": "Hindi",
        "languageCode": "hi",
        "isRtl": False,
        "licenseName": "CC BY-SA 4.0",
        "attributionText": (
            "Pentateuch (Genesis–Deuteronomy) excerpt from the Indian Revised Version (IRV) "
            "Holy Bible in Hindi — 2019. Copyright © 2017, 2018, 2019 Bridge Connectivity Solutions Pvt. Ltd. "
            "Licensed under Creative Commons Attribution-ShareAlike 4.0 International (CC BY-SA 4.0). "
            "Source: https://ebible.org/details.php?id=hin2017"
        ),
        "sourceUrl": "https://ebible.org/details.php?id=hin2017",
        "verseCount": torah_hi_verses,
        "chapters": torah_hi_chapters,
    }
    t_hi_size, t_hi_sha = write_lbook("torah_hi.lbook", torah_hi_payload)

    return (
        {"assetPath": "religious/bible_orig.lbook", "sizeBytes": b_orig_size, "sha256": b_orig_sha, "chapterCount": len(bible_orig_chapters), "verseCount": bible_orig_verses},
        {"assetPath": "religious/bible_hi.lbook", "sizeBytes": b_hi_size, "sha256": b_hi_sha, "chapterCount": len(bible_hi_chapters), "verseCount": bible_hi_verses},
        {"assetPath": "religious/torah_he.lbook", "sizeBytes": t_he_size, "sha256": t_he_sha, "chapterCount": len(torah_he_chapters), "verseCount": torah_he_verses},
        {"assetPath": "religious/torah_hi.lbook", "sizeBytes": t_hi_size, "sha256": t_hi_sha, "chapterCount": len(torah_hi_chapters), "verseCount": torah_hi_verses},
    )


def build_gita_sanskrit():
    chapters_meta = json.loads(
        download_cached(
            "gita_chapters.json",
            "https://raw.githubusercontent.com/gita/gita/main/data/chapters.json",
        ).decode("utf-8")
    )
    verses_raw = json.loads(
        download_cached(
            "gita_verse.json",
            "https://raw.githubusercontent.com/gita/gita/main/data/verse.json",
        ).decode("utf-8")
    )

    by_ch = defaultdict(list)
    seen = set()
    for v in verses_raw:
        cnum = int(v["chapter_number"])
        vnum = int(v["verse_number"])
        key = (cnum, vnum)
        if key in seen:
            continue
        seen.add(key)
        text = (v.get("text") or "").strip()
        # Normalize excessive blank lines inside verse while preserving exact Devanagari text
        text = re.sub(r"\n{2,}", "\n", text)
        by_ch[cnum].append((vnum, text))

    assert len(by_ch) == 18, f"Expected 18 chapters in Gita, got {len(by_ch)}"
    total_verses = sum(len(v) for v in by_ch.values())

    chapters = []
    meta_map = {int(c["chapter_number"]): c for c in chapters_meta}
    for cnum in range(1, 19):
        m = meta_map[cnum]
        vlist = sorted(by_ch[cnum], key=lambda x: x[0])
        body = "\n\n".join(f"श्लोक {cnum}.{vn}\n{txt}" for vn, txt in vlist)
        chapters.append({
            "title": f"अध्याय {cnum}: {m['name']} ({m['name_meaning']})",
            "isSubchapter": False,
            "body": body,
        })

    payload = {
        "id": "scripture_gita_sa",
        "title": "श्रीमद्भगवद्गीता (Bhagavad Gita)",
        "author": "Vyasa (Traditional Sanskrit Scripture)",
        "language": "Sanskrit",
        "languageCode": "sa",
        "isRtl": False,
        "licenseName": "Public Domain (Unlicense repo)",
        "attributionText": (
            "Original Sanskrit text of the Bhagavad Gita (18 chapters, ancient Public Domain scripture). "
            "Digitized text dataset sourced from https://github.com/gita/gita (The Unlicense). "
            "Note: Copyrighted modern Hindi commentaries/translations are intentionally excluded."
        ),
        "sourceUrl": "https://github.com/gita/gita",
        "verseCount": total_verses,
        "chapters": chapters,
    }
    gz_size, sha = write_lbook("gita_sa.lbook", payload)
    return {
        "assetPath": "religious/gita_sa.lbook",
        "sizeBytes": gz_size,
        "sha256": sha,
        "chapterCount": len(chapters),
        "verseCount": total_verses,
    }


def build_dhammapada_pali():
    chapters = []
    total_verses = 0
    for slug, title in DHP_VAGGA_TITLES:
        url = f"https://raw.githubusercontent.com/suttacentral/bilara-data/published/root/pli/ms/sutta/kn/dhp/{slug}_root-pli-ms.json"
        data = json.loads(download_cached(f"{slug}_root-pli-ms.json", url).decode("utf-8"))

        verses = defaultdict(list)
        for k, val in data.items():
            # e.g., dhp1:1.1, dhp1:0.1 (header)
            if ":0." in k:
                continue
            m = re.match(r"^dhp(\d+):", k)
            if m and val.strip():
                verses[int(m.group(1))].append(val.strip())

        lines = []
        for vnum in sorted(verses.keys()):
            total_verses += 1
            verse_text = "\n".join(verses[vnum])
            lines.append(f"{vnum}.\n{verse_text}")

        chapters.append({
            "title": title,
            "isSubchapter": False,
            "body": "\n\n".join(lines),
        })

    assert len(chapters) == 26, f"Expected 26 vaggas in Dhammapada, got {len(chapters)}"
    assert total_verses == 423, f"Expected 423 verses in Dhammapada, got {total_verses}"

    payload = {
        "id": "scripture_dhammapada_pi",
        "title": "Dhammapada (धम्मपद)",
        "author": "Mahāsaṅgīti Tipiṭaka (SuttaCentral)",
        "language": "Pali",
        "languageCode": "pi",
        "isRtl": False,
        "licenseName": "CC0 1.0 (Public Domain Dedication)",
        "attributionText": (
            "Pāḷi root text from the Mahāsaṅgīti Tipiṭaka Buddhavasse 2500 edition, "
            "published by SuttaCentral in bilara-data under CC0 1.0 Universal (Public Domain Dedication). "
            "Source: https://github.com/suttacentral/bilara-data/tree/published/root/pli/ms/sutta/kn/dhp"
        ),
        "sourceUrl": "https://suttacentral.net/dhp",
        "verseCount": total_verses,
        "chapters": chapters,
    }
    gz_size, sha = write_lbook("dhammapada_pi.lbook", payload)
    return {
        "assetPath": "religious/dhammapada_pi.lbook",
        "sizeBytes": gz_size,
        "sha256": sha,
        "chapterCount": len(chapters),
        "verseCount": total_verses,
    }


def main():
    print("=== Building LUMORA Religious Library Offline Assets ===")
    q_ar = build_quran_arabic()
    q_hi = build_quran_hindi()
    b_orig, b_hi, t_he, t_hi = build_bible_and_torah()
    g_sa = build_gita_sanskrit()
    d_pi = build_dhammapada_pali()

    total_gz = sum(
        x["sizeBytes"] for x in [q_ar, q_hi, b_orig, b_hi, t_he, t_hi, g_sa, d_pi]
    )

    manifest = {
        "schemaVersion": 1,
        "totalAssetBytes": total_gz,
        "categories": [
            {
                "religionId": "islam",
                "name": "Islam",
                "subtitle": "Islamic Sacred Scripture",
                "scriptureId": "scripture_quran",
                "scriptureTitle": "The Holy Quran",
                "originalTitle": "القرآن الكريم",
                "originalLanguageLabel": "Arabic",
                "coverDrawable": "img_scripture_quran",
                "accentColorHex": "#0F5132",
                "secondaryColorHex": "#C8A24A",
                "summary": (
                    "The central religious text of Islam, preserved in 114 surahs and 6,236 ayahs "
                    "in its original Uthmani Arabic script alongside a verified Hindi translation."
                ),
                "editions": [
                    {
                        "languageCode": "ar",
                        "displayLabel": "Original (Arabic)",
                        "shortLabel": "Arabic",
                        "editionTitle": "The Holy Quran — Uthmani Arabic",
                        "available": True,
                        "isRtl": True,
                        "isOriginal": True,
                        "translatorOrEditor": "Tanzil Project (Uthmani text)",
                        "licenseName": "CC BY 3.0",
                        "attribution": "Copyright © 2007–2021 Tanzil Project. Verbatim unmodified copy licensed under CC BY 3.0. Source: https://tanzil.net",
                        "sourceUrl": "https://tanzil.net",
                        "unavailableReason": "",
                        **q_ar,
                    },
                    {
                        "languageCode": "hi",
                        "displayLabel": "Hindi (हिंदी)",
                        "shortLabel": "Hindi",
                        "editionTitle": "क़ुरआन मजीद — हिंदी अनुवाद",
                        "available": True,
                        "isRtl": False,
                        "isOriginal": False,
                        "translatorOrEditor": "Azizul Haq Al-Omari (v1.1.5)",
                        "licenseName": "QuranEnc Open Redistribution",
                        "attribution": "Hindi Translation by Azizul Haq Al-Omari (ID: hindi_omari, v1.1.5, updated 2025-08-05). Source: https://quranenc.com/en/browse/hindi_omari — verbatim unaltered copy, no ads.",
                        "sourceUrl": "https://quranenc.com/en/browse/hindi_omari",
                        "unavailableReason": "",
                        **q_hi,
                    },
                    {
                        "languageCode": "hinglish",
                        "displayLabel": "Hinglish (Roman Hindi)",
                        "shortLabel": "Hinglish",
                        "editionTitle": "Hinglish Edition",
                        "available": False,
                        "isRtl": False,
                        "isOriginal": False,
                        "translatorOrEditor": "",
                        "licenseName": "Not available",
                        "attribution": "",
                        "sourceUrl": "",
                        "unavailableReason": "No verified, complete, openly licensed Hinglish (Roman Hindi) Quran translation permitting offline APK redistribution is currently available.",
                        "assetPath": "",
                        "sizeBytes": 0,
                        "sha256": "",
                        "chapterCount": 0,
                        "verseCount": 0,
                    },
                ],
            },
            {
                "religionId": "christianity",
                "name": "Christianity",
                "subtitle": "Christian Sacred Scripture",
                "scriptureId": "scripture_bible",
                "scriptureTitle": "The Holy Bible",
                "originalTitle": "תַּנַ״ךְ & Καινὴ Διαθήκη",
                "originalLanguageLabel": "Biblical Hebrew, Aramaic & Koine Greek",
                "coverDrawable": "img_scripture_bible",
                "accentColorHex": "#5C1A2A",
                "secondaryColorHex": "#D4AF5A",
                "summary": (
                    "The complete 66-book Bible featuring the Westminster Leningrad Codex (Hebrew & Aramaic "
                    "Old Testament), SBLGNT (Koine Greek New Testament), and the CC BY-SA 4.0 IRV Hindi 2019 edition."
                ),
                "editions": [
                    {
                        "languageCode": "he_arc_grc",
                        "displayLabel": "Original (Hebrew, Aramaic & Greek)",
                        "shortLabel": "Original",
                        "editionTitle": "WLC (OT) & SBLGNT (NT)",
                        "available": True,
                        "isRtl": False,
                        "isOriginal": True,
                        "translatorOrEditor": "Westminster Leningrad Codex & SBL/Logos SBLGNT",
                        "licenseName": "OT: Public Domain | NT: CC BY 4.0",
                        "attribution": "OT: Westminster Leningrad Codex (Public Domain, eBible.org/hboWLC). NT: SBLGNT © 2010 Society of Biblical Literature and Logos Bible Software (CC BY 4.0, sblgnt.com, eBible.org/grcsbl).",
                        "sourceUrl": "https://ebible.org/details.php?id=hboWLC",
                        "unavailableReason": "",
                        **b_orig,
                    },
                    {
                        "languageCode": "hi",
                        "displayLabel": "Hindi (हिंदी)",
                        "shortLabel": "Hindi",
                        "editionTitle": "पवित्र बाइबल — IRV हिंदी (2019)",
                        "available": True,
                        "isRtl": False,
                        "isOriginal": False,
                        "translatorOrEditor": "Bridge Connectivity Solutions Pvt. Ltd.",
                        "licenseName": "CC BY-SA 4.0",
                        "attribution": "Indian Revised Version (IRV) Hindi 2019 © 2017–2019 Bridge Connectivity Solutions Pvt. Ltd. Licensed under CC BY-SA 4.0. Source: https://ebible.org/details.php?id=hin2017",
                        "sourceUrl": "https://ebible.org/details.php?id=hin2017",
                        "unavailableReason": "",
                        **b_hi,
                    },
                    {
                        "languageCode": "hinglish",
                        "displayLabel": "Hinglish (Roman Hindi)",
                        "shortLabel": "Hinglish",
                        "editionTitle": "Hinglish Edition",
                        "available": False,
                        "isRtl": False,
                        "isOriginal": False,
                        "translatorOrEditor": "",
                        "licenseName": "Not available",
                        "attribution": "",
                        "sourceUrl": "",
                        "unavailableReason": "No verified, complete, openly licensed Hinglish (Roman Hindi) Bible translation permitting offline APK redistribution is currently available.",
                        "assetPath": "",
                        "sizeBytes": 0,
                        "sha256": "",
                        "chapterCount": 0,
                        "verseCount": 0,
                    },
                ],
            },
            {
                "religionId": "hinduism",
                "name": "Hinduism",
                "subtitle": "Hindu Sacred Scripture",
                "scriptureId": "scripture_gita",
                "scriptureTitle": "Bhagavad Gita",
                "originalTitle": "श्रीमद्भगवद्गीता",
                "originalLanguageLabel": "Sanskrit",
                "coverDrawable": "img_scripture_gita",
                "accentColorHex": "#8C4212",
                "secondaryColorHex": "#E0B24C",
                "summary": (
                    "The revered 18-chapter philosophical dialogue from the Mahabharata, presented in "
                    "its original Public Domain Sanskrit Devanagari verse text."
                ),
                "editions": [
                    {
                        "languageCode": "sa",
                        "displayLabel": "Original (Sanskrit)",
                        "shortLabel": "Sanskrit",
                        "editionTitle": "श्रीमद्भगवद्गीता — मूल संस्कृत",
                        "available": True,
                        "isRtl": False,
                        "isOriginal": True,
                        "translatorOrEditor": "Traditional Sanskrit Text (gita/gita dataset)",
                        "licenseName": "Public Domain (Unlicense)",
                        "attribution": "Ancient Sanskrit text of the Bhagavad Gita (Public Domain). Digitized dataset from https://github.com/gita/gita (Unlicense). Copyrighted modern commentaries/translations excluded.",
                        "sourceUrl": "https://github.com/gita/gita",
                        "unavailableReason": "",
                        **g_sa,
                    },
                    {
                        "languageCode": "hi",
                        "displayLabel": "Hindi (हिंदी)",
                        "shortLabel": "Hindi",
                        "editionTitle": "Hindi Edition",
                        "available": False,
                        "isRtl": False,
                        "isOriginal": False,
                        "translatorOrEditor": "",
                        "licenseName": "Not available",
                        "attribution": "",
                        "sourceUrl": "",
                        "unavailableReason": "Widely circulated digital Hindi translations (such as Gita Press / Swami Ramsukhdas and Swami Tejomayananda) remain under copyright and do not permit open APK redistribution. No verified, complete, clean public-domain digital Hindi edition was found.",
                        "assetPath": "",
                        "sizeBytes": 0,
                        "sha256": "",
                        "chapterCount": 0,
                        "verseCount": 0,
                    },
                    {
                        "languageCode": "hinglish",
                        "displayLabel": "Hinglish (Roman Hindi)",
                        "shortLabel": "Hinglish",
                        "editionTitle": "Hinglish Edition",
                        "available": False,
                        "isRtl": False,
                        "isOriginal": False,
                        "translatorOrEditor": "",
                        "licenseName": "Not available",
                        "attribution": "",
                        "sourceUrl": "",
                        "unavailableReason": "No verified, complete, openly licensed Hinglish (Roman Hindi) Bhagavad Gita translation exists (only a 15-verse partial draft was located).",
                        "assetPath": "",
                        "sizeBytes": 0,
                        "sha256": "",
                        "chapterCount": 0,
                        "verseCount": 0,
                    },
                ],
            },
            {
                "religionId": "buddhism",
                "name": "Buddhism",
                "subtitle": "Buddhist Sacred Scripture",
                "scriptureId": "scripture_dhammapada",
                "scriptureTitle": "Dhammapada",
                "originalTitle": "धम्मपद / Dhammapada",
                "originalLanguageLabel": "Pali",
                "coverDrawable": "img_scripture_dhammapada",
                "accentColorHex": "#6B4423",
                "secondaryColorHex": "#D9A84E",
                "summary": (
                    "The classic collection of 423 verses across 26 vaggas from the Khuddaka Nikaya, "
                    "sourced from SuttaCentral's CC0 Mahasangiti Pali Tipitaka edition."
                ),
                "editions": [
                    {
                        "languageCode": "pi",
                        "displayLabel": "Original (Pali)",
                        "shortLabel": "Pali",
                        "editionTitle": "Dhammapada — Mahāsaṅgīti Pāḷi",
                        "available": True,
                        "isRtl": False,
                        "isOriginal": True,
                        "translatorOrEditor": "Mahāsaṅgīti Tipiṭaka (SuttaCentral)",
                        "licenseName": "CC0 1.0 (Public Domain)",
                        "attribution": "Mahāsaṅgīti Tipiṭaka Buddhavasse 2500 Pāḷi root text via SuttaCentral bilara-data under CC0 1.0 Universal (Public Domain Dedication). Source: https://suttacentral.net/dhp",
                        "sourceUrl": "https://suttacentral.net/dhp",
                        "unavailableReason": "",
                        **d_pi,
                    },
                    {
                        "languageCode": "hi",
                        "displayLabel": "Hindi (हिंदी)",
                        "shortLabel": "Hindi",
                        "editionTitle": "Hindi Edition",
                        "available": False,
                        "isRtl": False,
                        "isOriginal": False,
                        "translatorOrEditor": "",
                        "licenseName": "Not available",
                        "attribution": "",
                        "sourceUrl": "",
                        "unavailableReason": "SuttaCentral does not publish a Hindi Dhammapada translation, and historical public-domain editions (e.g., Rahul Sankrityayan, 1933) are currently available only as unproofread DjVu/PDF scans rather than verified clean digital text.",
                        "assetPath": "",
                        "sizeBytes": 0,
                        "sha256": "",
                        "chapterCount": 0,
                        "verseCount": 0,
                    },
                    {
                        "languageCode": "hinglish",
                        "displayLabel": "Hinglish (Roman Hindi)",
                        "shortLabel": "Hinglish",
                        "editionTitle": "Hinglish Edition",
                        "available": False,
                        "isRtl": False,
                        "isOriginal": False,
                        "translatorOrEditor": "",
                        "licenseName": "Not available",
                        "attribution": "",
                        "sourceUrl": "",
                        "unavailableReason": "No verified, complete, openly licensed Hinglish (Roman Hindi) Dhammapada translation permitting offline APK redistribution is currently available.",
                        "assetPath": "",
                        "sizeBytes": 0,
                        "sha256": "",
                        "chapterCount": 0,
                        "verseCount": 0,
                    },
                ],
            },
            {
                "religionId": "judaism",
                "name": "Judaism",
                "subtitle": "Jewish Sacred Scripture",
                "scriptureId": "scripture_torah",
                "scriptureTitle": "Torah (Five Books of Moses)",
                "originalTitle": "תּוֹרָה",
                "originalLanguageLabel": "Biblical Hebrew",
                "coverDrawable": "img_scripture_torah",
                "accentColorHex": "#16335B",
                "secondaryColorHex": "#D4AF5A",
                "summary": (
                    "The Five Books of Moses — Genesis (Bereshit), Exodus (Shemot), Leviticus (Vayikra), "
                    "Numbers (Bamidbar), and Deuteronomy (Devarim) — in Biblical Hebrew and Hindi."
                ),
                "editions": [
                    {
                        "languageCode": "he",
                        "displayLabel": "Original (Biblical Hebrew)",
                        "shortLabel": "Hebrew",
                        "editionTitle": "Torah — Westminster Leningrad Codex",
                        "available": True,
                        "isRtl": True,
                        "isOriginal": True,
                        "translatorOrEditor": "Westminster Leningrad Codex (WLC)",
                        "licenseName": "Public Domain",
                        "attribution": "Torah (Genesis–Deuteronomy) from the Westminster Leningrad Codex (WLC), Public Domain. Source: https://ebible.org/details.php?id=hboWLC",
                        "sourceUrl": "https://ebible.org/details.php?id=hboWLC",
                        "unavailableReason": "",
                        **t_he,
                    },
                    {
                        "languageCode": "hi",
                        "displayLabel": "Hindi (हिंदी)",
                        "shortLabel": "Hindi",
                        "editionTitle": "तोराह — IRV हिंदी (2019)",
                        "available": True,
                        "isRtl": False,
                        "isOriginal": False,
                        "translatorOrEditor": "Bridge Connectivity Solutions Pvt. Ltd.",
                        "licenseName": "CC BY-SA 4.0",
                        "attribution": "Pentateuch (Genesis–Deuteronomy) excerpt from the Indian Revised Version (IRV) Hindi 2019 © 2017–2019 Bridge Connectivity Solutions Pvt. Ltd. Licensed under CC BY-SA 4.0. Source: https://ebible.org/details.php?id=hin2017",
                        "sourceUrl": "https://ebible.org/details.php?id=hin2017",
                        "unavailableReason": "",
                        **t_hi,
                    },
                    {
                        "languageCode": "hinglish",
                        "displayLabel": "Hinglish (Roman Hindi)",
                        "shortLabel": "Hinglish",
                        "editionTitle": "Hinglish Edition",
                        "available": False,
                        "isRtl": False,
                        "isOriginal": False,
                        "translatorOrEditor": "",
                        "licenseName": "Not available",
                        "attribution": "",
                        "sourceUrl": "",
                        "unavailableReason": "No verified, complete, openly licensed Hinglish (Roman Hindi) Torah translation permitting offline APK redistribution is currently available.",
                        "assetPath": "",
                        "sizeBytes": 0,
                        "sha256": "",
                        "chapterCount": 0,
                        "verseCount": 0,
                    },
                ],
            },
        ],
    }

    with open(MANIFEST_PATH, "w", encoding="utf-8") as f:
        json.dump(manifest, f, ensure_ascii=False, indent=2)

    print(f"\nDONE! Total compressed scripture assets: {total_gz:,} bytes ({total_gz / (1024*1024):.2f} MB)")
    print(f"Manifest written to: {MANIFEST_PATH}")


if __name__ == "__main__":
    main()
