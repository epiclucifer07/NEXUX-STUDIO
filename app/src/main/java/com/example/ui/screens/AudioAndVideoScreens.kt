package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.model.*
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioIndigo
import com.example.ui.theme.StudioRose
import com.example.viewmodel.StudioUiState
import java.io.File

/**
 * Minimal Audio Workspace supporting ONLY MP3 and WAV formats.
 */
@Composable
fun AudioWorkspaceScreen(
    uiState: StudioUiState,
    onOpenFile: (WorkspaceFile) -> Unit,
    onPlayPause: () -> Unit,
    onStop: () -> Unit,
    onUpdateAudioParams: ((AudioEditParams) -> AudioEditParams) -> Unit,
    onStartRecord: () -> Unit,
    onStopRecord: () -> Unit,
    onExportAudio: (cutMiddle: Boolean, format: String) -> Unit,
    onMergeAudio: (List<String>) -> Unit,
    onPermissionDenied: () -> Unit
) {
    val context = LocalContext.current
    val activeTab = uiState.openTabs.firstOrNull {
        it.tabId == uiState.activeWorkspaceTabId && it.editorTab == StudioTab.AUDIO
    }
    // Strictly MP3 and WAV only
    val audioFiles = remember(uiState.files) {
        uiState.files.filter { it.extension.uppercase() in FormatRegistry.AUDIO_FORMATS }
    }
    val params = uiState.audioEditParams
    var showMergeDialog by remember { mutableStateOf(false) }
    var showAdvanced by remember(uiState.settings.isSimpleMode) { mutableStateOf(!uiState.settings.isSimpleMode) }
    var exportFmt by remember { mutableStateOf("WAV") }

    val recordPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartRecord() else onPermissionDenied()
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(activeTab?.title ?: "Audio Studio", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Minimal Audio Workspace • MP3 & WAV Only",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioCyan
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (params.isRecording) {
                    Button(
                        onClick = onStopRecord,
                        colors = ButtonDefaults.buttonColors(containerColor = StudioRose),
                        modifier = Modifier.testTag("audio_stop_record_button")
                    ) {
                        Icon(Icons.Rounded.Stop, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Stop Rec")
                    }
                } else {
                    FilledTonalButton(
                        onClick = {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) onStartRecord()
                            else recordPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        modifier = Modifier.testTag("audio_record_button")
                    ) {
                        Icon(Icons.Rounded.Mic, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Record WAV")
                    }
                }
            }
        }

        // Waveform Card
        Card(
            modifier = Modifier.fillMaxWidth().height(130.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
                val samples = params.waveformSamples.ifEmpty { List(48) { 0.25f } }
                val progress = if (params.durationMs > 0) params.positionMs.toFloat() / params.durationMs else 0f

                Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    val barW = size.width / samples.size
                    samples.forEachIndexed { idx, amp ->
                        val frac = idx.toFloat() / samples.size
                        val inTrim = frac in params.trimStartFraction..params.trimEndFraction
                        val played = frac <= progress
                        val barH = (amp * size.height * 0.9f).coerceAtLeast(6f)
                        val color = when {
                            params.isRecording -> StudioRose
                            !inTrim -> Color.Gray.copy(alpha = 0.35f)
                            played -> StudioCyan
                            else -> StudioIndigo
                        }
                        drawRect(
                            color = color,
                            topLeft = Offset(idx * barW + 2f, (size.height - barH) / 2f),
                            size = Size((barW - 4f).coerceAtLeast(2f), barH)
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatMs(params.positionMs), style = MaterialTheme.typography.labelSmall)
                    Text(
                        if (params.isRecording) "Recording Live WAV..." else formatMs(params.durationMs),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        if (activeTab == null) {
            Text("Supported Audio Files (MP3 & WAV)", style = MaterialTheme.typography.titleMedium)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(audioFiles, key = { it.id }) { file ->
                    FileRowCard(file = file, onOpen = { onOpenFile(file) }, onToggleFavorite = {})
                }
            }
        } else {
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Playback Transport
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(onClick = onPlayPause, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(if (params.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null)
                        Spacer(Modifier.width(4.dp))
                        Text(if (params.isPlaying) "Pause" else "Play")
                    }
                    OutlinedButton(onClick = onStop, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Stop, null)
                        Spacer(Modifier.width(4.dp))
                        Text("Stop")
                    }
                    OutlinedButton(onClick = { showMergeDialog = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.MergeType, null)
                        Spacer(Modifier.width(4.dp))
                        Text("Merge")
                    }
                }

                // Volume & Fade Controls
                Text("Volume: ${(params.volume * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = params.volume,
                    onValueChange = { v -> onUpdateAudioParams { it.copy(volume = v) } },
                    valueRange = 0f..1.5f
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = params.fadeIn,
                        onClick = { onUpdateAudioParams { it.copy(fadeIn = !it.fadeIn) } },
                        label = { Text("Fade In") }
                    )
                    FilterChip(
                        selected = params.fadeOut,
                        onClick = { onUpdateAudioParams { it.copy(fadeOut = !it.fadeOut) } },
                        label = { Text("Fade Out") }
                    )
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { showAdvanced = !showAdvanced }) {
                        Text(if (showAdvanced) "Hide Trim" else "Trim & Cut")
                    }
                }

                AnimatedVisibility(visible = showAdvanced) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Trim / Cut Range: ${(params.trimStartFraction * 100).toInt()}% – ${(params.trimEndFraction * 100).toInt()}%",
                            style = MaterialTheme.typography.bodySmall
                        )
                        RangeSlider(
                            value = params.trimStartFraction..params.trimEndFraction,
                            onValueChange = { range ->
                                onUpdateAudioParams {
                                    it.copy(trimStartFraction = range.start, trimEndFraction = range.endInclusive)
                                }
                            },
                            valueRange = 0f..1f
                        )
                    }
                }

                // Export strictly MP3 or WAV
                HorizontalDivider()
                Text("Export Audio (MP3 or WAV)", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FormatRegistry.AUDIO_FORMATS.forEach { fmt ->
                        FilterChip(
                            selected = exportFmt == fmt,
                            onClick = { exportFmt = fmt },
                            label = { Text(fmt) }
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    OutlinedButton(onClick = { onExportAudio(true, exportFmt) }) {
                        Text("Cut Middle")
                    }
                    Button(onClick = { onExportAudio(false, exportFmt) }) {
                        Text("Export $exportFmt")
                    }
                }
            }
        }
    }

    if (showMergeDialog) {
        var selectedPaths by remember { mutableStateOf(audioFiles.take(2).map { it.path }.toSet()) }
        AlertDialog(
            onDismissRequest = { showMergeDialog = false },
            title = { Text("Merge MP3 / WAV Files") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                    items(audioFiles, key = { it.id }) { f ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable {
                                selectedPaths = if (f.path in selectedPaths) selectedPaths - f.path else selectedPaths + f.path
                            }
                        ) {
                            Checkbox(checked = f.path in selectedPaths, onCheckedChange = {
                                selectedPaths = if (f.path in selectedPaths) selectedPaths - f.path else selectedPaths + f.path
                            })
                            Text("${f.name} (${f.extension})")
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { onMergeAudio(selectedPaths.toList()); showMergeDialog = false }) { Text("Merge") }
            },
            dismissButton = { TextButton(onClick = { showMergeDialog = false }) { Text("Cancel") } }
        )
    }
}

/**
 * Video Workspace prioritizing ONLY 5 primary formats: MP4, MKV, MOV, MPEG, WEBM.
 */
@Composable
fun VideoWorkspaceScreen(
    uiState: StudioUiState,
    onPickVideo: () -> Unit,
    onOpenFile: (WorkspaceFile) -> Unit,
    onUpdateVideoParams: ((VideoEditParams) -> VideoEditParams) -> Unit,
    onExportVideo: (format: String) -> Unit
) {
    val activeTab = uiState.openTabs.firstOrNull {
        it.tabId == uiState.activeWorkspaceTabId && it.editorTab == StudioTab.VIDEO
    }
    val videoFiles = remember(uiState.files) {
        uiState.files.filter { it.extension.uppercase() in FormatRegistry.VIDEO_FORMATS }
    }
    val params = uiState.videoEditParams
    var targetFormat by remember { mutableStateOf("MP4") }
    var showAdvanced by remember(uiState.settings.isSimpleMode) { mutableStateOf(!uiState.settings.isSimpleMode) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(activeTab?.title ?: "Video Studio", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Primary Formats: MP4 • MKV • MOV • MPEG • WEBM",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioCyan
                )
            }
            FilledTonalButton(onClick = onPickVideo) {
                Icon(Icons.Rounded.VideoLibrary, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Import Video")
            }
        }

        if (activeTab == null) {
            if (videoFiles.isEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Import a Video to Edit", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Tap Import Video or Open File to load MP4, MKV, MOV, MPEG, or WEBM clips directly from your device.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(videoFiles, key = { it.id }) { file ->
                        FileRowCard(file = file, onOpen = { onOpenFile(file) }, onToggleFavorite = {})
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Video Player Stage
                Card(
                    modifier = Modifier.fillMaxWidth().height(210.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Black)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    val mc = MediaController(ctx)
                                    mc.setAnchorView(this)
                                    setMediaController(mc)
                                }
                            },
                            update = { view ->
                                val targetUri = Uri.fromFile(File(activeTab.filePath))
                                if (view.tag != activeTab.filePath) {
                                    view.tag = activeTab.filePath
                                    view.setVideoURI(targetUri)
                                    view.seekTo(100)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        if (params.captionText.isNotBlank()) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp)
                            ) {
                                Text(
                                    params.captionText,
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // Codec & Compatibility Banner
                if (params.compatibilityNote.isNotBlank()) {
                    Surface(
                        color = if (params.isCodecCompatible) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                "${params.width}×${params.height} • ${formatMs(params.durationMs)} • ${params.codecInfo}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(params.compatibilityNote, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                // Frame Timeline
                if (uiState.videoThumbnails.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(uiState.videoThumbnails) { thumb ->
                            Image(
                                bitmap = thumb.asImageBitmap(),
                                contentDescription = "Video frame",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.width(86.dp).height(50.dp).clip(RoundedCornerShape(6.dp))
                            )
                        }
                    }
                }

                // Trim & Split
                Text(
                    "Timeline Trim: ${formatMs((params.durationMs * params.trimStartFraction).toLong())} – ${formatMs((params.durationMs * params.trimEndFraction).toLong())}",
                    style = MaterialTheme.typography.labelLarge
                )
                RangeSlider(
                    value = params.trimStartFraction..params.trimEndFraction,
                    onValueChange = { r -> onUpdateVideoParams { it.copy(trimStartFraction = r.start, trimEndFraction = r.endInclusive) } },
                    valueRange = 0f..1f
                )

                // Crop, Transitions, Captions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Crop, Transitions & Captions", style = MaterialTheme.typography.titleSmall)
                    TextButton(onClick = { showAdvanced = !showAdvanced }) {
                        Text(if (showAdvanced) "Hide" else "Show")
                    }
                }

                AnimatedVisibility(visible = showAdvanced) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("16:9", "9:16", "1:1", "4:3").forEach { ratio ->
                                FilterChip(
                                    selected = params.cropPreset == ratio,
                                    onClick = { onUpdateVideoParams { it.copy(cropPreset = ratio) } },
                                    label = { Text(ratio) }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("None", "Crossfade", "Dip to Black", "Slide").forEach { tr ->
                                FilterChip(
                                    selected = params.transitionPreset == tr,
                                    onClick = { onUpdateVideoParams { it.copy(transitionPreset = tr) } },
                                    label = { Text(tr) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = params.captionText,
                            onValueChange = { c -> onUpdateVideoParams { it.copy(captionText = c) } },
                            label = { Text("Overlay Caption / Subtitle") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Export / Convert (5 Formats Only)
                HorizontalDivider()
                Text("Export / Convert (5 Primary Video Formats)", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FormatRegistry.VIDEO_FORMATS.forEach { fmt ->
                        FilterChip(selected = targetFormat == fmt, onClick = { targetFormat = fmt }, label = { Text(fmt) })
                    }
                }
                Button(onClick = { onExportVideo(targetFormat) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.MovieCreation, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Trim & Export as $targetFormat")
                }
            }
        }
    }
}

private fun formatMs(ms: Long): String {
    val sec = (ms / 1000).coerceAtLeast(0)
    val min = sec / 60
    val rem = sec % 60
    return "%02d:%02d".format(min, rem)
}
