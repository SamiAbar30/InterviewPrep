package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.InterviewViewModel
import com.example.ui.Screen
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                val viewModel: InterviewViewModel = viewModel()
                val currentScreen by viewModel.currentScreen.collectAsState()

                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    when (currentScreen) {
                        Screen.WELCOME -> WelcomeScreen(viewModel = viewModel)
                        Screen.SETUP -> SetupScreen(viewModel = viewModel)
                        Screen.INTERACTIVE_SESSION -> SessionScreen(viewModel = viewModel)
                        Screen.REPORT_CARD -> ReportCardScreen(viewModel = viewModel)
                        Screen.PRONUNCIATION_LAB -> PronunciationLabScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }
}
