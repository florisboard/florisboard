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
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.Serializable
import org.florisboard.ime.io.FlorisRef

/**
 * Represents an item on the clipboard.
 *
 * If type == ClipboardItemType.IMAGE there must be a uri set
 * if type == ClipboardItemType.TEXT there must be a text set
 */
@Serializable
@Entity(tableName = ClipboardHistory.TABLE_NAME)
data class ClipboardItem(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = ClipboardHistory.ID_COLUMN, index = true)
    var id: Long = 0,
    val type: ClipboardItemType,
    val text: String?,
    @ColumnInfo(name = "uri")
    val mediaRef: FlorisRef?,
    val creationTimestampMs: Long,
    val isPinned: Boolean,
    val mimeTypes: List<String>,
    @EncodeDefault
    @ColumnInfo(name = "is_sensitive", defaultValue = "0")
    val isSensitive: Boolean = false,
    @EncodeDefault
    @ColumnInfo(name= "is_remote_device", defaultValue = "0")
    val isRemoteDevice: Boolean = false,
) {
    fun displayText(showSensitive: Boolean): String {
        val hideSensitive = !showSensitive
        return if (isSensitive && hideSensitive) {
            "************"
        } else {
            stringRepresentation()
        }
    }

    fun stringRepresentation(): String {
        return when {
            text != null -> if (text.length > CLIPBAORD_TEXT_MAX_DISPLAY_LENGTH) {
                text.take(CLIPBAORD_TEXT_MAX_DISPLAY_LENGTH) + Typography.ellipsis
            } else {
                text
            }
            mediaRef != null -> "(Image) $mediaRef"
            else -> "#ERROR"
        }
    }

    companion object {
        /**
         * So that every item doesn't have to allocate its own array.
         */
        val TEXT_PLAIN = listOf("text/plain")
        private const val CLIPBAORD_TEXT_MAX_DISPLAY_LENGTH = 5000

        const val FLORIS_CLIP_LABEL = "florisboard/clipboard_item"

        fun text(text: String): ClipboardItem {
            return ClipboardItem(
                type = ClipboardItemType.TEXT,
                text = text,
                mediaRef = null,
                creationTimestampMs = System.currentTimeMillis(),
                isPinned = false,
                mimeTypes = TEXT_PLAIN,
            )
        }
    }
}
