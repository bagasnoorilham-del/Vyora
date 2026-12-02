package com.vyora.editor.ui.presets

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import com.vyora.editor.data.model.PresetCategory
import com.vyora.editor.data.model.VyoraPreset
import com.vyora.editor.ui.components.VyoraChip
import com.vyora.editor.ui.components.VyoraDivider
import com.vyora.editor.ui.theme.VyoraColors
import com.vyora.editor.ui.viewmodel.VyoraViewModel

@UnstableApi
@Composable
fun PresetLabScreen(viewModel: VyoraViewModel, onBack: () -> Unit) {
    val presets by viewModel.presets.collectAsState()
    val entitlement by viewModel.entitlementState.collectAsState()
    val selectedClip = viewModel.timelineState.collectAsState().value.primarySelectedClip

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<PresetCategory?>(null) }
    var onlyFavorites by remember { mutableStateOf(false) }
    var onlyRecent by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var presetPendingExport by remember { mutableStateOf<VyoraPreset?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val target = presetPendingExport
        if (uri != null && target != null) viewModel.exportPreset(target, uri)
        presetPendingExport = null
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importPreset(uri)
    }

    val filtered = presets.filter { p ->
        val matchCat = selectedCategory == null || p.category == selectedCategory
        val matchFav = !onlyFavorites || p.isFavorite
        val matchRec = !onlyRecent || p.lastUsedAtMs > 0L
        val matchQ = searchQuery.isBlank() || p.name.contains(searchQuery, true) || p.description.contains(searchQuery, true)
        matchCat && matchFav && matchRec && matchQ
    }

    Surface(modifier = Modifier.fillMaxSize(), color = VyoraColors.Background) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Kembali", tint = VyoraColors.PrimaryText) }
                    Text("VYORA Preset Lab", style = MaterialTheme.typography.titleLarge)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) }) {
                        Icon(Icons.Outlined.Download, "Import .vyorapreset", tint = VyoraColors.PrimaryText)
                    }
                    if (selectedClip != null) {
                        IconButton(onClick = { showSaveDialog = true }) {
                            Icon(Icons.Outlined.Save, "Simpan Custom Preset", tint = VyoraColors.Accent)
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari preset JJ, Velocity, Shake, Flash...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, null, tint = VyoraColors.SecondaryText) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VyoraChip("Favorite", onlyFavorites, onClick = { onlyFavorites = !onlyFavorites })
                    VyoraChip("Recent", onlyRecent, onClick = { onlyRecent = !onlyRecent })
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { VyoraChip("Semua", selectedCategory == null, onClick = { selectedCategory = null }) }
                    items(PresetCategory.entries) { cat -> VyoraChip(cat.displayName, selectedCategory == cat, onClick = { selectedCategory = cat }) }
                }
            }

            Spacer(Modifier.height(10.dp))
            VyoraDivider()

            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtered, key = { it.id }) { preset ->
                    val locked = preset.isPro && !entitlement.isPro
                    Surface(shape = RoundedCornerShape(12.dp), color = VyoraColors.Surface, border = BorderStroke(1.dp, VyoraColors.Divider)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(preset.name, style = MaterialTheme.typography.titleMedium)
                                        if (locked) Text("PRO", style = MaterialTheme.typography.labelSmall, color = VyoraColors.Accent)
                                    }
                                    Text(preset.description, style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = { viewModel.togglePresetFavorite(preset.id) }) {
                                    Icon(if (preset.isFavorite) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder, "Favorite", tint = if (preset.isFavorite) VyoraColors.Accent else VyoraColors.SecondaryText)
                                }
                            }
                            val summary = buildList {
                                if (preset.effects.isNotEmpty()) add("${preset.effects.size} Effects")
                                if (preset.filter != null) add("Filter: ${preset.filter.name}")
                                if (preset.velocityCurve != null) add("Velocity: ${preset.velocityCurve.presetName}")
                                if (preset.transition != null) add("Transition: ${preset.transition.type.displayName}")
                                if (preset.textStyle != null) add("Typography")
                            }.joinToString("  •  ")
                            Text(summary.ifBlank { preset.category.displayName }, style = MaterialTheme.typography.labelSmall, color = VyoraColors.Accent)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(onClick = {
                                    presetPendingExport = preset
                                    exportLauncher.launch("${preset.name.replace(" ", "_")}.vyorapreset")
                                }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                                    Icon(Icons.Outlined.FileUpload, null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Export .vyorapreset", style = MaterialTheme.typography.labelSmall)
                                }
                                Button(onClick = { viewModel.applyPresetToSelectedClip(preset) }, colors = ButtonDefaults.buttonColors(containerColor = VyoraColors.Accent), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                                    Text("Apply Preset", color = VyoraColors.Background, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        var name by remember { mutableStateOf("My VYORA Preset") }
        var cat by remember { mutableStateOf(PresetCategory.JJ_COLLECTION) }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = VyoraColors.Surface,
            title = { Text("Simpan Custom Preset") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Preset") }, singleLine = true)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(PresetCategory.entries) { c -> VyoraChip(c.displayName, cat == c, onClick = { cat = c }) } }
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.saveSelectedClipAsPreset(name, cat); showSaveDialog = false }, colors = ButtonDefaults.buttonColors(containerColor = VyoraColors.Accent)) { Text("Simpan", color = VyoraColors.Background) }
            },
            dismissButton = { TextButton(onClick = { showSaveDialog = false }) { Text("Batal") } }
        )
    }
}
