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

| Volume | Surahs | Sections | Unique Words | Uncompressed JSON | Compressed `.lbook` (XZ/LZMA2) | SHA-256 |
| --- | --- | ---: | ---: | ---: | ---: | --- |
| `tazkirul_quran_en_v1.lbook` | 1–7 (7) | 524 | 115,575 | 748,922 B | 187,788 B | `df781e3972e2be48f5d8949fd95087f7b3c00a5993e559a57f43dbf8281ddb7a` |
| `tazkirul_quran_en_v2.lbook` | 8–18 (11) | 470 | 105,652 | 677,500 B | 169,472 B | `ff1bcb173e59c21cd53bfd67a97f9170943b963e61af2cfd09a7712cdc08cb2c` |
| `tazkirul_quran_en_v3.lbook` | 19–37 (19) | 485 | 77,648 | 524,562 B | 132,792 B | `7a1359c7a2a447f337fed06ace9be79458040285ce2f71c49ccb077e3e919c3e` |
| `tazkirul_quran_en_v4.lbook` | 38–114 (77) | 487 | 63,206 | 438,701 B | 106,204 B | `f329340390e82d818414d25af785c93b95f7da4ecb0e165df9768db0f0afc25f` |
| **Total (4 `.lbook` volumes)** | **1–114 (114)** | **1,966** | **362,081** | **2,389,685 B (2.28 MiB)** | **596,256 B (0.57 MiB / 0.60 MB)** | — |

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

| Volume | Surahs | Ayah Entries | Words | Uncompressed JSON | Compressed `.lbook` (XZ/LZMA2) | SHA-256 |
| --- | --- | ---: | ---: | ---: | ---: | --- |
| `al_mukhtasar_hi_v1.lbook` | 1–7 (7) | 1,160 | 107,549 | 1,528,905 B | 169,324 B | `2a40a61d2ebb57ec158f85ff76fa057134a170cdf67f96ca0acb138fb149e32e` |
| `al_mukhtasar_hi_v2.lbook` | 8–18 (11) | 1,090 | 78,278 | 1,146,026 B | 130,200 B | `aa7859389f16b9003a1e47c261732961bf0293f79472dd7d7c23028469fde013` |
| `al_mukhtasar_hi_v3.lbook` | 19–37 (19) | 1,720 | 90,217 | 1,403,224 B | 150,352 B | `2e8faeadbeec6b927b59d8a64e8efae17e3e3f3d09bb3fee22737211418c1c63` |
| `al_mukhtasar_hi_v4.lbook` | 38–114 (77) | 2,266 | 89,975 | 1,496,021 B | 153,084 B | `edeba9e3eac721b499274a0fe8fb9bc606206161732730d3c5ddaf724ab7885c` |
| **Total (4 `.lbook` volumes)** | **1–114 (114)** | **6,236** | **366,019** | **5,574,176 B (5.32 MiB)** | **602,960 B (0.58 MiB / 0.60 MB)** | — |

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
