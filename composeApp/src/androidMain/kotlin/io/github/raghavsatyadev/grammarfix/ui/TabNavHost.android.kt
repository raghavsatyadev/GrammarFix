@file:OptIn(ExperimentalSharedTransitionApi::class)

package io.github.raghavsatyadev.grammarfix.ui

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import io.github.raghavsatyadev.appkit.nav.AppNavTransitions
import io.github.raghavsatyadev.appkit.nav.LocalSharedTransitionScope
import io.github.raghavsatyadev.appkit.nav.ProvideNavVisibility
import io.github.raghavsatyadev.appkit.nav.selectTopLevelTab

@Composable
internal actual fun TabNavHost(navigator: TabNavigator, startTab: AppTab) {
  val navController = rememberNavController()
  val motionEnabled = animationsEnabled()

  DisposableEffect(navController, navigator) {
    navigator.navigateToTab = { tab ->
      if (navController.currentDestination?.tabOrNull() != tab) {
        navigator.currentTab = tab
        navController.selectTopLevelTab(tab.toRoute())
      }
    }
    onDispose { navigator.navigateToTab = null }
  }

  val backStackEntry by navController.currentBackStackEntryAsState()
  LaunchedEffect(backStackEntry) {
    backStackEntry?.destination?.tabOrNull()?.let { tab -> navigator.currentTab = tab }
  }

  SharedTransitionLayout {
    CompositionLocalProvider(LocalSharedTransitionScope provides this) {
      NavHost(
        navController = navController,
        startDestination = startTab.toRoute(),
        enterTransition = { AppNavTransitions.fadeThroughEnter(motionEnabled) },
        exitTransition = { AppNavTransitions.fadeThroughExit(motionEnabled) },
        popEnterTransition = { AppNavTransitions.fadeThroughEnter(motionEnabled) },
        popExitTransition = { AppNavTransitions.fadeThroughExit(motionEnabled) },
        predictivePopEnterTransition = { AppNavTransitions.fadeThroughEnter(motionEnabled) },
        predictivePopExitTransition = { AppNavTransitions.fadeThroughExit(motionEnabled) },
      ) {
        composable<TabRoute.Fix> { ProvideNavVisibility(this) { TabContent(TabRoute.Fix) } }
        composable<TabRoute.Tones> { ProvideNavVisibility(this) { TabContent(TabRoute.Tones) } }
        composable<TabRoute.Insights> {
          ProvideNavVisibility(this) { TabContent(TabRoute.Insights) }
        }
        composable<TabRoute.Model> { ProvideNavVisibility(this) { TabContent(TabRoute.Model) } }
        composable<TabRoute.Setup> { ProvideNavVisibility(this) { TabContent(TabRoute.Setup) } }
      }
    }
  }
}

private fun NavDestination.tabOrNull(): AppTab? =
  when {
    hasRoute<TabRoute.Fix>() -> AppTab.PLAYGROUND
    hasRoute<TabRoute.Tones>() -> AppTab.TONES
    hasRoute<TabRoute.Insights>() -> AppTab.INSIGHTS
    hasRoute<TabRoute.Model>() -> AppTab.MODEL
    hasRoute<TabRoute.Setup>() -> AppTab.SETUP
    else -> null
  }
