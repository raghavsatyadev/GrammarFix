package io.github.raghavsatyadev.grammarfix.data

import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteDriver
import kotlin.coroutines.CoroutineContext

/** File name of the unencrypted database. Android only reads it to move an older one across. */
const val GRAMMARFIX_DATABASE_NAME = "grammarfix.db"

/** Where the database file lives; the only part of it that differs per platform. */
expect fun grammarFixDatabaseBuilder(): RoomDatabase.Builder<GrammarFixDatabase>

/** Reads and writes the database file: encrypted on Android, the bundled SQLite elsewhere. */
expect fun grammarFixDatabaseDriver(): SQLiteDriver

/**
 * What Room runs queries on. The drivers block while they read the file, so this is
 * `Dispatchers.IO` where there is one; Kotlin/Native does not expose one, and falls back to
 * `Dispatchers.Default`.
 */
expect val databaseQueryContext: CoroutineContext

/** Opens the database with the platform's [grammarFixDatabaseDriver]. */
fun openGrammarFixDatabase(
  builder: RoomDatabase.Builder<GrammarFixDatabase> = grammarFixDatabaseBuilder()
): GrammarFixDatabase =
  builder
    .setDriver(grammarFixDatabaseDriver())
    .setQueryCoroutineContext(databaseQueryContext)
    .build()
