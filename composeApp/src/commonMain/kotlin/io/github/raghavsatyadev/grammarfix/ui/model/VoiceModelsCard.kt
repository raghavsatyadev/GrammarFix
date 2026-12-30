@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.grammarfix.ui.model

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.dictation_error_download
import grammarfix.composeapp.generated.resources.ic_mic_filled
import grammarfix.composeapp.generated.resources.voice_models_body
import grammarfix.composeapp.generated.resources.voice_models_cancel
import grammarfix.composeapp.generated.resources.voice_models_delete
import grammarfix.composeapp.generated.resources.voice_models_download
import grammarfix.composeapp.generated.resources.voice_models_installed
import grammarfix.composeapp.generated.resources.voice_models_installed_count
import grammarfix.composeapp.generated.resources.voice_models_size
import grammarfix.composeapp.generated.resources.voice_models_title
import io.github.raghavsatyadev.appkit.tinyasr.ModelDownloadState
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrCatalog
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrLanguagePack
import io.github.raghavsatyadev.grammarfix.engine.dictation.VoiceDictationState
import io.github.raghavsatyadev.grammarfix.ui.components.MotionWavyProgress
import io.github.raghavsatyadev.grammarfix.ui.components.ScreenPreviewSurface
import io.github.raghavsatyadev.grammarfix.ui.components.SectionCard
import io.github.raghavsatyadev.grammarfix.ui.components.StatusPill
import io.github.raghavsatyadev.grammarfix.ui.components.StatusTone
import io.github.raghavsatyadev.grammarfix.ui.dictation.VoiceModelActions
import io.github.raghavsatyadev.grammarfix.ui.dictation.approximateMegabytes
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** The speech model packs for voice dictation: what is installed and what can be added. */
@Composable
internal fun VoiceModelsCard(state: VoiceDictationState, actions: VoiceModelActions) {
  SectionCard(
    title = stringResource(Res.string.voice_models_title),
    icon = vectorResource(Res.drawable.ic_mic_filled),
    trailing = {
      val count = state.installedPackIds.size
      StatusPill(
        text = stringResource(Res.string.voice_models_installed_count, count),
        tone = if (count > 0) StatusTone.POSITIVE else StatusTone.NEUTRAL,
      )
    },
  ) {
    Text(
      text = stringResource(Res.string.voice_models_body),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Column {
      TinyAsrCatalog.packs.forEachIndexed { index, pack ->
        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        VoicePackRow(pack, state, actions)
      }
    }
  }
}

@Composable
private fun VoicePackRow(
  pack: TinyAsrLanguagePack,
  state: VoiceDictationState,
  actions: VoiceModelActions,
) {
  val isThisDownload = state.downloadingPackId == pack.id
  val downloading = isThisDownload && state.isDownloading
  val installed = pack.id in state.installedPackIds

  Column(
    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Column(Modifier.weight(1f)) {
        Text(
          text = pack.languages.joinToString { it.name },
          style = MaterialTheme.typography.bodyMedium,
        )
        val size = stringResource(Res.string.voice_models_size, pack.approximateMegabytes())
        val installedLabel = stringResource(Res.string.voice_models_installed)
        Text(
          text = if (installed) "$installedLabel · $size" else size,
          style = MaterialTheme.typography.bodySmall,
          color =
            if (installed) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      when {
        downloading ->
          TextButton(shapes = ButtonDefaults.shapes(), onClick = actions.onCancelDownload) {
            Text(stringResource(Res.string.voice_models_cancel))
          }
        installed ->
          TextButton(
            shapes = ButtonDefaults.shapes(),
            onClick = { actions.onDelete(pack) },
            colors =
              ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
          ) {
            Text(stringResource(Res.string.voice_models_delete))
          }
        else ->
          TextButton(
            shapes = ButtonDefaults.shapes(),
            onClick = { actions.onDownload(pack) },
            // One download at a time.
            enabled = !state.isDownloading,
          ) {
            Text(stringResource(Res.string.voice_models_download))
          }
      }
    }
    if (downloading) {
      MotionWavyProgress(
        progress = { state.downloadFraction },
        modifier = Modifier.fillMaxWidth(),
      )
    }
    val failed = state.downloadState as? ModelDownloadState.Error
    if (isThisDownload && failed != null) {
      Text(
        text = stringResource(Res.string.dictation_error_download, failed.message),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
      )
    }
  }
}

@Composable
private fun VoiceModelsPreviewHost(state: VoiceDictationState, darkTheme: Boolean) {
  ScreenPreviewSurface(darkTheme = darkTheme) { VoiceModelsCard(state, VoiceModelActions()) }
}

private val previewVoiceModelsState =
  VoiceDictationState(
    isSupported = true,
    installedPackIds = setOf("en-es-it-pt"),
    downloadingPackId = "hi-mr-ur",
    downloadState = ModelDownloadState.Downloading(16_000_000, 35_000_000, "model"),
  )

@Preview(showBackground = true)
@Composable
private fun VoiceModelsCardDarkPreview() {
  VoiceModelsPreviewHost(state = previewVoiceModelsState, darkTheme = true)
}

@Preview(showBackground = true)
@Composable
private fun VoiceModelsCardLightPreview() {
  VoiceModelsPreviewHost(state = previewVoiceModelsState, darkTheme = false)
}
