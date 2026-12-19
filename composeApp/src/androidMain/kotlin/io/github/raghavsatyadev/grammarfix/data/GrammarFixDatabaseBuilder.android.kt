package io.github.raghavsatyadev.grammarfix.data

import android.content.Context
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteDriver
import io.github.raghavsatyadev.appkit.database.EncryptedDatabaseDriver
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.Dispatchers
import org.koin.mp.KoinPlatform

/** Encrypted with a key that stays in this phone's Keystore. Never rename it: the data is in it. */
private const val ENCRYPTED_DATABASE_NAME = "grammarfix_encrypted.db"

/**
 * The app's private databases directory, resolved from the Android context at runtime for the same
 * reason `modelStorageDir()` is: a hardcoded `/data/user/0/<pkg>` path is wrong on secondary users
 * and work profiles.
 *
 * Falls back to the JVM temp dir when there is no context in the graph, so previews and screenshot
 * tests — which start Koin without one — still render.
 */
actual fun grammarFixDatabaseBuilder(): RoomDatabase.Builder<GrammarFixDatabase> {
  val context = contextOrNull()
  return if (context != null) {
    Room.databaseBuilder<GrammarFixDatabase>(
      context = context,
      name = context.getDatabasePath(ENCRYPTED_DATABASE_NAME).absolutePath,
    )
  } else {
    val directory = System.getProperty("java.io.tmpdir") ?: "."
    Room.databaseBuilder<GrammarFixDatabase>(name = "$directory/$ENCRYPTED_DATABASE_NAME")
  }
}

/** Versions up to 0.0.8 kept [GRAMMARFIX_DATABASE_NAME] unencrypted; the driver moves it across. */
actual fun grammarFixDatabaseDriver(): SQLiteDriver =
  contextOrNull()?.let {
    EncryptedDatabaseDriver(it, plainFile = it.getDatabasePath(GRAMMARFIX_DATABASE_NAME))
  } ?: NoDatabaseDriver

private fun contextOrNull(): Context? =
  try {
    KoinPlatform.getKoin().get<Context>()
  } catch (e: Exception) {
    e.printStackTrace()
    null
  }

/** Previews have no Keystore and no SQLite library; their queries fail, as any read error does. */
private object NoDatabaseDriver : SQLiteDriver {
  override fun open(fileName: String): SQLiteConnection =
    error("There is no database without an Android context")
}

actual val databaseQueryContext: CoroutineContext = Dispatchers.IO
