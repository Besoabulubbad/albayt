# `:core:database`

The person's own data on the phone, in one SQLite file (`user.db`): the shelf (collections and their verses, and the notes), the place in the Mushaf, the recent searches and the small settings. SQLDelight makes `UserDatabase` from the `.sq` files.

Published versions have made this file on people's phones, so its schema is never changed by editing a `.sq` file alone. Every schema a published version made is kept in `src/commonMain/sqldelight/databases/`, a change is a migration in `src/commonMain/sqldelight/migrations/`, and the build and `KeptSchemaTest` hold the two together. The steps are in [docs/testing/README.md](../../docs/testing/README.md#changing-what-the-app-keeps).

The schema is at version 2: migration 1 (`migrations/1.sqm`) added the table of notes. A deleted note is a deleted row, and `Erasing` makes its words leave the file's bytes too (the same page, "A deleted note leaves the file").

Contract and allowed dependencies: [docs/architecture/modules.md](../../docs/architecture/modules.md).
