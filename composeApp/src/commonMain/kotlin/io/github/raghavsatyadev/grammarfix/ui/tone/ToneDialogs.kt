@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.grammarfix.ui.tone

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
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
import io.github.raghavsatyadev.appkit.energy.EnergyButton
import io.github.raghavsatyadev.appkit.energy.EnergyDialog
import io.github.raghavsatyadev.appkit.energy.EnergyDivider
import io.github.raghavsatyadev.appkit.energy.EnergyGhostButton
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergySwitch
import io.github.raghavsatyadev.appkit.energy.EnergyTextField
import io.github.raghavsatyadev.appkit.energy.isDarkEnergy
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
  val warningTint = if (isDarkEnergy) EnergyHue.Gold.darkInk else EnergyHue.Gold.ink
  SectionCard(
    title = stringResource(Res.string.tone_detection_title),
    icon = vectorResource(Res.drawable.ic_mood_filled),
  ) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .minimumInteractiveComponentSize()
          .clip(RoundedCornerShape(12.dp))
          .toggleable(
            value = state.detectWhileTyping,
            role = Role.Switch,
            onValueChange = { onEvent(ToneEvent.DetectWhileTypingChanged(it)) },
          ),
      verticalAlignment = Alignment.CenterVertically,
    ) {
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
      EnergySwitch(
        checked = state.detectWhileTyping,
        onCheckedChange = null,
      )
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(
        vectorResource(Res.drawable.ic_thermostat_filled),
        contentDescription = null,
        tint = warningTint,
        modifier = Modifier.size(18.dp),
      )
      Spacer(Modifier.width(8.dp))
      Text(
        text = stringResource(Res.string.tone_detect_warning),
        style = MaterialTheme.typography.labelSmall,
        color = warningTint,
      )
    }
    EnergyDivider()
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

  EnergyDialog(
    modifier = Modifier.padding(horizontal = 16.dp).widthIn(max = 520.dp).fillMaxWidth(),
    properties =
      DialogProperties(
        usePlatformDefaultWidth = false,
        dismissOnClickOutside = !editor.hasChanges,
      ),
    onDismissRequest = requestDismiss,
    hue = EnergyHue.Violet,
    title = {
      Text(if (editor.presetId == null) stringResource(Res.string.tone_editor_new) else editor.name)
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (!editor.isBuiltIn) {
          EnergyTextField(
            value = editor.name,
            onValueChange = { onEvent(ToneEvent.NameChanged(it)) },
            label = stringResource(Res.string.tone_editor_name),
            singleLine = true,
            hue = EnergyHue.Violet,
            modifier = Modifier.fillMaxWidth(),
          )
        }
        EnergyTextField(
          value = editor.systemPrompt,
          onValueChange = { onEvent(ToneEvent.PromptChanged(it)) },
          label = stringResource(Res.string.tone_editor_prompt),
          singleLine = false,
          minLines = 4,
          maxLines = 8,
          hue = EnergyHue.Violet,
          modifier = Modifier.fillMaxWidth(),
        )
        if (!editor.isBuiltIn) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(12.dp))
                .toggleable(
                  value = editor.usesThinking,
                  role = Role.Switch,
                  onValueChange = { onEvent(ToneEvent.ThinkingChanged(it)) },
                ),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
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
            EnergySwitch(
              checked = editor.usesThinking,
              onCheckedChange = null,
              hue = EnergyHue.Violet,
            )
          }
        }
        if (editor.canReset) {
          EnergyGhostButton(
            onClick = { onEvent(ToneEvent.ResetPrompt) },
            hue = EnergyHue.Violet,
          ) {
            Text(stringResource(Res.string.action_reset_prompt))
          }
        }
      }
    },
    confirmButton = {
      EnergyButton(
        onClick = { onEvent(ToneEvent.Save) },
        enabled = editor.isValid,
        hue = EnergyHue.Violet,
      ) {
        Text(stringResource(Res.string.action_save))
      }
    },
    dismissButton = {
      EnergyGhostButton(onClick = requestDismiss) {
        Text(stringResource(Res.string.action_cancel))
      }
    },
  )

  if (showDiscardConfirm) {
    EnergyDialog(
      modifier = Modifier.padding(horizontal = 16.dp).widthIn(max = 440.dp).fillMaxWidth(),
      properties = DialogProperties(usePlatformDefaultWidth = false),
      onDismissRequest = { showDiscardConfirm = false },
      hue = EnergyHue.Coral,
      title = { Text(stringResource(Res.string.tone_discard_title)) },
      text = { Text(stringResource(Res.string.tone_discard_body)) },
      confirmButton = {
        EnergyButton(
          onClick = {
            showDiscardConfirm = false
            onEvent(ToneEvent.Dismiss)
          },
          hue = EnergyHue.Coral,
        ) {
          Text(stringResource(Res.string.action_discard))
        }
      },
      dismissButton = {
        EnergyGhostButton(onClick = { showDiscardConfirm = false }) {
          Text(stringResource(Res.string.action_keep_editing))
        }
      },
    )
  }
}

@Composable
internal fun DeleteToneDialog(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
  EnergyDialog(
    modifier = Modifier.padding(horizontal = 16.dp).widthIn(max = 520.dp).fillMaxWidth(),
    properties = DialogProperties(usePlatformDefaultWidth = false),
    onDismissRequest = onDismiss,
    hue = EnergyHue.Coral,
    icon = {
      Icon(vectorResource(Res.drawable.ic_delete_outline_filled), contentDescription = null)
    },
    title = { Text(stringResource(Res.string.action_delete_tone, name)) },
    text = { Text(stringResource(Res.string.tone_delete_message)) },
    confirmButton = {
      EnergyButton(onClick = onConfirm, hue = EnergyHue.Coral) {
        Text(stringResource(Res.string.action_delete))
      }
    },
    dismissButton = {
      EnergyGhostButton(onClick = onDismiss) {
        Text(stringResource(Res.string.action_cancel))
      }
    },
  )
}
