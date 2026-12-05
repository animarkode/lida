package com.animarkode.lida

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.animarkode.lida.ui.navigation.AppNavHost
import com.animarkode.lida.ui.theme.LidaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Content fades out under the floating bar, so the system bar needs no scrim of its own.
        window.isNavigationBarContrastEnforced = false
        setContent {
            LidaTheme {
                AppNavHost()
            }
        }
    }
}
