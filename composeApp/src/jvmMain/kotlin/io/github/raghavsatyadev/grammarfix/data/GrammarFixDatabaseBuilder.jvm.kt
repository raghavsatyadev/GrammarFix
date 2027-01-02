package io.github.raghavsatyadev.grammarfix.data

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteDriver
import io.github.raghavsatyadev.appkit.database.DatabaseKeyStoreException
import io.github.raghavsatyadev.appkit.database.EncryptedDatabaseDriver
import io.github.raghavsatyadev.appkit.database.encryptedDatabaseAvailable
import io.github.raghavsatyadev.grammarfix.engine.modelStorageDir
import java.io.File
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.Dispatchers

private const val APP_ID = "io.github.raghavsatyadev.grammarfix"

/** Beside the model, encrypted at rest with a key in the host OS key store. */
actual fun grammarFixDatabaseBuilder(): RoomDatabase.Builder<GrammarFixDatabase> =
  Room.databaseBuilder<GrammarFixDatabase>(
    name = File(modelStorageDir(), ENCRYPTED_DATABASE_NAME).absolutePath
  )

/**
 * Opens [ENCRYPTED_DATABASE_NAME] via DPAPI, macOS Keychain, or Linux Secret Service, migrating any
 * legacy unencrypted [GRAMMARFIX_DATABASE_NAME] in place and failing closed when unavailable.
 */
actual fun grammarFixDatabaseDriver(): SQLiteDriver {
  if (!encryptedDatabaseAvailable) {
    throw DatabaseKeyStoreException(
      DatabaseKeyStoreException.Reason.UNAVAILABLE,
      "No secure system key store is available for the encrypted GrammarFix database",
    )
  }
  val dir = File(modelStorageDir()).apply { mkdirs() }
  return EncryptedDatabaseDriver(
    appId = APP_ID,
    plainFile = File(dir, GRAMMARFIX_DATABASE_NAME),
    keyDir = dir,
  )
}

actual val databaseQueryContext: CoroutineContext = Dispatchers.IO
