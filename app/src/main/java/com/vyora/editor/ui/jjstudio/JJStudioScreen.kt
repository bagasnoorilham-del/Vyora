package com.vyora.editor.ui.jjstudio

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import com.vyora.editor.data.model.JJPresetType
import com.vyora.editor.data.model.TimelineClip
import com.vyora.editor.data.model.TrackType
import com.vyora.editor.ui.components.VyoraChip
import com.vyora.editor.ui.components.VyoraDivider
import com.vyora.editor.ui.components.VyoraLabeledSlider
import com.vyora.editor.ui.theme.VyoraColors
import com.vyora.editor.ui.viewmodel.VyoraViewModel
import kotlinx.coroutines.launch
import java.util.Locale

@UnstableApi
@Composable
fun JJStudioScreen(
    viewModel: VyoraViewModel,
    onBack: () -> Unit,
    onOpenEditor: () -> Unit,
    onOpenExport: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val entitlement by viewModel.entitlementState.collectAsState()

    var projectName by remember { mutableStateOf("JJ Studio Project") }
    var selectedMedia by remember { mutableStateOf<List<TimelineClip>>(emptyList()) }
    var audioUri by remember { mutableStateOf<Uri?>(null) }
    var audioDurationMs by remember { mutableLongStateOf(0L) }
    var waveform by remember { mutableStateOf<List<Float>>(emptyList()) }
    var beatMarkers by remember { mutableStateOf<List<Long>>(emptyList()) }
    var estimatedBpm by remember { mutableIntStateOf(120) }
    var isAnalyzing by remember { mutableStateOf(false) }

    var selectedPreset by remember { mutableStateOf(JJPresetType.JJ_VELOCITY) }
    var beatIntensity by remember { mutableFloatStateOf(0.8f) }
    var velocityStrength by remember { mutableFloatStateOf(1.0f) }

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val imported = uris.map { u ->
                    val mime = viewModel.getApplication<android.app.Application>().contentResolver.getType(u) ?: ""
                    val type = if (mime.startsWith("image/")) TrackType.IMAGE else TrackType.MAIN_VIDEO
                    viewModel.importMediaForJJ(u, type)
                }
                selectedMedia = selectedMedia + imported
            }
        }
    }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            audioUri = uri
            scope.launch {
                isAnalyzing = true
                val res = viewModel.analyzeAudioForJJ(uri)
                audioDurationMs = res.durationMs
                waveform = res.waveformSamples
                beatMarkers = res.beatMarkersMs
                estimatedBpm = res.estimatedBpm
                isAnalyzing = false
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = VyoraColors.Background) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Kembali", tint = VyoraColors.PrimaryText) }
                Column {
                    Text("VYORA JJ Studio", style = MaterialTheme.typography.titleLarge)
                    Text("Beat-sync otomatis dengan kontrol manual penuh", style = MaterialTheme.typography.bodySmall)
                }
            }
            VyoraDivider()

            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                item {
                    OutlinedTextField(value = projectName, onValueChange = { projectName = it }, label = { Text("Nama Project JJ") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    Surface(shape = RoundedCornerShape(12.dp), color = VyoraColors.Surface, border = BorderStroke(1.dp, VyoraColors.Divider)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("1. Pilih Foto / Video (${selectedMedia.size} klip)", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { mediaPicker.launch(arrayOf("video/*", "image/*")) }, colors = ButtonDefaults.buttonColors(containerColor = VyoraColors.Accent)) {
                                    Icon(Icons.Outlined.PhotoLibrary, null, tint = VyoraColors.Background)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pilih Media", color = VyoraColors.Background)
                                }
                                if (selectedMedia.isNotEmpty()) { OutlinedButton(onClick = { selectedMedia = emptyList() }) { Text("Reset") } }
                            }
                            if (selectedMedia.isNotEmpty()) Text(selectedMedia.joinToString(", ") { it.name }, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                item {
                    Surface(shape = RoundedCornerShape(12.dp), color = VyoraColors.Surface, border = BorderStroke(1.dp, VyoraColors.Divider)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("2. Import Musik & Analisis Beat", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(onClick = { audioPicker.launch(arrayOf("audio/*")) }) {
                                    Icon(Icons.Outlined.Audiotrack, null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (audioUri == null) "Import Musik" else "Ganti Musik")
                                }
                                if (isAnalyzing) Text("Menganalisis PCM beat...", style = MaterialTheme.typography.bodySmall, color = VyoraColors.Accent)
                                else if (beatMarkers.isNotEmpty()) Text("${beatMarkers.size} Beat • ~$estimatedBpm BPM", style = MaterialTheme.typography.labelMedium, color = VyoraColors.Accent)
                            }
                            if (waveform.isNotEmpty()) {
                                Canvas(modifier = Modifier.fillMaxWidth().height(64.dp)) {
                                    val barW = (size.width / waveform.size).coerceAtLeast(2f)
                                    waveform.forEachIndexed { idx, amp ->
                                        val h = (amp * size.height).coerceAtLeast(4f)
                                        val x = idx * barW
                                        drawLine(VyoraColors.PrimaryText.copy(alpha = 0.6f), Offset(x, (size.height - h) / 2f), Offset(x, (size.height + h) / 2f), (barW * 0.55f).coerceAtLeast(1.5f))
                                    }
                                    val dur = audioDurationMs.coerceAtLeast(1000L).toFloat()
                                    beatMarkers.forEach { b ->
                                        val bx = ((b / dur) * size.width).coerceIn(0f, size.width)
                                        drawLine(VyoraColors.Accent, Offset(bx, 0f), Offset(bx, size.height), 2.5f)
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    Surface(shape = RoundedCornerShape(12.dp), color = VyoraColors.Surface, border = BorderStroke(1.dp, VyoraColors.Divider)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("3. Pilih JJ Preset & Parameter", style = MaterialTheme.typography.titleMedium)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(JJPresetType.entries) { preset ->
                                    val locked = preset.isPro && !entitlement.isPro
                                    VyoraChip(preset.displayName, selectedPreset == preset, badge = if (locked) "PRO" else null, onClick = {
                                        if (locked) viewModel.showMessage("${preset.displayName} memerlukan VYORA Pro.")
                                        else selectedPreset = preset
                                    })
                                }
                            }
                            Text(selectedPreset.description, style = MaterialTheme.typography.bodySmall)
                            VyoraLabeledSlider("Beat Intensity", beatIntensity, 0.2f..1.0f, "${(beatIntensity * 100).toInt()}%", onValueChange = { beatIntensity = it })
                            VyoraLabeledSlider("Velocity Strength", velocityStrength, 0.4f..1.5f, "${String.format(Locale.US, "%.2f", velocityStrength)}x", onValueChange = { velocityStrength = it })
                        }
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = {
                            if (selectedMedia.isEmpty()) viewModel.showMessage("Pilih minimal 1 foto atau video terlebih dahulu.")
                            else viewModel.createJJProjectAndOpen(projectName, selectedMedia, audioUri?.toString(), audioDurationMs, waveform, beatMarkers, selectedPreset, beatIntensity, velocityStrength, onOpenEditor)
                        }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = VyoraColors.Accent)) {
                            Icon(Icons.Outlined.GraphicEq, null, tint = VyoraColors.Background)
                            Spacer(Modifier.width(6.dp))
                            Text("Susun & Edit", color = VyoraColors.Background)
                        }
                        OutlinedButton(onClick = {
                            if (selectedMedia.isEmpty()) viewModel.showMessage("Pilih minimal 1 foto atau video terlebih dahulu.")
                            else viewModel.createJJProjectAndOpen(projectName, selectedMedia, audioUri?.toString(), audioDurationMs, waveform, beatMarkers, selectedPreset, beatIntensity, velocityStrength, onOpenExport)
                        }, modifier = Modifier.weight(1f)) { Text("Langsung Export") }
                    }
                }
            }
        }
    }
}
