package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.SonifyScreen
import com.example.ui.theme.SonifyTheme
import com.example.viewmodel.SonifyViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: SonifyViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            SonifyTheme(darkTheme = uiState.darkTheme) {
                SonifyScreen(viewModel = viewModel)
            }
        }
    }
}
