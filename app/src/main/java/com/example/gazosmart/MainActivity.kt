package com.example.gazosmart

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.gazosmart.ui.theme.GazoSmartTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        GasolineraRepository.inicializar(applicationContext)
        setContent {
            val esOscuro = GasolineraRepository.modoOscuro ?: isSystemInDarkTheme()
            GazoSmartTheme(darkTheme = esOscuro) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    GazoSmartApp()
                }
            }
        }
    }
}
