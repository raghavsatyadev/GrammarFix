package io.github.raghavsatyadev.grammarfix.engine

import io.github.raghavsatyadev.grammarfix.data.AcceptedFixDao
import io.github.raghavsatyadev.grammarfix.data.AcceptedFixEntity
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Writes one `accepted_fix` row per fix the overlay put into a field, and takes them back on Undo.
 *
 * Only the kind is kept: the suggestion's words are read for [kind] and dropped (#19).
 *
 * The service launches [record] and [unrecord] as separate coroutines, so an Undo right after an
 * Accept could reach the database first: it would delete nothing (or an older fix) and the row
 * inserted a moment later would stay counted for a fix the user took back. [lock] is fair, so the
 * calls run in the order they were launched.
 */
class AcceptedFixRecorder(
  private val dao: AcceptedFixDao,
  private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {

  private val lock = Mutex()

  suspend fun record(fixes: List<TextSuggestion>) {
    if (fixes.isEmpty()) return
    val at = now()
    lock.withLock {
      guarded {
        dao.insertAll(fixes.map { AcceptedFixEntity(at = at, kind = it.kind.diffType.name) })
      }
    }
  }

  /** Undo of an action that applied [count] fixes. */
  suspend fun unrecord(count: Int) {
    if (count > 0) lock.withLock { guarded { dao.deleteLatest(count) } }
  }

  /**
   * The service launches these in fire-and-forget coroutines, so an exception here would crash the
   * whole app. Losing one analytics row is harmless; a database error must not take the overlay
   * down with it.
   */
  private suspend fun guarded(block: suspend () -> Unit) {
    try {
      block()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      println("AcceptedFixRecorder: could not update accepted fixes: ${e.message}")
    }
  }
}

private val SuggestionKind.diffType: DiffType
  get() =
    when (this) {
      SuggestionKind.ADD -> DiffType.INSERTED
      SuggestionKind.REMOVE -> DiffType.DELETED
      SuggestionKind.REPLACE -> DiffType.REPLACED
    }
