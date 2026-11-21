package com.poggymane.vidyo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.poggymane.vidyo.ui.VidyoApp
import com.poggymane.vidyo.ui.theme.VidyoTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VidyoTheme {
                VidyoApp()
            }
        }
    }
}
