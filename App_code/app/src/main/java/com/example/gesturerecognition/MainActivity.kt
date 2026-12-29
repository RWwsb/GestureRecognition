package com.example.gesturerecognition

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.example.gesturerecognition.ui.theme.GestureRecognitionTheme
import com.example.gesturerecognition.view.Camera.CameraPermission

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GestureRecognitionTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) {
                    CameraPermission()
                }
            }
        }
    }
}
