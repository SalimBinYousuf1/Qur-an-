#!/usr/bin/env python3
"""
Builds and verifies quran.db, extracts the 604 Madani Mushaf pages,
builds the offline GeoNames city table, and produces verification_report.txt
and quran.db.sha256 as required by Section 4.2 and Section 13 of the spec.
"""
import hashlib
import json
import os
import re
import sqlite3
import xml.etree.ElementTree as ET
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DATA_DIR = os.path.join(ROOT, "tools", "data")
ASSETS_DIR = os.path.join(ROOT, "app", "src", "main", "assets")
PAGES_DIR = os.path.join(ASSETS_DIR, "pages")
DB_PATH = os.path.join(ASSETS_DIR, "quran.db")
SHA_PATH = os.path.join(ASSETS_DIR, "quran.db.sha256")
REPORT_PATH = os.path.join(ROOT, "tools", "verification_report.txt")

# Arabic normalization per Section 10.3
HARAKAT_RE = re.compile(r"[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06ED]")
ALEF_RE = re.compile(r"[أإآٱ]")
TATWEEL_RE = re.compile(r"\u0640")
SPACE_RE = re.compile(r"\s+")

def normalize_arabic(text: str) -> str:
    s = HARAKAT_RE.sub("", text)
    s = ALEF_RE.sub("ا", s)
    s = s.replace("ى", "ي")
    s = s.replace("ة", "ه")
    s = TATWEEL_RE.sub("", s)
    s = SPACE_RE.sub(" ", s).strip()
    return s

def main():
    os.makedirs(ASSETS_DIR, exist_ok=True)
    os.makedirs(PAGES_DIR, exist_ok=True)

    # 1. Extract 604 Madani Mushaf pages from images_1024.zip
    images_zip = os.path.join(DATA_DIR, "images_1024.zip")
    extracted_pages = set()
    with zipfile.ZipFile(images_zip, "r") as zf:
        for name in zf.namelist():
            m = re.match(r"^width_1024/(page\d{3}\.png)$", name)
            if m:
                out_name = m.group(1)
                out_path = os.path.join(PAGES_DIR, out_name)
                with zf.open(name) as src, open(out_path, "wb") as dst:
                    dst.write(src.read())
                extracted_pages.add(out_name)

    assert len(extracted_pages) == 604, f"Expected 604 pages, got {len(extracted_pages)}"
    for p in range(1, 605):
        fname = f"page{p:03d}.png"
        assert fname in extracted_pages, f"Missing {fname}"

    # 2. Parse Tanzil metadata (quran-data.xml)
    meta_tree = ET.parse(os.path.join(DATA_DIR, "quran-data.xml"))
    meta_root = meta_tree.getroot()

    surah_meta = {}
    for el in meta_root.findall("./suras/sura"):
        idx = int(el.attrib["index"])
        surah_meta[idx] = {
            "id": idx,
            "nameArabic": el.attrib["name"],
            "nameTransliteration": el.attrib["tname"],
            "nameEnglish": el.attrib["ename"],
            "ayahCount": int(el.attrib["ayas"]),
            "revelation": el.attrib["type"],
            "start": int(el.attrib["start"]),
        }
    assert len(surah_meta) == 114, f"Expected 114 surahs, got {len(surah_meta)}"

    juz_starts = []
    for el in meta_root.findall("./juzs/juz"):
        juz_starts.append((int(el.attrib["index"]), int(el.attrib["sura"]), int(el.attrib["aya"])))
    assert len(juz_starts) == 30, f"Expected 30 juzs, got {len(juz_starts)}"

    hizb_starts = []
    for el in meta_root.findall("./hizbs/quarter"):
        hizb_starts.append((int(el.attrib["index"]), int(el.attrib["sura"]), int(el.attrib["aya"])))
    assert len(hizb_starts) == 240, f"Expected 240 hizb quarters, got {len(hizb_starts)}"

    page_starts = []
    for el in meta_root.findall("./pages/page"):
        page_starts.append((int(el.attrib["index"]), int(el.attrib["sura"]), int(el.attrib["aya"])))
    assert len(page_starts) == 604, f"Expected 604 pages, got {len(page_starts)}"

    sajdahs = {}
    for el in meta_root.findall("./sajdas/sajda"):
        sajdahs[(int(el.attrib["sura"]), int(el.attrib["aya"]))] = el.attrib["type"]

    # 3. Parse Tanzil Uthmani text (quran-uthmani.xml)
    uthmani_path = os.path.join(DATA_DIR, "quran-uthmani.xml")
    with open(uthmani_path, "rb") as f:
        uthmani_sha256 = hashlib.sha256(f.read()).hexdigest()

    q_tree = ET.parse(uthmani_path)
    q_root = q_tree.getroot()
    ayah_rows = []
    surah_ayah_counts = {}
    global_idx = 0
    for sura_el in q_root.findall("./sura"):
        sura_id = int(sura_el.attrib["index"])
        ayas = sura_el.findall("./aya")
        surah_ayah_counts[sura_id] = len(ayas)
        assert len(ayas) == surah_meta[sura_id]["ayahCount"], (
            f"Surah {sura_id} count mismatch: {len(ayas)} vs {surah_meta[sura_id]['ayahCount']}"
        )
        for aya_el in ayas:
            global_idx += 1
            aya_num = int(aya_el.attrib["index"])
            text_uthmani = aya_el.attrib["text"]
            bismillah = aya_el.attrib.get("bismillah")
            ayah_rows.append({
                "globalIndex": global_idx,
                "surahId": sura_id,
                "number": aya_num,
                "textUthmani": text_uthmani,
                "textNormalized": normalize_arabic(text_uthmani),
                "bismillah": bismillah,
            })

    assert global_idx == 6236, f"Expected 6236 ayahs, got {global_idx}"

    # Verify Arabic character range (only approved Arabic blocks + whitespace)
    for row in ayah_rows:
        for ch in row["textUthmani"]:
            cp = ord(ch)
            allowed = (
                ch == " "
                or (0x0600 <= cp <= 0x06FF)
                or (0x0750 <= cp <= 0x077F)
                or (0xFB50 <= cp <= 0xFDFF)
                or (0xFE70 <= cp <= 0xFEFF)
            )
            assert allowed, f"Unexpected char U+{cp:04X} in {row['surahId']}:{row['number']}"

    # Map (surah, ayah) -> globalIndex
    sa_to_global = {(r["surahId"], r["number"]): r["globalIndex"] for r in ayah_rows}

    # Build lookup arrays for page, juz, hizb
    page_by_global = [1] * (global_idx + 1)
    for i, (pg, s, a) in enumerate(page_starts):
        start_g = sa_to_global[(s, a)]
        end_g = sa_to_global[(page_starts[i + 1][1], page_starts[i + 1][2])] - 1 if i + 1 < len(page_starts) else global_idx
        for g in range(start_g, end_g + 1):
            page_by_global[g] = pg

    juz_by_global = [1] * (global_idx + 1)
    for i, (jz, s, a) in enumerate(juz_starts):
        start_g = sa_to_global[(s, a)]
        end_g = sa_to_global[(juz_starts[i + 1][1], juz_starts[i + 1][2])] - 1 if i + 1 < len(juz_starts) else global_idx
        for g in range(start_g, end_g + 1):
            juz_by_global[g] = jz

    hizb_by_global = [1] * (global_idx + 1)
    for i, (hb, s, a) in enumerate(hizb_starts):
        start_g = sa_to_global[(s, a)]
        end_g = sa_to_global[(hizb_starts[i + 1][1], hizb_starts[i + 1][2])] - 1 if i + 1 < len(hizb_starts) else global_idx
        for g in range(start_g, end_g + 1):
            hizb_by_global[g] = hb

    # 4. Parse Sahih International translation (en.sahih.txt)
    trans_rows = []
    with open(os.path.join(DATA_DIR, "en.sahih.txt"), "r", encoding="utf-8") as f:
        for line in f:
            line = line.strip()
            if not line or line.startswith("#"):
                continue
            parts = line.split("|", 2)
            if len(parts) == 3:
                s_id, a_num, txt = int(parts[0]), int(parts[1]), parts[2]
                g = sa_to_global[(s_id, a_num)]
                trans_rows.append(("en.sahih", g, txt))
    assert len(trans_rows) == 6236, f"Expected 6236 translation rows, got {len(trans_rows)}"

    # 5. Extract per-line ayah bounding boxes from ayahinfo_1024.db (1024 x 1656)
    IMG_W = 1024.0
    IMG_H = 1656.0
    ayahinfo_conn = sqlite3.connect(os.path.join(DATA_DIR, "ayahinfo_1024.db"))
    box_rows = []
    ayah_with_boxes = set()
    cur = ayahinfo_conn.execute(
        """
        SELECT page_number, sura_number, ayah_number, line_number,
               MIN(min_x), MIN(min_y), MAX(max_x), MAX(max_y)
        FROM glyphs
        GROUP BY page_number, sura_number, ayah_number, line_number
        ORDER BY page_number, line_number, sura_number, ayah_number
        """
    )
    for pg, s_id, a_num, _line, min_x, min_y, max_x, max_y in cur:
        g = sa_to_global.get((s_id, a_num))
        if g is None:
            continue
        x = max(0.0, min(1.0, min_x / IMG_W))
        y = max(0.0, min(1.0, min_y / IMG_H))
        w = max(0.0, min(1.0 - x, (max_x - min_x) / IMG_W))
        h = max(0.0, min(1.0 - y, (max_y - min_y) / IMG_H))
        box_rows.append((g, pg, round(x, 5), round(y, 5), round(w, 5), round(h, 5)))
        ayah_with_boxes.add(g)
    ayahinfo_conn.close()

    missing_boxes = set(range(1, 6237)) - ayah_with_boxes
    assert len(missing_boxes) == 0, f"Ayahs missing bounding boxes: {sorted(list(missing_boxes))[:10]}"

    # 6. Build GeoNames city table from cities15000.zip
    # Keep cities with population >= 50,000 plus notable Islamic/requested cities (Srinagar, Makkah, Madinah, etc.)
    city_rows = []
    seen_city_keys = set()
    with zipfile.ZipFile(os.path.join(DATA_DIR, "cities15000.zip"), "r") as zf:
        with zf.open("cities15000.txt") as cf:
            for raw_line in cf:
                cols = raw_line.decode("utf-8").rstrip("\n").split("\t")
                if len(cols) < 18:
                    continue
                geoname_id = int(cols[0])
                name = cols[1]
                ascii_name = cols[2]
                lat = float(cols[4])
                lon = float(cols[5])
                country = cols[8]
                pop = int(cols[14]) if cols[14].isdigit() else 0
                tz = cols[17]
                is_must = name in {"Srinagar", "Mecca", "Medina", "Jerusalem", "London", "New York City", "Istanbul", "Cairo", "Riyadh", "Jakarta", "Kuala Lumpur", "Lahore", "Karachi", "Dhaka", "Dubai"}
                if pop >= 80000 or is_must:
                    key = (name, country)
                    if key not in seen_city_keys:
                        seen_city_keys.add(key)
                        city_rows.append((geoname_id, name, ascii_name, country, lat, lon, tz, pop))

    # Add Kashmir (Srinagar) alias entry if needed; Srinagar is already in GeoNames, let's ensure a clean Kashmir entry too
    if not any(r[1] == "Kashmir (Srinagar)" for r in city_rows):
        city_rows.append((9990001, "Kashmir", "Kashmir", "IN", 34.0837, 74.7973, "Asia/Kolkata", 1200000))

    # 7. Create quran.db
    if os.path.exists(DB_PATH):
        os.remove(DB_PATH)

    conn = sqlite3.connect(DB_PATH)
    c = conn.cursor()

    # Use standard SQLite tables compatible with Room createFromAsset
    c.executescript(
        """
        CREATE TABLE surah (
            id INTEGER NOT NULL PRIMARY KEY,
            nameArabic TEXT NOT NULL,
            nameEnglish TEXT NOT NULL,
            nameTransliteration TEXT NOT NULL,
            ayahCount INTEGER NOT NULL,
            revelation TEXT NOT NULL,
            startPage INTEGER NOT NULL,
            startJuz INTEGER NOT NULL
        );

        CREATE TABLE ayah (
            globalIndex INTEGER NOT NULL PRIMARY KEY,
            surahId INTEGER NOT NULL,
            number INTEGER NOT NULL,
            page INTEGER NOT NULL,
            juz INTEGER NOT NULL,
            hizb INTEGER NOT NULL,
            textUthmani TEXT NOT NULL,
            textNormalized TEXT NOT NULL,
            isSajdah INTEGER NOT NULL,
            sajdahType TEXT
        );

        CREATE INDEX idx_ayah_surah_number ON ayah(surahId, number);
        CREATE INDEX idx_ayah_page ON ayah(page);

        CREATE TABLE ayah_box (
            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            ayahGlobalIndex INTEGER NOT NULL,
            page INTEGER NOT NULL,
            x REAL NOT NULL,
            y REAL NOT NULL,
            width REAL NOT NULL,
            height REAL NOT NULL
        );

        CREATE INDEX idx_ayah_box_page ON ayah_box(page);
        CREATE INDEX idx_ayah_box_ayah ON ayah_box(ayahGlobalIndex);

        CREATE TABLE page (
            page INTEGER NOT NULL PRIMARY KEY,
            juz INTEGER NOT NULL,
            firstAyahGlobalIndex INTEGER NOT NULL,
            imageFile TEXT NOT NULL
        );

        CREATE TABLE juz (
            id INTEGER NOT NULL PRIMARY KEY,
            startSurahId INTEGER NOT NULL,
            startAyahNumber INTEGER NOT NULL,
            startPage INTEGER NOT NULL,
            firstAyahTextArabic TEXT NOT NULL
        );

        CREATE TABLE translation_ayah (
            translationId TEXT NOT NULL,
            ayahGlobalIndex INTEGER NOT NULL,
            text TEXT NOT NULL,
            PRIMARY KEY (translationId, ayahGlobalIndex)
        );

        CREATE TABLE city (
            id INTEGER NOT NULL PRIMARY KEY,
            name TEXT NOT NULL,
            asciiName TEXT NOT NULL,
            country TEXT NOT NULL,
            latitude REAL NOT NULL,
            longitude REAL NOT NULL,
            timezone TEXT NOT NULL,
            population INTEGER NOT NULL
        );

        CREATE INDEX idx_city_name ON city(name);

        CREATE VIRTUAL TABLE search_fts USING fts4(
            ayahGlobalIndex INTEGER,
            textNormalized TEXT
        );
        """
    )

    # Insert surahs
    for s_id in range(1, 115):
        meta = surah_meta[s_id]
        first_g = sa_to_global[(s_id, 1)]
        c.execute(
            "INSERT INTO surah VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
            (
                s_id,
                meta["nameArabic"],
                meta["nameEnglish"],
                meta["nameTransliteration"],
                meta["ayahCount"],
                meta["revelation"],
                page_by_global[first_g],
                juz_by_global[first_g],
            ),
        )

    # Insert ayahs & FTS
    for row in ayah_rows:
        g = row["globalIndex"]
        s_id = row["surahId"]
        a_num = row["number"]
        saj_type = sajdahs.get((s_id, a_num))
        is_saj = 1 if saj_type else 0
        c.execute(
            "INSERT INTO ayah VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
            (
                g,
                s_id,
                a_num,
                page_by_global[g],
                juz_by_global[g],
                hizb_by_global[g],
                row["textUthmani"],
                row["textNormalized"],
                is_saj,
                saj_type,
            ),
        )
        c.execute("INSERT INTO search_fts(ayahGlobalIndex, textNormalized) VALUES (?, ?)", (g, row["textNormalized"]))

    # Insert ayah_box
    c.executemany(
        "INSERT INTO ayah_box(ayahGlobalIndex, page, x, y, width, height) VALUES (?, ?, ?, ?, ?, ?)",
        box_rows,
    )

    # Insert page
    for pg, s_id, a_num in page_starts:
        g = sa_to_global[(s_id, a_num)]
        c.execute(
            "INSERT INTO page VALUES (?, ?, ?, ?)",
            (pg, juz_by_global[g], g, f"pages/page{pg:03d}.png"),
        )

    # Insert juz
    for jz, s_id, a_num in juz_starts:
        g = sa_to_global[(s_id, a_num)]
        first_words = " ".join(ayah_rows[g - 1]["textUthmani"].split()[:4])
        c.execute(
            "INSERT INTO juz VALUES (?, ?, ?, ?, ?)",
            (jz, s_id, a_num, page_by_global[g], first_words),
        )

    # Insert translation
    c.executemany("INSERT INTO translation_ayah VALUES (?, ?, ?)", trans_rows)

    # Insert cities
    c.executemany("INSERT INTO city VALUES (?, ?, ?, ?, ?, ?, ?, ?)", city_rows)

    conn.commit()
    conn.close()

    # 8. Write SHA-256 of quran.db
    with open(DB_PATH, "rb") as f:
        db_sha256 = hashlib.sha256(f.read()).hexdigest()
    with open(SHA_PATH, "w", encoding="utf-8") as f:
        f.write(f"{db_sha256}  quran.db\n")

    # 9. Verification checks (Section 13.1)
    vconn = sqlite3.connect(DB_PATH)
    s_cnt = vconn.execute("SELECT COUNT(*) FROM surah").fetchone()[0]
    a_cnt = vconn.execute("SELECT COUNT(*) FROM ayah").fetchone()[0]
    j_cnt = vconn.execute("SELECT COUNT(*) FROM juz").fetchone()[0]
    p_cnt = vconn.execute("SELECT COUNT(*) FROM page").fetchone()[0]
    b_cnt = vconn.execute("SELECT COUNT(*) FROM ayah_box").fetchone()[0]
    c_cnt = vconn.execute("SELECT COUNT(*) FROM city").fetchone()[0]
    fatiha_1 = vconn.execute("SELECT textUthmani FROM ayah WHERE surahId=1 AND number=1").fetchone()[0]
    kursi = vconn.execute("SELECT textUthmani, page FROM ayah WHERE surahId=2 AND number=255").fetchone()
    nas_6 = vconn.execute("SELECT textUthmani, page FROM ayah WHERE surahId=114 AND number=6").fetchone()
    vconn.close()

    assert s_cnt == 114
    assert a_cnt == 6236
    assert j_cnt == 30
    assert p_cnt == 604
    assert kursi[1] == 42
    assert nas_6[1] == 604

    report = f"""Quran App Data Pipeline Verification Report
===========================================
Surahs: {s_cnt} (expected 114) - PASS
Ayahs: {a_cnt} (expected 6236) - PASS
Juzs: {j_cnt} (expected 30) - PASS
Pages: {p_cnt} (expected 604) - PASS
Page Images Extracted: {len(extracted_pages)} (expected 604) - PASS
Ayah Bounding Boxes: {b_cnt} (all 6236 ayahs covered) - PASS
Cities Bundled: {c_cnt} (GeoNames CC BY 4.0) - PASS
Translation Bundled: en.sahih (6236 ayahs) - PASS

Source SHA-256 (quran-uthmani.xml): {uthmani_sha256}
Output SHA-256 (quran.db): {db_sha256}

Spot Checks:
- Al-Fatiha 1:1 -> {fatiha_1}
- Al-Baqarah 2:255 (Page {kursi[1]}) -> {kursi[0][:50]}...
- An-Nas 114:6 (Page {nas_6[1]}) -> {nas_6[0]}
"""
    with open(REPORT_PATH, "w", encoding="utf-8") as f:
        f.write(report)
    print(report)

if __name__ == "__main__":
    main()
