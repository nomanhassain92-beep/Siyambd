package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.pdf.PdfEngine
import com.example.ui.EditorScreen
import com.example.ui.EditorViewModel
import com.example.ui.HomeScreen
import com.example.ui.HomeViewModel
import com.example.ui.MonetizationViewModel
import com.example.ui.SplashScreen
import com.example.ui.theme.FolioPdfTheme

private const val ROUTE_SPLASH = "splash"
private const val ROUTE_HOME = "home"
private const val ROUTE_EDITOR = "editor/{docId}"

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    PdfEngine.ensureInitialized(applicationContext)
    enableEdgeToEdge()
    setContent {
      val homeViewModel: HomeViewModel = viewModel()
      val monetizationViewModel: MonetizationViewModel = viewModel()
      val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()

      FolioPdfTheme(darkTheme = homeState.darkTheme) {
        val navController = rememberNavController()
        NavHost(
          navController = navController,
          startDestination = ROUTE_SPLASH,
          enterTransition = { fadeIn() },
          exitTransition = { fadeOut() },
        ) {
          composable(ROUTE_SPLASH) {
            SplashScreen(
              onFinished = {
                navController.navigate(ROUTE_HOME) {
                  popUpTo(ROUTE_SPLASH) { inclusive = true }
                }
              }
            )
          }

          composable(ROUTE_HOME) {
            HomeScreen(
              viewModel = homeViewModel,
              monetizationViewModel = monetizationViewModel,
              onOpenDocument = { docId -> navController.navigate("editor/$docId") },
            )
          }

          composable(
            route = ROUTE_EDITOR,
            arguments = listOf(navArgument("docId") { type = NavType.StringType }),
          ) { backStackEntry ->
            val docId = backStackEntry.arguments?.getString("docId") ?: return@composable
            val editorViewModel: EditorViewModel = viewModel()
            EditorScreen(
              documentId = docId,
              viewModel = editorViewModel,
              monetizationViewModel = monetizationViewModel,
              onNavigateBack = { navController.popBackStack() },
            )
          }
        }
      }
    }
  }
}
