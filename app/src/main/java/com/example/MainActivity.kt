package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.notifications.NotificationHelper
import com.example.ui.HabitFlowApp
import com.example.ui.HabitFlowViewModel
import com.example.ui.theme.HabitFlowTheme

class MainActivity : ComponentActivity() {
  private val viewModel: HabitFlowViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    NotificationHelper.ensureChannel(this)
    enableEdgeToEdge()
    setContent {
      val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
      HabitFlowTheme(themeMode = themeMode) {
        HabitFlowApp(viewModel = viewModel)
      }
    }
  }
}
