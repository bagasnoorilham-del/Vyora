package com.vyora.editor.ui.studios

import android.net.Uri
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import com.vyora.editor.data.model.AppliedFilter
import com.vyora.editor.data.model.EffectCategory
import com.vyora.editor.data.model.EffectSupportLevel
import com.vyora.editor.data.model.EffectType
import com.vyora.editor.data.model.FilterCategory
import com.vyora.editor.data.model.InterpolationType
import com.vyora.editor.data.model.Keyframe
import com.vyora.editor.data.model.KeyframeProperty
import com.vyora.editor.data.model.ShapeConfig
import com.vyora.editor.data.model.ShapeType
import com.vyora.editor.data.model.TextAlignMode
import com.vyora.editor.data.model.TextAnimationType
import com.vyora.editor.data.model.TextStyleConfig
import com.vyora.editor.data.model.TimelineClip
import com.vyora.editor.data.model.TransitionType
import com.vyora.editor.data.model.VelocityPoint
import com.vyora.editor.data.model.VyoraFontStyle
import com.vyora.editor.engine.animation.VelocityCurveEngine
import com.vyora.editor.engine.effects.FilterStudioCatalog
import com.vyora.editor.ui.components.VyoraChip
import com.vyora.editor.ui.components.VyoraDivider
import com.vyora.editor.ui.components.VyoraLabeledSlider
import com.vyora.editor.ui.components.formatTimeMs
import com.vyora.editor.ui.theme.VyoraColors
import com.vyora.editor.ui.viewmodel.VyoraViewModel
import java.util.Locale
import kotlin.math.abs

@UnstableApi
@Composable
fun TransformAndTrimPanel(viewModel: VyoraViewModel, clip: TimelineClip) {
    val t = clip.transform
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Transform & Trim", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { viewModel.timelineEngine.reorderClipInTrack(clip.id, true) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) {
                        Text("Geser Kiri", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(onClick = { viewModel.timelineEngine.reorderClipInTrack(clip.id, false) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) {
                        Text("Geser Kanan", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        item {
            val maxSource = clip.sourceDurationMs.coerceAtLeast(1000L).toFloat()
            VyoraLabeledSlider("Trim Start", clip.trimStartMs.toFloat(), 0f..(maxSource - 250f).coerceAtLeast(1f), formatTimeMs(clip.trimStartMs), onValueChange = {
                viewModel.timelineEngine.trimClip(clip.id, it.toLong(), clip.trimEndMs)
            })
            VyoraLabeledSlider("Trim End", clip.trimEndMs.toFloat(), (clip.trimStartMs + 250f).coerceAtMost(maxSource)..maxSource, formatTimeMs(clip.trimEndMs), onValueChange = {
                viewModel.timelineEngine.trimClip(clip.id, clip.trimStartMs, it.toLong())
            })
        }
        item { VyoraDivider() }
        item {
            VyoraLabeledSlider("Scale", t.scaleX, 0.25f..3.0f, "${String.format(Locale.US, "%.2f", t.scaleX)}x", onValueChange = {
                viewModel.timelineEngine.updateClipTransform(clip.id, t.copy(scaleX = it, scaleY = it))
            })
            VyoraLabeledSlider("Rotation", t.rotationDegrees, -180f..180f, "${t.rotationDegrees.toInt()}°", onValueChange = {
                viewModel.timelineEngine.updateClipTransform(clip.id, t.copy(rotationDegrees = it))
            })
            VyoraLabeledSlider("Position X", t.positionX, -1f..1f, String.format(Locale.US, "%.2f", t.positionX), onValueChange = {
                viewModel.timelineEngine.updateClipTransform(clip.id, t.copy(positionX = it))
            })
            VyoraLabeledSlider("Position Y", t.positionY, -1f..1f, String.format(Locale.US, "%.2f", t.positionY), onValueChange = {
                viewModel.timelineEngine.updateClipTransform(clip.id, t.copy(positionY = it))
            })
            VyoraLabeledSlider("Opacity", t.opacity, 0f..1f, "${(t.opacity * 100).toInt()}%", onValueChange = {
                viewModel.timelineEngine.updateClipTransform(clip.id, t.copy(opacity = it))
            })
        }
    }
}

@UnstableApi
@Composable
fun VelocityCurveStudioPanel(viewModel: VyoraViewModel, clip: TimelineClip) {
    val curve = clip.velocityCurve
    var selectedPointIdx by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Velocity Curve Studio", style = MaterialTheme.typography.titleMedium)
                Text("Avg ${String.format(Locale.US, "%.2f", VelocityCurveEngine.averageSpeed(curve))}x", style = MaterialTheme.typography.labelMedium, color = VyoraColors.Accent)
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(VelocityCurveEngine.presets) { preset ->
                    VyoraChip(preset.presetName, curve.presetName == preset.presetName, onClick = {
                        viewModel.timelineEngine.updateClipVelocityCurve(clip.id, preset)
                        viewModel.timelineEngine.updateClipSpeed(clip.id, VelocityCurveEngine.averageSpeed(preset))
                    })
                }
            }
        }
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(VyoraColors.Background)
                    .pointerInput(curve) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val nx = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                            val ny = (1f - change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                            val newSpeed = (0.1f + ny * 3.9f).coerceIn(0.1f, 4.0f)
                            val pts = curve.points.toMutableList()
                            if (pts.isNotEmpty()) {
                                val nearest = pts.indices.minByOrNull { abs(pts[it].normalizedTime - nx) } ?: 0
                                selectedPointIdx = nearest
                                val clampedX = when (nearest) {
                                    0 -> 0f
                                    pts.lastIndex -> 1f
                                    else -> nx.coerceIn(pts[nearest - 1].normalizedTime + 0.04f, pts[nearest + 1].normalizedTime - 0.04f)
                                }
                                pts[nearest] = VelocityPoint(clampedX, newSpeed)
                                viewModel.timelineEngine.updateClipVelocityCurve(clip.id, curve.copy(presetName = "Custom", points = pts))
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                    val w = size.width
                    val h = size.height
                    val oneY = h * (1f - (1f - 0.1f) / 3.9f)
                    drawLine(VyoraColors.Divider, Offset(0f, oneY), Offset(w, oneY), strokeWidth = 2f)
                    val path = Path()
                    for (i in 0..40) {
                        val t = i / 40f
                        val sp = VelocityCurveEngine.speedAt(curve, t)
                        val x = t * w
                        val y = h * (1f - (sp - 0.1f) / 3.9f)
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, color = VyoraColors.Accent, style = Stroke(width = 4f))
                    curve.points.forEachIndexed { idx, pt ->
                        val x = pt.normalizedTime * w
                        val y = h * (1f - (pt.speedMultiplier - 0.1f) / 3.9f)
                        drawCircle(if (idx == selectedPointIdx) VyoraColors.PrimaryText else VyoraColors.Accent, if (idx == selectedPointIdx) 9f else 7f, Offset(x, y))
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    val pts = curve.points.sortedBy { it.normalizedTime }.toMutableList()
                    val midTime = if (pts.size >= 2) (pts[0].normalizedTime + pts[1].normalizedTime) / 2f else 0.5f
                    pts.add(VelocityPoint(midTime.coerceIn(0.08f, 0.92f), 1.5f))
                    viewModel.timelineEngine.updateClipVelocityCurve(clip.id, curve.copy(presetName = "Custom", points = pts.sortedBy { it.normalizedTime }))
                }) {
                    Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Tambah Titik", style = MaterialTheme.typography.labelSmall)
                }
                if (curve.points.size > 2) {
                    OutlinedButton(onClick = {
                        val pts = curve.points.toMutableList()
                        pts.removeAt(selectedPointIdx.coerceIn(1, pts.lastIndex - 1))
                        viewModel.timelineEngine.updateClipVelocityCurve(clip.id, curve.copy(presetName = "Custom", points = pts))
                    }) { Text("Hapus Titik", style = MaterialTheme.typography.labelSmall, color = VyoraColors.Danger) }
                }
            }
            VyoraLabeledSlider("Curve Smoothing", curve.smoothing, 0f..1f, "${(curve.smoothing * 100).toInt()}%", onValueChange = {
                viewModel.timelineEngine.updateClipVelocityCurve(clip.id, curve.copy(smoothing = it))
            })
            VyoraLabeledSlider("Base Clip Speed", clip.speed, 0.25f..4.0f, "${String.format(Locale.US, "%.2f", clip.speed)}x", onValueChange = {
                viewModel.timelineEngine.updateClipSpeed(clip.id, it)
            })
        }
    }
}

@UnstableApi
@Composable
fun EffectLibraryPanel(viewModel: VyoraViewModel, clip: TimelineClip) {
    val entitlement by viewModel.entitlementState.collectAsState()
    var selectedCategory by remember { mutableStateOf(EffectCategory.COLOR) }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("VYORA Effect Library & Stack (${clip.effects.size})", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(EffectCategory.entries) { cat ->
                    VyoraChip(cat.displayName, selectedCategory == cat, onClick = { selectedCategory = cat })
                }
            }
        }
        item {
            val catalog = EffectType.entries.filter { it.category == selectedCategory }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(catalog) { fxType ->
                    val alreadyApplied = clip.effects.any { it.type == fxType && it.isEnabled }
                    val locked = fxType.isPro && !entitlement.isPro
                    VyoraChip(
                        label = fxType.displayName,
                        selected = alreadyApplied,
                        badge = if (locked) "PRO" else if (fxType.supportLevel == EffectSupportLevel.PREVIEW_ONLY_GLSL_STAGED) "BETA" else null,
                        onClick = {
                            if (locked) viewModel.showMessage("${fxType.displayName} tersedia di VYORA Pro.")
                            else viewModel.toggleEffectOnSelectedClip(fxType)
                        }
                    )
                }
            }
        }
        if (clip.effects.isNotEmpty()) {
            item { VyoraDivider() }
            item { Text("Effect Stack Aktif", style = MaterialTheme.typography.labelMedium, color = VyoraColors.Accent) }
            items(clip.effects.indices.toList(), key = { clip.effects[it].id }) { idx ->
                val fx = clip.effects[idx]
                Surface(shape = RoundedCornerShape(10.dp), color = VyoraColors.ElevatedSurface, border = BorderStroke(1.dp, VyoraColors.Divider)) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(fx.type.displayName, style = MaterialTheme.typography.labelMedium)
                                Text(
                                    when (fx.type.supportLevel) {
                                        EffectSupportLevel.REALTIME_AND_EXPORT -> "Export-Ready (Media3)"
                                        EffectSupportLevel.PREVIEW_AND_EXPORT_APPROX -> "Export-Ready (Grade Approx)"
                                        EffectSupportLevel.PREVIEW_ONLY_GLSL_STAGED -> "Preview Only — Shader GLSL v1.1"
                                    },
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(
                                    checked = fx.isEnabled,
                                    onCheckedChange = { enabled ->
                                        viewModel.timelineEngine.updateClipEffects(clip.id, clip.effects.map { if (it.id == fx.id) it.copy(isEnabled = enabled) else it })
                                    },
                                    colors = SwitchDefaults.colors(checkedThumbColor = VyoraColors.Background, checkedTrackColor = VyoraColors.Accent)
                                )
                                IconButton(onClick = {
                                    if (idx > 0) {
                                        val list = clip.effects.toMutableList()
                                        val item = list.removeAt(idx); list.add(idx - 1, item)
                                        viewModel.timelineEngine.updateClipEffects(clip.id, list)
                                    }
                                }, modifier = Modifier.size(28.dp)) { Icon(Icons.Outlined.ArrowUpward, "Naik", modifier = Modifier.size(16.dp)) }
                                IconButton(onClick = {
                                    if (idx < clip.effects.lastIndex) {
                                        val list = clip.effects.toMutableList()
                                        val item = list.removeAt(idx); list.add(idx + 1, item)
                                        viewModel.timelineEngine.updateClipEffects(clip.id, list)
                                    }
                                }, modifier = Modifier.size(28.dp)) { Icon(Icons.Outlined.ArrowDownward, "Turun", modifier = Modifier.size(16.dp)) }
                                IconButton(onClick = {
                                    viewModel.timelineEngine.updateClipEffects(clip.id, clip.effects.filterNot { it.id == fx.id })
                                }, modifier = Modifier.size(28.dp)) { Icon(Icons.Outlined.DeleteOutline, "Hapus", tint = VyoraColors.Danger, modifier = Modifier.size(16.dp)) }
                            }
                        }
                        VyoraLabeledSlider("Intensity", fx.intensity, 0f..1f, "${(fx.intensity * 100).toInt()}%", onValueChange = { newVal ->
                            viewModel.timelineEngine.updateClipEffects(clip.id, clip.effects.map { if (it.id == fx.id) it.copy(intensity = newVal) else it })
                        })
                    }
                }
            }
        }
    }
}

@UnstableApi
@Composable
fun FilterStudioPanel(viewModel: VyoraViewModel, clip: TimelineClip) {
    val customFilters by viewModel.customFilters.collectAsState()
    val entitlement by viewModel.entitlementState.collectAsState()
    var selectedCategory by remember { mutableStateOf<FilterCategory?>(null) }
    var customName by remember { mutableStateOf("") }
    val allFilters = FilterStudioCatalog.builtInFilters + customFilters
    val shown = if (selectedCategory == null) allFilters else allFilters.filter { it.category == selectedCategory }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("Filter Studio", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item { VyoraChip("Semua", selectedCategory == null, onClick = { selectedCategory = null }) }
                items(FilterCategory.entries) { cat -> VyoraChip(cat.displayName, selectedCategory == cat, onClick = { selectedCategory = cat }) }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Surface(
                        modifier = Modifier.width(78.dp).clip(RoundedCornerShape(8.dp)).clickable { viewModel.timelineEngine.updateClipFilter(clip.id, null) },
                        shape = RoundedCornerShape(8.dp), color = VyoraColors.ElevatedSurface, border = BorderStroke(1.dp, if (clip.filter == null) VyoraColors.Accent else VyoraColors.Divider)
                    ) {
                        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(36.dp).clip(CircleShape).background(VyoraColors.Divider))
                            Spacer(Modifier.height(4.dp))
                            Text("Original", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                items(shown, key = { it.id }) { filter ->
                    val isSelected = clip.filter?.filterId == filter.id
                    val locked = filter.isPro && !entitlement.isPro
                    Surface(
                        modifier = Modifier.width(86.dp).clip(RoundedCornerShape(8.dp)).clickable {
                            if (locked) viewModel.showMessage("Filter '${filter.name}' memerlukan VYORA Pro.")
                            else viewModel.timelineEngine.updateClipFilter(clip.id, AppliedFilter(filter.id, filter.name, clip.filter?.intensity ?: 0.8f))
                        },
                        shape = RoundedCornerShape(8.dp), color = if (isSelected) VyoraColors.AccentMuted else VyoraColors.ElevatedSurface, border = BorderStroke(1.dp, if (isSelected) VyoraColors.Accent else VyoraColors.Divider)
                    ) {
                        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(36.dp).clip(CircleShape).background(Color(filter.swatchColorHex)))
                            Spacer(Modifier.height(4.dp))
                            Text(if (locked) "${filter.name} (PRO)" else filter.name, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
            }
        }
        clip.filter?.let { applied ->
            item {
                VyoraLabeledSlider("Filter Intensity (${applied.name})", applied.intensity, 0f..1f, "${(applied.intensity * 100).toInt()}%", onValueChange = {
                    viewModel.timelineEngine.updateClipFilter(clip.id, applied.copy(intensity = it))
                })
            }
        }
        item {
            VyoraDivider()
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = customName, onValueChange = { customName = it }, label = { Text("Nama Custom Filter") }, singleLine = true, modifier = Modifier.weight(1f))
                Button(onClick = {
                    viewModel.saveCustomFilter(customName.ifBlank { "My Filter" }, selectedCategory ?: FilterCategory.AESTHETIC, 1.05f, 0.98f, 1.06f, 0.14f, 0.02f, -0.05f)
                    customName = ""
                }, colors = ButtonDefaults.buttonColors(containerColor = VyoraColors.Accent)) { Text("Simpan", color = VyoraColors.Background) }
            }
        }
    }
}

@UnstableApi
@Composable
fun KeyframeStudioPanel(viewModel: VyoraViewModel, clip: TimelineClip) {
    val state by viewModel.timelineState.collectAsState()
    val copied by viewModel.copiedKeyframe.collectAsState()
    var selectedProp by remember { mutableStateOf(KeyframeProperty.SCALE_X) }
    var selectedInterp by remember { mutableStateOf(InterpolationType.EASE_IN_OUT) }
    var valueInput by remember { mutableFloatStateOf(1.2f) }
    val localTimeMs = (state.playheadMs - clip.startTimeMs).coerceAtLeast(0L)

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Keyframe Animation (${clip.keyframes.size})", style = MaterialTheme.typography.titleMedium)
                Text("Playhead: ${formatTimeMs(localTimeMs)}", style = MaterialTheme.typography.labelSmall, color = VyoraColors.Accent)
            }
        }
        item { LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(KeyframeProperty.entries) { p -> VyoraChip(p.displayName, selectedProp == p, onClick = { selectedProp = p }) } } }
        item { LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(InterpolationType.entries) { i -> VyoraChip(i.displayName, selectedInterp == i, onClick = { selectedInterp = i }) } } }
        item {
            val range = when (selectedProp) {
                KeyframeProperty.ROTATION -> -180f..180f
                KeyframeProperty.SCALE_X, KeyframeProperty.SCALE_Y -> 0.2f..3.0f
                KeyframeProperty.TEXT_SIZE -> 14f..96f
                else -> -1f..1f
            }
            VyoraLabeledSlider("Nilai ${selectedProp.displayName}", valueInput.coerceIn(range.start, range.endInclusive), range, String.format(Locale.US, "%.2f", valueInput.coerceIn(range.start, range.endInclusive)), onValueChange = { valueInput = it })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    val kf = Keyframe(property = selectedProp, timeMs = localTimeMs, value = valueInput.coerceIn(range.start, range.endInclusive), interpolation = selectedInterp)
                    val updated = (clip.keyframes.filterNot { it.property == selectedProp && it.timeMs == localTimeMs } + kf).sortedBy { it.timeMs }
                    viewModel.timelineEngine.updateClipKeyframes(clip.id, updated)
                }, colors = ButtonDefaults.buttonColors(containerColor = VyoraColors.Accent)) { Text("+ Tambah Keyframe", color = VyoraColors.Background) }
                if (copied != null) {
                    OutlinedButton(onClick = { viewModel.pasteKeyframeAtPlayhead(clip.id) }) {
                        Icon(Icons.Outlined.ContentPaste, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Paste")
                    }
                }
            }
        }
        items(clip.keyframes, key = { it.id }) { kf ->
            Surface(shape = RoundedCornerShape(8.dp), color = VyoraColors.ElevatedSurface, border = BorderStroke(1.dp, VyoraColors.Divider)) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("${kf.property.displayName} = ${String.format(Locale.US, "%.2f", kf.value)}", style = MaterialTheme.typography.labelMedium)
                        Text("${formatTimeMs(kf.timeMs)} • ${kf.interpolation.displayName}", style = MaterialTheme.typography.labelSmall)
                    }
                    Row {
                        IconButton(onClick = { viewModel.copyKeyframe(kf) }, modifier = Modifier.size(30.dp)) { Icon(Icons.Outlined.ContentCopy, "Copy", modifier = Modifier.size(16.dp)) }
                        IconButton(onClick = { viewModel.timelineEngine.updateClipKeyframes(clip.id, clip.keyframes.filterNot { it.id == kf.id }) }, modifier = Modifier.size(30.dp)) { Icon(Icons.Outlined.DeleteOutline, "Delete", tint = VyoraColors.Danger, modifier = Modifier.size(16.dp)) }
                    }
                }
            }
        }
    }
}

@UnstableApi
@Composable
fun TextDesignStudioPanel(viewModel: VyoraViewModel, clip: TimelineClip) {
    val cfg = clip.textConfig ?: TextStyleConfig()
    val palette = listOf(0xFFF4F4F4, 0xFFA99ACB, 0xFFE5C07B, 0xFF84B89A, 0xFFD47B7B, 0xFF111111)
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Text Design Studio", style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Subtitle Mode", style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.width(6.dp))
                    Switch(checked = cfg.isSubtitle, onCheckedChange = { viewModel.timelineEngine.updateClipText(clip.id, cfg.copy(isSubtitle = it)) }, colors = SwitchDefaults.colors(checkedThumbColor = VyoraColors.Background, checkedTrackColor = VyoraColors.Accent))
                }
            }
            OutlinedTextField(value = cfg.text, onValueChange = { viewModel.timelineEngine.updateClipText(clip.id, cfg.copy(text = it)) }, label = { Text("Isi Teks / Subtitle") }, modifier = Modifier.fillMaxWidth())
        }
        item {
            Text("Font Library", style = MaterialTheme.typography.bodySmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(VyoraFontStyle.entries) { f -> VyoraChip(f.displayName, cfg.fontStyle == f, onClick = { viewModel.timelineEngine.updateClipText(clip.id, cfg.copy(fontStyle = f)) }) } }
        }
        item {
            Text("Text Animation", style = MaterialTheme.typography.bodySmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(TextAnimationType.entries) { a -> VyoraChip(a.displayName, cfg.animation == a, onClick = { viewModel.timelineEngine.updateClipText(clip.id, cfg.copy(animation = a)) }) } }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextAlignMode.entries.forEach { al -> VyoraChip(al.displayName, cfg.alignment == al, onClick = { viewModel.timelineEngine.updateClipText(clip.id, cfg.copy(alignment = al)) }) }
                palette.forEach { hex -> Box(Modifier.size(24.dp).clip(CircleShape).background(Color(hex)).clickable { viewModel.timelineEngine.updateClipText(clip.id, cfg.copy(textColorHex = hex)) }) }
            }
        }
        item {
            VyoraLabeledSlider("Font Size", cfg.fontSizeSp, 16f..72f, "${cfg.fontSizeSp.toInt()}sp", onValueChange = { viewModel.timelineEngine.updateClipText(clip.id, cfg.copy(fontSizeSp = it)) })
            VyoraLabeledSlider("Letter Spacing", cfg.letterSpacing, 0f..0.3f, String.format(Locale.US, "%.2f", cfg.letterSpacing), onValueChange = { viewModel.timelineEngine.updateClipText(clip.id, cfg.copy(letterSpacing = it)) })
            VyoraLabeledSlider("Stroke Width", cfg.strokeWidth, 0f..8f, "${cfg.strokeWidth.toInt()}px", onValueChange = { viewModel.timelineEngine.updateClipText(clip.id, cfg.copy(strokeWidth = it)) })
            VyoraLabeledSlider("Shadow Radius", cfg.shadowRadius, 0f..16f, "${cfg.shadowRadius.toInt()}px", onValueChange = { viewModel.timelineEngine.updateClipText(clip.id, cfg.copy(shadowRadius = it)) })
        }
    }
}

@UnstableApi
@Composable
fun AudioStudioPanel(viewModel: VyoraViewModel, clip: TimelineClip, onImportAudio: () -> Unit) {
    val state by viewModel.timelineState.collectAsState()
    val isAnalyzing by viewModel.isAnalyzingAudio.collectAsState()
    val audio = clip.audioConfig

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Audio Studio", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = onImportAudio, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) { Text("+ Import Audio", style = MaterialTheme.typography.labelSmall) }
                    if (!clip.mediaUri.isNullOrBlank()) {
                        Button(onClick = { viewModel.analyzeAudioClip(clip.id, Uri.parse(clip.mediaUri)) }, enabled = !isAnalyzing, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp), colors = ButtonDefaults.buttonColors(containerColor = VyoraColors.Accent)) {
                            Icon(Icons.Outlined.GraphicEq, null, modifier = Modifier.size(14.dp), tint = VyoraColors.Background)
                            Spacer(Modifier.width(4.dp))
                            Text(if (isAnalyzing) "Analisis..." else "Detect Beats", color = VyoraColors.Background, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(8.dp), color = VyoraColors.Background, border = BorderStroke(1.dp, VyoraColors.Divider)) {
                Canvas(modifier = Modifier.fillMaxWidth().height(64.dp).padding(8.dp)) {
                    val samples = if (audio.waveformSamples.isNotEmpty()) audio.waveformSamples else List(48) { 0.25f }
                    val barW = (size.width / samples.size).coerceAtLeast(2f)
                    samples.forEachIndexed { idx, amp ->
                        val barH = (amp * size.height).coerceAtLeast(4f)
                        val x = idx * barW
                        drawLine(VyoraColors.PrimaryText.copy(alpha = 0.65f), Offset(x, (size.height - barH) / 2f), Offset(x, (size.height + barH) / 2f), strokeWidth = (barW * 0.55f).coerceAtLeast(1.5f))
                    }
                    val dur = clip.durationMs.coerceAtLeast(1000L).toFloat()
                    state.project.beatMarkersMs.forEach { beat ->
                        val bx = ((beat / dur) * size.width).coerceIn(0f, size.width)
                        drawLine(VyoraColors.Accent, Offset(bx, 0f), Offset(bx, size.height), strokeWidth = 2.5f)
                    }
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Mute Audio Asli", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.width(8.dp))
                    Switch(checked = audio.isMuted, onCheckedChange = { viewModel.timelineEngine.updateClipAudio(clip.id, audio.copy(isMuted = it)) }, colors = SwitchDefaults.colors(checkedThumbColor = VyoraColors.Background, checkedTrackColor = VyoraColors.Accent))
                }
                OutlinedButton(onClick = { viewModel.timelineEngine.toggleBeatMarkerAt(state.playheadMs) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) {
                    Text("Toggle Beat @ Playhead", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        item {
            VyoraLabeledSlider("Volume", audio.volume, 0f..2f, "${(audio.volume * 100).toInt()}%", onValueChange = { viewModel.timelineEngine.updateClipAudio(clip.id, audio.copy(volume = it)) })
            VyoraLabeledSlider("Fade In", audio.fadeInMs.toFloat(), 0f..3000f, "${audio.fadeInMs} ms", onValueChange = { viewModel.timelineEngine.updateClipAudio(clip.id, audio.copy(fadeInMs = it.toLong())) })
            VyoraLabeledSlider("Fade Out", audio.fadeOutMs.toFloat(), 0f..3000f, "${audio.fadeOutMs} ms", onValueChange = { viewModel.timelineEngine.updateClipAudio(clip.id, audio.copy(fadeOutMs = it.toLong())) })
            VyoraLabeledSlider("Sync Offset", audio.syncOffsetMs.toFloat(), -1000f..1000f, "${audio.syncOffsetMs} ms", onValueChange = { viewModel.timelineEngine.updateClipAudio(clip.id, audio.copy(syncOffsetMs = it.toLong())) })
        }
    }
}

@UnstableApi
@Composable
fun TransitionStudioPanel(viewModel: VyoraViewModel, clip: TimelineClip) {
    val entitlement by viewModel.entitlementState.collectAsState()
    val trans = clip.transitionIn
    val infinite = rememberInfiniteTransition(label = "transPreview")
    val animProgress by infinite.animateFloat(0f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "p")

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Transition Collection", style = MaterialTheme.typography.titleMedium)
                Box(
                    modifier = Modifier.size(58.dp, 34.dp).clip(RoundedCornerShape(6.dp)).background(VyoraColors.ElevatedSurface).graphicsLayer {
                        when (trans.type) {
                            TransitionType.FADE -> alpha = 0.25f + 0.75f * animProgress
                            TransitionType.ZOOM, TransitionType.SMOOTH_ZOOM -> { val s = 0.85f + 0.3f * animProgress; scaleX = s; scaleY = s }
                            TransitionType.SPIN -> rotationZ = animProgress * 90f
                            TransitionType.SLIDE -> translationX = (1f - animProgress) * 20f
                            else -> Unit
                        }
                    },
                    contentAlignment = Alignment.Center
                ) { Text(trans.type.displayName.take(5), style = MaterialTheme.typography.labelSmall, color = VyoraColors.Accent) }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(TransitionType.entries) { type ->
                    val locked = type.isPro && !entitlement.isPro
                    VyoraChip(type.displayName, trans.type == type, badge = if (locked) "PRO" else null, onClick = {
                        if (locked) viewModel.showMessage("Transisi '${type.displayName}' memerlukan VYORA Pro.")
                        else viewModel.timelineEngine.updateClipTransitionIn(clip.id, trans.copy(type = type))
                    })
                }
            }
        }
        item {
            VyoraLabeledSlider("Durasi Transisi", trans.durationMs.toFloat(), 150f..1500f, "${trans.durationMs} ms", onValueChange = { viewModel.timelineEngine.updateClipTransitionIn(clip.id, trans.copy(durationMs = it.toLong())) })
            VyoraLabeledSlider("Intensity", trans.intensity, 0.1f..1f, "${(trans.intensity * 100).toInt()}%", onValueChange = { viewModel.timelineEngine.updateClipTransitionIn(clip.id, trans.copy(intensity = it)) })
        }
    }
}

@UnstableApi
@Composable
fun ShapeControlPanel(viewModel: VyoraViewModel, clip: TimelineClip) {
    val cfg = clip.shapeConfig ?: ShapeConfig()
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("Shape Layer", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(ShapeType.entries) { st -> VyoraChip(st.displayName, cfg.shapeType == st, onClick = { viewModel.timelineEngine.updateClipShape(clip.id, cfg.copy(shapeType = st)) }) }
            }
        }
        item {
            VyoraLabeledSlider("Corner Radius", cfg.cornerRadius, 0f..64f, "${cfg.cornerRadius.toInt()}px", onValueChange = { viewModel.timelineEngine.updateClipShape(clip.id, cfg.copy(cornerRadius = it)) })
            VyoraLabeledSlider("Stroke Width", cfg.strokeWidth, 0f..12f, "${cfg.strokeWidth.toInt()}px", onValueChange = { viewModel.timelineEngine.updateClipShape(clip.id, cfg.copy(strokeWidth = it)) })
        }
    }
}
