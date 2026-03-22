package com.nowandthen.ui.screens.camera

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import com.nowandthen.data.repository.ImageRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

data class CameraUiState(
    val transparency: Float = 0.5f,
    val rotation: Float = 0f,
    val capturedPhotoUri: String? = null,
    val error: String? = null
)

@HiltViewModel
class CameraViewModel @Inject constructor(
    val imageRepository: ImageRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    fun updateTransparency(value: Float) {
        _uiState.value = _uiState.value.copy(transparency = value)
    }

    fun updateRotation(value: Float) {
        // Snap to zero near center (within ~5 degree range mapped from slider)
        val snapped = if (value in -5f..5f) 0f else value
        _uiState.value = _uiState.value.copy(rotation = snapped)
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}
