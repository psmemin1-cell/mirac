"""Builds app/src/main/assets/quran/{ar,tr,meta}.txt (bundled offline, no network at runtime).

Sources (npm packages, extracted locally and passed as arguments):
  quran-json 3.1.2 (CC BY-SA 4.0) dist/quran_tr.json
      Uthmani text from QuranEnc (The Noble Qur'an Encyclopedia) and the Turkish meal of the
      Diyanet İşleri Başkanlığı as published by Tanzil.net (tr.diyanet).
  quran-meta 7.1.0 (MIT) dist/HafsLists-*.js
      Page (Medina mushaf, 604 pages) and juz boundaries for the Hafs riwaya.

Output:
  ar.txt / tr.txt  one ayah per line, 6236 lines in mushaf order.
  meta.txt         "pages:" 605 one-based global ayah indexes (page starts, then 6237),
                   "juz:" 31 indexes likewise, then 114 lines "ayahCount|arabicName|turkishName".

Usage: python3 -I tools/build_quran.py <quran_tr.json> <HafsLists.js> <out_dir>
"""
import json
import re
import sys


def js_list(src: str, name: str) -> list[int]:
    m = re.search(name + r":\s*\[(.*?)\]", src, re.S)
    return [int(x) for x in re.findall(r"-?\d+", m.group(1))]


def main(tr_json: str, lists_js: str, out: str) -> None:
    surahs = json.load(open(tr_json, encoding="utf-8"))
    assert len(surahs) == 114
    ar, tr, names = [], [], []
    for s in surahs:
        for v in s["verses"]:
            ar.append(" ".join(v["text"].split()))
            tr.append(" ".join(v["translation"].split()))
        names.append(f'{len(s["verses"])}|{s["name"]}|{s["translation"]}')
    assert len(ar) == 6236

    src = open(lists_js, encoding="utf-8").read()
    pages = js_list(src, "PageList")[1:]
    juz = js_list(src, "JuzList")[1:]
    assert len(pages) == 605 and pages[0] == 1 and pages[-1] == 6237, len(pages)
    assert len(juz) == 31 and juz[0] == 1 and juz[-1] == 6237, len(juz)

    def write(name: str, lines: list[str]) -> None:
        with open(f"{out}/{name}", "w", encoding="utf-8", newline="\n") as f:
            f.write("\n".join(lines) + "\n")

    write("ar.txt", ar)
    write("tr.txt", tr)
    write("meta.txt", ["pages:" + ",".join(map(str, pages)), "juz:" + ",".join(map(str, juz))] + names)


if __name__ == "__main__":
    main(*sys.argv[1:4])
