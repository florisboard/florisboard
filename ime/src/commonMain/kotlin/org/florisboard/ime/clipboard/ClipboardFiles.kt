/*
 * Copyright (C) 2026 The FlorisBoard Contributors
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

import androidx.room3.ColumnInfo
import androidx.room3.ColumnTypeConverters
import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Entity
import androidx.room3.Insert
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.RoomDatabase
import kotlinx.serialization.Serializable

data class ClipboardFiles(val all: List<ClipboardFileInfo>) {
    companion object {
        const val TABLE_NAME: String = "clipboard_files"
        const val ID_COLUMN: String = "_id"
        const val DISPLAY_NAME_COLUMN: String = "_display_name"
        const val SIZE_COLUMN: String = "_size"
        const val ORIENTATION_COLUMN: String = "orientation"
    }
}

@Serializable
@Entity(tableName = ClipboardFiles.TABLE_NAME)
data class ClipboardFileInfo(
    @PrimaryKey @ColumnInfo(name= ClipboardFiles.ID_COLUMN, index=true) val id: Long,
    @ColumnInfo(name= ClipboardFiles.DISPLAY_NAME_COLUMN) val displayName: String,
    @ColumnInfo(name= ClipboardFiles.SIZE_COLUMN) val size: Long,
    @ColumnInfo(name= ClipboardFiles.ORIENTATION_COLUMN) val orientation: Int,
    val mimeTypes: List<String>,
)

@Dao
interface ClipboardFilesDao {
    @Query("SELECT * FROM ${ClipboardFiles.TABLE_NAME} WHERE ${ClipboardFiles.ID_COLUMN} == (:uid)")
    suspend fun getById(uid: Long) : ClipboardFileInfo

    @Query("SELECT ${ClipboardFiles.ORIENTATION_COLUMN} FROM ${ClipboardFiles.TABLE_NAME} WHERE ${ClipboardFiles.ID_COLUMN} == :uid")
    suspend fun getOrientationById(uid: Long): Int?

    @Query("DELETE FROM ${ClipboardFiles.TABLE_NAME} WHERE ${ClipboardFiles.ID_COLUMN} == (:id)")
    suspend fun delete(id: Long)

    @Insert
    suspend fun insert(vararg clipboardFileInfos: ClipboardFileInfo)

    @Query("SELECT * FROM ${ClipboardFiles.TABLE_NAME}")
    suspend fun getAll(): List<ClipboardFileInfo>
}

@Database(entities = [ClipboardFileInfo::class], version = 2)
@ColumnTypeConverters(ClipboardColumnTypeConverters::class)
abstract class ClipboardFilesDatabase : RoomDatabase() {
    abstract fun clipboardFilesDao() : ClipboardFilesDao

    companion object
}
