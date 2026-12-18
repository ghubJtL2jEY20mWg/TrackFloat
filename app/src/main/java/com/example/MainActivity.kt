package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.media.AppExitController
import com.example.ui.TrackFloatScreen
import com.example.ui.TrackFloatViewModel
import com.example.ui.theme.TrackFloatTheme

class MainActivity : ComponentActivity() {

  private val viewModel: TrackFloatViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    AppExitController.register(this)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )
    setContent {
      TrackFloatTheme {
        TrackFloatScreen(viewModel = viewModel)
      }
    }
  }

  override fun onDestroy() {
    AppExitController.unregister(this)
    super.onDestroy()
  }
}
