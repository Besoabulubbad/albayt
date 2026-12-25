# `:core:database`

The person's own data on the phone, in one SQLite file (`user.db`): the shelf (collections, their verses and notes), the place in the Mushaf, the recent searches and the small settings. SQLDelight makes `UserDatabase` from the `.sq` files.

Published versions have made this file on people's phones, so its schema is never changed by editing a `.sq` file alone. Every schema a published version made is kept in `src/commonMain/sqldelight/databases/`, a change is a migration in `src/commonMain/sqldelight/migrations/`, and the build and `KeptSchemaTest` hold the two together. The steps are in [docs/testing/README.md](../../docs/testing/README.md#changing-what-the-app-keeps).

Contract and allowed dependencies: [docs/architecture/modules.md](../../docs/architecture/modules.md).
