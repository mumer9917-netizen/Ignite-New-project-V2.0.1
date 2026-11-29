package com.ignitescience.academy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ignitescience.academy.ui.navigation.IgniteAcademyRoot
import com.ignitescience.academy.ui.theme.IgniteAcademyTheme
import com.ignitescience.academy.viewmodel.AcademyViewModel

class MainActivity : ComponentActivity() {
    private var academyViewModel: AcademyViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: AcademyViewModel = viewModel()
            academyViewModel = viewModel
            val state by viewModel.uiState.collectAsState()
            IgniteAcademyTheme(
                darkTheme = state.settings.isDarkMode,
                isUrdu = state.settings.language == "ur",
                primaryColorHex = state.activeAcademy.primaryColorHex,
                secondaryColorHex = state.activeAcademy.secondaryColorHex
            ) {
                IgniteAcademyRoot(viewModel = viewModel, state = state)
            }
        }
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        academyViewModel?.touchActivity()
    }
}
