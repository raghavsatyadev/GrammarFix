package io.github.raghavsatyadev.grammarfix.utils

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.TextUtils
import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsManager
import io.github.raghavsatyadev.grammarfix.service.GrammarAccessibilityService

object PermissionUtils {

  fun hasOverlayPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      Settings.canDrawOverlays(context)
    } else {
      true
    }
  }

  fun openOverlayPermissionSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      val intent =
        Intent(
          Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
          Uri.parse("package:${context.packageName}"),
        )
      intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      runCatching { context.startActivity(intent) }
        .onFailure { error ->
          DiagnosticsManager.recordNonFatal(
            "PermissionUtils",
            "Failed to open ACTION_MANAGE_OVERLAY_PERMISSION; falling back to app details",
            error,
          )
          runCatching {
            context.startActivity(
              Intent(
                  Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                  Uri.parse("package:${context.packageName}"),
                )
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
          }
            .onFailure { fallbackError ->
              DiagnosticsManager.recordNonFatal(
                "PermissionUtils",
                "Failed to open ACTION_APPLICATION_DETAILS_SETTINGS",
                fallbackError,
              )
            }
        }
    }
  }

  fun isAccessibilityServiceEnabled(context: Context): Boolean {
    val expected = ComponentName(context.packageName, GrammarAccessibilityService::class.java.name)
    val enabledServices =
      Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
      ) ?: return false

    val stringSplitter = TextUtils.SimpleStringSplitter(':')
    stringSplitter.setString(enabledServices)

    while (stringSplitter.hasNext()) {
      val service = stringSplitter.next()
      val parsed = ComponentName.unflattenFromString(service)
      if (parsed == expected) return true
    }
    return false
  }

  fun openAccessibilitySettings(context: Context) {
    val intent =
      Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
      .onFailure { error ->
        DiagnosticsManager.recordNonFatal(
          "PermissionUtils",
          "Failed to open ACTION_ACCESSIBILITY_SETTINGS; falling back to ACTION_SETTINGS",
          error,
        )
        runCatching {
          context.startActivity(
            Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          )
        }
          .onFailure { fallbackError ->
            DiagnosticsManager.recordNonFatal(
              "PermissionUtils",
              "Failed to open fallback ACTION_SETTINGS",
              fallbackError,
            )
          }
      }
  }
}
