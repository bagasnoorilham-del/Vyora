package com.vyora.editor.engine.project

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.vyora.editor.data.db.ProjectDao
import com.vyora.editor.data.db.ProjectEntity
import com.vyora.editor.data.model.AspectRatio
import com.vyora.editor.data.model.VyoraProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class ProjectSummary(
    val id: String,
    val name: String,
    val aspectRatio: AspectRatio,
    val resolutionLabel: String,
    val durationMs: Long,
    val thumbnailPath: String?,
    val isDraft: Boolean,
    val updatedAtMs: Long
)

class ProjectManager(
    private val context: Context,
    private val projectDao: ProjectDao
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun observeProjects(): Flow<List<ProjectSummary>> =
        projectDao.observeAllProjects().map { list -> list.map { it.toSummary() } }

    fun observeDrafts(): Flow<List<ProjectSummary>> =
        projectDao.observeDraftProjects().map { list -> list.map { it.toSummary() } }

    suspend fun createNewProject(
        name: String = "Project ${System.currentTimeMillis() % 1000}",
        aspectRatio: AspectRatio = AspectRatio.PORTRAIT_9_16
    ): VyoraProject = withContext(Dispatchers.IO) {
        val project = VyoraProject(
            id = UUID.randomUUID().toString(),
            name = name,
            aspectRatio = aspectRatio,
            isDraft = true
        )
        saveProject(project)
        project
    }

    suspend fun saveProject(project: VyoraProject, isRecoverySnapshot: Boolean = false) =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val updated = project.copy(updatedAtMs = now)
            val entity = ProjectEntity(
                id = if (isRecoverySnapshot) "recovery_${updated.id}" else updated.id,
                name = updated.name,
                aspectRatio = updated.aspectRatio.name,
                resolutionLabel = updated.resolutionLabel,
                durationMs = updated.totalDurationMs,
                thumbnailPath = updated.thumbnailPath,
                isDraft = updated.isDraft,
                isRecoverySnapshot = isRecoverySnapshot,
                projectJson = json.encodeToString(updated),
                createdAtMs = updated.createdAtMs,
                updatedAtMs = now
            )
            projectDao.upsertProject(entity)
        }

    suspend fun loadProject(id: String): VyoraProject? = withContext(Dispatchers.IO) {
        val entity = projectDao.getProjectById(id) ?: return@withContext null
        runCatching { json.decodeFromString<VyoraProject>(entity.projectJson) }.getOrNull()
    }

    suspend fun renameProject(id: String, newName: String) = withContext(Dispatchers.IO) {
        val existing = loadProject(id) ?: return@withContext
        saveProject(existing.copy(name = newName.trim().ifEmpty { existing.name }))
    }

    suspend fun duplicateProject(id: String): VyoraProject? = withContext(Dispatchers.IO) {
        val existing = loadProject(id) ?: return@withContext null
        val copy = existing.copy(
            id = UUID.randomUUID().toString(),
            name = "${existing.name} Copy",
            createdAtMs = System.currentTimeMillis(),
            updatedAtMs = System.currentTimeMillis()
        )
        saveProject(copy)
        copy
    }

    suspend fun deleteProject(id: String) = withContext(Dispatchers.IO) {
        projectDao.deleteProjectById(id)
    }

    suspend fun checkRecoverySnapshot(): VyoraProject? = withContext(Dispatchers.IO) {
        val entity = projectDao.getLatestRecoverySnapshot() ?: return@withContext null
        runCatching { json.decodeFromString<VyoraProject>(entity.projectJson) }.getOrNull()
    }

    suspend fun clearRecoverySnapshots() = withContext(Dispatchers.IO) {
        projectDao.clearRecoverySnapshots()
    }

    suspend fun generateThumbnail(projectId: String, mediaUri: String): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val retriever = MediaMetadataRetriever()
                retriever.setDataSource(context, Uri.parse(mediaUri))
                val bitmap = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                retriever.release()
                if (bitmap != null) {
                    val thumbDir = File(context.filesDir, "thumbnails").apply { mkdirs() }
                    val file = File(thumbDir, "$projectId.jpg")
                    FileOutputStream(file).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
                    }
                    bitmap.recycle()
                    file.absolutePath
                } else {
                    null
                }
            }.getOrNull()
        }

    private fun ProjectEntity.toSummary(): ProjectSummary = ProjectSummary(
        id = id,
        name = name,
        aspectRatio = runCatching { AspectRatio.valueOf(aspectRatio) }.getOrDefault(AspectRatio.PORTRAIT_9_16),
        resolutionLabel = resolutionLabel,
        durationMs = durationMs,
        thumbnailPath = thumbnailPath,
        isDraft = isDraft,
        updatedAtMs = updatedAtMs
    )
}
