plugins {
    id("albayt.kmp.library")
    id("albayt.koin")
    id("app.cash.sqldelight")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // UserDatabase and its queries are the module's API.
            api(libs.sqldelight.runtime)
            api(libs.koin.core) // databaseModule is public
            api(libs.kotlinx.coroutines.core) // KeptFile's news is followed
        }
        androidMain.dependencies {
            implementation(libs.sqldelight.androidDriver)
            implementation(libs.androidx.sqlite) // the driver's SupportSQLite types
            implementation(libs.androidx.sqlite.framework) // the opener the driver itself uses, with our own answers
        }
        named("androidHostTest").dependencies {
            // KeptSchemaTest opens real files with Android's own SQLite.
            implementation(libs.robolectric.annotations)
            implementation(libs.robolectric.shadowsFramework) // RuntimeEnvironment
            implementation(libs.robolectric)
            implementation(libs.junit)
        }
        iosMain.dependencies {
            implementation(libs.sqldelight.nativeDriver)
        }
    }
}

// The person's own data on the phone: the shelf, the place in the Mushaf, recent searches, settings. Published
// versions have made this database on people's phones, so its schema is never changed by editing a .sq file alone
// (docs/testing/README.md, "Changing what the app keeps"): a change is a migration (migrations/<version>.sqm), and
// every schema a published version made is kept in `databases/`. `check` verifies that each kept schema, carried
// forward by the migrations, is the schema the .sq files describe (verifyCommonMainUserDatabaseMigration), and
// KeptSchemaTest opens each kept file with the app's own driver.
sqldelight {
    databases {
        create("UserDatabase") {
            packageName.set("app.albayt.core.database")
            schemaOutputDirectory.set(file("src/commonMain/sqldelight/databases"))
            verifyMigrations.set(true)
        }
    }
}

// KeptSchemaTest reads the kept schemas; declared, so a cached test result is reused only while they are unchanged.
tasks.withType<Test>().configureEach {
    inputs.dir(layout.projectDirectory.dir("src/commonMain/sqldelight/databases"))
        .withPathSensitivity(PathSensitivity.RELATIVE)
        .withPropertyName("keptSchemas")
}
