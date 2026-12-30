# LUMORA — Offline Hinglish Translation Pipeline

This directory holds the **persistent 50-book, 10-batch translation manifest** and a **free, open-source, resumable offline translation script** that produces verified Roman Hindi (Hinglish, zero Devanagari) `.lbook` archives directly compatible with LUMORA's existing bilingual reader.

## Why This Pipeline Runs Outside the Android Build Container
- LUMORA's library has **50 complete English books, 3,801 chapters, and 12,658,029 words** (`75.51 MB` raw JSON, `24.58 MB` gzip-9 `.lbook`).
- The cloud Android build container has **4 CPU cores, no GPU, no `pip`, and no pre-installed neural translation models** (`torch`, `transformers`, `IndicTrans2`, `NLLB-200`, `argostranslate`, etc.).
- No paid APIs or online translation calls are used anywhere in the app or this pipeline.

## Free Workflow (Google Colab T4 GPU or Local PC)

1. **Install free open-source packages (one-time):**
   ```bash
   pip install torch transformers sentencepiece indic-transliteration IndicTransToolkit
   ```
   *(If using `--engine nllb`, `IndicTransToolkit` is not required.)*

2. **Check persistent batch progress:**
   ```bash
   python3 translation_pipeline/translate_books_hinglish.py --status
   ```

3. **Translate one batch at a time (5 books per batch, auto-resumes if interrupted):**
   ```bash
   # Recommended: IndicTrans2 (MIT licence)
   python3 translation_pipeline/translate_books_hinglish.py --batch 1 --engine indictrans2 --integrate

   # Alternative: NLLB-200 distilled 600M
   python3 translation_pipeline/translate_books_hinglish.py --batch 1 --engine nllb --integrate
   ```
   Tip: Start with **Batch 9** (Engineering, ~152k words) to validate output quality and speed quickly before running larger batches (Batch 5 includes Gibbon's *Rome* at ~1.6M words).

4. **Verify completed `.lbook` files:**
   ```bash
   python3 translation_pipeline/translate_books_hinglish.py --verify-only
   ```
   Only books passing **all** checks (exact chapter count, zero Devanagari code points, no empty chapters, acceptable word ratio, valid SHA-256) are marked `VERIFIED_COMPLETE` and registered in `app/src/main/assets/books_manifest.json`.

5. **Rebuild LUMORA:**
   The Android app already checks `hinglishAssetPath` and loads `app/src/main/assets/books_hinglish/<book_id>.lbook` offline in the classic reader with independent progress and bookmarks — **no Kotlin code changes required**.

## Quality Note
Machine-generated Roman Hindi transliterations should be spot-checked by a fluent Hinglish reader per batch for natural phrasing and technical terminology.

## Licensing & Attribution Summary (50/50 Books Verified)
- **24 books:** Public Domain (US) — unrestricted translation & redistribution.
- **3 books:** CC BY 4.0 — attribution + change notice required.
- **3 books:** CC BY-SA 4.0 — attribution + change notice + ShareAlike required.
- **1 book:** CC BY-NC 4.0 — non-commercial + attribution + change notice required.
- **19 books:** CC BY-NC-SA 4.0 — non-commercial + attribution + change notice + ShareAlike required.
- **0 books** are restricted from translation.
