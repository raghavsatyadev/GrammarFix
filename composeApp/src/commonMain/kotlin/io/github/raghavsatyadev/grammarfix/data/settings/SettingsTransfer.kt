package io.github.raghavsatyadev.grammarfix.data.settings

import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.error_import_blank_tone
import grammarfix.composeapp.generated.resources.error_import_builtin_tone
import grammarfix.composeapp.generated.resources.error_import_duplicate_tone
import grammarfix.composeapp.generated.resources.error_import_empty_builtin_prompt
import grammarfix.composeapp.generated.resources.error_import_invalid_json
import grammarfix.composeapp.generated.resources.error_import_invalid_max_tokens
import grammarfix.composeapp.generated.resources.error_import_save_failed
import grammarfix.composeapp.generated.resources.error_import_unknown_builtin_tone
import grammarfix.composeapp.generated.resources.error_import_unknown_selected_tone
import grammarfix.composeapp.generated.resources.error_import_unsupported_version
import grammarfix.composeapp.generated.resources.error_import_wrong_app
import io.github.raghavsatyadev.grammarfix.data.AppSettingsRepository
import io.github.raghavsatyadev.grammarfix.engine.DefaultTonePresets
import io.github.raghavsatyadev.grammarfix.engine.TonePreset
import io.github.raghavsatyadev.grammarfix.engine.TonePresetRepository
import io.github.raghavsatyadev.grammarfix.engine.resString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/**
 * Reads and writes every user setting as one [SettingsFile] JSON document.
 *
 * Import applies only the fields that are present and checks each one first: a bad field is
 * reported and skipped, the rest still apply. Unknown keys are reported as ignored, never fatal, so
 * a file written for a newer version still sets what this version knows.
 */
class SettingsTransfer(
  private val appSettings: AppSettingsRepository,
  private val tones: TonePresetRepository,
) {

  suspend fun export(): SettingsFile {
    appSettings.awaitLoaded()
    val toneSettings = tones.snapshot()
    return SettingsFile(
      detectToneWhileTyping = appSettings.detectToneWhileTyping.value,
      onboardingDone = appSettings.onboardingDone.value ?: false,
      tones =
        TonesSettings(
          selectedPresetId = toneSettings.selectedPresetId,
          builtInPrompts = toneSettings.builtInPrompts,
          customPresets =
            toneSettings.customPresets.map {
              CustomTone(it.id, it.name, it.systemPrompt, it.usesThinking, it.maxOutputTokens)
            },
        ),
    )
  }

  suspend fun exportJson(): String = json.encodeToString(SettingsFile.serializer(), export())

  fun resultJson(result: SettingsImportResult): String =
    json.encodeToString(SettingsImportResult.serializer(), result)

  suspend fun importJson(text: String): SettingsImportResult {
    val root: JsonObject
    try {
      root = json.parseToJsonElement(text).jsonObject
    } catch (e: Exception) {
      val detail = e.message.orEmpty()
      return SettingsImportResult(
        ok = false,
        errors =
          listOf(
            resString(
              Res.string.error_import_invalid_json,
              "Not a valid settings file: $detail",
              detail,
            )
          ),
      )
    }
    val applied = mutableListOf<String>()
    val errors = mutableListOf<String>()
    val file = decodeValidFields(root, errors)
    val ignored = (root.keys - SettingsFile.knownKeys).toMutableList()
    (root["tones"] as? JsonObject)?.let { tonesJson ->
      ignored += (tonesJson.keys - TonesSettings.knownKeys).map { "tones.$it" }
    }

    if (file.app != null && file.app != SETTINGS_APP_ID) {
      return SettingsImportResult(
        ok = false,
        ignored = ignored,
        errors =
          listOf(
            resString(
              Res.string.error_import_wrong_app,
              "This file is for \"${file.app}\", not \"$SETTINGS_APP_ID\".",
              file.app,
              SETTINGS_APP_ID,
            )
          ),
      )
    }

    if (file.schemaVersion != null && file.schemaVersion > SETTINGS_SCHEMA_VERSION) {
      return SettingsImportResult(
        ok = false,
        ignored = ignored,
        errors =
          listOf(
            resString(
              Res.string.error_import_unsupported_version,
              "This settings file was made by a newer version of GrammarFix.",
            )
          ),
      )
    }

    file.detectToneWhileTyping?.let {
      appSettings.setDetectToneWhileTyping(it)
      applied += "detectToneWhileTyping"
    }
    file.onboardingDone?.let {
      appSettings.setOnboardingDone(it)
      applied += "onboardingDone"
    }
    file.tones?.let { applyTones(it, applied, errors) }

    return SettingsImportResult(ok = errors.isEmpty(), applied, ignored, errors)
  }

  /** Decodes [root], dropping each field (or `tones` sub-field) whose value has the wrong type. */
  private fun decodeValidFields(root: JsonObject, errors: MutableList<String>): SettingsFile {
    fun fits(probe: JsonObject) = runCatching {
      json.decodeFromJsonElement(SettingsFile.serializer(), probe)
    }
    val kept = mutableMapOf<String, JsonElement>()
    for ((key, value) in root) {
      val tones = value as? JsonObject
      if (key == "tones" && tones != null) {
        val keptTones = tones.filter { (sub, v) ->
          fits(JsonObject(mapOf(key to JsonObject(mapOf(sub to v)))))
            .onFailure {
              errors += "tones.$sub: ${it.message?.lineSequence()?.firstOrNull()}"
            }
            .isSuccess
        }
        kept[key] = JsonObject(keptTones)
      } else {
        fits(JsonObject(mapOf(key to value)))
          .onSuccess { kept[key] = value }
          .onFailure { errors += "$key: ${it.message?.lineSequence()?.firstOrNull()}" }
      }
    }
    return json.decodeFromJsonElement(SettingsFile.serializer(), JsonObject(kept))
  }

  private suspend fun applyTones(
    input: TonesSettings,
    applied: MutableList<String>,
    errors: MutableList<String>,
  ) {
    val builtInIds = DefaultTonePresets.all.map { it.id }.toSet()
    val current = tones.snapshot()

    val custom =
      input.customPresets?.let { list ->
        val problems = list.flatMap { customToneProblems(it, builtInIds) }
        val duplicates = list.groupBy { it.id.trim() }.filterValues { it.size > 1 }.keys
        if (duplicates.isNotEmpty()) {
          val ids = duplicates.joinToString(", ")
          errors +=
            resString(Res.string.error_import_duplicate_tone, "Duplicate tone ID: $ids.", ids)
        }
        errors += problems
        if (problems.isNotEmpty() || duplicates.isNotEmpty()) null else list
      }
    val prompts =
      input.builtInPrompts?.let { map ->
        val normalized = map.mapKeys { it.key.trim() }
        val unknown = normalized.keys - builtInIds
        val blank = normalized.filterValues { it.isBlank() }.keys
        if (unknown.isNotEmpty()) {
          val ids = unknown.joinToString(", ")
          errors +=
            resString(
              Res.string.error_import_unknown_builtin_tone,
              "Unknown built-in tone ID: $ids.",
              ids,
            )
        }
        if (blank.isNotEmpty()) {
          val ids = blank.joinToString(", ")
          errors +=
            resString(
              Res.string.error_import_empty_builtin_prompt,
              "Empty prompt for built-in tone: $ids.",
              ids,
            )
        }
        if (unknown.isEmpty() && blank.isEmpty()) normalized.mapValues { it.value.trim() } else null
      }
    val customIds = custom?.map { it.id.trim() } ?: current.customPresets.map { it.id }
    val selected =
      input.selectedPresetId?.trim()?.let { id ->
        if (id in builtInIds || id in customIds) id
        else {
          errors +=
            resString(
              Res.string.error_import_unknown_selected_tone,
              "Selected tone ID does not exist: $id.",
              id,
            )
          null
        }
      }
    if (custom == null && prompts == null && selected == null) return

    try {
      tones.replaceAll { settings ->
        settings.copy(
          selectedPresetId = selected ?: settings.selectedPresetId,
          builtInPrompts = prompts ?: settings.builtInPrompts,
          customPresets = custom?.map { it.toPreset() } ?: settings.customPresets,
        )
      }
    } catch (_: Exception) {
      errors += resString(Res.string.error_import_save_failed, "Could not save imported settings.")
      return
    }
    if (custom != null) applied += "tones.customPresets"
    if (prompts != null) applied += "tones.builtInPrompts"
    if (selected != null) applied += "tones.selectedPresetId"
  }

  private suspend fun customToneProblems(tone: CustomTone, builtInIds: Set<String>): List<String> =
    buildList {
      val trimmedId = tone.id.trim()
      if (trimmedId.isBlank() || tone.name.isBlank() || tone.systemPrompt.isBlank()) {
        add(
          resString(
            Res.string.error_import_blank_tone,
            "Custom tone ID, name, and prompt cannot be blank.",
          )
        )
      }
      if (trimmedId in builtInIds) {
        add(
          resString(
            Res.string.error_import_builtin_tone,
            "Custom tone ID cannot match a built-in tone: $trimmedId.",
            trimmedId,
          )
        )
      }
      if (tone.maxOutputTokens !in 16..4096) {
        add(
          resString(
            Res.string.error_import_invalid_max_tokens,
            "Max output tokens for \"$trimmedId\" must be between 16 and 4096.",
            trimmedId,
          )
        )
      }
    }

  private fun CustomTone.toPreset() =
    TonePreset(
      id = id.trim(),
      name = name.trim(),
      systemPrompt = systemPrompt.trim(),
      usesThinking = usesThinking,
      maxOutputTokens = maxOutputTokens,
      outputGrowth = 2f,
      isBuiltIn = false,
    )

  companion object {
    val json = Json {
      ignoreUnknownKeys = true
      prettyPrint = true
      encodeDefaults = true
    }
  }
}
