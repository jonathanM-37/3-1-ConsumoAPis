package com.peluchemania

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.peluchemania.ui.PelucheManiaApp
import com.peluchemania.ui.theme.PelucheManiaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PelucheManiaTheme {
                PelucheManiaApp()
            }
        }
    }
}
