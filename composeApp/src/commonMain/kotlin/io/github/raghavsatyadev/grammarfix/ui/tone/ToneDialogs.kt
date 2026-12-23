@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.grammarfix.ui.tone

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.action_cancel
import grammarfix.composeapp.generated.resources.action_delete
import grammarfix.composeapp.generated.resources.action_delete_tone
import grammarfix.composeapp.generated.resources.action_discard
import grammarfix.composeapp.generated.resources.action_keep_editing
import grammarfix.composeapp.generated.resources.action_reset_prompt
import grammarfix.composeapp.generated.resources.action_save
import grammarfix.composeapp.generated.resources.ic_delete_outline_filled
import grammarfix.composeapp.generated.resources.ic_mood_filled
import grammarfix.composeapp.generated.resources.ic_thermostat_filled
import grammarfix.composeapp.generated.resources.tone_delete_message
import grammarfix.composeapp.generated.resources.tone_detect_warning
import grammarfix.composeapp.generated.resources.tone_detect_while_typing_desc
import grammarfix.composeapp.generated.resources.tone_detect_while_typing_title
import grammarfix.composeapp.generated.resources.tone_detection_title
import grammarfix.composeapp.generated.resources.tone_discard_body
import grammarfix.composeapp.generated.resources.tone_discard_title
import grammarfix.composeapp.generated.resources.tone_editor_name
import grammarfix.composeapp.generated.resources.tone_editor_new
import grammarfix.composeapp.generated.resources.tone_editor_prompt
import grammarfix.composeapp.generated.resources.tone_last_reading
import grammarfix.composeapp.generated.resources.tone_no_reading
import grammarfix.composeapp.generated.resources.tone_privacy_note
import grammarfix.composeapp.generated.resources.tone_thinking_desc
import grammarfix.composeapp.generated.resources.tone_thinking_title
import io.github.raghavsatyadev.grammarfix.ui.ToneReadingView
import io.github.raghavsatyadev.grammarfix.ui.components.SectionCard
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * Tone detection (#32): the "Detect tone while typing" switch, with its warning, and the latest
 * reading — labels and the model's one-line summary.
 */
@Composable
internal fun ToneDetectionCard(state: ToneUiState, onEvent: (ToneEvent) -> Unit) {
  SectionCard(
    title = stringResource(Res.string.tone_detection_title),
    icon = vectorResource(Res.drawable.ic_mood_filled),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Column(Modifier.weight(1f).padding(end = 8.dp)) {
        Text(
          text = stringResource(Res.string.tone_detect_while_typing_title),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = stringResource(Res.string.tone_detect_while_typing_desc),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Switch(
        checked = state.detectWhileTyping,
        onCheckedChange = { onEvent(ToneEvent.DetectWhileTypingChanged(it)) },
      )
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(
        vectorResource(Res.drawable.ic_thermostat_filled),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.tertiary,
        modifier = Modifier.size(18.dp),
      )
      Spacer(Modifier.width(8.dp))
      Text(
        text = stringResource(Res.string.tone_detect_warning),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.tertiary,
      )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Text(
      text = stringResource(Res.string.tone_last_reading),
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.SemiBold,
    )
    val reading = state.lastReading
    if (reading == null) {
      Text(
        text = stringResource(Res.string.tone_no_reading),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    } else {
      ToneReadingView(reading.labels, reading.summary)
    }
    Text(
      text = stringResource(Res.string.tone_privacy_note),
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
internal fun ToneEditorDialog(editor: ToneEditorState, onEvent: (ToneEvent) -> Unit) {
  var showDiscardConfirm by rememberSaveable { mutableStateOf(false) }
  val requestDismiss: () -> Unit = {
    if (editor.hasChanges) showDiscardConfirm = true else onEvent(ToneEvent.Dismiss)
  }

  AlertDialog(
    modifier = Modifier.padding(horizontal = 16.dp).widthIn(max = 520.dp).fillMaxWidth(),
    properties =
      DialogProperties(
        usePlatformDefaultWidth = false,
        dismissOnClickOutside = !editor.hasChanges,
      ),
    onDismissRequest = requestDismiss,
    title = {
      Text(if (editor.presetId == null) stringResource(Res.string.tone_editor_new) else editor.name)
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // A built-in tone keeps its name and its worked examples; only the prompt is the user's.
        if (!editor.isBuiltIn) {
          OutlinedTextField(
            value = editor.name,
            onValueChange = { onEvent(ToneEvent.NameChanged(it)) },
            label = { Text(stringResource(Res.string.tone_editor_name)) },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
          )
        }
        OutlinedTextField(
          value = editor.systemPrompt,
          onValueChange = { onEvent(ToneEvent.PromptChanged(it)) },
          label = { Text(stringResource(Res.string.tone_editor_prompt)) },
          minLines = 5,
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
        )
        if (!editor.isBuiltIn) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
              Text(
                text = stringResource(Res.string.tone_thinking_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = stringResource(Res.string.tone_thinking_desc),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = editor.usesThinking,
              onCheckedChange = { onEvent(ToneEvent.ThinkingChanged(it)) },
            )
          }
        }
        if (editor.canReset) {
          TextButton(
            shapes = ButtonDefaults.shapes(),
            onClick = { onEvent(ToneEvent.ResetPrompt) },
          ) {
            Text(stringResource(Res.string.action_reset_prompt))
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        shapes = ButtonDefaults.shapes(),
        onClick = { onEvent(ToneEvent.Save) },
        enabled = editor.isValid,
      ) {
        Text(stringResource(Res.string.action_save))
      }
    },
    dismissButton = {
      TextButton(shapes = ButtonDefaults.shapes(), onClick = requestDismiss) {
        Text(stringResource(Res.string.action_cancel))
      }
    },
  )

  if (showDiscardConfirm) {
    AlertDialog(
      modifier = Modifier.padding(horizontal = 16.dp).widthIn(max = 440.dp).fillMaxWidth(),
      properties = DialogProperties(usePlatformDefaultWidth = false),
      onDismissRequest = { showDiscardConfirm = false },
      title = { Text(stringResource(Res.string.tone_discard_title)) },
      text = { Text(stringResource(Res.string.tone_discard_body)) },
      confirmButton = {
        TextButton(
          shapes = ButtonDefaults.shapes(),
          onClick = {
            showDiscardConfirm = false
            onEvent(ToneEvent.Dismiss)
          },
          colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
        ) {
          Text(stringResource(Res.string.action_discard))
        }
      },
      dismissButton = {
        TextButton(
          shapes = ButtonDefaults.shapes(),
          onClick = { showDiscardConfirm = false },
        ) {
          Text(stringResource(Res.string.action_keep_editing))
        }
      },
    )
  }
}

@Composable
internal fun DeleteToneDialog(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
  AlertDialog(
    modifier = Modifier.padding(horizontal = 16.dp).widthIn(max = 520.dp).fillMaxWidth(),
    properties = DialogProperties(usePlatformDefaultWidth = false),
    onDismissRequest = onDismiss,
    icon = {
      Icon(vectorResource(Res.drawable.ic_delete_outline_filled), contentDescription = null)
    },
    title = { Text(stringResource(Res.string.action_delete_tone, name)) },
    text = { Text(stringResource(Res.string.tone_delete_message)) },
    confirmButton = {
      TextButton(
        shapes = ButtonDefaults.shapes(),
        onClick = onConfirm,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
      ) {
        Text(stringResource(Res.string.action_delete))
      }
    },
    dismissButton = {
      TextButton(shapes = ButtonDefaults.shapes(), onClick = onDismiss) {
        Text(stringResource(Res.string.action_cancel))
      }
    },
  )
}
