package io.github.raghavsatyadev.grammarfix.data.settings

import io.github.raghavsatyadev.grammarfix.data.AppSettingsRepository
import io.github.raghavsatyadev.grammarfix.engine.DefaultTonePresets
import io.github.raghavsatyadev.grammarfix.engine.TonePreset
import io.github.raghavsatyadev.grammarfix.engine.TonePresetRepository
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
      return SettingsImportResult(
        ok = false,
        errors = listOf("Not a valid settings file: ${e.message}"),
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
        errors = listOf("This file is for \"${file.app}\", not \"$SETTINGS_APP_ID\""),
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
        val duplicates = list.groupBy { it.id }.filterValues { it.size > 1 }.keys
        if (duplicates.isNotEmpty()) errors += "tones.customPresets: duplicate ids $duplicates"
        errors += problems
        if (problems.isNotEmpty() || duplicates.isNotEmpty()) null else list
      }
    val prompts =
      input.builtInPrompts?.let { map ->
        val unknown = map.keys - builtInIds
        val blank = map.filterValues { it.isBlank() }.keys
        if (unknown.isNotEmpty()) errors += "tones.builtInPrompts: unknown built-in ids $unknown"
        if (blank.isNotEmpty()) errors += "tones.builtInPrompts: empty prompt for $blank"
        if (unknown.isEmpty() && blank.isEmpty()) map.mapValues { it.value.trim() } else null
      }
    val customIds = custom?.map { it.id } ?: current.customPresets.map { it.id }
    val selected =
      input.selectedPresetId?.let { id ->
        if (id in builtInIds || id in customIds) id
        else {
          errors += "tones.selectedPresetId: no tone with id \"$id\""
          null
        }
      }
    if (custom == null && prompts == null && selected == null) return

    tones.replaceAll { settings ->
      settings.copy(
        selectedPresetId = selected ?: settings.selectedPresetId,
        builtInPrompts = prompts ?: settings.builtInPrompts,
        customPresets = custom?.map { it.toPreset() } ?: settings.customPresets,
      )
    }
    if (custom != null) applied += "tones.customPresets"
    if (prompts != null) applied += "tones.builtInPrompts"
    if (selected != null) applied += "tones.selectedPresetId"
  }

  private fun customToneProblems(tone: CustomTone, builtInIds: Set<String>): List<String> =
    buildList {
      val at = "tones.customPresets[${tone.id}]"
      if (tone.id.isBlank()) add("$at: id is empty")
      if (tone.id in builtInIds) add("$at: id is a built-in tone's id")
      if (tone.name.isBlank()) add("$at: name is empty")
      if (tone.systemPrompt.isBlank()) add("$at: systemPrompt is empty")
      if (tone.maxOutputTokens !in 16..4096) add("$at: maxOutputTokens must be 16..4096")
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
