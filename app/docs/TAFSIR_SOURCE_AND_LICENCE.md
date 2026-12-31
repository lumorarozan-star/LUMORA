# Quran Commentary Sources, Redistribution Rights & Asset Verification

This document records the licensing verification, source provenance, asset inventory, and integrity audit results for the Quran commentary books bundled in the **LUMORA** offline digital library.

> **Important Distinction:** *Tazkirul Quran — English* and *Al-Mukhtasar — Hindi* are **two completely separate, independent Quran commentary works** from different authors and publishers. They are **NOT** translations of one another and are stored, indexed, credited, and tracked separately.

---

## 1. Removal of *Tafsir Ibn Kathir*

The previously bundled *Tafsir Ibn Kathir* assets (all 18 `ibn_kathir_*` volume and index files) were removed from the APK and replaced with legally verified, redistributable commentaries. No `ibn_kathir_*` assets, manifest records, or reader references remain in the project.

---

## 2. *Tazkirul Quran — English* (Maulana Wahiduddin Khan)

### Source & Licence Verification
- **Title:** *Tazkirul Quran* (*Quran Commentary*) — English Edition
- **Author:** Maulana Wahiduddin Khan
- **Translator:** Prof. Farida Khanam
- **Publishers:** Goodword Books (first published 2011; reprinted 2024; ISBN `978-81-7898-746-0`), A-21, Sector 4, NOIDA-201301, Delhi-NCR (`info@goodwordbooks.com`) & CPS International, 1, Nizamuddin West Market, New Delhi-110 013 (`info@cpsglobal.org`)
- **Official Source URL:** `https://www.cpsglobal.org/download-quran`
- **Official Source PDF:** `https://cpsglobal.org/sites/default/files/2025-01/Quran-Commentary.pdf` (`23,303,894 B`, SHA-256 `e7a3c08bb0b4bac952f52fbfa6a553bd83b0ed2540b339c89da352147f3f6a71`)
- **Structured Dataset Cross-Reference:** `spa5k/tafsir_api` (`en-tazkirul-quran`), cross-verified verbatim against the official PDF.
- **Redistribution Status:** **Verified & Bundled.** The official PDF copyright notice states verbatim: *"This translation and commentary of the Quran is copyright free."*

### Attribution Text
> Tazkirul Quran (Quran Commentary) by Maulana Wahiduddin Khan, translated by Prof. Farida Khanam. First published by Goodword Books (2011; reprinted 2024), ISBN 978-81-7898-746-0. Goodword Books, A-21, Sector 4, NOIDA-201301, Delhi-NCR (info@goodwordbooks.com) & CPS International, 1, Nizamuddin West Market, New Delhi-110 013 (info@cpsglobal.org). Official PDF copyright notice states verbatim: "This translation and commentary of the Quran is copyright free." Source: https://cpsglobal.org/sites/default/files/2025-01/Quran-Commentary.pdf

---

## 3. *Tazkirul Quran — Hindi* (Pending Written Permission — Not Bundled)

- **Commercial Print Listing:** `https://www.goodwordbooks.com/collections/quran-commentaries/products/tazkirul-quran-hindi-tr-maulana-wahiduddin-khan` (ISBN `978-93-91969-16-5`)
- **Examined PDF:** `Tazkirul-Quran-Hindi_compressed.pdf` (`19,748,621 B`, SHA-256 `90eb306d3d56a69d7d825bb599fada11a688081248d45a4656ef4c379cc238cf`) — 798 scanned image-only pages containing no machine-readable copyright-free waiver.
- **Archive.org Listing Examined:** `tazkirul-quran-quran-commentary-in-hindi` (`goodwordbooks@outlook.in`, 798-leaf scan) — carries only noisy automated OCR (page 0 labelled *"47.18% accurate"*) and generic `Public Domain Mark 1.0` tagging without verifiable rights documentation.
- **Decision:** **Not bundled.** Free online access does not automatically authorize offline APK redistribution. Written confirmation from `info@goodwordbooks.com` / `info@cpsglobal.org` and a clean proofread text source are required before bundling *Tazkirul Quran — Hindi*.

---

## 4. Bundled Asset Inventory — *Tazkirul Quran (English)*

| Volume | Surahs | Sections | Unique Words | Uncompressed JSON | Compressed `.lbook` | SHA-256 |
| --- | --- | ---: | ---: | ---: | ---: | --- |
| `tazkirul_quran_en_v1.lbook` | 1–7 (7) | 524 | 115,575 | 748,922 B | 236,548 B | `1dc2fbfb3de4855be9b0514551def77dfbc6a04b8ee1bc02cddfdc4819ce7073` |
| `tazkirul_quran_en_v2.lbook` | 8–18 (11) | 470 | 105,652 | 677,500 B | 212,605 B | `0b2f1e646fbccb38d1fe370b1740221f63b6095aa48c6447ee94e5c455c8a875` |
| `tazkirul_quran_en_v3.lbook` | 19–37 (19) | 485 | 77,648 | 524,562 B | 165,753 B | `1ca9b11d046bb7dc765af83a04506819e0bcd1e1f9359bf9ed1423fd0deda49d` |
| `tazkirul_quran_en_v4.lbook` | 38–114 (77) | 487 | 63,206 | 438,701 B | 131,316 B | `4a450eb996871c168327f75f88dee77f00b3682467b0a3ade18441232d27a14d` |
| **Total (4 `.lbook` volumes)** | **1–114 (114)** | **1,966** | **362,081** | **2,389,685 B (2.28 MiB)** | **746,222 B (0.71 MiB / 0.75 MB)** | — |

Lookup Index:
- `tazkirul_quran_en_index.json` — `28,081` bytes, SHA-256 `64d51e5cb6134e8a6f843a300ae17bc35b39790078a830554bacbf7a2576596f`

---

## 5. Additional Separate Hindi Commentary: *Al-Mukhtasar fi Tafsir al-Quran al-Karim* (V1.0.0)

> **Important Distinction:** *Al-Mukhtasar — Hindi* is an **independent, separate Quran commentary** issued by the **Tafsir Center for Quranic Studies**. It is **NOT** a Hindi translation of *Tazkirul Quran — English*. Both books remain independently listed with separate progress, bookmarks, attribution, and archival covers.

### Source & Licence Metadata
- **Official Title:** Hindi Translation of *Al-Mukhtasar in Interpreting the Noble Quran* (*अल्-मुख़्तसर फ़ी तफ़्सीरिल कुरआनिल् करीम*)
- **Publisher:** Tafsir Center for Quranic Studies (Markaz Tafsir)
- **Source Platform:** QuranEnc.com (`https://quranenc.com/en/browse/hindi_mokhtasar`)
- **Official API Used:** `https://quranenc.com/api/v1/translation/sura/hindi_mokhtasar/{1..114}`
- **Version:** `V1.0.0`
- **Last Updated (Upstream):** `20 February 2024`
- **Terms of Re-publishing:** `https://quranenc.com/en/home/about`

### Compliance with QuranEnc Terms of Re-publishing
1. **No modification, addition, or deletion:** All `6,236` commentary entries across all `114` Surahs are stored verbatim from the official QuranEnc API (including the `24` adjacent grouped-ayah entries and unaltered source spelling).
2. **Clear credit:** Both the **Tafsir Center for Quranic Studies** and **QuranEnc.com** are credited in `religious_manifest.json`, inside each `.lbook` volume header, in `TafsirDetailScreen`, and inside the **About & Legal Center** (`Sacred Texts & Commentary Attributions`).
3. **Version display:** Version **`V1.0.0`** (`20 February 2024`) is displayed in the Islam category card, detail screen header, edition label, manifest, and legal attribution.
4. **Notes / corrections reporting:** No silent text corrections were made. Minor upstream source typos observed during audit (for example, `114:1` `"पानलहारी"` instead of `"पालनहार"`) are preserved verbatim and should be reported directly to QuranEnc.com via their site feedback/contact channel.
5. **Update maintenance process:** Before future releases, check `https://quranenc.com/en/browse/hindi_mokhtasar` (JSON-LD `version` / `dateModified` fields). If a version newer than `V1.0.0` is released, re-fetch all 114 Surahs via the official API, re-run completeness/character validation, rebuild `al_mukhtasar_hi_v1..v4.lbook` and `al_mukhtasar_hi_index.json`, and update version numbers and SHA-256 checksums in `religious_manifest.json` and this document.
6. **No inappropriate advertisements:** LUMORA is ad-free; no advertisements are displayed alongside this commentary.

### Bundled Asset Inventory (Hindi Edition — V1.0.0)

| Volume | Surahs | Ayah Entries | Words | Uncompressed JSON | Compressed `.lbook` | SHA-256 |
| --- | --- | ---: | ---: | ---: | ---: | --- |
| `al_mukhtasar_hi_v1.lbook` | 1–7 (7) | 1,160 | 107,549 | 1,528,905 B | 247,368 B | `0af52a84f42b46424736b11c9bdc87799f19c9f95c6a5db6086130da84fca963` |
| `al_mukhtasar_hi_v2.lbook` | 8–18 (11) | 1,090 | 78,278 | 1,146,026 B | 184,940 B | `3653d0cedb139f1e3548507ba2b0deef896270c6d6f9ce855474c863377a180d` |
| `al_mukhtasar_hi_v3.lbook` | 19–37 (19) | 1,720 | 90,217 | 1,403,224 B | 219,839 B | `107793548996825da920fd9188ae58172c8b3c47332d246e9484cd606a22579b` |
| `al_mukhtasar_hi_v4.lbook` | 38–114 (77) | 2,266 | 89,975 | 1,496,021 B | 223,845 B | `d7aad34cc4aab087c5bff649cdf1666886d92053dfa3e0be9e6108fd5e53c8af` |
| **Total (4 `.lbook` volumes)** | **1–114 (114)** | **6,236** | **366,019** | **5,574,176 B (5.32 MiB)** | **875,992 B (0.84 MiB / 0.88 MB)** | — |

Lookup Index:
- `al_mukhtasar_hi_index.json` — `89,903` bytes, SHA-256 `cd07c78bea41b5afd9ed22640bc239830e91a45bf220dbd95441e392843cebfa`

### Completeness & Integrity Audit Results
- Surahs: **114 / 114**
- Commentary entries: **6,236 / 6,236**
- Missing / extra / duplicate `(sura, aya)` entries: **0 / 0 / 0**
- Empty entries: **0**
- Non-empty footnotes: **0**
- Replacement chars (`U+FFFD`), HTML tags, control chars: **0 / 0 / 0**
- Entries missing Devanagari characters: **0**
- Adjacent identical entries (official grouped-ayah explanations, e.g., `2:3–4`, `3:3–4`, `4:66–68`): **24 pairs** (preserved verbatim, zero deletions)
- Known upstream source typo preserved verbatim (not silently edited): `114:1` contains `"पानलहारी"` instead of `"पालनहार"`
