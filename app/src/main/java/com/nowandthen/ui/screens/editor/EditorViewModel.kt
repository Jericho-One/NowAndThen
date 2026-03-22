package com.nowandthen.ui.screens.editor

import android.graphics.Bitmap
import android.graphics.RectF
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nowandthen.data.model.DrawnRect
import com.nowandthen.data.repository.ImageRepository
import com.nowandthen.domain.usecase.CombineImagesUseCase
import com.nowandthen.domain.usecase.SaveImageUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EditorUiState(
    val baseBitmap: Bitmap? = null,
    val overlayBitmap: Bitmap? = null,
    val transparency: Float = 0.5f,
    val rotation: Float = 0f,
    val drawnRects: List<DrawnRect> = emptyList(),
    val isDrawMode: Boolean = true,
    val isProcessing: Boolean = false,
    val resultBitmap: Bitmap? = null,
    val isSaved: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class EditorViewModel @Inject constructor(
    private val imageRepository: ImageRepository,
    private val combineImagesUseCase: CombineImagesUseCase,
    private val saveImageUseCase: SaveImageUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    fun loadImages(baseUri: String, overlayUri: String) {
        if (_uiState.value.baseBitmap != null) return // Already loaded
        viewModelScope.launch {
            val base = imageRepository.loadBitmap(baseUri)
            val overlay = imageRepository.loadBitmap(overlayUri)
            if (base != null && overlay != null) {
                _uiState.value = _uiState.value.copy(
                    baseBitmap = base,
                    overlayBitmap = overlay
                )
            } else {
                _uiState.value = _uiState.value.copy(error = "Failed to load images")
            }
        }
    }

    fun updateTransparency(value: Float) {
        _uiState.value = _uiState.value.copy(transparency = value)
    }

    fun updateRotation(value: Float) {
        val snapped = if (value in -5f..5f) 0f else value
        _uiState.value = _uiState.value.copy(rotation = snapped)
    }

    fun addRect(rect: RectF) {
        val current = _uiState.value.drawnRects
        _uiState.value = _uiState.value.copy(
            drawnRects = current + DrawnRect(rect)
        )
    }

    fun undoLastRect() {
        val current = _uiState.value.drawnRects
        if (current.isNotEmpty()) {
            _uiState.value = _uiState.value.copy(
                drawnRects = current.dropLast(1)
            )
        }
    }

    fun toggleDrawMode() {
        _uiState.value = _uiState.value.copy(isDrawMode = !_uiState.value.isDrawMode)
    }

    fun combineImages(canvasWidth: Int, canvasHeight: Int) {
        val state = _uiState.value
        val base = state.baseBitmap ?: return
        val overlay = state.overlayBitmap ?: return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isProcessing = true)
            try {
                val result = combineImagesUseCase(
                    baseBitmap = base,
                    overlayBitmap = overlay,
                    drawnRects = state.drawnRects,
                    overlayAlpha = state.transparency,
                    overlayRotation = state.rotation,
                    canvasWidth = canvasWidth,
                    canvasHeight = canvasHeight
                )
                _uiState.value = _uiState.value.copy(
                    resultBitmap = result,
                    isProcessing = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isProcessing = false,
                    error = "Failed to combine images: ${e.message}"
                )
            }
        }
    }

    fun saveResult() {
        val result = _uiState.value.resultBitmap ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isProcessing = true)
            val uri = saveImageUseCase(result)
            _uiState.value = _uiState.value.copy(
                isProcessing = false,
                isSaved = uri != null,
                error = if (uri == null) "Failed to save image" else null
            )
        }
    }

    fun discardResult() {
        _uiState.value = _uiState.value.copy(resultBitmap = null)
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}
