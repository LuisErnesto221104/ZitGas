package com.example.zitgas

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.zitgas.data.sensors.SensoresDispositivoHelper
import com.example.zitgas.data.voice.VozAsistenteHelper
import com.example.zitgas.ui.theme.ZitGasTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        GasolineraRepository.inicializar(applicationContext)
        VozAsistenteHelper.inicializar(applicationContext)
        setContent {
            val context = LocalContext.current
            val luxAmbiental = SensoresDispositivoHelper.recordarLuxAmbiental(context).value
            val sistemaOscuro = isSystemInDarkTheme()
            val esOscuro = when {
                GasolineraRepository.modoAutoSensorLuz && luxAmbiental != null -> luxAmbiental < 25f
                else -> GasolineraRepository.modoOscuro ?: sistemaOscuro
            }

            ZitGasTheme(darkTheme = esOscuro) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ZitGasApp()
                }
            }
        }
    }
}
