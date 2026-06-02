package com.example

import android.os.Bundle
import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.LedControllerScreen
import com.example.ui.LedFullscreenDisplay
import com.example.ui.LedViewModel
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        val viewModel: LedViewModel = viewModel()
        val isFullscreenMode by viewModel.isFullscreenMode.collectAsStateWithLifecycle()
        val isFullscreenManual by viewModel.isFullscreenManual.collectAsStateWithLifecycle()
        val configuration = LocalConfiguration.current

        // Automatically maximize the banner when rotating the device to Landscape
        LaunchedEffect(configuration.orientation) {
          if (configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            viewModel.setFullscreenMode(true)
          } else {
            // Exit fullscreen back to controller if orientation becomes portrait,
            // but only if the user didn't lock it manually.
            if (!isFullscreenManual) {
              viewModel.setFullscreenMode(false)
            }
          }
        }

        if (isFullscreenMode) {
          LedFullscreenDisplay(
            viewModel = viewModel,
            modifier = Modifier.fillMaxSize()
          )
        } else {
          LedControllerScreen(
            viewModel = viewModel,
            modifier = Modifier.fillMaxSize()
          )
        }
      }
    }
  }
}
