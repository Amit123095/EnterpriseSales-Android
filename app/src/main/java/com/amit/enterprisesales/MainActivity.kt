package com.amit.enterprisesales

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.amit.enterprisesales.app.presentation.AppRoot
import com.amit.enterprisesales.ui.theme.EnterpriseSalesTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        setContent {
            EnterpriseSalesTheme {
                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    AppRoot()
                }
            }
        }
    }
}
