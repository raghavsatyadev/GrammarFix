package io.github.raghavsatyadev.grammarfix.data

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteDriver
import io.github.raghavsatyadev.appkit.database.EncryptedDatabaseDriver
import io.github.raghavsatyadev.grammarfix.engine.modelStorageDir
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.Dispatchers

private const val APP_ID = "io.github.raghavsatyadev.grammarfix"

/** Beside the model, encrypted at rest with a 32-byte key in the iOS Keychain. */
actual fun grammarFixDatabaseBuilder(): RoomDatabase.Builder<GrammarFixDatabase> =
  Room.databaseBuilder<GrammarFixDatabase>(name = "${modelStorageDir()}/$ENCRYPTED_DATABASE_NAME")

/** Migrates any legacy unencrypted [GRAMMARFIX_DATABASE_NAME] into [ENCRYPTED_DATABASE_NAME]. */
actual fun grammarFixDatabaseDriver(): SQLiteDriver =
  EncryptedDatabaseDriver(
    plainFilePath = "${modelStorageDir()}/$GRAMMARFIX_DATABASE_NAME",
    appId = APP_ID,
  )

actual val databaseQueryContext: CoroutineContext = Dispatchers.Default
