package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.model.FileCategory
import com.example.model.PhotoEditParams
import com.example.model.StudioTab
import com.example.model.WorkspaceFile
import com.example.viewmodel.StudioUiState

@Composable
fun PhotosWorkspaceScreen(
    uiState: StudioUiState,
    onPickPhoto: () -> Unit,
    onOpenFile: (WorkspaceFile) -> Unit,
    onUpdatePhotoParams: ((PhotoEditParams) -> PhotoEditParams) -> Unit,
    onSaveEditedPhoto: (format: String, quality: Int) -> Unit,
    onBatchCompressImages: () -> Unit
) {
    val activeTab = uiState.openTabs.firstOrNull {
        it.tabId == uiState.activeWorkspaceTabId && it.editorTab == StudioTab.PHOTOS
    }
    val imageFiles = remember(uiState.files) { uiState.files.filter { it.category == FileCategory.IMAGE } }
    var showAdvanced by remember(uiState.settings.isSimpleMode) { mutableStateOf(!uiState.settings.isSimpleMode) }
    var exportFmt by remember { mutableStateOf("PNG") }
    var exportQuality by remember { mutableFloatStateOf(92f) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(activeTab?.title ?: "Photos Workspace", style = MaterialTheme.typography.headlineSmall)
                Text("JPG, PNG, WEBP, GIF, SVG, BMP, TIFF, ICO & HEIC", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalButton(onClick = onPickPhoto) {
                    Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Pick Photo")
                }
            }
        }

        if (activeTab == null) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(imageFiles, key = { it.id }) { file ->
                    FileRowCard(file = file, onOpen = { onOpenFile(file) }, onToggleFavorite = {})
                }
            }
        } else {
            val params = uiState.photoEditParams
            val bmp = uiState.activePhotoBitmap

            // Preview Stage
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(modifier = Modifier.fillMaxSize().padding(12.dp), contentAlignment = Alignment.Center) {
                    if (bmp != null) {
                        val composeColorMatrix = remember(params) {
                            ColorMatrix().apply {
                                when (params.filterPreset) {
                                    "B&W" -> setToSaturation(0f)
                                    "Vivid" -> setToSaturation(1.45f)
                                    else -> setToSaturation(params.saturation)
                                }
                            }
                        }
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Edited photo preview",
                            contentScale = ContentScale.Fit,
                            colorFilter = ColorFilter.colorMatrix(composeColorMatrix),
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    rotationZ = params.rotationDeg.toFloat()
                                    scaleX = if (params.flipHorizontal) -1f else 1f
                                }
                        )
                    } else {
                        Text("Loading image preview...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            // Editor Controls
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Quick Beginner Tools
                Text("Quick Filters & Orientation", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Original", "Vivid", "B&W", "Sepia", "Warm", "Cool").forEach { preset ->
                        FilterChip(
                            selected = params.filterPreset == preset,
                            onClick = { onUpdatePhotoParams { it.copy(filterPreset = preset) } },
                            label = { Text(preset) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onUpdatePhotoParams { it.copy(rotationDeg = (it.rotationDeg + 90) % 360) } }) {
                        Icon(Icons.Rounded.RotateRight, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Rotate 90°")
                    }
                    OutlinedButton(onClick = { onUpdatePhotoParams { it.copy(flipHorizontal = !it.flipHorizontal) } }) {
                        Icon(Icons.Rounded.Flip, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Flip")
                    }
                    OutlinedButton(onClick = { onUpdatePhotoParams { PhotoEditParams(resizeWidth = bmp?.width ?: 0, resizeHeight = bmp?.height ?: 0) } }) {
                        Text("Reset")
                    }
                }

                // Crop Ratio
                Text("Crop Aspect", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Original", "1:1", "4:3", "16:9", "3:4").forEach { ratio ->
                        FilterChip(
                            selected = params.cropRatio == ratio,
                            onClick = { onUpdatePhotoParams { it.copy(cropRatio = ratio) } },
                            label = { Text(ratio) }
                        )
                    }
                }

                // Expandable Advanced Tools
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Fine Adjustments & Resize", style = MaterialTheme.typography.titleSmall)
                    TextButton(onClick = { showAdvanced = !showAdvanced }) {
                        Text(if (showAdvanced) "Hide Advanced" else "Show Advanced")
                    }
                }

                AnimatedVisibility(visible = showAdvanced) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Brightness: ${params.brightness.toInt()}", style = MaterialTheme.typography.bodySmall)
                        Slider(
                            value = params.brightness,
                            onValueChange = { v -> onUpdatePhotoParams { it.copy(brightness = v) } },
                            valueRange = -80f..80f
                        )
                        Text("Contrast: ${String.format("%.2f", params.contrast)}x", style = MaterialTheme.typography.bodySmall)
                        Slider(
                            value = params.contrast,
                            onValueChange = { v -> onUpdatePhotoParams { it.copy(contrast = v) } },
                            valueRange = 0.5f..1.8f
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = params.resizeWidth.toString(),
                                onValueChange = { s ->
                                    s.toIntOrNull()?.let { w -> onUpdatePhotoParams { it.copy(resizeWidth = w) } }
                                },
                                label = { Text("Width px") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = params.resizeHeight.toString(),
                                onValueChange = { s ->
                                    s.toIntOrNull()?.let { h -> onUpdatePhotoParams { it.copy(resizeHeight = h) } }
                                },
                                label = { Text("Height px") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedButton(onClick = onBatchCompressImages, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.DynamicFeed, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Batch Compress All Workspace Images (WEBP)")
                        }
                    }
                }

                // Export Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("PNG", "JPG", "WEBP", "PDF").forEach { fmt ->
                        FilterChip(selected = exportFmt == fmt, onClick = { exportFmt = fmt }, label = { Text(fmt) })
                    }
                    Spacer(Modifier.weight(1f))
                    Button(onClick = { onSaveEditedPhoto(exportFmt, exportQuality.toInt()) }) {
                        Icon(Icons.Rounded.SaveAlt, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export")
                    }
                }
            }
        }
    }
}
