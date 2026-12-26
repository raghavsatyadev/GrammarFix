@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.grammarfix.ui.tone

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.action_add_tone
import grammarfix.composeapp.generated.resources.action_delete_tone
import grammarfix.composeapp.generated.resources.action_edit_tone
import grammarfix.composeapp.generated.resources.ic_add_filled
import grammarfix.composeapp.generated.resources.ic_delete_outline_filled
import grammarfix.composeapp.generated.resources.ic_edit_filled
import grammarfix.composeapp.generated.resources.ic_palette_filled
import grammarfix.composeapp.generated.resources.tone_builtin_title
import grammarfix.composeapp.generated.resources.tone_custom_title
import grammarfix.composeapp.generated.resources.tone_edited
import grammarfix.composeapp.generated.resources.tone_elaborate
import grammarfix.composeapp.generated.resources.tone_formal
import grammarfix.composeapp.generated.resources.tone_friendly
import grammarfix.composeapp.generated.resources.tone_intro
import grammarfix.composeapp.generated.resources.tone_no_custom
import grammarfix.composeapp.generated.resources.tone_polish
import grammarfix.composeapp.generated.resources.tone_rephrase
import grammarfix.composeapp.generated.resources.tone_shorten
import io.github.raghavsatyadev.appkit.components.IconTooltip
import io.github.raghavsatyadev.grammarfix.engine.DefaultTonePresets
import io.github.raghavsatyadev.grammarfix.engine.TonePreset
import io.github.raghavsatyadev.grammarfix.engine.hasEditedPrompt
import io.github.raghavsatyadev.grammarfix.ui.components.PreviewContentPadding
import io.github.raghavsatyadev.grammarfix.ui.components.ScreenPreviewSurface
import io.github.raghavsatyadev.grammarfix.ui.components.SectionCard
import io.github.raghavsatyadev.grammarfix.ui.components.StatusPill
import io.github.raghavsatyadev.grammarfix.ui.components.StatusTone
import io.github.raghavsatyadev.grammarfix.ui.components.previewToneReading
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.koin.compose.viewmodel.koinViewModel

/** The tone's name: a translated string for the tones we ship, the user's own words otherwise. */
@Composable
fun toneName(preset: TonePreset): String =
  when (preset.id) {
    DefaultTonePresets.POLISH_ID -> stringResource(Res.string.tone_polish)
    DefaultTonePresets.FORMAL_ID -> stringResource(Res.string.tone_formal)
    DefaultTonePresets.ELABORATE_ID -> stringResource(Res.string.tone_elaborate)
    DefaultTonePresets.SHORTEN_ID -> stringResource(Res.string.tone_shorten)
    DefaultTonePresets.REPHRASE_ID -> stringResource(Res.string.tone_rephrase)
    DefaultTonePresets.FRIENDLY_ID -> stringResource(Res.string.tone_friendly)
    else -> preset.name
  }

/** Tones tab: choose the tone the editor rewrites with, reword its prompt, or write your own. */
@Composable
fun ToneScreen(
  contentPadding: PaddingValues,
  modifier: Modifier = Modifier,
  viewModel: ToneViewModel = koinViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  ToneScreen(
    state = state,
    onEvent = viewModel::onEvent,
    contentPadding = contentPadding,
    modifier = modifier,
  )
}

/**
 * Stateful wrapper holding delete-confirmation state for callers passing [ToneUiState] directly.
 */
@Composable
fun ToneScreen(
  state: ToneUiState,
  onEvent: (ToneEvent) -> Unit,
  contentPadding: PaddingValues,
  modifier: Modifier = Modifier,
) {
  // A delete asks first: a custom prompt can be long, and there is no undo.
  var pendingDelete by remember { mutableStateOf<Pair<String, String>?>(null) }
  ToneScreenContent(
    state = state,
    onEvent = onEvent,
    contentPadding = contentPadding,
    modifier = modifier,
    pendingDelete = pendingDelete,
    onRequestDelete = { id, name -> pendingDelete = id to name },
    onDismissDelete = { pendingDelete = null },
  )
}

/** Stateless body of [ToneScreen], free of ViewModels, DI, and local dialog state. */
@Composable
fun ToneScreenContent(
  state: ToneUiState,
  onEvent: (ToneEvent) -> Unit,
  contentPadding: PaddingValues,
  modifier: Modifier = Modifier,
  pendingDelete: Pair<String, String>? = null,
  onRequestDelete: (id: String, name: String) -> Unit = { _, _ -> },
  onDismissDelete: () -> Unit = {},
) {
  pendingDelete?.let { (id, name) ->
    DeleteToneDialog(
      name = name,
      onConfirm = {
        onEvent(ToneEvent.Delete(id))
        onDismissDelete()
      },
      onDismiss = onDismissDelete,
    )
  }
  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
      modifier =
        Modifier.widthIn(max = 680.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(contentPadding),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      ToneDetectionCard(state, onEvent)

      SectionCard(
        title = stringResource(Res.string.tone_builtin_title),
        icon = vectorResource(Res.drawable.ic_palette_filled),
      ) {
        Text(
          text = stringResource(Res.string.tone_intro),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.selectableGroup(),
        ) {
          state.builtIn.forEach { preset ->
            TonePresetRow(
              preset = preset,
              isSelected = preset.id == state.selectedId,
              onSelect = { onEvent(ToneEvent.Select(preset.id)) },
              onEdit = { onEvent(ToneEvent.Edit(preset.id)) },
              onDelete = null,
            )
          }
        }
      }

      SectionCard(
        title = stringResource(Res.string.tone_custom_title),
        icon = vectorResource(Res.drawable.ic_edit_filled),
      ) {
        if (state.custom.isEmpty()) {
          Text(
            text = stringResource(Res.string.tone_no_custom),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.selectableGroup(),
          ) {
            state.custom.forEach { preset ->
              TonePresetRow(
                preset = preset,
                isSelected = preset.id == state.selectedId,
                onSelect = { onEvent(ToneEvent.Select(preset.id)) },
                onEdit = { onEvent(ToneEvent.Edit(preset.id)) },
                onDelete = { onRequestDelete(preset.id, preset.name) },
              )
            }
          }
        }
        FilledTonalButton(
          shapes = ButtonDefaults.shapes(),
          onClick = { onEvent(ToneEvent.Create) },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(vectorResource(Res.drawable.ic_add_filled), contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text(stringResource(Res.string.action_add_tone))
        }
      }
    }
  }

  state.editor?.let { editor -> ToneEditorDialog(editor = editor, onEvent = onEvent) }
}

private val previewCustomTone =
  TonePreset(
    id = "custom-1",
    name = "Warm & Brief",
    systemPrompt = "Keep it warm, polite, and under three short sentences.",
    usesThinking = true,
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
private fun ToneScreenDarkPreview() {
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
private fun ToneScreenLightPreview() {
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
private fun ToneScreenDetectionOnDarkPreview() {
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
private fun ToneScreenEditorDialogLightPreview() {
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

@Composable
private fun TonePresetRow(
  preset: TonePreset,
  isSelected: Boolean,
  onSelect: () -> Unit,
  onEdit: () -> Unit,
  onDelete: (() -> Unit)?,
) {
  val name = toneName(preset)
  Surface(
    shape = MaterialTheme.shapes.large,
    color =
      if (isSelected) MaterialTheme.colorScheme.primaryContainer
      else MaterialTheme.colorScheme.surfaceContainerHigh,
    modifier =
      Modifier.fillMaxWidth()
        .selectable(selected = isSelected, role = Role.RadioButton, onClick = onSelect),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(start = 8.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
    ) {
      // The row is the radio button for touch and TalkBack; this only draws it.
      RadioButton(selected = isSelected, onClick = null, modifier = Modifier.padding(12.dp))
      Column(Modifier.weight(1f).padding(end = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
          if (preset.hasEditedPrompt) {
            Spacer(Modifier.width(8.dp))
            StatusPill(stringResource(Res.string.tone_edited), StatusTone.NEUTRAL)
          }
        }
        Text(
          text = preset.systemPrompt,
          style = MaterialTheme.typography.labelSmall,
          color =
            if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
            else MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      val editLabel = stringResource(Res.string.action_edit_tone, name)
      IconTooltip(editLabel) {
        IconButton(shapes = IconButtonDefaults.shapes(), onClick = onEdit) {
          Icon(vectorResource(Res.drawable.ic_edit_filled), contentDescription = editLabel)
        }
      }
      if (onDelete != null) {
        val deleteLabel = stringResource(Res.string.action_delete_tone, name)
        IconTooltip(deleteLabel) {
          IconButton(shapes = IconButtonDefaults.shapes(), onClick = onDelete) {
            Icon(
              vectorResource(Res.drawable.ic_delete_outline_filled),
              contentDescription = deleteLabel,
            )
          }
        }
      }
    }
  }
}
