@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.grammarfix.ui.model

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.dictation_error_download
import grammarfix.composeapp.generated.resources.ic_mic_filled
import grammarfix.composeapp.generated.resources.setup_action_for
import grammarfix.composeapp.generated.resources.voice_engine_credit
import grammarfix.composeapp.generated.resources.voice_engine_kirinki_110m
import grammarfix.composeapp.generated.resources.voice_engine_kirinki_global
import grammarfix.composeapp.generated.resources.voice_engine_tinyasr
import grammarfix.composeapp.generated.resources.voice_model_kirinki_110m
import grammarfix.composeapp.generated.resources.voice_model_kirinki_global
import grammarfix.composeapp.generated.resources.voice_models_body
import grammarfix.composeapp.generated.resources.voice_models_cancel
import grammarfix.composeapp.generated.resources.voice_models_delete
import grammarfix.composeapp.generated.resources.voice_models_download
import grammarfix.composeapp.generated.resources.voice_models_installed
import grammarfix.composeapp.generated.resources.voice_models_installed_count
import grammarfix.composeapp.generated.resources.voice_models_kirinki_header
import grammarfix.composeapp.generated.resources.voice_models_size
import grammarfix.composeapp.generated.resources.voice_models_tinyasr_header
import grammarfix.composeapp.generated.resources.voice_models_title
import grammarfix.composeapp.generated.resources.voice_models_title_engines
import io.github.raghavsatyadev.appkit.energy.EnergyChip
import io.github.raghavsatyadev.appkit.energy.EnergyDivider
import io.github.raghavsatyadev.appkit.energy.EnergyGhostButton
import io.github.raghavsatyadev.appkit.tinyasr.ModelDownloadState
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrCatalog
import io.github.raghavsatyadev.grammarfix.engine.dictation.VoiceDictationEngine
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

/** The speech engines and models for voice dictation: what is installed and what can be added. */
@Composable
internal fun VoiceModelsCard(state: VoiceDictationState, actions: VoiceModelActions) {
  SectionCard(
    title =
      stringResource(
        if (state.isKirinkiSupported) Res.string.voice_models_title_engines
        else Res.string.voice_models_title
      ),
    icon = vectorResource(Res.drawable.ic_mic_filled),
    trailing = {
      val count = state.installedPackIds.size + state.installedKirinkiEngines.size
      StatusPill(
        text = stringResource(Res.string.voice_models_installed_count, count),
        tone = if (count > 0) StatusTone.POSITIVE else StatusTone.NEUTRAL,
      )
    },
  ) {
    if (state.isKirinkiSupported) {
      EngineSelector(state, actions.onSelectEngine)
      KirinkiModels(state, actions)
      SectionLabel(stringResource(Res.string.voice_models_tinyasr_header))
    }
    Text(
      text = stringResource(Res.string.voice_models_body),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Column {
      TinyAsrCatalog.packs.forEachIndexed { index, pack ->
        if (index > 0) EnergyDivider()
        VoiceModelRow(
          title = pack.languages.joinToString { it.name },
          megabytes = pack.approximateMegabytes(),
          installed = pack.id in state.installedPackIds,
          downloadId = pack.id,
          state = state,
          onDownload = { actions.onDownload(pack) },
          onCancelDownload = actions.onCancelDownload,
          onDelete = { actions.onDelete(pack) },
        )
      }
    }
  }
}

@Composable
private fun SectionLabel(text: String) {
  Text(text = text, style = MaterialTheme.typography.titleSmall)
}

@Composable
private fun EngineSelector(
  state: VoiceDictationState,
  onSelect: (VoiceDictationEngine) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    FlowRow(
      modifier = Modifier.selectableGroup(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      VoiceDictationEngine.entries.forEach { engine ->
        EnergyChip(
          selected = state.engine == engine,
          onClick = { onSelect(engine) },
          role = Role.RadioButton,
          // Changing engines mid-dictation would not reach the running one.
          enabled = !state.isBusy,
        ) {
          Text(engine.label)
        }
      }
    }
    Text(
      text =
        stringResource(
          when (state.engine) {
            VoiceDictationEngine.TINY_ASR -> Res.string.voice_engine_tinyasr
            VoiceDictationEngine.KIRINKI_110M -> Res.string.voice_engine_kirinki_110m
            VoiceDictationEngine.KIRINKI_GLOBAL -> Res.string.voice_engine_kirinki_global
          }
        ),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun KirinkiModels(state: VoiceDictationState, actions: VoiceModelActions) {
  SectionLabel(stringResource(Res.string.voice_models_kirinki_header))
  Column {
    VoiceDictationEngine.entries
      .filter { it.isKirinki }
      .forEachIndexed { index, engine ->
        if (index > 0) EnergyDivider()
        VoiceModelRow(
          title = engine.label,
          description =
            stringResource(
              if (engine == VoiceDictationEngine.KIRINKI_110M) Res.string.voice_model_kirinki_110m
              else Res.string.voice_model_kirinki_global
            ),
          megabytes = engine.approximateMegabytes(),
          installed = engine in state.installedKirinkiEngines,
          downloadId = engine.downloadId,
          state = state,
          onDownload = { actions.onDownloadModel(engine) },
          onCancelDownload = actions.onCancelDownload,
          onDelete = { actions.onDeleteModel(engine) },
        )
      }
  }
  // CC BY 4.0 asks for the source of the 110M speech weights to be named.
  Text(
    text = stringResource(Res.string.voice_engine_credit),
    style = MaterialTheme.typography.labelSmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
  )
}

@Composable
private fun VoiceModelRow(
  title: String,
  megabytes: Int,
  installed: Boolean,
  downloadId: String,
  state: VoiceDictationState,
  onDownload: () -> Unit,
  onCancelDownload: () -> Unit,
  onDelete: () -> Unit,
  description: String? = null,
) {
  val isThisDownload = state.downloadingPackId == downloadId
  val downloading = isThisDownload && state.isDownloading

  Column(
    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Column(Modifier.weight(1f)) {
        Text(text = title, style = MaterialTheme.typography.bodyMedium)
        if (description != null) {
          Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        val size = stringResource(Res.string.voice_models_size, megabytes)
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
        downloading -> {
          val cancelLabel = stringResource(Res.string.voice_models_cancel)
          val cancelCd = stringResource(Res.string.setup_action_for, cancelLabel, title)
          EnergyGhostButton(
            onClick = onCancelDownload,
            modifier = Modifier.semantics { contentDescription = cancelCd },
          ) {
            Text(cancelLabel)
          }
        }
        installed -> {
          val deleteLabel = stringResource(Res.string.voice_models_delete)
          val deleteCd = stringResource(Res.string.setup_action_for, deleteLabel, title)
          EnergyGhostButton(
            onClick = onDelete,
            danger = true,
            modifier = Modifier.semantics { contentDescription = deleteCd },
          ) {
            Text(deleteLabel)
          }
        }
        else -> {
          val downloadLabel = stringResource(Res.string.voice_models_download)
          val downloadCd = stringResource(Res.string.setup_action_for, downloadLabel, title)
          EnergyGhostButton(
            onClick = onDownload,
            // One download at a time.
            enabled = !state.isDownloading,
            modifier = Modifier.semantics { contentDescription = downloadCd },
          ) {
            Text(downloadLabel)
          }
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

@Preview(showBackground = true)
@Composable
private fun VoiceModelsCardKirinkiDarkPreview() {
  VoiceModelsPreviewHost(
    state =
      previewVoiceModelsState.copy(
        isKirinkiSupported = true,
        engine = VoiceDictationEngine.KIRINKI_110M,
        installedKirinkiEngines = setOf(VoiceDictationEngine.KIRINKI_110M),
        downloadingPackId = VoiceDictationEngine.KIRINKI_GLOBAL.downloadId,
        downloadState = ModelDownloadState.Downloading(60_000_000, 133_000_000, "model"),
      ),
    darkTheme = true,
  )
}
