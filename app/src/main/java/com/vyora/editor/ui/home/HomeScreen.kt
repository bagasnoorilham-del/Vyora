package com.vyora.editor.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.util.UnstableApi
import coil.compose.AsyncImage
import com.vyora.editor.data.model.AspectRatio
import com.vyora.editor.engine.project.ProjectSummary
import com.vyora.editor.ui.components.VyoraChip
import com.vyora.editor.ui.components.VyoraDivider
import com.vyora.editor.ui.components.VyoraLogoMark
import com.vyora.editor.ui.components.formatDateShort
import com.vyora.editor.ui.components.formatTimeMs
import com.vyora.editor.ui.theme.VyoraColors
import com.vyora.editor.ui.viewmodel.VyoraViewModel
import java.io.File
import java.util.Calendar

@UnstableApi
@Composable
fun HomeScreen(
    viewModel: VyoraViewModel,
    onOpenEditor: () -> Unit,
    onOpenQuickEdit: () -> Unit,
    onOpenJJStudio: () -> Unit,
    onOpenPresetLab: () -> Unit,
    onOpenPro: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val projects by viewModel.projects.collectAsState()
    val drafts by viewModel.drafts.collectAsState()
    val presets by viewModel.presets.collectAsState()
    val recovery by viewModel.recoveryProject.collectAsState()
    val entitlement by viewModel.entitlementState.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<ProjectSummary?>(null) }

    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 11 -> "Selamat pagi, Kreator"
            hour < 15 -> "Selamat siang, Kreator"
            hour < 19 -> "Selamat sore, Kreator"
            else -> "Selamat malam, Kreator"
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = VyoraColors.Background
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top bar: Logo VYORA, greeting, Pro & Settings
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        VyoraLogoMark(size = 30.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "VYORA",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 2.4.sp,
                                color = VyoraColors.PrimaryText
                            )
                            Text(
                                text = greeting,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onOpenPro) {
                            Icon(
                                Icons.Outlined.WorkspacePremium,
                                contentDescription = "VYORA Pro",
                                tint = if (entitlement.isPro) VyoraColors.Accent else VyoraColors.SecondaryText
                            )
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(
                                Icons.Outlined.Settings,
                                contentDescription = "Pengaturan",
                                tint = VyoraColors.PrimaryText
                            )
                        }
                    }
                }
            }

            // Recovery banner if unsaved session exists
            if (recovery != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = VyoraColors.ElevatedSurface,
                        border = BorderStroke(1.dp, VyoraColors.Accent)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Sesi Pemulihan Ditemukan", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    recovery?.name ?: "Project",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { viewModel.dismissRecovery() }) {
                                    Text("Abaikan", color = VyoraColors.SecondaryText)
                                }
                                Button(
                                    onClick = { viewModel.recoverSnapshot(onOpenEditor) },
                                    colors = ButtonDefaults.buttonColors(containerColor = VyoraColors.Accent)
                                ) {
                                    Text("Pulihkan", color = VyoraColors.Background)
                                }
                            }
                        }
                    }
                }
            }

            // Main Action Area: Create Project, Quick Edit, JJ Studio
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Create Beyond Limits.",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    // Primary Create Project Card
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showCreateDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        color = VyoraColors.Surface,
                        border = BorderStroke(1.dp, VyoraColors.Accent)
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Create Project", style = MaterialTheme.typography.titleLarge)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Workspace multi-layer presisi untuk video, motion, dan keyframe.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(VyoraColors.Accent, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, tint = VyoraColors.Background)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HomeActionTile(
                            title = "Quick Edit",
                            subtitle = "Mulai cepat 9:16",
                            icon = Icons.Outlined.Bolt,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                viewModel.createAndOpenProject(
                                    name = "Quick Edit",
                                    ratio = AspectRatio.PORTRAIT_9_16,
                                    onReady = onOpenQuickEdit
                                )
                            }
                        )
                        HomeActionTile(
                            title = "JJ Studio",
                            subtitle = "Beat-sync otomatis",
                            icon = Icons.Outlined.GraphicEq,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenJJStudio
                        )
                    }
                }
            }

            item { VyoraDivider() }

            // Bottom Sections Switcher: Recent Projects, My Presets, Template Collection, Draft Projects
            item {
                val tabs = listOf("Recent Projects", "My Presets", "Template Collection", "Draft Projects")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tabs.indices.toList()) { idx ->
                        VyoraChip(
                            label = tabs[idx],
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx }
                        )
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    if (projects.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "Belum ada project",
                                subtitle = "Tap Create Project atau JJ Studio untuk mulai mengedit."
                            )
                        }
                    } else {
                        items(projects, key = { it.id }) { proj ->
                            ProjectCard(
                                project = proj,
                                onOpen = { viewModel.openProject(proj.id, onOpenEditor) },
                                onRename = { renameTarget = proj },
                                onDuplicate = { viewModel.duplicateProject(proj.id) },
                                onDelete = { viewModel.deleteProject(proj.id) }
                            )
                        }
                    }
                }
                1 -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Preset Tersimpan (${presets.size})", style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = onOpenPresetLab) {
                                Text("Buka Preset Lab", color = VyoraColors.Accent)
                            }
                        }
                    }
                    items(presets.take(8), key = { it.id }) { preset ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenPresetLab),
                            shape = RoundedCornerShape(10.dp),
                            color = VyoraColors.Surface,
                            border = BorderStroke(1.dp, VyoraColors.Divider)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(preset.name, style = MaterialTheme.typography.titleMedium)
                                    Text(preset.description, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(preset.category.displayName, style = MaterialTheme.typography.labelSmall, color = VyoraColors.Accent)
                            }
                        }
                    }
                }
                2 -> {
                    val templates = listOf(
                        Triple("Reels Velocity 9:16", "Template cepat 9:16 siap beat-sync", AspectRatio.PORTRAIT_9_16),
                        Triple("Cinematic Widescreen 16:9", "Template film 16:9 dengan tone Obsidian", AspectRatio.LANDSCAPE_16_9),
                        Triple("Minimalist Feed 4:5", "Format editorial Instagram 4:5", AspectRatio.SOCIAL_4_5),
                        Triple("Square Showcase 1:1", "Format 1:1 untuk promo produk & tipografi", AspectRatio.SQUARE_1_1)
                    )
                    items(templates) { (title, desc, ratio) ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.createAndOpenProject(title, ratio, onOpenEditor)
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = VyoraColors.Surface,
                            border = BorderStroke(1.dp, VyoraColors.Divider)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(title, style = MaterialTheme.typography.titleMedium)
                                    Text(desc, style = MaterialTheme.typography.bodySmall)
                                }
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = VyoraColors.Accent)
                            }
                        }
                    }
                }
                3 -> {
                    if (drafts.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "Tidak ada draft aktif",
                                subtitle = "Semua perubahan otomatis tersimpan sebagai draft saat kamu mengedit."
                            )
                        }
                    } else {
                        items(drafts, key = { it.id }) { proj ->
                            ProjectCard(
                                project = proj,
                                onOpen = { viewModel.openProject(proj.id, onOpenEditor) },
                                onRename = { renameTarget = proj },
                                onDuplicate = { viewModel.duplicateProject(proj.id) },
                                onDelete = { viewModel.deleteProject(proj.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateProjectDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name, ratio ->
                showCreateDialog = false
                viewModel.createAndOpenProject(name, ratio, onOpenEditor)
            }
        )
    }

    renameTarget?.let { target ->
        RenameProjectDialog(
            initialName = target.name,
            onDismiss = { renameTarget = null },
            onConfirm = { newName ->
                viewModel.renameProject(target.id, newName)
                renameTarget = null
            }
        )
    }
}

@Composable
private fun HomeActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = VyoraColors.Surface,
        border = BorderStroke(1.dp, VyoraColors.Divider)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = VyoraColors.Accent, modifier = Modifier.size(22.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun ProjectCard(
    project: ProjectSummary,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(12.dp),
        color = VyoraColors.Surface,
        border = BorderStroke(1.dp, VyoraColors.Divider)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(78.dp)
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(VyoraColors.ElevatedSurface),
                contentAlignment = Alignment.Center
            ) {
                val thumbFile = project.thumbnailPath?.let { File(it) }
                if (thumbFile != null && thumbFile.exists()) {
                    AsyncImage(
                        model = thumbFile,
                        contentDescription = project.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Outlined.MovieCreation, contentDescription = null, tint = VyoraColors.SecondaryText)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = project.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${project.resolutionLabel}  •  ${formatTimeMs(project.durationMs)}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Diedit ${formatDateShort(project.updatedAtMs)}",
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "Opsi", tint = VyoraColors.SecondaryText)
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = VyoraColors.ElevatedSurface
                ) {
                    DropdownMenuItem(
                        text = { Text("Ubah Nama") },
                        leadingIcon = { Icon(Icons.Outlined.DriveFileRenameOutline, null) },
                        onClick = { menuExpanded = false; onRename() }
                    )
                    DropdownMenuItem(
                        text = { Text("Duplikat") },
                        leadingIcon = { Icon(Icons.Outlined.ContentCopy, null) },
                        onClick = { menuExpanded = false; onDuplicate() }
                    )
                    DropdownMenuItem(
                        text = { Text("Hapus", color = VyoraColors.Danger) },
                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = VyoraColors.Danger) },
                        onClick = { menuExpanded = false; onDelete() }
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyStateCard(title: String, subtitle: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = VyoraColors.Surface,
        border = BorderStroke(1.dp, VyoraColors.Divider)
    ) {
        Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun CreateProjectDialog(
    onDismiss: () -> Unit,
    onCreate: (String, AspectRatio) -> Unit
) {
    var name by remember { mutableStateOf("VYORA Edit") }
    var ratio by remember { mutableStateOf(AspectRatio.PORTRAIT_9_16) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VyoraColors.Surface,
        title = { Text("Project Baru", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Project") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Aspect Ratio", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AspectRatio.entries.forEach { r ->
                        VyoraChip(
                            label = r.label,
                            selected = ratio == r,
                            onClick = { ratio = r }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name.trim().ifBlank { "Untitled Project" }, ratio) },
                colors = ButtonDefaults.buttonColors(containerColor = VyoraColors.Accent)
            ) {
                Text("Buat", color = VyoraColors.Background)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun RenameProjectDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VyoraColors.Surface,
        title = { Text("Ubah Nama Project") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(text) },
                colors = ButtonDefaults.buttonColors(containerColor = VyoraColors.Accent)
            ) {
                Text("Simpan", color = VyoraColors.Background)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
