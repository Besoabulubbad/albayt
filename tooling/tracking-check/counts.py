"""The Quran's own counts for the scorer: counts.py QURAN_DB > counts.tsv, one line an ayah: surah, ayah, its words.

The words are there to be counted and compared, for what reads the same at another place. They stay on this machine.
"""
import itertools, sqlite3, sys

with sqlite3.connect(f"file:{sys.argv[1]}?mode=ro", uri=True) as db:
    rows = db.execute("SELECT surah, ayah, text FROM word WHERE is_end = 0 ORDER BY surah, ayah, position")
    for (surah, ayah), words in itertools.groupby(rows, key=lambda row: row[:2]):
        # One word of the Quran is written with a space inside it.
        print(surah, ayah, " ".join(text.replace(" ", "") for _, _, text in words), sep="\t")
