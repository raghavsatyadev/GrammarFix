package com.raghavsatyadev.grammarfix.ui.tone

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.raghavsatyadev.grammarfix.engine.DefaultTonePresets
import com.raghavsatyadev.grammarfix.engine.TonePreset
import com.raghavsatyadev.grammarfix.engine.ToneReading
import com.raghavsatyadev.grammarfix.ui.components.PreviewContentPadding
import com.raghavsatyadev.grammarfix.ui.components.ScreenPreviewSurface

private val previewCustomTone =
  TonePreset(
    id = "custom-1",
    name = "Warm & Brief",
    systemPrompt = "Keep it warm, polite, and under three short sentences.",
    usesThinking = true,
  )

private val previewToneReading =
  ToneReading(
    labels = listOf("casual", "urgent"),
    summary = "Relaxed wording with a pressing deadline.",
  )

@Composable
private fun TonePreviewHost(
  state: ToneUiState,
  darkTheme: Boolean,
  pendingDelete: Pair<String, String>? = null,
) {
  ScreenPreviewSurface(darkTheme = darkTheme) {
    ToneScreenContent(
      state = state,
      onEvent = {},
      contentPadding = PreviewContentPadding,
      pendingDelete = pendingDelete,
    )
  }
}

@Preview(showBackground = true)
@Composable
fun ToneScreenDarkPreview() {
  TonePreviewHost(
    state =
      ToneUiState(
        presets = DefaultTonePresets.all + previewCustomTone,
        selectedId = DefaultTonePresets.SHORTEN_ID,
      ),
    darkTheme = true,
  )
}

@Preview(showBackground = true)
@Composable
fun ToneScreenLightPreview() {
  TonePreviewHost(
    state =
      ToneUiState(
        presets = DefaultTonePresets.all + previewCustomTone,
        selectedId = DefaultTonePresets.SHORTEN_ID,
      ),
    darkTheme = false,
  )
}

@Preview(showBackground = true, heightDp = 900)
@Composable
fun ToneScreenDetectionOnDarkPreview() {
  TonePreviewHost(
    state =
      ToneUiState(
        presets = DefaultTonePresets.all,
        selectedId = DefaultTonePresets.POLISH_ID,
        detectWhileTyping = true,
        lastReading = previewToneReading,
      ),
    darkTheme = true,
  )
}

@Preview(showBackground = true)
@Composable
fun ToneScreenEditorDialogLightPreview() {
  TonePreviewHost(
    state =
      ToneUiState(
        presets = DefaultTonePresets.all + previewCustomTone,
        selectedId = previewCustomTone.id,
        editor =
          ToneEditorState(
            presetId = previewCustomTone.id,
            name = previewCustomTone.name,
            systemPrompt = previewCustomTone.systemPrompt,
            usesThinking = previewCustomTone.usesThinking,
            isBuiltIn = false,
            canReset = false,
          ),
      ),
    darkTheme = false,
  )
}
