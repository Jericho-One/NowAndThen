package com.nowandthen.ui.screens.editor

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.rememberAsyncImagePainter
import com.nowandthen.ui.components.DrawingCanvas

@Composable
fun EditorScreen(
    baseUri: String,
    overlayUri: String,
    onNavigateHome: () -> Unit,
    viewModel: EditorViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var canvasWidth by remember { mutableIntStateOf(0) }
    var canvasHeight by remember { mutableIntStateOf(0) }

    LaunchedEffect(baseUri, overlayUri) {
        viewModel.loadImages(baseUri, overlayUri)
    }

    // Show result dialog
    if (uiState.resultBitmap != null && !uiState.isSaved) {
        AlertDialog(
            onDismissRequest = { },
            title = { Text("Save Image?") },
            text = {
                uiState.resultBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Result",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp),
                        contentScale = ContentScale.Fit
                    )
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.saveResult() }) {
                    Text("Save to Gallery")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = {
                    viewModel.discardResult()
                    onNavigateHome()
                }) {
                    Text("Discard")
                }
            }
        )
    }

    // Saved confirmation
    if (uiState.isSaved) {
        AlertDialog(
            onDismissRequest = onNavigateHome,
            title = { Text("Saved!") },
            text = { Text("Image saved to your gallery in Pictures/NowAndThen.") },
            confirmButton = {
                Button(onClick = onNavigateHome) {
                    Text("Done")
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Image area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .onSizeChanged {
                    canvasWidth = it.width
                    canvasHeight = it.height
                }
        ) {
            if (uiState.baseBitmap != null) {
                // Base image
                Image(
                    painter = rememberAsyncImagePainter(baseUri),
                    contentDescription = "Base image",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                // Overlay image
                Image(
                    painter = rememberAsyncImagePainter(overlayUri),
                    contentDescription = "Overlay image",
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = uiState.transparency
                            rotationZ = uiState.rotation
                        },
                    contentScale = ContentScale.Crop
                )

                // Drawing canvas on top
                DrawingCanvas(
                    drawnRects = uiState.drawnRects,
                    isDrawMode = uiState.isDrawMode,
                    onRectDrawn = { viewModel.addRect(it) },
                    modifier = Modifier.fillMaxSize()
                )
            } else if (uiState.error == null) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            if (uiState.isProcessing) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }

        // Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Transparency slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Opacity", fontSize = 12.sp, modifier = Modifier.width(60.dp))
                Slider(
                    value = uiState.transparency,
                    onValueChange = { viewModel.updateTransparency(it) },
                    valueRange = 0f..1f,
                    modifier = Modifier.weight(1f)
                )
            }

            // Rotation slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Rotation", fontSize = 12.sp, modifier = Modifier.width(60.dp))
                Slider(
                    value = uiState.rotation,
                    onValueChange = { viewModel.updateRotation(it) },
                    valueRange = -50f..50f,
                    modifier = Modifier.weight(1f)
                )
            }

            // Action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { viewModel.undoLastRect() },
                    enabled = uiState.drawnRects.isNotEmpty()
                ) {
                    Text("Undo")
                }

                Spacer(modifier = Modifier.width(8.dp))

                OutlinedButton(
                    onClick = { viewModel.toggleDrawMode() }
                ) {
                    Text(if (uiState.isDrawMode) "Draw: ON" else "Draw: OFF")
                }

                Spacer(modifier = Modifier.weight(1f))

                Button(
                    onClick = { viewModel.combineImages(canvasWidth, canvasHeight) },
                    enabled = uiState.drawnRects.isNotEmpty() && !uiState.isProcessing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text("Stitch")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }

        // Error
        uiState.error?.let { error ->
            Snackbar(
                modifier = Modifier.padding(16.dp),
                action = {
                    TextButton(onClick = { viewModel.clearError() }) {
                        Text("Dismiss")
                    }
                }
            ) {
                Text(error)
            }
        }
    }
}
