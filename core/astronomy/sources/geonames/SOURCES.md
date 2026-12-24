# GeoNames city list sources

From [GeoNames](https://www.geonames.org/) (licence: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/); credited in THIRD_PARTY.md and «مصادر النص والصوت»), downloaded 2026-12-02 from `https://download.geonames.org/export/dump/`. The app's list (`files/cities.tsv`, `countries.tsv`, `regions.tsv`) is generated from these at build time (`albayt.city.list`); nothing here is edited by hand.

| File | What | SHA-256 |
|---|---|---|
| `cities15000.zip` | Every place with 15,000 people or more (34,256), as published | `5603948370fac70d775f116301f5eae1d83c1e67ad4b43e98db77b7e2a55d2bb` |
| `countryInfo.txt` | Countries: code, name, GeoNames id | `79f8f59ea01cbb40438bf1856dd6c2ff201f03f8fc72d0530b2646aaf603ef04` |
| `admin1CodesASCII.txt` | First-level regions (provinces, states) | `2e4867f5397acb056ea26377601b57af37cb4c81399770225018e9e439e91ad3` |
| `alternate-names-ar.tsv` | The Arabic (`ar`) rows of `alternateNamesV2.txt` for those cities, countries and regions (12,563 rows) | `9964343559c512f37ea986bacfd741b04546fab071a086f1bc8186bd8c957bcc` |

`alternate-names-ar.tsv` is cut from `alternateNamesV2.zip` (787 MB unpacked; SHA-256 `aa6a2ef33efedc60c956bd9da8eab64d807bf315e8c6b1188893a90df54f41dd`) so the repository does not carry the whole file. To redo it:

```bash
unzip -o cities15000.zip
{ cut -f1 cities15000.txt; grep -v '^#' countryInfo.txt | cut -f17; cut -f4 admin1CodesASCII.txt; } > ids.txt
unzip -p alternateNamesV2.zip alternateNamesV2.txt | awk -F'\t' 'NR==FNR{ids[$1]=1; next} $3=="ar" && ($2 in ids)' ids.txt - > alternate-names-ar.tsv
```

Columns of `alternate-names-ar.tsv` (GeoNames): alternateNameId, geonameid, isolanguage, name, isPreferredName, isShortName, isColloquial, isHistoric, from, to.

Coverage (2026-12-02): Arabic rows for 8,935 of 34,256 cities (26%), 1,009 of 1,568 in Arab countries; 8,930 are shown in Arabic, because the other 5 have only colloquial or historic Arabic names, which the list never uses (GeoNames' preferred name first; countries prefer the short form). The others are shown by their usual Latin name, with the country in Arabic (owner, 2026-12-02).

## Names that are the app's own

The source files are kept as published. The list built from them (`CityListBuilder`) differs from GeoNames in three names, by the owner's decision of 24 December 2026 that the list names no «إسرائيل»:

- the countries GeoNames codes `IL` and `PS` are both «فلسطين» ("Palestine");
- the region `IL.WE`, which GeoNames calls "Judea and Samaria Area", is «الضفة الغربية» ("West Bank").

`CityDirectoryTest` holds this over the whole generated list.
