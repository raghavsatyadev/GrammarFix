package com.raghavsatyadev.grammarfix.ui.setup

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.raghavsatyadev.grammarfix.ui.components.PreviewContentPadding
import com.raghavsatyadev.grammarfix.ui.components.ScreenPreviewSurface

private fun previewSetup(
  hasOverlayPermission: Boolean,
  isAccessibilityEnabled: Boolean,
  isAssistantRunning: Boolean,
): AssistantSetup =
  AssistantSetup(
    hasOverlayPermission = hasOverlayPermission,
    isAccessibilityEnabled = isAccessibilityEnabled,
    isAssistantRunning = isAssistantRunning,
    onOpenOverlaySettings = {},
    onOpenAccessibilitySettings = {},
    onStartAssistant = {},
    onStopAssistant = {},
  )

@Composable
private fun SetupPreviewHost(
  setup: AssistantSetup,
  isModelReady: Boolean,
  showModelRequired: Boolean,
  darkTheme: Boolean,
) {
  ScreenPreviewSurface(darkTheme = darkTheme) {
    SetupScreenContent(
      setup = setup,
      isModelReady = isModelReady,
      showModelRequired = showModelRequired,
      onStartClick = {},
      onDismissModelRequired = {},
      onOpenModelTab = {},
      contentPadding = PreviewContentPadding,
    )
  }
}

@Preview(showBackground = true)
@Composable
fun SetupScreenRunningDarkPreview() {
  SetupPreviewHost(
    setup =
      previewSetup(
        hasOverlayPermission = true,
        isAccessibilityEnabled = true,
        isAssistantRunning = true,
      ),
    isModelReady = true,
    showModelRequired = false,
    darkTheme = true,
  )
}

@Preview(showBackground = true)
@Composable
fun SetupScreenRunningLightPreview() {
  SetupPreviewHost(
    setup =
      previewSetup(
        hasOverlayPermission = true,
        isAccessibilityEnabled = true,
        isAssistantRunning = true,
      ),
    isModelReady = true,
    showModelRequired = false,
    darkTheme = false,
  )
}

@Preview(showBackground = true)
@Composable
fun SetupScreenMissingPermissionsDarkPreview() {
  SetupPreviewHost(
    setup =
      previewSetup(
        hasOverlayPermission = false,
        isAccessibilityEnabled = false,
        isAssistantRunning = false,
      ),
    isModelReady = false,
    showModelRequired = false,
    darkTheme = true,
  )
}

@Preview(showBackground = true)
@Composable
fun SetupScreenModelRequiredDialogLightPreview() {
  SetupPreviewHost(
    setup =
      previewSetup(
        hasOverlayPermission = true,
        isAccessibilityEnabled = true,
        isAssistantRunning = false,
      ),
    isModelReady = false,
    showModelRequired = true,
    darkTheme = false,
  )
}
