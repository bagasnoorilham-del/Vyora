package com.vyora.editor.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val aspectRatio: String,
    val resolutionLabel: String,
    val durationMs: Long,
    val thumbnailPath: String?,
    val isDraft: Boolean,
    val isRecoverySnapshot: Boolean = false,
    val projectJson: String,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Entity(tableName = "presets")
data class PresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val isFavorite: Boolean,
    val isCustom: Boolean,
    val lastUsedAtMs: Long,
    val presetJson: String
)

@Entity(tableName = "custom_filters")
data class CustomFilterEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val filterJson: String,
    val createdAtMs: Long
)

@Entity(tableName = "export_history")
data class ExportHistoryEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val projectName: String,
    val outputPath: String,
    val contentUri: String?,
    val resolutionLabel: String,
    val fps: Int,
    val bitrateMbps: Int,
    val fileSizeBytes: Long,
    val exportedAtMs: Long
)

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects WHERE isRecoverySnapshot = 0 ORDER BY updatedAtMs DESC")
    fun observeAllProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE isDraft = 1 AND isRecoverySnapshot = 0 ORDER BY updatedAtMs DESC")
    fun observeDraftProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getProjectById(id: String): ProjectEntity?

    @Query("SELECT * FROM projects WHERE isRecoverySnapshot = 1 ORDER BY updatedAtMs DESC LIMIT 1")
    suspend fun getLatestRecoverySnapshot(): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(entity: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProjectById(id: String)

    @Query("DELETE FROM projects WHERE isRecoverySnapshot = 1")
    suspend fun clearRecoverySnapshots()
}

@Dao
interface PresetDao {
    @Query("SELECT * FROM presets ORDER BY isFavorite DESC, lastUsedAtMs DESC, name ASC")
    fun observeAllPresets(): Flow<List<PresetEntity>>

    @Query("SELECT * FROM presets WHERE id = :id LIMIT 1")
    suspend fun getPresetById(id: String): PresetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreset(entity: PresetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPresets(entities: List<PresetEntity>)

    @Query("DELETE FROM presets WHERE id = :id")
    suspend fun deletePreset(id: String)

    @Query("SELECT COUNT(*) FROM presets")
    suspend fun countPresets(): Int
}

@Dao
interface CustomFilterDao {
    @Query("SELECT * FROM custom_filters ORDER BY createdAtMs DESC")
    fun observeCustomFilters(): Flow<List<CustomFilterEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFilter(entity: CustomFilterEntity)

    @Query("DELETE FROM custom_filters WHERE id = :id")
    suspend fun deleteFilter(id: String)
}

@Dao
interface ExportHistoryDao {
    @Query("SELECT * FROM export_history ORDER BY exportedAtMs DESC")
    fun observeExportHistory(): Flow<List<ExportHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(entity: ExportHistoryEntity)

    @Query("DELETE FROM export_history WHERE id = :id")
    suspend fun deleteRecord(id: String)
}

@Database(
    entities = [
        ProjectEntity::class,
        PresetEntity::class,
        CustomFilterEntity::class,
        ExportHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class VyoraDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun presetDao(): PresetDao
    abstract fun customFilterDao(): CustomFilterDao
    abstract fun exportHistoryDao(): ExportHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: VyoraDatabase? = null

        fun getInstance(context: Context): VyoraDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    VyoraDatabase::class.java,
                    "vyora_editor.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
