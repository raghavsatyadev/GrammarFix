package io.github.raghavsatyadev.grammarfix.engine

import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

/**
 * Resolves a Compose multiplatform string resource from non-composable suspend code, falling back
 * to [fallback] when running in headless unit tests without a resource environment.
 */
internal suspend fun resString(
  resource: StringResource,
  fallback: String,
  vararg args: Any,
): String = runCatching { getString(resource, *args) }.getOrDefault(fallback)
