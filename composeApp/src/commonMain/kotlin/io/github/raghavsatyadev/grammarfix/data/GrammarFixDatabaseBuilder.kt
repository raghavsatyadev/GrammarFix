package io.github.raghavsatyadev.grammarfix.data

import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteDriver
import kotlin.coroutines.CoroutineContext

/**
 * File name of legacy unencrypted databases; migrated automatically into [ENCRYPTED_DATABASE_NAME].
 */
const val GRAMMARFIX_DATABASE_NAME = "grammarfix.db"

/** Encrypted-at-rest SQLCipher database file name across Android, Desktop JVM, and iOS. */
internal const val ENCRYPTED_DATABASE_NAME = "grammarfix_encrypted.db"

/** Where the database file lives; the only part of it that differs per platform. */
expect fun grammarFixDatabaseBuilder(): RoomDatabase.Builder<GrammarFixDatabase>

/** Reads and writes the database file, encrypted at rest on every platform. */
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
