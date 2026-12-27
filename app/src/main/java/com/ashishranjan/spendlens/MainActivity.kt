package com.ashishranjan.spendlens

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.ashishranjan.spendlens.ui.MainViewModel
import com.ashishranjan.spendlens.ui.SpendLensRoot
import com.ashishranjan.spendlens.ui.theme.SpendLensTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SpendLensTheme {
                SpendLensRoot(viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Permissions and notification-listener access can change while we're in the background.
        viewModel.refresh()
    }
}
