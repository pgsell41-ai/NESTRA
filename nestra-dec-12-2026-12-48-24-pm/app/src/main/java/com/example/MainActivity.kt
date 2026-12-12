package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.nestra.ui.navigation.NestraAppShell
import com.example.nestra.ui.theme.NestraTheme
import com.example.nestra.viewmodel.NestraViewModel

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val openReminders = intent?.getBooleanExtra("open_reminders", false) == true

        setContent {
            val viewModel: NestraViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            NestraTheme(themeMode = uiState.preferences.themeMode) {
                NestraAppShell(
                    viewModel = viewModel,
                    openRemindersOnLaunch = openReminders
                )
            }
        }
    }
}
