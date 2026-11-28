package com.example.data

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

@Entity(tableName = "workspace_files")
data class WorkspaceFileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val path: String,
    val extension: String,
    val categoryName: String,
    val sizeBytes: Long,
    val modifiedAt: Long,
    val folder: String,
    val projectId: String?,
    val isFavorite: Boolean,
    val isEditable: Boolean
)

@Entity(tableName = "workspace_tabs")
data class WorkspaceTabEntity(
    @PrimaryKey val tabId: String,
    val fileId: String,
    val title: String,
    val extension: String,
    val categoryName: String,
    val editorTabId: String,
    val filePath: String,
    val isPinned: Boolean,
    val isDirty: Boolean,
    val zoomPercent: Int,
    val lastSavedAt: Long,
    val orderIndex: Int
)

@Entity(tableName = "studio_projects")
data class StudioProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val templateType: String,
    val folderName: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "recent_tools")
data class RecentToolEntity(
    @PrimaryKey val toolId: String,
    val usedAt: Long
)

@Entity(tableName = "activity_log")
data class ActivityLogEntity(
    @PrimaryKey val id: String,
    val title: String,
    val detail: String,
    val timestamp: Long
)

@Dao
interface StudioDao {
    @Query("SELECT * FROM workspace_files ORDER BY modifiedAt DESC")
    fun observeFiles(): Flow<List<WorkspaceFileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFile(file: WorkspaceFileEntity)

    @Query("DELETE FROM workspace_files WHERE id = :id")
    suspend fun deleteFileById(id: String)

    @Query("UPDATE workspace_files SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFileFavorite(id: String, favorite: Boolean)

    @Query("SELECT * FROM workspace_tabs ORDER BY isPinned DESC, orderIndex ASC")
    fun observeTabs(): Flow<List<WorkspaceTabEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTab(tab: WorkspaceTabEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTabs(tabs: List<WorkspaceTabEntity>)

    @Query("DELETE FROM workspace_tabs WHERE tabId = :tabId")
    suspend fun deleteTab(tabId: String)

    @Query("DELETE FROM workspace_tabs WHERE tabId != :keepTabId AND isPinned = 0")
    suspend fun closeOtherTabs(keepTabId: String)

    @Query("SELECT * FROM studio_projects ORDER BY updatedAt DESC")
    fun observeProjects(): Flow<List<StudioProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: StudioProjectEntity)

    @Query("DELETE FROM studio_projects WHERE id = :projectId")
    suspend fun deleteProject(projectId: String)

    @Query("SELECT * FROM recent_tools ORDER BY usedAt DESC LIMIT 8")
    fun observeRecentTools(): Flow<List<RecentToolEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun recordToolUse(tool: RecentToolEntity)

    @Query("SELECT * FROM activity_log ORDER BY timestamp DESC LIMIT 25")
    fun observeActivity(): Flow<List<ActivityLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(entry: ActivityLogEntity)
}

@Database(
    entities = [
        WorkspaceFileEntity::class,
        WorkspaceTabEntity::class,
        StudioProjectEntity::class,
        RecentToolEntity::class,
        ActivityLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class StudioDatabase : RoomDatabase() {
    abstract fun studioDao(): StudioDao

    companion object {
        @Volatile
        private var INSTANCE: StudioDatabase? = null

        fun getInstance(context: Context): StudioDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StudioDatabase::class.java,
                    "nexus_studio_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
