package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.ui.app.LexBoardCompanionApp
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {

  companion object {
    const val EXTRA_OPEN_TAB = "extra_open_tab"
    const val EXTRA_TRAIN_TERM = "extra_train_term"
  }

  private var requestedTab by mutableStateOf<String?>(null)
  private var requestedTrainTerm by mutableStateOf<String?>(null)
  private var launchRequestCounter by mutableStateOf(0)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    consumeLaunchExtras(intent)
    setContent {
      MyApplicationTheme {
        LexBoardCompanionApp(
          requestedTab = requestedTab,
          requestedTrainTerm = requestedTrainTerm,
          launchRequestToken = launchRequestCounter,
          onConsumeLaunchRequest = {
            requestedTab = null
            requestedTrainTerm = null
          },
        )
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    consumeLaunchExtras(intent)
  }

  private fun consumeLaunchExtras(intent: Intent?) {
    val tab = intent?.getStringExtra(EXTRA_OPEN_TAB)
    val trainTerm = intent?.getStringExtra(EXTRA_TRAIN_TERM)
    if (tab != null || trainTerm != null) {
      requestedTab = tab
      requestedTrainTerm = trainTerm
      launchRequestCounter += 1
    }
  }
}
