package com.nh.xtriotunnelapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nh.xtriotunnelapp.navigation.XtriotunnelAppScaffold
import com.nh.xtriotunnelapp.ui.theme.XtriotunnelTheme
import com.nh.xtriotunnelapp.viewmodel.XtriotunnelViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: XtriotunnelViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            XtriotunnelTheme(darkTheme = state.settings.darkMode) {
                XtriotunnelAppScaffold(viewModel = viewModel)
            }
        }
    }
}
