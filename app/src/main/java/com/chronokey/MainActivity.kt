package com.chronokey

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.chronokey.ui.navigation.AppNavHost
import com.chronokey.ui.theme.ChronoKeyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ChronoKeyTheme {
                AppNavHost()
            }
        }
    }
}