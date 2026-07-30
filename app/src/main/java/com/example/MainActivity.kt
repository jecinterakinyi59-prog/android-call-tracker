package com.example

import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.example.ui.navigation.AppNavigation
import com.example.ui.theme.CallTrackTheme
import com.example.ui.viewmodel.CallViewModel

class MainActivity : ComponentActivity() {

  private val viewModel: CallViewModel by viewModels()

  private val requestPermissionLauncher = registerForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) { isGranted: Boolean ->
    viewModel.permissionGranted.value = isGranted
    if (isGranted) {
      viewModel.syncSystemCallLogs()
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    // Check READ_CALL_LOG permission
    val hasPermission = ContextCompat.checkSelfPermission(
      this,
      android.Manifest.permission.READ_CALL_LOG
    ) == PackageManager.PERMISSION_GRANTED

    viewModel.permissionGranted.value = hasPermission

    if (!hasPermission) {
      requestPermissionLauncher.launch(android.Manifest.permission.READ_CALL_LOG)
    } else {
      viewModel.syncSystemCallLogs()
    }

    setContent {
      CallTrackTheme {
        AppNavigation(viewModel = viewModel)
      }
    }
  }
}

