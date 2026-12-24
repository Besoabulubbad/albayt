# The design

- **`v10/`** is the design of البيت, final and binding ([ADR 0036](../docs/adr/0036-design-v10-final.md), [0038](../docs/adr/0038-design-v10-answers.md), [0042](../docs/adr/0042-design-v10-final-package.md)). It is the designer's package, verbatim. Start with [`v10/README.md`](v10/README.md).
- **`data/`** is not a design. It is the content that came with the earlier designs and that the app still ships, unchanged: the doors (`abwab-4.json`), the slider (`dhikr-slider.json`), the sixty hizbs (`hizb-60.json`) and الضياء (`diyaa-food.json`, with its source beside it).
  - The Quran database build copies the `.json` files into the app, and `ContentPlacementTest` places every quote in them in the shipped text.
  - The index of قُرآن reads the hizbs today. The doors and الضياء are kept for ضِياء, which returns after this version ([the module list](../docs/architecture/modules.md), "Removed").
  - It stays in this folder because moving it changes the Quran database build, which is changed only with the whole-Quran proofs ([testing/search.md](../docs/testing/search.md)).

The files of the designs before v10 (v5 to v9: their briefs, boards, screens, tokens, brand and drawings) left the tree on 24 December 2026. The rules v10 keeps from them are in [docs/guides/copy-and-accessibility.md](../docs/guides/copy-and-accessibility.md), which also says what each of their names means now. The files are in the repository's history: every version up to the tag `v0.8.0` holds them.
