/*
 * Copyright (C) 2025-2026 The FlorisBoard Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.florisboard.ime.clipboard

import androidx.room3.AutoMigration
import androidx.room3.ColumnTypeConverters
import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.RenameColumn
import androidx.room3.RoomDatabase
import androidx.room3.Update
import androidx.room3.migration.AutoMigrationSpec
import kotlinx.coroutines.flow.Flow

data class ClipboardHistory(val all: List<ClipboardItem>) {
    private val now = System.currentTimeMillis()

    val pinned = all.filter { it.isPinned }
    val unpinned = all.filter { !it.isPinned }
    val recent = unpinned.filter { (now - it.creationTimestampMs) < RECENT_TIMESPAN_MS }
    val other = unpinned.filter { (now - it.creationTimestampMs) >= RECENT_TIMESPAN_MS }

    companion object {
        private const val RECENT_TIMESPAN_MS = 300_000 // 300 sec = 5 min

        const val NUM_GRID_COLUMNS_AUTO: Int = 0

        const val TABLE_NAME: String = "clipboard_history"
        const val ID_COLUMN: String = "_id"

        val EMPTY = ClipboardHistory(emptyList())
    }
}

@Dao
interface ClipboardHistoryDao {
    @Query("SELECT * FROM ${ClipboardHistory.TABLE_NAME}")
    suspend fun getAll(): List<ClipboardItem>

    @Query("SELECT * FROM ${ClipboardHistory.TABLE_NAME}")
    fun getAllAsFlow(): Flow<List<ClipboardItem>>

    @Insert
    suspend fun insert(item: ClipboardItem): Long

    @Update
    suspend fun update(item: ClipboardItem)

    @Update
    suspend fun update(items: List<ClipboardItem>)

    @Query("DELETE FROM ${ClipboardHistory.TABLE_NAME} WHERE ${ClipboardHistory.ID_COLUMN} = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM ${ClipboardHistory.TABLE_NAME} WHERE ${ClipboardHistory.ID_COLUMN} = :id AND not isPinned ")
    suspend fun deleteIfUnpinned(id: Long)

    @Delete
    suspend fun delete(items: List<ClipboardItem>)

    @Query("DELETE FROM ${ClipboardHistory.TABLE_NAME}")
    suspend fun deleteAll()

    @Query("DELETE FROM ${ClipboardHistory.TABLE_NAME} WHERE type = :type")
    suspend fun deleteAllFromType(type: ClipboardItemType)

    @Query("DELETE FROM ${ClipboardHistory.TABLE_NAME} WHERE NOT isPinned")
    suspend fun deleteAllUnpinned()
}

@Database(
    entities = [ClipboardItem::class],
    version = 4,
    autoMigrations = [
        AutoMigration(from = 2, to = 4),
        AutoMigration(from = 3, to = 4, spec = ClipboardHistoryDatabase.MIGRATE_3_TO_4::class),
    ],
)
@ColumnTypeConverters(ClipboardColumnTypeConverters::class)
abstract class ClipboardHistoryDatabase : RoomDatabase() {
    abstract fun clipboardItemDao(): ClipboardHistoryDao

    @Suppress("ClassName")
    @RenameColumn.Entries(
        RenameColumn(
            tableName = ClipboardHistory.TABLE_NAME,
            fromColumnName = "isSensitive",
            toColumnName = "is_sensitive",
        ),
        RenameColumn(
            tableName = ClipboardHistory.TABLE_NAME,
            fromColumnName = "isRemoteDevice",
            toColumnName = "is_remote_device",
        ),
    )
    class MIGRATE_3_TO_4 : AutoMigrationSpec

    companion object
}
