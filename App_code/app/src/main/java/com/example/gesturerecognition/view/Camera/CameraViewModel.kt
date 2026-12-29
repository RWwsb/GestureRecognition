package com.example.gesturerecognition.view.Camera

import androidx.compose.runtime.MutableState
import androidx.lifecycle.ViewModel
import com.google.mediapipe.tasks.vision.gesturerecognizer.GestureRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class CameraViewModel ( private val gestureRecon: GestureRecognizer): ViewModel() {
    private val _uiState = MutableStateFlow( //ui state for viewmodel
        CameraUiState() //starting state
    )

    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow() //public for compose to observe

    fun onCameraError(message: String) {
        _uiState.value = CameraUiState (
            error = message //error message
        )
    }
}

data class CameraUiState(
    val gesture: String? = null,
    val error: String? = null
)

