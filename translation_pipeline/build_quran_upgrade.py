#!/usr/bin/env python3
"""
Builds additional verified offline Quran editions (Urdu, English),
multi-language 114-Surah metadata index, and Public Domain Classical Arabic
Tafsir Ibn Kathir in its 8-volume structure with exact Surah:Ayah mapping.

Strictly keeps existing quran_ar.lbook and quran_hi.lbook UNCHANGED.
Does NOT bundle copyrighted modern English/Urdu/Hindi Tafsir Ibn Kathir editions.
"""

import csv
import gzip
import hashlib
import json
import os
import re
import time
import urllib.request
from collections import defaultdict
from concurrent.futures import ThreadPoolExecutor, as_completed

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
OUT_DIR = os.path.join(ROOT, "app", "src", "main", "assets", "religious")
TAFSIR_OUT_DIR = os.path.join(OUT_DIR, "tafsir")
MANIFEST_PATH = os.path.join(ROOT, "app", "src", "main", "assets", "religious_manifest.json")
CACHE_DIR = os.path.join(ROOT, "translation_pipeline", "religious_sources_cache")
TAFSIR_CACHE_DIR = os.path.join(CACHE_DIR, "ar_tafsir_ibn_kathir")

os.makedirs(OUT_DIR, exist_ok=True)
os.makedirs(TAFSIR_OUT_DIR, exist_ok=True)
os.makedirs(TAFSIR_CACHE_DIR, exist_ok=True)

HEADERS = {"User-Agent": "Mozilla/5.0 LUMORA-ScriptureBuilder/2.0"}

# Standard 114 Surahs: (number, en, ar, hi, ur, ayah_count, revelation, aliases)
SURAH_META = [
    (1, "Al-Fatihah", "الفاتحة", "अल-फ़ातिहा", "الفاتحہ", 7, "Meccan", "fatiha fatha opening"),
    (2, "Al-Baqarah", "البقرة", "अल-बक़रह", "البقرہ", 286, "Medinan", "baqra baqarah cow"),
    (3, "Ali 'Imran", "آل عمران", "आल-ए-इमरान", "آل عمران", 200, "Medinan", "al imran imraan"),
    (4, "An-Nisa", "النساء", "अन-निसा", "النساء", 176, "Medinan", "nisa nisaa women"),
    (5, "Al-Ma'idah", "المائدة", "अल-माइदा", "المائدہ", 120, "Medinan", "maida maidah table"),
    (6, "Al-An'am", "الأنعام", "अल-अनआम", "الانعام", 165, "Meccan", "anam anaam cattle"),
    (7, "Al-A'raf", "الأعراف", "अल-आराफ़", "الاعراف", 206, "Meccan", "araf aaraaf heights"),
    (8, "Al-Anfal", "الأنفال", "अल-अनफ़ाल", "الانفال", 75, "Medinan", "anfal spoils"),
    (9, "At-Tawbah", "التوبة", "अत-तौबा", "التوبہ", 129, "Medinan", "tawba taubah baraah repentance"),
    (10, "Yunus", "يونس", "यूनुस", "یونس", 109, "Meccan", "yoonus jonah"),
    (11, "Hud", "هود", "हूद", "ہود", 123, "Meccan", "hood"),
    (12, "Yusuf", "يوسف", "यूसुफ़", "یوسف", 111, "Meccan", "yousuf joseph"),
    (13, "Ar-Ra'd", "الرعد", "अर-रअद", "الرعد", 43, "Medinan", "rad raad thunder"),
    (14, "Ibrahim", "إبراهيم", "इब्राहीम", "ابراہیم", 52, "Meccan", "ibraheem abraham"),
    (15, "Al-Hijr", "الحجر", "अल-हिज्र", "الحجر", 99, "Meccan", "hijr rocky tract"),
    (16, "An-Nahl", "النحل", "अन-नह्ल", "النحل", 128, "Meccan", "nahl bee"),
    (17, "Al-Isra", "الإسراء", "अल-इसरा", "الاسراء", 111, "Meccan", "isra bani israel night journey"),
    (18, "Al-Kahf", "الكهف", "अल-कहफ़", "الکہف", 110, "Meccan", "kahf cave"),
    (19, "Maryam", "مريم", "मरयम", "مریم", 98, "Meccan", "mariam mary"),
    (20, "Taha", "طه", "ताहा", "طہ", 135, "Meccan", "ta-ha ta ha"),
    (21, "Al-Anbiya", "الأنبياء", "अल-अंबिया", "الانبیاء", 112, "Meccan", "ambiya anbiyaa prophets"),
    (22, "Al-Hajj", "الحج", "अल-हज्ज", "الحج", 78, "Medinan", "haj pilgrimage"),
    (23, "Al-Mu'minun", "المؤمنون", "अल-मुमिनून", "المؤمنون", 118, "Meccan", "muminun mominoon believers"),
    (24, "An-Nur", "النور", "अन-नूर", "النور", 64, "Medinan", "noor light"),
    (25, "Al-Furqan", "الفرقان", "अल-फ़ुरक़ान", "الفرقان", 77, "Meccan", "furqan criterion"),
    (26, "Ash-Shu'ara", "الشعراء", "अश-शुअरा", "الشعراء", 227, "Meccan", "shuara poets"),
    (27, "An-Naml", "النمل", "अन-नम्ल", "النمل", 93, "Meccan", "naml ant"),
    (28, "Al-Qasas", "القصص", "अल-क़सस", "القصص", 88, "Meccan", "qasas stories"),
    (29, "Al-'Ankabut", "العنكبوت", "अल-अनकबूत", "العنکبوت", 69, "Meccan", "ankabut spider"),
    (30, "Ar-Rum", "الروم", "अर-रूम", "الروم", 60, "Meccan", "room romans"),
    (31, "Luqman", "لقمان", "लुक़मान", "لقمان", 34, "Meccan", "luqman"),
    (32, "As-Sajdah", "السجدة", "अस-सज्दा", "السجدہ", 30, "Meccan", "sajda prostration"),
    (33, "Al-Ahzab", "الأحزاب", "अल-अहज़ाब", "الاحزاب", 73, "Medinan", "ahzab confederates"),
    (34, "Saba", "سبأ", "सबा", "سبا", 54, "Meccan", "saba sheba"),
    (35, "Fatir", "فاطر", "फ़ातिर", "فاطر", 45, "Meccan", "fatir originator"),
    (36, "Ya-Sin", "يس", "यासीन", "یس", 83, "Meccan", "yasin yaseen ya sin"),
    (37, "As-Saffat", "الصافات", "अस-साफ़्फ़ात", "الصافات", 182, "Meccan", "saffat"),
    (38, "Sad", "ص", "साद", "ص", 88, "Meccan", "saad"),
    (39, "Az-Zumar", "الزمر", "अज़-ज़ुमर", "الزمر", 75, "Meccan", "zumar troops"),
    (40, "Ghafir", "غافر", "ग़ाफ़िर", "غافر", 85, "Meccan", "ghafir mumin forgiver"),
    (41, "Fussilat", "فصلت", "फ़ुस्सिलत", "فصلت", 54, "Meccan", "fussilat ha mim"),
    (42, "Ash-Shuraa", "الشورى", "अश-शूरा", "الشوریٰ", 53, "Meccan", "shura consultation"),
    (43, "Az-Zukhruf", "الزخرف", "अज़-ज़ुख़रुफ़", "الزخرف", 89, "Meccan", "zukhruf gold"),
    (44, "Ad-Dukhan", "الدخان", "अद-दुख़ान", "الدخان", 59, "Meccan", "dukhan smoke"),
    (45, "Al-Jathiyah", "الجاثية", "अल-जासिया", "الجاثیہ", 37, "Meccan", "jathiya kneeling"),
    (46, "Al-Ahqaf", "الأحقاف", "अल-अहक़ाफ़", "الاحقاف", 35, "Meccan", "ahqaf dunes"),
    (47, "Muhammad", "محمد", "मुहम्मद", "محمد", 38, "Medinan", "mohammad mohammed"),
    (48, "Al-Fath", "الفتح", "अल-फ़त्ह", "الفتح", 29, "Medinan", "fath victory"),
    (49, "Al-Hujurat", "الحجرات", "अल-हुजुरात", "الحجرات", 18, "Medinan", "hujurat rooms"),
    (50, "Qaf", "ق", "क़ाफ़", "ق", 45, "Meccan", "qaaf"),
    (51, "Adh-Dhariyat", "الذاريات", "अज़-ज़ारियात", "الذاریات", 60, "Meccan", "dhariyat zariyat"),
    (52, "At-Tur", "الطور", "अत-तूर", "الطور", 49, "Meccan", "toor mount"),
    (53, "An-Najm", "النجم", "अन-नज्म", "النجم", 62, "Meccan", "najm star"),
    (54, "Al-Qamar", "القمر", "अल-क़मर", "القمر", 55, "Meccan", "qamar moon"),
    (55, "Ar-Rahman", "الرحمن", "अर-रहमान", "الرحمٰن", 78, "Medinan", "rahman rehman"),
    (56, "Al-Waqi'ah", "الواقعة", "अल-वाक़िआ", "الواقعہ", 96, "Meccan", "waqia waqiah inevitable"),
    (57, "Al-Hadid", "الحديد", "अल-हदीद", "الحدید", 29, "Medinan", "hadid iron"),
    (58, "Al-Mujadila", "المجادلة", "अल-मुजादला", "المجادلہ", 22, "Medinan", "mujadilah"),
    (59, "Al-Hashr", "الحشر", "अल-हश्र", "الحشر", 24, "Medinan", "hashr exile"),
    (60, "Al-Mumtahanah", "الممتحنة", "अल-मुम्तहना", "الممتحنہ", 13, "Medinan", "mumtahanah"),
    (61, "As-Saf", "الصف", "अस-सफ़", "الصف", 14, "Medinan", "saff ranks"),
    (62, "Al-Jumu'ah", "الجمعة", "अल-जुमुआ", "الجمعہ", 11, "Medinan", "jumuah jumma friday"),
    (63, "Al-Munafiqun", "المنافقون", "अल-मुनाफ़िक़ून", "المنافقون", 11, "Medinan", "munafiqun hypocrites"),
    (64, "At-Taghabun", "التغابن", "अत-तग़ाबुन", "التغابن", 18, "Medinan", "taghabun"),
    (65, "At-Talaq", "الطلاق", "अत-तलाक़", "الطلاق", 12, "Medinan", "talaq divorce"),
    (66, "At-Tahrim", "التحريم", "अत-तहरीम", "التحریم", 12, "Medinan", "tahrim"),
    (67, "Al-Mulk", "الملك", "अल-मुल्क", "الملک", 30, "Meccan", "mulk tabarak sovereignty"),
    (68, "Al-Qalam", "القلم", "अल-क़लम", "القلم", 52, "Meccan", "qalam pen"),
    (69, "Al-Haqqah", "الحاقة", "अल-हाक़्क़ा", "الحاقہ", 52, "Meccan", "haqqah reality"),
    (70, "Al-Ma'arij", "المعارج", "अल-मआरिज", "المعارج", 44, "Meccan", "maarij"),
    (71, "Nuh", "نوح", "नूह", "نوح", 28, "Meccan", "nooh noah"),
    (72, "Al-Jinn", "الجن", "अल-जिन्न", "الجن", 28, "Meccan", "jinn jin"),
    (73, "Al-Muzzammil", "المزمل", "अल-मुज़म्मिल", "المزمل", 20, "Meccan", "muzammil muzzammil"),
    (74, "Al-Muddaththir", "المدثر", "अल-मुद्दस्सिर", "المدثر", 56, "Meccan", "mudassir muddaththir"),
    (75, "Al-Qiyamah", "القيامة", "अल-क़ियामा", "القیامہ", 40, "Meccan", "qiyamah resurrection"),
    (76, "Al-Insan", "الإنسان", "अल-इनसान", "الدھر", 31, "Medinan", "insan dahr man"),
    (77, "Al-Mursalat", "المرسلات", "अल-मुरसलात", "المرسلات", 50, "Meccan", "mursalat"),
    (78, "An-Naba", "النبأ", "अन-नबा", "النبأ", 40, "Meccan", "naba amma"),
    (79, "An-Nazi'at", "النازعات", "अन-नाज़िआत", "النازعات", 46, "Meccan", "naziat"),
    (80, "'Abasa", "عبس", "अबस", "عبس", 42, "Meccan", "abasa frowned"),
    (81, "At-Takwir", "التكوير", "अत-तकवीर", "التکویر", 29, "Meccan", "takwir"),
    (82, "Al-Infitar", "الانفطار", "अल-इनफ़ितार", "الانفطار", 19, "Meccan", "infitar"),
    (83, "Al-Mutaffifin", "المطففين", "अल-मुतफ़्फ़िफ़ीन", "المطففین", 36, "Meccan", "mutaffifin"),
    (84, "Al-Inshiqaq", "الانشقاق", "अल-इनशिक़ाक़", "الانشقاق", 25, "Meccan", "inshiqaq"),
    (85, "Al-Buruj", "البروج", "अल-बुरूज", "البروج", 22, "Meccan", "buruj"),
    (86, "At-Tariq", "الطارق", "अत-तारिक़", "الطارق", 17, "Meccan", "tariq"),
    (87, "Al-A'la", "الأعلى", "अल-आला", "الاعلیٰ", 19, "Meccan", "ala aala most high"),
    (88, "Al-Ghashiyah", "الغاشية", "अल-ग़ाशिया", "الغاشیہ", 26, "Meccan", "ghashiyah"),
    (89, "Al-Fajr", "الفجر", "अल-फ़ज्र", "الفجر", 30, "Meccan", "fajr dawn"),
    (90, "Al-Balad", "البلد", "अल-बलद", "البلد", 20, "Meccan", "balad city"),
    (91, "Ash-Shams", "الشمس", "अश-शम्स", "الشمس", 15, "Meccan", "shams sun"),
    (92, "Al-Layl", "الليل", "अल-लैल", "اللیل", 21, "Meccan", "lail layl night"),
    (93, "Ad-Duhaa", "الضحى", "अज़-ज़ुहा", "الضحیٰ", 11, "Meccan", "duha zuha morning"),
    (94, "Ash-Sharh", "الشرح", "अश-शर्ह", "الم نشرح", 8, "Meccan", "sharh inshirah"),
    (95, "At-Tin", "التين", "अत-तीन", "التین", 8, "Meccan", "teen tin fig"),
    (96, "Al-'Alaq", "العلق", "अल-अलक़", "العلق", 19, "Meccan", "alaq iqra clot"),
    (97, "Al-Qadr", "القدر", "अल-क़द्र", "القدر", 5, "Meccan", "qadr power"),
    (98, "Al-Bayyinah", "البينة", "अल-बय्यिना", "البینہ", 8, "Medinan", "bayyinah"),
    (99, "Az-Zalzalah", "الزلزلة", "अज़-ज़लज़ला", "الزلزلہ", 8, "Medinan", "zalzalah earthquake"),
    (100, "Al-'Adiyat", "العاديات", "अल-आदियात", "العادیات", 11, "Meccan", "adiyat"),
    (101, "Al-Qari'ah", "القارعة", "अल-क़ारिआ", "القارعہ", 11, "Meccan", "qariah"),
    (102, "At-Takathur", "التكاثر", "अत-तकासुर", "التکاثر", 8, "Meccan", "takathur takasur"),
    (103, "Al-'Asr", "العصر", "अल-अस्र", "العصر", 3, "Meccan", "asr time"),
    (104, "Al-Humazah", "الهمزة", "अल-हुमज़ा", "الہمزہ", 9, "Meccan", "humazah"),
    (105, "Al-Fil", "الفيل", "अल-फ़ील", "الفیل", 5, "Meccan", "feel fil elephant"),
    (106, "Quraysh", "قريش", "क़ुरैश", "قریش", 4, "Meccan", "quraish quraish"),
    (107, "Al-Ma'un", "الماعون", "अल-माऊन", "الماعون", 7, "Meccan", "maun"),
    (108, "Al-Kawthar", "الكوثر", "अल-कौसर", "الکوثر", 3, "Meccan", "kauthar kausar abundance"),
    (109, "Al-Kafirun", "الكافرون", "अल-काफ़िरून", "الکافرون", 6, "Meccan", "kafirun disbelievers"),
    (110, "An-Nasr", "النصر", "अन-नस्र", "النصر", 3, "Medinan", "nasr victory"),
    (111, "Al-Masad", "المسد", "अल-मसद", "اللہب", 5, "Meccan", "masad lahab"),
    (112, "Al-Ikhlas", "الإخلاص", "अल-इख़लास", "الاخلاص", 4, "Meccan", "ikhlas qul huwallah sincerity"),
    (113, "Al-Falaq", "الفلق", "अल-फ़लक़", "الفلق", 5, "Meccan", "falaq daybreak"),
    (114, "An-Nas", "الناس", "अन-नास", "الناس", 6, "Meccan", "naas nas mankind"),
]

# Classical 8-volume division (Dar Taybah / Sami ibn Muhammad Salamah standard layout)
TAFSIR_VOLUMES = [
    (1, "Volume 1 (Surahs 1–2)", "المجلد الأول (الفاتحة – البقرة)", 1, 2),
    (2, "Volume 2 (Surahs 3–4)", "المجلد الثاني (آل عمران – النساء)", 3, 4),
    (3, "Volume 3 (Surahs 5–7)", "المجلد الثالث (المائدة – الأعراف)", 5, 7),
    (4, "Volume 4 (Surahs 8–16)", "المجلد الرابع (الأنفال – النحل)", 8, 16),
    (5, "Volume 5 (Surahs 17–23)", "المجلد الخامس (الإسراء – المؤمنون)", 17, 23),
    (6, "Volume 6 (Surahs 24–38)", "المجلد السادس (النور – ص)", 24, 38),
    (7, "Volume 7 (Surahs 39–56)", "المجلد السابع (الزمر – الواقعة)", 39, 56),
    (8, "Volume 8 (Surahs 57–114)", "المجلد الثامن (الحديد – الناس)", 57, 114),
]


def download_cached(path, url):
    if os.path.exists(path) and os.path.getsize(path) > 0:
        with open(path, "rb") as f:
            return f.read()
    for attempt in range(3):
        try:
            req = urllib.request.Request(url, headers=HEADERS)
            with urllib.request.urlopen(req, timeout=40) as r:
                data = r.read()
            with open(path, "wb") as f:
                f.write(data)
            return data
        except Exception as e:
            if attempt == 2:
                raise
            time.sleep(1.2 * (attempt + 1))


def write_gz_json(path, payload):
    raw = json.dumps(payload, ensure_ascii=False, separators=(",", ":")).encode("utf-8")
    compressed = gzip.compress(raw, compresslevel=9)
    with open(path, "wb") as f:
        f.write(compressed)
    sha = hashlib.sha256(compressed).hexdigest()
    return len(raw), len(compressed), sha


def build_surah_metadata():
    items = []
    for num, en, ar, hi, ur, ayahs, rev, aliases in SURAH_META:
        items.append({
            "number": num,
            "en": en,
            "ar": ar,
            "hi": hi,
            "ur": ur,
            "ayahCount": ayahs,
            "revelation": rev,
            "aliases": aliases,
        })
    out_path = os.path.join(OUT_DIR, "surah_metadata.json")
    with open(out_path, "w", encoding="utf-8") as f:
        json.dump({"surahs": items}, f, ensure_ascii=False, separators=(",", ":"))
    print(f"Wrote surah_metadata.json: {os.path.getsize(out_path):,} bytes ({len(items)} surahs)")


def build_quranenc_edition(lang_code, trans_key, version, out_filename, title, author, is_rtl, note_label, chapter_prefix_fn):
    csv_path = os.path.join(CACHE_DIR, f"quran_{trans_key}_{version}.csv")
    url = f"https://quranenc.com/downloads/csv/{trans_key}_{version}-csv.1.csv"
    print(f"Fetching QuranEnc {trans_key} ({version}) ...")
    raw = download_cached(csv_path, url).decode("utf-8-sig")
    lines = raw.splitlines()
    start_idx = 0
    for idx, ln in enumerate(lines):
        if ln.startswith("id,sura,aya,"):
            start_idx = idx
            break
    suras = defaultdict(list)
    for row in csv.DictReader(lines[start_idx:]):
        s_str = (row.get("sura") or "").strip()
        a_str = (row.get("aya") or "").strip()
        text = (row.get("translation") or "").strip()
        fn = (row.get("footnotes") or "").strip()
        if not (s_str.isdigit() and a_str.isdigit()):
            continue
        entry = f"{a_str}. {text}"
        if fn:
            entry += f"\n[{note_label}: {fn}]"
        suras[int(s_str)].append((int(a_str), entry))

    assert len(suras) == 114, f"{trans_key}: expected 114 surahs, got {len(suras)}"
    total_verses = sum(len(v) for v in suras.values())
    assert total_verses == 6236, f"{trans_key}: expected 6236 ayahs, got {total_verses}"

    chapters = []
    for num, en, ar, hi, ur, expected_ayahs, _, _ in SURAH_META:
        vlist = sorted(suras[num], key=lambda x: x[0])
        assert len(vlist) == expected_ayahs, f"{trans_key} surah {num}: expected {expected_ayahs}, got {len(vlist)}"
        body = "\n\n".join(x[1] for x in vlist)
        chapters.append({
            "title": chapter_prefix_fn(num, en, ar, hi, ur),
            "isSubchapter": False,
            "isRtl": is_rtl,
            "body": body,
        })

    payload = {
        "id": f"scripture_quran_{lang_code}",
        "title": title,
        "author": author,
        "language": lang_code.upper(),
        "languageCode": lang_code,
        "isRtl": is_rtl,
        "licenseName": f"QuranEnc Open Redistribution ({version})",
        "attributionText": (
            f"{title} — {author} (Translation ID: {trans_key}, Version: {version}). "
            f"Source: https://quranenc.com/en/browse/{trans_key} — verbatim unaltered copy, no advertisements."
        ),
        "sourceUrl": f"https://quranenc.com/en/browse/{trans_key}",
        "verseCount": total_verses,
        "chapters": chapters,
    }
    raw_sz, gz_sz, sha = write_gz_json(os.path.join(OUT_DIR, out_filename), payload)
    print(f"Wrote {out_filename}: raw={raw_sz:,} B, gz={gz_sz:,} B, surahs=114, ayahs={total_verses}, sha={sha[:12]}")
    return {
        "assetPath": f"religious/{out_filename}",
        "sizeBytes": gz_sz,
        "sha256": sha,
        "chapterCount": 114,
        "verseCount": total_verses,
    }


def fetch_tafsir_surah(snum):
    p = os.path.join(TAFSIR_CACHE_DIR, f"{snum}.json")
    url = f"https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@main/tafsir/ar-tafsir-ibn-kathir/{snum}.json"
    data = download_cached(p, url)
    return snum, json.loads(data.decode("utf-8"))


def build_tafsir_ibn_kathir_arabic():
    print("Fetching all 114 surahs of Public Domain Arabic Tafsir Ibn Kathir ...")
    surah_data = {}
    with ThreadPoolExecutor(max_workers=10) as ex:
        futs = [ex.submit(fetch_tafsir_surah, s) for s in range(1, 115)]
        for f in as_completed(futs):
            snum, payload = f.result()
            surah_data[snum] = payload
    print(f"Fetched {len(surah_data)}/114 surahs of Tafsir Ibn Kathir (Arabic).")

    # Compact mapping: surahNum -> list of [startAyah, endAyah, volumeNum, chapterIndexInVol]
    tafsir_mapping = {}
    volumes_meta = []
    total_sections = 0
    total_gz_bytes = 0
    total_ayahs_mapped = 0

    meta_by_num = {m[0]: m for m in SURAH_META}

    for vol_num, vol_title, vol_ar, s_start, s_end in TAFSIR_VOLUMES:
        chapters = []
        for snum in range(s_start, s_end + 1):
            _, en_name, ar_name, _, _, expected_ayahs, _, _ = meta_by_num[snum]
            entries = sorted(surah_data[snum], key=lambda x: int(x["ayah"]))
            # Deduplicate consecutive identical tafsir blocks into exact ayah ranges!
            groups = []
            for item in entries:
                ayah_num = int(item["ayah"])
                text = (item.get("text") or "").strip()
                if not text:
                    continue
                if groups and groups[-1]["text"] == text:
                    groups[-1]["end"] = ayah_num
                else:
                    groups.append({"start": ayah_num, "end": ayah_num, "text": text})

            ranges = []
            for g in groups:
                ch_idx = len(chapters)
                start_a, end_a = g["start"], g["end"]
                ayah_label = f"{start_a}" if start_a == end_a else f"{start_a}–{end_a}"
                chapters.append({
                    "title": f"سورة {ar_name} ({en_name}) — الآية {ayah_label}",
                    "isSubchapter": (start_a > 1),
                    "isRtl": True,
                    "surah": snum,
                    "startAyah": start_a,
                    "endAyah": end_a,
                    "body": g["text"],
                })
                ranges.append([start_a, end_a, vol_num, ch_idx])
                total_ayahs_mapped += (end_a - start_a + 1)

            tafsir_mapping[str(snum)] = ranges
            total_sections += len(groups)

        vol_filename = f"ibn_kathir_ar_v{vol_num}.lbook"
        vol_payload = {
            "id": f"tafsir_ibn_kathir_ar_v{vol_num}",
            "title": f"Tafsir Ibn Kathir — {vol_title}",
            "arabicTitle": f"تفسير ابن كثير — {vol_ar}",
            "author": "Hafiz Ibn Kathir (d. 774 AH / 1373 CE)",
            "language": "Arabic",
            "languageCode": "ar",
            "isRtl": True,
            "volumeNumber": vol_num,
            "surahStart": s_start,
            "surahEnd": s_end,
            "licenseName": "Public Domain",
            "attributionText": (
                "Classical Arabic Tafsir al-Qur'an al-Azim by Hafiz Imad ad-Din Isma'il ibn Kathir "
                "(d. 774 AH / 1373 CE) — Public Domain. Structured in 8 volumes matching the classical "
                "Dar Taybah surah layout. Digitized text via QUL/Tarteel (Resource #22) & spa5k/tafsir_api."
            ),
            "sourceUrl": "https://qul.tarteel.ai/resources/tafsir/22",
            "verseCount": sum(meta_by_num[s][5] for s in range(s_start, s_end + 1)),
            "chapters": chapters,
        }
        raw_sz, gz_sz, sha = write_gz_json(os.path.join(TAFSIR_OUT_DIR, vol_filename), vol_payload)
        total_gz_bytes += gz_sz
        print(
            f"  Wrote {vol_filename}: raw={raw_sz:,} B, gz={gz_sz:,} B, "
            f"sections={len(chapters)}, surahs={s_start}-{s_end}"
        )
        volumes_meta.append({
            "volumeNumber": vol_num,
            "title": vol_title,
            "arabicTitle": vol_ar,
            "surahStart": s_start,
            "surahEnd": s_end,
            "sectionCount": len(chapters),
            "assetPath": f"religious/tafsir/{vol_filename}",
            "sizeBytes": gz_sz,
            "sha256": sha,
        })

    # Write compact ayah->(vol, chIdx) lookup table
    idx_path = os.path.join(TAFSIR_OUT_DIR, "ibn_kathir_ar_index.json")
    with open(idx_path, "w", encoding="utf-8") as f:
        json.dump(tafsir_mapping, f, ensure_ascii=False, separators=(",", ":"))
    idx_size = os.path.getsize(idx_path)
    print(
        f"DONE Tafsir Ibn Kathir (Arabic): 8 volumes, {total_sections} deduplicated commentary sections, "
        f"{total_ayahs_mapped} ayahs mapped, total gz={total_gz_bytes:,} B ({total_gz_bytes/(1024*1024):.2f} MB), "
        f"index={idx_size:,} B"
    )
    return volumes_meta, total_gz_bytes, total_sections, idx_size


def update_manifest(ur_info, en_info, tafsir_vols, tafsir_total_bytes, tafsir_sections, idx_size):
    with open(MANIFEST_PATH, "r", encoding="utf-8") as f:
        manifest = json.load(f)

    islam = next(c for c in manifest["categories"] if c["religionId"] == "islam")
    # Preserve existing Arabic & Hindi editions UNCHANGED!
    existing_ar = next(e for e in islam["editions"] if e["languageCode"] == "ar")
    existing_hi = next(e for e in islam["editions"] if e["languageCode"] == "hi")

    islam["editions"] = [
        existing_ar,
        existing_hi,
        {
            "languageCode": "ur",
            "displayLabel": "Urdu (اردو)",
            "shortLabel": "Urdu",
            "editionTitle": "ترجمۂ قرآن مجید — محمد جوناگڑھی",
            "available": True,
            "isRtl": True,
            "isOriginal": False,
            "translatorOrEditor": "Maulana Muhammad Junagarhi (v1.1.3)",
            "licenseName": "QuranEnc Open Redistribution",
            "attribution": (
                "Urdu Translation of the meanings of the Noble Qur'an by Maulana Muhammad Junagarhi "
                "(Translation ID: urdu_junagarhi, Version: v1.1.3, updated 2025-08-13). "
                "Source: https://quranenc.com/en/browse/urdu_junagarhi — verbatim unaltered copy, no ads."
            ),
            "sourceUrl": "https://quranenc.com/en/browse/urdu_junagarhi",
            "unavailableReason": "",
            **ur_info,
        },
        {
            "languageCode": "en",
            "displayLabel": "English",
            "shortLabel": "English",
            "editionTitle": "The Noble Quran — Saheeh International",
            "available": True,
            "isRtl": False,
            "isOriginal": False,
            "translatorOrEditor": "Saheeh International / Noor International Center (v1.1.2)",
            "licenseName": "QuranEnc Open Redistribution",
            "attribution": (
                "English Translation of the meanings of the Noble Qur'an — Saheeh International / "
                "Noor International Center (Translation ID: english_saheeh, Version: v1.1.2, updated 2025-06-24). "
                "Source: https://quranenc.com/en/browse/english_saheeh — verbatim unaltered copy, no ads."
            ),
            "sourceUrl": "https://quranenc.com/en/browse/english_saheeh",
            "unavailableReason": "",
            **en_info,
        },
        {
            "languageCode": "hinglish",
            "displayLabel": "Hinglish (Roman Hindi)",
            "shortLabel": "Hinglish",
            "editionTitle": "Hinglish Translation",
            "available": False,
            "isRtl": False,
            "isOriginal": False,
            "translatorOrEditor": "",
            "licenseName": "Not available",
            "attribution": "",
            "sourceUrl": "",
            "unavailableReason": (
                "No verified, complete, meaning-based Hinglish (Roman Hindi) Quran translation permitting "
                "offline APK redistribution was found. Pronunciation transliteration is intentionally not "
                "substituted for translation."
            ),
            "assetPath": "",
            "sizeBytes": 0,
            "sha256": "",
            "chapterCount": 0,
            "verseCount": 0,
        },
        {
            "languageCode": "roman_urdu",
            "displayLabel": "Roman Urdu",
            "shortLabel": "Roman Urdu",
            "editionTitle": "Roman Urdu Translation",
            "available": False,
            "isRtl": False,
            "isOriginal": False,
            "translatorOrEditor": "",
            "licenseName": "Not available",
            "attribution": "",
            "sourceUrl": "",
            "unavailableReason": (
                "No verified, complete, openly licensed Roman Urdu Quran translation with explicit APK "
                "redistribution permission is currently available."
            ),
            "assetPath": "",
            "sizeBytes": 0,
            "sha256": "",
            "chapterCount": 0,
            "verseCount": 0,
        },
    ]

    # Attach Tafsir Ibn Kathir metadata under manifest["companionBooks"]
    manifest["companionBooks"] = [
        {
            "religionId": "islam",
            "bookId": "tafsir_ibn_kathir",
            "title": "Tafsir Ibn Kathir",
            "arabicTitle": "تفسير ابن كثير",
            "author": "Hafiz Ibn Kathir (d. 774 AH / 1373 CE)",
            "description": (
                "An essential companion for deeper understanding of the Quran. Explore detailed explanations, "
                "historical context and scholarly commentary on Quranic verses."
            ),
            "indexAssetPath": "religious/tafsir/ibn_kathir_ar_index.json",
            "editions": [
                {
                    "languageCode": "ar",
                    "displayLabel": "Original (Arabic)",
                    "shortLabel": "Arabic",
                    "editionTitle": "تفسير القرآن العظيم — 8 Volumes",
                    "available": True,
                    "isRtl": True,
                    "isOriginal": True,
                    "translatorOrEditor": "Hafiz Imad ad-Din Isma'il ibn Kathir",
                    "licenseName": "Public Domain",
                    "attribution": (
                        "Classical Arabic Tafsir al-Qur'an al-Azim by Hafiz Ibn Kathir (d. 774 AH / 1373 CE) "
                        "— Public Domain. Organized into 8 classical volumes (Dar Taybah surah layout). "
                        "Digitized source: https://qul.tarteel.ai/resources/tafsir/22 (via spa5k/tafsir_api)."
                    ),
                    "sourceUrl": "https://qul.tarteel.ai/resources/tafsir/22",
                    "unavailableReason": "",
                    "volumeCount": len(tafsir_vols),
                    "sectionCount": tafsir_sections,
                    "sizeBytes": tafsir_total_bytes + idx_size,
                    "volumes": tafsir_vols,
                },
                {
                    "languageCode": "en",
                    "displayLabel": "English",
                    "shortLabel": "English",
                    "editionTitle": "English Edition",
                    "available": False,
                    "isRtl": False,
                    "isOriginal": False,
                    "translatorOrEditor": "Darussalam Publishers (copyrighted)",
                    "licenseName": "All Rights Reserved",
                    "attribution": "",
                    "sourceUrl": "https://qul.tarteel.ai/resources/tafsir/35",
                    "unavailableReason": (
                        "The widely distributed English abridged Tafsir Ibn Kathir is copyrighted by "
                        "Darussalam Publishers & Distributors (Riyadh) and requires publisher permission "
                        "before embedding or redistributing inside an app."
                    ),
                    "volumeCount": 0,
                    "sectionCount": 0,
                    "sizeBytes": 0,
                    "volumes": [],
                },
                {
                    "languageCode": "ur",
                    "displayLabel": "Urdu (اردو)",
                    "shortLabel": "Urdu",
                    "editionTitle": "Urdu Edition",
                    "available": False,
                    "isRtl": True,
                    "isOriginal": False,
                    "translatorOrEditor": "",
                    "licenseName": "All Rights Reserved",
                    "attribution": "",
                    "sourceUrl": "https://qul.tarteel.ai/resources/tafsir/30",
                    "unavailableReason": (
                        "Available digital Urdu Tafsir Ibn Kathir editions (including QUL #30) are flagged "
                        "as 'Permission required / All rights reserved' and cannot be legally bundled without "
                        "explicit publisher authorization."
                    ),
                    "volumeCount": 0,
                    "sectionCount": 0,
                    "sizeBytes": 0,
                    "volumes": [],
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
                    "unavailableReason": (
                        "No complete, verified, openly licensed digital Hindi edition of Tafsir Ibn Kathir "
                        "permitting offline APK redistribution is currently available."
                    ),
                    "volumeCount": 0,
                    "sectionCount": 0,
                    "sizeBytes": 0,
                    "volumes": [],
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
                    "unavailableReason": (
                        "No complete, authorized Hinglish (Roman Hindi) edition of Tafsir Ibn Kathir exists."
                    ),
                    "volumeCount": 0,
                    "sectionCount": 0,
                    "sizeBytes": 0,
                    "volumes": [],
                },
            ],
        }
    ]

    # Recompute totalAssetBytes across all scriptures + tafsir
    scripture_bytes = sum(
        e.get("sizeBytes", 0)
        for c in manifest["categories"]
        for e in c["editions"]
        if e.get("available")
    )
    manifest["schemaVersion"] = 2
    manifest["totalAssetBytes"] = scripture_bytes + tafsir_total_bytes + idx_size

    with open(MANIFEST_PATH, "w", encoding="utf-8") as f:
        json.dump(manifest, f, ensure_ascii=False, indent=2)
    print(f"Updated {MANIFEST_PATH} (schemaVersion=2, totalAssetBytes={manifest['totalAssetBytes']:,})")


def main():
    build_surah_metadata()
    ur_info = build_quranenc_edition(
        lang_code="ur",
        trans_key="urdu_junagarhi",
        version="v1.1.3",
        out_filename="quran_ur.lbook",
        title="قرآن مجید (اردو ترجمہ — محمد جوناگڑھی)",
        author="Maulana Muhammad Junagarhi (via QuranEnc.com)",
        is_rtl=True,
        note_label="حاشیہ",
        chapter_prefix_fn=lambda n, en, ar, hi, ur: f"سورۃ {n}: {ur} ({en})",
    )
    en_info = build_quranenc_edition(
        lang_code="en",
        trans_key="english_saheeh",
        version="v1.1.2",
        out_filename="quran_en.lbook",
        title="The Noble Quran (English — Saheeh International)",
        author="Saheeh International / Noor International Center (via QuranEnc.com)",
        is_rtl=False,
        note_label="Note",
        chapter_prefix_fn=lambda n, en, ar, hi, ur: f"Surah {n}: {en} ({ar})",
    )
    tafsir_vols, tafsir_bytes, tafsir_sections, idx_size = build_tafsir_ibn_kathir_arabic()
    update_manifest(ur_info, en_info, tafsir_vols, tafsir_bytes, tafsir_sections, idx_size)


if __name__ == "__main__":
    main()
