package com.vyora.editor.ui.editor

import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.GroupWork
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.vyora.editor.data.model.AspectRatio
import com.vyora.editor.data.model.TimelineTrack
import com.vyora.editor.data.model.TrackType
import com.vyora.editor.ui.components.VyoraChip
import com.vyora.editor.ui.components.VyoraDivider
import com.vyora.editor.ui.components.formatTimeMs
import com.vyora.editor.ui.studios.AudioStudioPanel
import com.vyora.editor.ui.studios.EffectLibraryPanel
import com.vyora.editor.ui.studios.FilterStudioPanel
import com.vyora.editor.ui.studios.KeyframeStudioPanel
import com.vyora.editor.ui.studios.ShapeControlPanel
import com.vyora.editor.ui.studios.TextDesignStudioPanel
import com.vyora.editor.ui.studios.TransformAndTrimPanel
import com.vyora.editor.ui.studios.TransitionStudioPanel
import com.vyora.editor.ui.studios.VelocityCurveStudioPanel
import com.vyora.editor.ui.theme.VyoraColors
import com.vyora.editor.ui.viewmodel.VyoraViewModel

private enum class ContextualToolTab(val label: String) {
    TRANSFORM("Transform"),
    SPEED("Velocity"),
    EFFECTS("Effects"),
    FILTERS("Filters"),
    KEYFRAMES("Keyframes"),
    TRANSITIONS("Transitions"),
    TEXT("Text"),
    AUDIO("Audio"),
    SHAPE("Shape")
}

@UnstableApi
@Composable
fun EditorWorkspaceScreen(
    viewModel: VyoraViewModel,
    onBack: () -> Unit,
    onOpenPresetLab: () -> Unit,
    onOpenExport: () -> Unit
) {
    val state by viewModel.timelineState.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val statusBanner by viewModel.statusBanner.collectAsState()
    val project = state.project
    val selectedClip = state.primarySelectedClip

    var showSafeGuides by remember { mutableStateOf(false) }
    var previewZoom by remember { mutableFloatStateOf(1f) }
    var fullscreenPreview by remember { mutableStateOf(false) }
    var multiSelectMode by remember { mutableStateOf(false) }
    var activeTool by remember(selectedClip?.id) {
        mutableStateOf(
            when (selectedClip?.trackType) {
                TrackType.TEXT -> ContextualToolTab.TEXT
                TrackType.AUDIO -> ContextualToolTab.AUDIO
                TrackType.SHAPE -> ContextualToolTab.SHAPE
                else -> ContextualToolTab.TRANSFORM
            }
        )
    }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importMedia(uri, TrackType.MAIN_VIDEO)
    }
    val overlayPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importMedia(uri, TrackType.OVERLAY)
    }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importMedia(uri, TrackType.IMAGE)
    }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importMedia(uri, TrackType.AUDIO)
    }

    Surface(modifier = Modifier.fillMaxSize(), color = VyoraColors.Background) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Workspace Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VyoraColors.Surface)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        viewModel.playbackEngine.pause()
                        onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kembali", tint = VyoraColors.PrimaryText)
                    }
                    Column {
                        Text(
                            text = project.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${project.aspectRatio.label} • ${project.resolutionLabel}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { viewModel.timelineEngine.undo() }, enabled = state.canUndo) {
                        Icon(Icons.AutoMirrored.Outlined.Undo, "Undo", tint = if (state.canUndo) VyoraColors.PrimaryText else VyoraColors.Divider)
                    }
                    IconButton(onClick = { viewModel.timelineEngine.redo() }, enabled = state.canRedo) {
                        Icon(Icons.AutoMirrored.Outlined.Redo, "Redo", tint = if (state.canRedo) VyoraColors.PrimaryText else VyoraColors.Divider)
                    }
                    IconButton(onClick = { viewModel.saveCurrentProjectNow() }) {
                        Icon(Icons.Outlined.Save, "Simpan", tint = VyoraColors.PrimaryText)
                    }
                    Button(
                        onClick = onOpenExport,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VyoraColors.Accent)
                    ) {
                        Icon(Icons.Outlined.Upload, null, modifier = Modifier.size(16.dp), tint = VyoraColors.Background)
                        Spacer(Modifier.width(4.dp))
                        Text("Export", color = VyoraColors.Background, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (statusBanner != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(VyoraColors.ElevatedSurface)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(statusBanner ?: "", style = MaterialTheme.typography.bodySmall, color = VyoraColors.Accent)
                    TextButton(onClick = { viewModel.clearMessage() }, contentPadding = PaddingValues(0.dp)) {
                        Text("Tutup", style = MaterialTheme.typography.labelSmall, color = VyoraColors.SecondaryText)
                    }
                }
            }

            // AREA A: VISUAL CANVAS
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.36f)
                    .background(VyoraColors.Background)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                val ratioFloat = project.aspectRatio.widthRatio.toFloat() / project.aspectRatio.heightRatio.toFloat()
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(ratioFloat, matchHeightConstraintsFirst = true)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black)
                        .border(1.dp, VyoraColors.Divider, RoundedCornerShape(8.dp))
                        .graphicsLayer { scaleX = previewZoom; scaleY = previewZoom },
                    contentAlignment = Alignment.Center
                ) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = viewModel.playbackEngine.player
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    val activeTextClips = project.tracks
                        .filter { it.isVisible && it.type == TrackType.TEXT }
                        .flatMap { it.clips }
                        .filter { state.playheadMs in it.startTimeMs..it.endTimeMs }

                    activeTextClips.forEach { tClip ->
                        val cfg = tClip.textConfig
                        if (cfg != null) {
                            Text(
                                text = cfg.text,
                                color = Color(cfg.textColorHex),
                                fontSize = (cfg.fontSizeSp * 0.55f).sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .align(if (cfg.isSubtitle) Alignment.BottomCenter else Alignment.Center)
                                    .padding(bottom = if (cfg.isSubtitle) 16.dp else 0.dp)
                                    .graphicsLayer {
                                        translationX = tClip.transform.positionX * 100f
                                        translationY = -tClip.transform.positionY * 100f
                                        scaleX = tClip.transform.scaleX
                                        scaleY = tClip.transform.scaleY
                                        rotationZ = tClip.transform.rotationDegrees
                                        alpha = tClip.transform.opacity
                                    }
                            )
                        }
                    }

                    if (showSafeGuides) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            val insetX = size.width * 0.1f
                            val insetY = size.height * 0.1f
                            drawRect(
                                color = VyoraColors.Accent.copy(alpha = 0.7f),
                                topLeft = Offset(insetX, insetY),
                                size = androidx.compose.ui.geometry.Size(size.width - insetX * 2, size.height - insetY * 2),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f, pathEffect = dash)
                            )
                            drawLine(VyoraColors.PrimaryText.copy(alpha = 0.35f), Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), 1f)
                            drawLine(VyoraColors.PrimaryText.copy(alpha = 0.35f), Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 1f)
                        }
                    }
                }

                Column(modifier = Modifier.align(Alignment.TopEnd), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = { showSafeGuides = !showSafeGuides }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Outlined.GridOn, "Safe Area Guides", tint = if (showSafeGuides) VyoraColors.Accent else VyoraColors.SecondaryText, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { previewZoom = if (previewZoom > 1.05f) 1f else 1.35f }, modifier = Modifier.size(34.dp)) {
                        Icon(if (previewZoom > 1.05f) Icons.Outlined.ZoomOut else Icons.Outlined.ZoomIn, "Preview Zoom", tint = if (previewZoom > 1.05f) VyoraColors.Accent else VyoraColors.SecondaryText, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { fullscreenPreview = true }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Outlined.Fullscreen, "Fullscreen Preview", tint = VyoraColors.SecondaryText, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Playback Transport & Aspect Ratio Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VyoraColors.Surface)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { viewModel.playbackEngine.togglePlayPause() }, modifier = Modifier.size(36.dp)) {
                        Icon(if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, "Play/Pause", tint = VyoraColors.Accent)
                    }
                    Text("${formatTimeMs(state.playheadMs)} / ${formatTimeMs(project.totalDurationMs)}", style = MaterialTheme.typography.labelMedium)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    AspectRatio.entries.forEach { ratio ->
                        val active = project.aspectRatio == ratio
                        Text(
                            text = ratio.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) VyoraColors.Background else VyoraColors.SecondaryText,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) VyoraColors.Accent else VyoraColors.ElevatedSurface)
                                .clickable { viewModel.timelineEngine.setAspectRatio(ratio) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            VyoraDivider()

            // AREA B: CREATIVE TIMELINE
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.30f)
                    .background(VyoraColors.Background)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(VyoraColors.Surface)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { selectedClip?.let { viewModel.timelineEngine.splitClipAtPlayhead(it.id) } }, enabled = selectedClip != null, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Outlined.ContentCut, "Split", tint = if (selectedClip != null) VyoraColors.PrimaryText else VyoraColors.Divider, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { selectedClip?.let { viewModel.timelineEngine.duplicateClip(it.id) } }, enabled = selectedClip != null, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Outlined.ContentCopy, "Duplicate", tint = if (selectedClip != null) VyoraColors.PrimaryText else VyoraColors.Divider, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { viewModel.timelineEngine.deleteSelectedClips() }, enabled = state.selectedClipIds.isNotEmpty(), modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Outlined.DeleteOutline, "Delete", tint = if (state.selectedClipIds.isNotEmpty()) VyoraColors.Danger else VyoraColors.Divider, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { viewModel.timelineEngine.groupSelectedClips() }, enabled = state.selectedClipIds.size >= 2, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Outlined.GroupWork, "Group", tint = if (state.selectedClipIds.size >= 2) VyoraColors.Accent else VyoraColors.Divider, modifier = Modifier.size(18.dp))
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        VyoraChip(if (multiSelectMode) "Multi: ON" else "Multi", multiSelectMode, onClick = { multiSelectMode = !multiSelectMode })
                        IconButton(onClick = { viewModel.timelineEngine.toggleSnapToMarkers() }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Outlined.Straighten, "Snap", tint = if (state.snapToMarkers) VyoraColors.Accent else VyoraColors.SecondaryText, modifier = Modifier.size(17.dp))
                        }
                        IconButton(onClick = { viewModel.timelineEngine.setTimelineZoom(state.timelineZoom - 0.3f) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Outlined.ZoomOut, "Zoom Out", tint = VyoraColors.SecondaryText, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { viewModel.timelineEngine.setTimelineZoom(state.timelineZoom + 0.3f) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Outlined.ZoomIn, "Zoom In", tint = VyoraColors.SecondaryText, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                val totalDur = project.totalDurationMs.coerceAtLeast(1000L)
                Slider(
                    value = state.playheadMs.toFloat().coerceIn(0f, totalDur.toFloat()),
                    onValueChange = {
                        val ms = it.toLong()
                        viewModel.timelineEngine.setPlayhead(ms)
                        viewModel.playbackEngine.seekTo(ms)
                    },
                    valueRange = 0f..totalDur.toFloat(),
                    modifier = Modifier.fillMaxWidth().height(24.dp).padding(horizontal = 12.dp),
                    colors = SliderDefaults.colors(thumbColor = VyoraColors.Accent, activeTrackColor = VyoraColors.Accent, inactiveTrackColor = VyoraColors.Divider)
                )

                val scrollState = rememberScrollState()
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(project.tracks, key = { it.id }) { track ->
                        TimelineTrackRow(
                            track = track,
                            selectedClipIds = state.selectedClipIds,
                            beatMarkersMs = project.beatMarkersMs,
                            zoom = state.timelineZoom,
                            scrollState = scrollState,
                            onSelectClip = { clipId -> viewModel.timelineEngine.selectClip(clipId, multiSelect = multiSelectMode) },
                            onToggleVisibility = { viewModel.timelineEngine.toggleTrackVisibility(track.id) },
                            onToggleLock = { viewModel.timelineEngine.toggleTrackLock(track.id) },
                            onToggleMute = { viewModel.timelineEngine.toggleTrackMute(track.id) }
                        )
                    }
                }
            }

            VyoraDivider()

            // AREA C: CONTEXTUAL CONTROL PANEL
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.34f)
                    .background(VyoraColors.Surface)
            ) {
                if (selectedClip == null) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Tambah Layer atau Pilih Klip di Timeline", style = MaterialTheme.typography.titleMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item { QuickAddButton("Video", Icons.Outlined.VideoLibrary) { videoPicker.launch(arrayOf("video/*")) } }
                            item { QuickAddButton("Overlay", Icons.Outlined.Add) { overlayPicker.launch(arrayOf("video/*", "image/*")) } }
                            item { QuickAddButton("Image", Icons.Outlined.Image) { imagePicker.launch(arrayOf("image/*")) } }
                            item { QuickAddButton("Text", Icons.Outlined.TextFields) { viewModel.addTextLayer("VYORA") } }
                            item { QuickAddButton("Audio", Icons.Outlined.Audiotrack) { audioPicker.launch(arrayOf("audio/*")) } }
                            item { QuickAddButton("Shape", Icons.Outlined.Category) { viewModel.addShapeLayer() } }
                            item { QuickAddButton("Preset Lab", Icons.Outlined.AutoAwesome) { onOpenPresetLab() } }
                        }
                        Text(
                            text = "Tap klip pada timeline untuk membuka kontrol kontekstual (Transform, Velocity, Effects, Filters, Keyframes, Text, Audio).",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                } else {
                    val tabs = when (selectedClip.trackType) {
                        TrackType.MAIN_VIDEO, TrackType.OVERLAY, TrackType.IMAGE -> listOf(
                            ContextualToolTab.TRANSFORM,
                            ContextualToolTab.SPEED,
                            ContextualToolTab.EFFECTS,
                            ContextualToolTab.FILTERS,
                            ContextualToolTab.KEYFRAMES,
                            ContextualToolTab.TRANSITIONS,
                            ContextualToolTab.AUDIO
                        )
                        TrackType.TEXT -> listOf(ContextualToolTab.TEXT, ContextualToolTab.TRANSFORM, ContextualToolTab.KEYFRAMES)
                        TrackType.AUDIO -> listOf(ContextualToolTab.AUDIO, ContextualToolTab.TRANSFORM)
                        TrackType.SHAPE -> listOf(ContextualToolTab.SHAPE, ContextualToolTab.TRANSFORM, ContextualToolTab.KEYFRAMES)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LazyRow(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(tabs) { tab ->
                                VyoraChip(tab.label, activeTool == tab, onClick = { activeTool = tab })
                            }
                        }
                        TextButton(onClick = { viewModel.timelineEngine.selectClip(null) }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Text("Selesai", style = MaterialTheme.typography.labelSmall, color = VyoraColors.Accent)
                        }
                    }

                    VyoraDivider()

                    Box(modifier = Modifier.fillMaxSize()) {
                        when (activeTool) {
                            ContextualToolTab.TRANSFORM -> TransformAndTrimPanel(viewModel, selectedClip)
                            ContextualToolTab.SPEED -> VelocityCurveStudioPanel(viewModel, selectedClip)
                            ContextualToolTab.EFFECTS -> EffectLibraryPanel(viewModel, selectedClip)
                            ContextualToolTab.FILTERS -> FilterStudioPanel(viewModel, selectedClip)
                            ContextualToolTab.KEYFRAMES -> KeyframeStudioPanel(viewModel, selectedClip)
                            ContextualToolTab.TRANSITIONS -> TransitionStudioPanel(viewModel, selectedClip)
                            ContextualToolTab.TEXT -> TextDesignStudioPanel(viewModel, selectedClip)
                            ContextualToolTab.AUDIO -> AudioStudioPanel(viewModel, selectedClip) { audioPicker.launch(arrayOf("audio/*")) }
                            ContextualToolTab.SHAPE -> ShapeControlPanel(viewModel, selectedClip)
                        }
                    }
                }
            }
        }
    }

    if (fullscreenPreview) {
        Dialog(onDismissRequest = { fullscreenPreview = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = viewModel.playbackEngine.player
                            useController = true
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                TextButton(
                    onClick = { fullscreenPreview = false },
                    modifier = Modifier.align(Alignment.TopEnd).padding(16.dp).background(VyoraColors.Surface.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                ) { Text("Tutup Fullscreen", color = VyoraColors.PrimaryText) }
            }
        }
    }
}

@Composable
private fun TimelineTrackRow(
    track: TimelineTrack,
    selectedClipIds: Set<String>,
    beatMarkersMs: List<Long>,
    zoom: Float,
    scrollState: androidx.compose.foundation.ScrollState,
    onSelectClip: (String) -> Unit,
    onToggleVisibility: () -> Unit,
    onToggleLock: () -> Unit,
    onToggleMute: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(44.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.width(104.dp).fillMaxHeight().clip(RoundedCornerShape(6.dp)).background(VyoraColors.Surface).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(track.type.displayName.take(8), style = MaterialTheme.typography.labelSmall, color = if (track.isVisible) VyoraColors.PrimaryText else VyoraColors.SecondaryText, maxLines = 1)
            Row {
                Icon(if (track.isVisible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff, "Visibility", tint = if (track.isVisible) VyoraColors.SecondaryText else VyoraColors.Divider, modifier = Modifier.size(16.dp).clickable(onClick = onToggleVisibility))
                Spacer(Modifier.width(4.dp))
                Icon(if (track.isLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen, "Lock", tint = if (track.isLocked) VyoraColors.Accent else VyoraColors.SecondaryText, modifier = Modifier.size(16.dp).clickable(onClick = onToggleLock))
                if (track.type == TrackType.AUDIO || track.type == TrackType.MAIN_VIDEO) {
                    Spacer(Modifier.width(4.dp))
                    Icon(if (track.isMuted) Icons.Outlined.VolumeOff else Icons.Outlined.VolumeUp, "Mute", tint = if (track.isMuted) VyoraColors.Danger else VyoraColors.SecondaryText, modifier = Modifier.size(16.dp).clickable(onClick = onToggleMute))
                }
            }
        }
        Spacer(Modifier.width(6.dp))
        Row(
            modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(6.dp)).background(VyoraColors.Surface).horizontalScroll(scrollState).padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (track.clips.isEmpty()) {
                Text(if (beatMarkersMs.isNotEmpty() && track.type == TrackType.AUDIO) "${beatMarkersMs.size} beat markers aktif" else "Kosong", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp))
            } else {
                track.clips.forEach { clip ->
                    val isSelected = clip.id in selectedClipIds
                    val widthDp = ((clip.durationMs / 1000f) * 46f * zoom).coerceIn(68f, 340f).dp
                    Surface(
                        modifier = Modifier.width(widthDp).fillMaxHeight().clip(RoundedCornerShape(6.dp)).clickable { onSelectClip(clip.id) },
                        shape = RoundedCornerShape(6.dp),
                        color = if (isSelected) VyoraColors.AccentMuted else VyoraColors.ElevatedSurface,
                        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) VyoraColors.Accent else VyoraColors.Divider)
                    ) {
                        Row(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(clip.name, style = MaterialTheme.typography.labelSmall, color = VyoraColors.PrimaryText, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text("${String.format("%.1f", clip.durationMs / 1000f)}s", style = MaterialTheme.typography.labelSmall, color = VyoraColors.SecondaryText)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAddButton(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = VyoraColors.ElevatedSurface,
        border = BorderStroke(1.dp, VyoraColors.Divider)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, label, tint = VyoraColors.Accent, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = VyoraColors.PrimaryText)
        }
    }
}
