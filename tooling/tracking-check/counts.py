"""The Quran's own counts for the scorer: counts.py QURAN_DB > counts.tsv, one line an ayah: surah, ayah, its words."""
import sqlite3, sys

with sqlite3.connect(f"file:{sys.argv[1]}?mode=ro", uri=True) as db:
    for row in db.execute("SELECT surah, ayah, SUM(is_end = 0) FROM word GROUP BY surah, ayah ORDER BY surah, ayah"):
        print(*row, sep="\t")
