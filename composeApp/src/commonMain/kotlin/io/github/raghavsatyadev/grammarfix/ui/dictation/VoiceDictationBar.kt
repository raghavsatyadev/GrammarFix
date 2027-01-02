@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.grammarfix.ui.dictation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.dictation_downloading
import grammarfix.composeapp.generated.resources.dictation_finishing
import grammarfix.composeapp.generated.resources.dictation_hint
import grammarfix.composeapp.generated.resources.dictation_language
import grammarfix.composeapp.generated.resources.dictation_listening
import grammarfix.composeapp.generated.resources.dictation_listening_batch
import grammarfix.composeapp.generated.resources.dictation_needs_download
import grammarfix.composeapp.generated.resources.dictation_ready
import grammarfix.composeapp.generated.resources.dictation_start
import grammarfix.composeapp.generated.resources.dictation_starting
import grammarfix.composeapp.generated.resources.dictation_stop
import grammarfix.composeapp.generated.resources.dictation_transcribing
import grammarfix.composeapp.generated.resources.ic_check_filled
import grammarfix.composeapp.generated.resources.ic_expand_more_filled
import grammarfix.composeapp.generated.resources.ic_mic_filled
import grammarfix.composeapp.generated.resources.ic_stop_filled
import io.github.raghavsatyadev.appkit.components.IconTooltip
import io.github.raghavsatyadev.appkit.energy.EnergyChip
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyVoiceEqualizer
import io.github.raghavsatyadev.appkit.energy.EnergyVolumetricOrb
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import io.github.raghavsatyadev.appkit.energy.OnEnergy
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import io.github.raghavsatyadev.appkit.tinyasr.ModelDownloadState
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrLanguage
import io.github.raghavsatyadev.grammarfix.engine.dictation.DictationPhase
import io.github.raghavsatyadev.grammarfix.engine.dictation.VoiceDictationEngine
import io.github.raghavsatyadev.grammarfix.engine.dictation.VoiceDictationState
import io.github.raghavsatyadev.grammarfix.engine.dictation.dictationPackFor
import io.github.raghavsatyadev.grammarfix.ui.components.MotionWavyProgress
import io.github.raghavsatyadev.grammarfix.ui.components.ScreenPreviewSurface
import io.github.raghavsatyadev.grammarfix.ui.playground.ReasoningStatePill
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** Mic button, language badge and what dictation is doing, inside the writing canvas. */
@Composable
internal fun VoiceDictationBar(
  state: VoiceDictationState,
  actions: VoiceDictationActions,
  modifier: Modifier = Modifier,
) {
  Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      MicButton(state.phase, actions.onToggle)
      LanguageBadge(state, actions.onSelectLanguage)
      DictationStatus(state, Modifier.weight(1f))
    }
    if (state.isListening) {
      EnergyVoiceEqualizer(
        active = true,
        bars = 21,
        hue = EnergyHue.Coral,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
      )
    }
    if (state.isDownloading) {
      MotionWavyProgress(
        progress = { state.downloadFraction },
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

@Composable
private fun MicButton(phase: DictationPhase, onToggle: () -> Unit) {
  val active = phase == DictationPhase.STARTING || phase == DictationPhase.LISTENING
  val enabled = active || phase == DictationPhase.IDLE
  val label = stringResource(if (active) Res.string.dictation_stop else Res.string.dictation_start)
  IconTooltip(label) {
    EnergyVolumetricOrb(
      active = active,
      enabled = enabled,
      onClick = { if (enabled) onToggle() },
      size = 48.dp,
      hue = if (active) EnergyHue.Coral else LocalAppEnergyHue.current,
    ) {
      Icon(
        imageVector =
          vectorResource(if (active) Res.drawable.ic_stop_filled else Res.drawable.ic_mic_filled),
        contentDescription = label,
        tint = if (active) OnEnergy else MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
private fun LanguageBadge(state: VoiceDictationState, onSelect: (TinyAsrLanguage) -> Unit) {
  var expanded by remember { mutableStateOf(false) }
  val language = state.activeLanguage
  val description = stringResource(Res.string.dictation_language, language.name)
  val code = language.code.uppercase()
  // TinyASR is the default and shows the code alone; a Kirinki model is named beside it.
  val badge =
    if (state.engine.isKirinki) "$code · ${state.engine.label.removePrefix("Kirinki-")}" else code
  Box {
    EnergyChip(
      onClick = { expanded = true },
      selected = false,
      // One language leaves nothing to pick, and picking it would replace the saved choice.
      enabled = !state.isBusy && state.engine.languages.size > 1,
      trailingIcon = {
        Icon(
          vectorResource(Res.drawable.ic_expand_more_filled),
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
      },
      modifier = Modifier.semantics { contentDescription = description },
    ) {
      Text(badge)
    }
    DropdownMenu(
      expanded = expanded,
      onDismissRequest = { expanded = false },
      modifier = Modifier.heightIn(max = 360.dp),
    ) {
      state.engine.languages.forEach { option ->
        val installed =
          if (state.engine.isKirinki) state.engine in state.installedKirinkiEngines
          else dictationPackFor(option.code, state.installedPackIds)?.id in state.installedPackIds
        DropdownMenuItem(
          text = { Text(option.name) },
          onClick = {
            expanded = false
            onSelect(option)
          },
          trailingIcon =
            if (installed) {
              { Icon(vectorResource(Res.drawable.ic_check_filled), contentDescription = null) }
            } else {
              null
            },
        )
      }
    }
  }
}

@Composable
private fun DictationStatus(state: VoiceDictationState, modifier: Modifier = Modifier) {
  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    if (state.isListening) {
      ReasoningStatePill(
        label = stringResource(Res.string.dictation_listening),
        animationsEnabled = animationsEnabled(),
      )
      if (state.engine.isKirinki) {
        Text(
          text = stringResource(Res.string.dictation_listening_batch),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(start = 4.dp),
        )
      } else if (state.partialText.isNotEmpty()) {
        Text(
          // The newest words are the ones worth seeing.
          text = state.partialText.takeLast(PARTIAL_CHARS),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          modifier = Modifier.padding(start = 4.dp),
        )
      }
    } else {
      val error = state.errorMessage?.takeIf { !state.isBusy && !state.isDownloading }
      Text(
        text = error ?: statusText(state),
        style = MaterialTheme.typography.bodySmall,
        color =
          if (error != null) MaterialTheme.colorScheme.error
          else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier =
          if (error != null) Modifier.semantics { liveRegion = LiveRegionMode.Polite }
          else Modifier,
      )
    }
  }
}

@Composable
private fun statusText(state: VoiceDictationState): String {
  if (state.phase == DictationPhase.STARTING) return stringResource(Res.string.dictation_starting)
  if (state.phase == DictationPhase.FINISHING) {
    return stringResource(
      if (state.engine.isKirinki) Res.string.dictation_transcribing
      else Res.string.dictation_finishing
    )
  }
  if (state.isDownloading) {
    val percent = (state.downloadFraction * 100).toInt().coerceIn(0, 100)
    return stringResource(Res.string.dictation_downloading, "$percent%")
  }
  if (state.readyToSpeak) return stringResource(Res.string.dictation_ready)
  if (state.engine.isKirinki) {
    return if (state.engine in state.installedKirinkiEngines) {
      stringResource(Res.string.dictation_hint)
    } else {
      stringResource(
        Res.string.dictation_needs_download,
        state.engine.label,
        state.engine.approximateMegabytes(),
      )
    }
  }
  val pack = dictationPackFor(state.activeLanguage.code, state.installedPackIds)
  return if (pack != null && pack.id !in state.installedPackIds) {
    stringResource(
      Res.string.dictation_needs_download,
      state.activeLanguage.name,
      pack.approximateMegabytes(),
    )
  } else {
    stringResource(Res.string.dictation_hint)
  }
}

private const val PARTIAL_CHARS = 90

@Composable
private fun BarPreviewHost(state: VoiceDictationState, darkTheme: Boolean) {
  ScreenPreviewSurface(darkTheme = darkTheme) {
    VoiceDictationBar(state, VoiceDictationActions(), Modifier.padding(16.dp))
  }
}

@Preview(showBackground = true)
@Composable
private fun VoiceDictationBarListeningDarkPreview() {
  BarPreviewHost(
    state =
      VoiceDictationState(
        isSupported = true,
        installedPackIds = setOf("en-es-it-pt"),
        phase = DictationPhase.LISTENING,
        partialText = "and then we headed to the office",
      ),
    darkTheme = true,
  )
}

@Preview(showBackground = true)
@Composable
private fun VoiceDictationBarKirinkiLightPreview() {
  BarPreviewHost(
    state =
      VoiceDictationState(
        isSupported = true,
        isKirinkiSupported = true,
        engine = VoiceDictationEngine.KIRINKI_110M,
        installedKirinkiEngines = setOf(VoiceDictationEngine.KIRINKI_110M),
        phase = DictationPhase.LISTENING,
      ),
    darkTheme = false,
  )
}

@Preview(showBackground = true)
@Composable
private fun VoiceDictationBarDownloadingLightPreview() {
  BarPreviewHost(
    state =
      VoiceDictationState(
        isSupported = true,
        downloadingPackId = "en-es-it-pt",
        downloadState = ModelDownloadState.Downloading(14_000_000, 35_000_000, "model"),
      ),
    darkTheme = false,
  )
}

@Preview(showBackground = true)
@Composable
private fun VoiceDictationBarErrorDarkPreview() {
  BarPreviewHost(
    state =
      VoiceDictationState(
        isSupported = true,
        errorMessage = "Microphone permission was denied.",
      ),
    darkTheme = true,
  )
}
