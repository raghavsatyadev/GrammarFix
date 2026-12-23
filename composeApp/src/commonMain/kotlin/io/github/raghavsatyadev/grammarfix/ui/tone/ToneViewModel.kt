package io.github.raghavsatyadev.grammarfix.ui.tone

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.raghavsatyadev.grammarfix.data.AppSettingsRepository
import io.github.raghavsatyadev.grammarfix.engine.DefaultTonePresets
import io.github.raghavsatyadev.grammarfix.engine.ToneDetector
import io.github.raghavsatyadev.grammarfix.engine.TonePreset
import io.github.raghavsatyadev.grammarfix.engine.TonePresetRepository
import io.github.raghavsatyadev.grammarfix.engine.ToneReading
import io.github.raghavsatyadev.grammarfix.engine.ToneRecorder
import io.github.raghavsatyadev.grammarfix.engine.hasEditedPrompt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The tone being written in the editor sheet: a new one when [presetId] is null. */
@Immutable
data class ToneEditorState(
  val presetId: String?,
  val name: String,
  val systemPrompt: String,
  val usesThinking: Boolean,
  val isBuiltIn: Boolean,
  /** A built-in tone whose prompt differs from the default can be put back. */
  val canReset: Boolean,
  val initialName: String = name,
  val initialPrompt: String = systemPrompt,
  val initialUsesThinking: Boolean = usesThinking,
) {
  val isValid: Boolean
    get() = name.isNotBlank() && systemPrompt.isNotBlank()

  val hasChanges: Boolean
    get() =
      name != initialName || systemPrompt != initialPrompt || usesThinking != initialUsesThinking
}

@Immutable
data class ToneUiState(
  val presets: List<TonePreset> = emptyList(),
  val selectedId: String = DefaultTonePresets.POLISH_ID,
  val editor: ToneEditorState? = null,
  val detectWhileTyping: Boolean = false,
  val lastReading: ToneReading? = null,
) {
  val builtIn: List<TonePreset>
    get() = presets.filter { it.isBuiltIn }

  val custom: List<TonePreset>
    get() = presets.filterNot { it.isBuiltIn }
}

sealed interface ToneEvent {
  data class Select(val id: String) : ToneEvent

  data class Edit(val id: String) : ToneEvent

  data class Delete(val id: String) : ToneEvent

  data object Create : ToneEvent

  data class NameChanged(val value: String) : ToneEvent

  data class PromptChanged(val value: String) : ToneEvent

  data class ThinkingChanged(val value: Boolean) : ToneEvent

  data object ResetPrompt : ToneEvent

  data object Save : ToneEvent

  data object Dismiss : ToneEvent

  data class DetectWhileTypingChanged(val enabled: Boolean) : ToneEvent
}

/** Drives the Tones tab: choosing a tone, rewording its prompt, and managing the user's own. */
class ToneViewModel(
  private val repository: TonePresetRepository,
  private val settings: AppSettingsRepository,
  private val detector: ToneDetector,
  private val recorder: ToneRecorder,
  private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {

  private val _uiState = MutableStateFlow(ToneUiState(editor = restoreEditor(savedStateHandle)))
  val uiState: StateFlow<ToneUiState> = _uiState.asStateFlow()

  init {
    viewModelScope.launch {
      combine(repository.presets, repository.selected) { presets, selected -> presets to selected }
        .collect { (presets, selected) ->
          _uiState.update { it.copy(presets = presets, selectedId = selected.id) }
        }
    }
    viewModelScope.launch {
      settings.detectToneWhileTyping.collect { on ->
        _uiState.update { it.copy(detectWhileTyping = on) }
      }
    }
    viewModelScope.launch {
      val stored =
        try {
          recorder.latestLabels()?.let { ToneReading(it, summary = "") }
        } catch (e: Exception) {
          e.printStackTrace()
          null
        }
      detector.lastReading.collect { live ->
        _uiState.update { it.copy(lastReading = live ?: stored) }
      }
    }
  }

  fun onEvent(event: ToneEvent) {
    when (event) {
      is ToneEvent.Select -> viewModelScope.launch { repository.select(event.id) }

      is ToneEvent.Edit -> {
        val preset = _uiState.value.presets.firstOrNull { it.id == event.id } ?: return
        setEditor(
          ToneEditorState(
            presetId = preset.id,
            name = preset.name,
            systemPrompt = preset.systemPrompt,
            usesThinking = preset.usesThinking,
            isBuiltIn = preset.isBuiltIn,
            canReset = preset.hasEditedPrompt,
          )
        )
      }

      is ToneEvent.Delete -> viewModelScope.launch { repository.deleteCustom(event.id) }

      ToneEvent.Create ->
        setEditor(
          ToneEditorState(
            presetId = null,
            name = "",
            systemPrompt = "",
            usesThinking = true,
            isBuiltIn = false,
            canReset = false,
          )
        )

      is ToneEvent.NameChanged -> editEditor { it.copy(name = event.value) }

      is ToneEvent.PromptChanged ->
        editEditor { editor ->
          val defaultPrompt = editor.presetId?.let { DefaultTonePresets.byId(it)?.systemPrompt }
          editor.copy(
            systemPrompt = event.value,
            canReset =
              editor.isBuiltIn &&
                defaultPrompt != null &&
                event.value.trim() != defaultPrompt.trim(),
          )
        }

      is ToneEvent.ThinkingChanged -> editEditor { it.copy(usesThinking = event.value) }

      ToneEvent.ResetPrompt -> {
        val editor = _uiState.value.editor ?: return
        val id = editor.presetId ?: return
        val restored = DefaultTonePresets.byId(id) ?: return
        // Only update the editor draft; saving persists the reset, cancelling leaves the saved
        // prompt intact.
        editEditor { it.copy(systemPrompt = restored.systemPrompt, canReset = false) }
      }

      ToneEvent.Save -> {
        val editor = _uiState.value.editor ?: return
        if (!editor.isValid) return
        viewModelScope.launch {
          when {
            editor.isBuiltIn -> {
              val id = editor.presetId!!
              val defaultPrompt = DefaultTonePresets.byId(id)?.systemPrompt?.trim()
              if (defaultPrompt != null && editor.systemPrompt.trim() == defaultPrompt) {
                repository.resetPrompt(id)
              } else {
                repository.editPrompt(id, editor.systemPrompt)
              }
            }
            editor.presetId == null ->
              repository.addCustom(editor.name, editor.systemPrompt, editor.usesThinking)
            else ->
              repository.editCustom(
                editor.presetId,
                editor.name,
                editor.systemPrompt,
                editor.usesThinking,
              )
          }
        }
        setEditor(null)
      }

      ToneEvent.Dismiss -> setEditor(null)

      is ToneEvent.DetectWhileTypingChanged ->
        viewModelScope.launch { settings.setDetectToneWhileTyping(event.enabled) }
    }
  }

  private fun setEditor(editor: ToneEditorState?) {
    saveEditor(savedStateHandle, editor)
    _uiState.update { it.copy(editor = editor) }
  }

  private fun editEditor(transform: (ToneEditorState) -> ToneEditorState) {
    _uiState.update { state ->
      val next = state.editor?.let(transform) ?: return@update state
      saveEditor(savedStateHandle, next)
      state.copy(editor = next)
    }
  }

  private companion object {
    const val KEY_OPEN = "tone_editor_open"
    const val KEY_ID = "tone_editor_id"
    const val KEY_NAME = "tone_editor_name"
    const val KEY_PROMPT = "tone_editor_prompt"
    const val KEY_THINKING = "tone_editor_thinking"
    const val KEY_BUILTIN = "tone_editor_builtin"
    const val KEY_RESET = "tone_editor_reset"
    const val KEY_INIT_NAME = "tone_editor_init_name"
    const val KEY_INIT_PROMPT = "tone_editor_init_prompt"
    const val KEY_INIT_THINKING = "tone_editor_init_thinking"

    fun saveEditor(handle: SavedStateHandle, editor: ToneEditorState?) {
      handle[KEY_OPEN] = editor != null
      if (editor == null) return
      handle[KEY_ID] = editor.presetId
      handle[KEY_NAME] = editor.name
      handle[KEY_PROMPT] = editor.systemPrompt
      handle[KEY_THINKING] = editor.usesThinking
      handle[KEY_BUILTIN] = editor.isBuiltIn
      handle[KEY_RESET] = editor.canReset
      handle[KEY_INIT_NAME] = editor.initialName
      handle[KEY_INIT_PROMPT] = editor.initialPrompt
      handle[KEY_INIT_THINKING] = editor.initialUsesThinking
    }

    fun restoreEditor(handle: SavedStateHandle): ToneEditorState? {
      if (handle.get<Boolean>(KEY_OPEN) != true) return null
      val name = handle.get<String>(KEY_NAME).orEmpty()
      val prompt = handle.get<String>(KEY_PROMPT).orEmpty()
      val thinking = handle.get<Boolean>(KEY_THINKING) ?: true
      return ToneEditorState(
        presetId = handle.get<String>(KEY_ID),
        name = name,
        systemPrompt = prompt,
        usesThinking = thinking,
        isBuiltIn = handle.get<Boolean>(KEY_BUILTIN) ?: false,
        canReset = handle.get<Boolean>(KEY_RESET) ?: false,
        initialName = handle.get<String>(KEY_INIT_NAME) ?: name,
        initialPrompt = handle.get<String>(KEY_INIT_PROMPT) ?: prompt,
        initialUsesThinking = handle.get<Boolean>(KEY_INIT_THINKING) ?: thinking,
      )
    }
  }
}
