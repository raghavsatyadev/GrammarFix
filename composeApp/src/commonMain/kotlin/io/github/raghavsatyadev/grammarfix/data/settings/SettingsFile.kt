package io.github.raghavsatyadev.grammarfix.data.settings

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Bumped only when a field changes meaning; new optional fields keep the same version. */
const val SETTINGS_SCHEMA_VERSION = 1

const val SETTINGS_APP_ID = "grammarfix"

const val SETTINGS_SCHEMA_URL =
  "https://raw.githubusercontent.com/raghavsatyadev/GrammarFix/master/docs/settings.schema.json"

/**
 * Every user setting in one JSON document, so an AI agent (or a person) can read or change all of
 * them at once. The format is published as `docs/settings.schema.json`.
 *
 * Every field is optional on import: a field left out keeps its current value, so an agent can send
 * just the one switch it wants to flip. An export always fills every field.
 */
@Serializable
data class SettingsFile(
  @SerialName("\$schema") val schema: String? = SETTINGS_SCHEMA_URL,
  val schemaVersion: Int? = SETTINGS_SCHEMA_VERSION,
  val app: String? = SETTINGS_APP_ID,
  /** Read the tone of the text once typing settles. Costs battery. */
  val detectToneWhileTyping: Boolean? = null,
  /** Whether the first-launch onboarding is finished; false shows it again on the next start. */
  val onboardingDone: Boolean? = null,
  val tones: TonesSettings? = null,
) {
  companion object {
    /** Top-level keys this version understands; anything else is reported as ignored. */
    val knownKeys =
      setOf("\$schema", "schemaVersion", "app", "detectToneWhileTyping", "onboardingDone", "tones")
  }
}

@Serializable
data class TonesSettings(
  /** Id of the tone the overlay and editor use: a built-in id or a custom tone's id. */
  val selectedPresetId: String? = null,
  /**
   * Edited system prompts for built-in tones, by id. Replaces the whole map when present; a
   * built-in id left out goes back to the shipped prompt.
   */
  val builtInPrompts: Map<String, String>? = null,
  /** The user's own tones. Replaces the whole list when present. */
  val customPresets: List<CustomTone>? = null,
) {
  companion object {
    val knownKeys = setOf("selectedPresetId", "builtInPrompts", "customPresets")
  }
}

@Serializable
data class CustomTone(
  /** Must not be a built-in id. The app names its own `custom-N`. */
  val id: String,
  val name: String,
  val systemPrompt: String,
  /** Lets the model reason before answering; slower but better for heavy rewrites. */
  val usesThinking: Boolean = true,
  val maxOutputTokens: Int = 512,
)

/**
 * What an import did, written next to the file it read so an agent that cannot see the screen still
 * learns whether it worked.
 */
@Serializable
data class SettingsImportResult(
  val ok: Boolean,
  val applied: List<String> = emptyList(),
  val ignored: List<String> = emptyList(),
  val errors: List<String> = emptyList(),
)
