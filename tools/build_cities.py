"""Builds app/src/main/assets/cities.json.

Sources (bundled offline, no network at runtime):
  * Province/district names: npm `memleketim-tr-cities` 1.0.0 (MIT).
  * Coordinates & time zones: GeoNames via PyPI `geonamescache` 3.0.2 (CC-BY 4.0).

Usage: python3 -I tools/build_cities.py <memleketim_dir> <geonamescache_data_dir> <out.json>
"""
import json
import math
import sys
import unicodedata

TR_TZ = "Europe/Istanbul"  # GeoNames tags some eastern towns with Asia/Baghdad; Turkey is one zone.
# Diaspora-heavy countries get smaller towns; everywhere else only large cities.
DIASPORA = {"DE", "NL", "BE", "AT", "FR", "CH", "GB", "SE", "DK", "NO", "AZ", "CY", "BG", "GR", "MK", "BA", "XK"}


# Districts GeoNames lacks (mostly metropolitan inner districts) or where only a far namesake
# exists. Approximate district-seat coordinates; 1 km of error is ~4 s of prayer time.
OVERRIDES = {
    "İstanbul/Kadıköy": (40.9906, 29.0290), "İstanbul/Beşiktaş": (41.0430, 29.0070),
    "İstanbul/Beyoğlu": (41.0370, 28.9770), "İstanbul/Bakırköy": (40.9800, 28.8720),
    "İstanbul/Avcılar": (40.9790, 28.7210), "İstanbul/Bayrampaşa": (41.0460, 28.9120),
    "İstanbul/Beykoz": (41.1340, 29.0920), "İstanbul/Eyüpsultan": (41.0480, 28.9340),
    "İstanbul/Gaziosmanpaşa": (41.0640, 28.9120), "İstanbul/Güngören": (41.0200, 28.8770),
    "İstanbul/Kağıthane": (41.0790, 28.9720), "İstanbul/Kartal": (40.8890, 29.1870),
    "İstanbul/Sarıyer": (41.1670, 29.0500), "İstanbul/Tuzla": (40.8160, 29.3000),
    "Ankara/Altındağ": (39.9440, 32.8750), "Ankara/Keçiören": (39.9810, 32.8650),
    "Ankara/Sincan": (39.9690, 32.5840), "Ankara/Yenimahalle": (39.9660, 32.8080),
    "Ankara/Kahramankazan": (40.2050, 32.6830), "Mersin/Akdeniz": (36.8120, 34.6400),
    "Mersin/Toroslar": (36.8300, 34.6000), "Mersin/Yenişehir": (36.8000, 34.5900),
    "Muğla/Köyceğiz": (36.9700, 28.6870), "Muğla/Seydikemer": (36.6400, 29.3550),
    "Kırklareli/Demirköy": (41.8250, 27.7700), "İzmir/Beydağ": (38.0850, 28.2100),
    "İzmir/Balçova": (38.3890, 27.0500), "İzmir/Narlıdere": (38.3950, 26.9990),
    "İzmir/Güzelbahçe": (38.3700, 26.8900), "Tekirdağ/Ergene": (41.2000, 27.6300),
    "Hakkari/Derecik": (37.0700, 44.3700), "Kocaeli/Başiskele": (40.7150, 29.9300),
    "Kocaeli/Dilovası": (40.7800, 29.5400), "Samsun/Atakum": (41.3300, 36.2700),
    "Van/Tuşba": (38.5300, 43.4200), "Ankara/Kazan": (40.2050, 32.6830),
}


def fold(s):
    s = s.replace("ı", "i").replace("İ", "I").lower()
    s = unicodedata.normalize("NFKD", s)
    return "".join(c for c in s if not unicodedata.combining(c) and c.isalnum())


def dist(a, b):
    la1, lo1, la2, lo2 = map(math.radians, (a[0], a[1], b[0], b[1]))
    h = math.sin((la2 - la1) / 2) ** 2 + math.cos(la1) * math.cos(la2) * math.sin((lo2 - lo1) / 2) ** 2
    return 6371 * 2 * math.asin(math.sqrt(h))


def main(mdir, gdir, out):
    provinces = json.load(open(f"{mdir}/cities.json", encoding="utf-8"))
    g500 = json.load(open(f"{gdir}/cities500.json", encoding="utf-8"))
    g500 = list(g500.values()) if isinstance(g500, dict) else g500
    tr = [c for c in g500 if c["countrycode"] == "TR"]
    index = {}
    for c in tr:
        for n in {c["name"], *c.get("alternatenames", [])}:
            index.setdefault(fold(n), []).append(c)

    def best(name, near, max_km):
        cands = index.get(fold(name), [])
        cands = [c for c in cands if dist(near, (c["latitude"], c["longitude"])) <= max_km]
        if not cands:
            return None
        # Village names repeat across Turkey, so a big far-away namesake must not beat the real
        # district seat: rank by distance, discounted for populous places.
        cands.sort(key=lambda c: (fold(c["name"]) != fold(name),
                                  dist(near, (c["latitude"], c["longitude"])) / math.log10(c["population"] + 10)))
        return cands[0]

    rows, missing = [], []
    for p in provinces:
        pc = (p["coordinates"]["lat"], p["coordinates"]["lng"])
        cap = best(p["name"], pc, 80)
        center = (cap["latitude"], cap["longitude"]) if cap else pc
        rows.append({"n": p["name"], "p": p["name"], "c": "TR", "la": round(center[0], 4),
                     "lo": round(center[1], 4), "tz": TR_TZ})
        for d in p["districts"]:
            if fold(d["name"]) == "merkez":
                continue  # "Merkez" is the province center already listed above.
            m = best(d["name"], center, 300)
            key = f'{p["name"]}/{d["name"]}'
            if key in OVERRIDES:
                la, lo = OVERRIDES[key]
            elif m is None:
                missing.append(key)
                la, lo = center
            else:
                la, lo = m["latitude"], m["longitude"]
                far = dist(center, (la, lo))
                if far > 120:
                    print(f"  far match ({far:.0f} km): {key}", file=sys.stderr)
            rows.append({"n": d["name"], "p": p["name"], "c": "TR", "la": round(la, 4),
                         "lo": round(lo, 4), "tz": TR_TZ})

    g15 = json.load(open(f"{gdir}/cities15000.json", encoding="utf-8"))
    g15 = list(g15.values()) if isinstance(g15, dict) else g15
    for c in g15:
        cc = c["countrycode"]
        if cc == "TR":
            continue
        if c["population"] >= (50000 if cc in DIASPORA else 500000):
            rows.append({"n": c["name"], "p": "", "c": cc, "la": round(c["latitude"], 4),
                         "lo": round(c["longitude"], 4), "tz": c["timezone"]})

    json.dump(rows, open(out, "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    print(f"{len(rows)} rows, {len(missing)} districts fell back to province center", file=sys.stderr)
    for m in missing:
        print("  missing:", m, file=sys.stderr)


if __name__ == "__main__":
    main(*sys.argv[1:4])
