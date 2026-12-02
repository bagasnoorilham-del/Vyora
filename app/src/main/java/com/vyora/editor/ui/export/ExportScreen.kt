package com.vyora.editor.ui.export

import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.media3.common.util.UnstableApi
import com.vyora.editor.data.model.ExportConfig
import com.vyora.editor.data.model.ExportResolution
import com.vyora.editor.engine.export.ExportUiState
import com.vyora.editor.ui.components.VyoraChip
import com.vyora.editor.ui.components.VyoraDivider
import com.vyora.editor.ui.components.VyoraLabeledSlider
import com.vyora.editor.ui.components.formatBytes
import com.vyora.editor.ui.components.formatDateShort
import com.vyora.editor.ui.theme.VyoraColors
import com.vyora.editor.ui.viewmodel.VyoraViewModel
import java.io.File

@UnstableApi
@Composable
fun ExportScreen(viewModel: VyoraViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val exportState by viewModel.exportState.collectAsState()
    val history by viewModel.exportHistory.collectAsState()
    val project = viewModel.timelineState.collectAsState().value.project

    var resolution by remember { mutableStateOf(ExportResolution.FHD_1080P) }
    var fps by remember { mutableIntStateOf(30) }
    var bitrateMbps by remember { mutableIntStateOf(12) }

    Surface(modifier = Modifier.fillMaxSize(), color = VyoraColors.Background) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Kembali", tint = VyoraColors.PrimaryText) }
                Column {
                    Text("Export Video (MP4)", style = MaterialTheme.typography.titleLarge)
                    Text("${project.name} • ${project.aspectRatio.label}", style = MaterialTheme.typography.bodySmall)
                }
            }
            VyoraDivider()

            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                item {
                    Surface(shape = RoundedCornerShape(12.dp), color = VyoraColors.Surface, border = BorderStroke(1.dp, VyoraColors.Divider)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Resolusi", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ExportResolution.entries.forEach { res -> VyoraChip(res.label, resolution == res, onClick = { resolution = res }) }
                            }
                            Text("Frame Rate", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                VyoraChip("30 FPS", fps == 30, onClick = { fps = 30 })
                                VyoraChip(if (viewModel.supports60Fps) "60 FPS" else "60 FPS (Tidak Didukung)", fps == 60, onClick = {
                                    if (viewModel.supports60Fps) fps = 60
                                    else viewModel.showMessage("Encoder perangkat ini tidak mendukung 1080p 60 FPS.")
                                })
                            }
                            VyoraLabeledSlider("Target Bitrate", bitrateMbps.toFloat(), 4f..24f, "$bitrateMbps Mbps", onValueChange = { bitrateMbps = it.toInt() })
                        }
                    }
                }
                item {
                    when (val st = exportState) {
                        is ExportUiState.Idle -> {
                            Button(
                                onClick = { viewModel.startExport(ExportConfig(resolution, fps, bitrateMbps)) },
                                modifier = Modifier.fillMaxWidth().height(50.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = VyoraColors.Accent)
                            ) { Text("Mulai Export MP4", color = VyoraColors.Background, style = MaterialTheme.typography.titleMedium) }
                        }
                        is ExportUiState.Exporting -> {
                            Surface(shape = RoundedCornerShape(12.dp), color = VyoraColors.Surface, border = BorderStroke(1.dp, VyoraColors.Accent)) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(st.stageLabel, style = MaterialTheme.typography.titleMedium)
                                    LinearProgressIndicator(progress = { st.progressPercent / 100f }, modifier = Modifier.fillMaxWidth().height(6.dp), color = VyoraColors.Accent, trackColor = VyoraColors.Divider)
                                    OutlinedButton(onClick = { viewModel.cancelExport() }) { Text("Batalkan Export", color = VyoraColors.Danger) }
                                }
                            }
                        }
                        is ExportUiState.Completed -> {
                            Surface(shape = RoundedCornerShape(12.dp), color = VyoraColors.Surface, border = BorderStroke(1.dp, VyoraColors.Success)) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Outlined.CheckCircle, null, tint = VyoraColors.Success)
                                        Text("Export Selesai & Disimpan ke Galeri", style = MaterialTheme.typography.titleMedium)
                                    }
                                    Text("${st.record.resolutionLabel} • ${st.record.fps} FPS • ${formatBytes(st.record.fileSizeBytes)}", style = MaterialTheme.typography.bodySmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(onClick = {
                                            val file = File(st.record.outputPath)
                                            if (file.exists()) {
                                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                                val share = Intent(Intent.ACTION_SEND).apply {
                                                    type = "video/mp4"
                                                    putExtra(Intent.EXTRA_STREAM, uri)
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(Intent.createChooser(share, "Bagikan Video VYORA"))
                                            }
                                        }, colors = ButtonDefaults.buttonColors(containerColor = VyoraColors.Accent)) {
                                            Icon(Icons.Outlined.Share, null, tint = VyoraColors.Background)
                                            Spacer(Modifier.width(6.dp))
                                            Text("Bagikan", color = VyoraColors.Background)
                                        }
                                        OutlinedButton(onClick = { viewModel.resetExportState() }) { Text("Export Lagi") }
                                    }
                                }
                            }
                        }
                        is ExportUiState.Failed -> {
                            Surface(shape = RoundedCornerShape(12.dp), color = VyoraColors.Surface, border = BorderStroke(1.dp, VyoraColors.Danger)) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Export Gagal", style = MaterialTheme.typography.titleMedium, color = VyoraColors.Danger)
                                    Text(st.message, style = MaterialTheme.typography.bodySmall)
                                    OutlinedButton(onClick = { viewModel.resetExportState() }) { Text("Coba Lagi") }
                                }
                            }
                        }
                    }
                }
                item {
                    VyoraDivider()
                    Spacer(Modifier.height(6.dp))
                    Text("Riwayat Export (${history.size})", style = MaterialTheme.typography.titleMedium)
                }
                items(history, key = { it.id }) { rec ->
                    Surface(shape = RoundedCornerShape(10.dp), color = VyoraColors.Surface, border = BorderStroke(1.dp, VyoraColors.Divider)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.projectName, style = MaterialTheme.typography.titleMedium)
                                Text("${rec.resolutionLabel} • ${rec.fps} FPS • ${formatBytes(rec.fileSizeBytes)}", style = MaterialTheme.typography.bodySmall)
                                Text(formatDateShort(rec.exportedAtMs), style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(onClick = {
                                val file = File(rec.outputPath)
                                if (file.exists()) {
                                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "video/mp4"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(share, "Bagikan Video"))
                                }
                            }) { Icon(Icons.Outlined.Share, "Share", tint = VyoraColors.Accent) }
                        }
                    }
                }
            }
        }
    }
}
