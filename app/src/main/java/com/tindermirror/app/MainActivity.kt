package com.tindermirror.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.tindermirror.ui.navigation.TinderMirrorNavGraph
import com.tindermirror.ui.theme.TinderMirrorTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TinderMirrorTheme {
                TinderMirrorNavGraph()
            }
        }
    }
}
