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

package dev.patrickgold.florisboard.ime.clipboard

import android.content.ClipData
import android.content.ClipDescription
import android.content.ContentValues
import android.content.Context
import android.provider.OpenableColumns
import androidx.core.database.getStringOrNull
import dev.patrickgold.florisboard.ime.clipboard.provider.ClipboardMediaProvider
import org.florisboard.ime.clipboard.ClipboardItem
import org.florisboard.ime.clipboard.ClipboardItem.Companion.FLORIS_CLIP_LABEL
import org.florisboard.ime.clipboard.ClipboardItemType
import org.florisboard.ime.io.toAndroidUri
import org.florisboard.ime.io.toFlorisRef
import org.florisboard.lib.android.AndroidVersion
import org.florisboard.lib.kotlin.tryOrNull
import org.florisboard.lib.android.query

infix fun ClipboardItem.isEqualTo(other: ClipData?): Boolean {
    return other != null && when (type) {
        ClipboardItemType.TEXT -> text == other.getItemAt(0).text
        ClipboardItemType.IMAGE, ClipboardItemType.VIDEO -> mediaRef?.toAndroidUri() == other.getItemAt(0).uri
    }
}

/**
 * Creates a new ClipData which has the same contents as this.
 */
fun ClipboardItem.toClipData(context: Context): ClipData {
    return when (type) {
        ClipboardItemType.TEXT -> {
            ClipData.newPlainText(FLORIS_CLIP_LABEL, text)
        }
        ClipboardItemType.IMAGE, ClipboardItemType.VIDEO -> {
            ClipData.newUri(context.contentResolver, FLORIS_CLIP_LABEL, mediaRef?.toAndroidUri())
        }
    }
}

/**
 * Instructs the content provider to delete this URI. If not an image, is a noop
 */
fun ClipboardItem.close(context: Context) {
    if (type == ClipboardItemType.IMAGE) {
        tryOrNull { context.contentResolver.delete(this.mediaRef!!.toAndroidUri(), null, null) }
    }
}

private val MEDIA_PROJECTION = arrayOf(OpenableColumns.DISPLAY_NAME)

/**
 * Returns a new ClipboardItem based on a ClipData.
 *
 * @param data The ClipData to clone.
 * @param cloneUri Whether to store the image using [ClipboardMediaProvider].
 */
fun ClipboardItem.Companion.fromClipData(context: Context, data: ClipData, cloneUri: Boolean) : ClipboardItem {
    val dataItem = data.getItemAt(0)
    val type = when {
        dataItem?.uri != null && data.description.hasMimeType("image/*") -> ClipboardItemType.IMAGE
        dataItem?.uri != null && data.description.hasMimeType("video/*") -> ClipboardItemType.VIDEO
        else -> ClipboardItemType.TEXT
    }

    val isSensitive = if (AndroidVersion.ATLEAST_API33_T) {
        data.description?.extras?.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE) ?: false
    } else {
        false
    }

    val isRemoteDevice = if (AndroidVersion.ATLEAST_API34_U) {
        data.description?.extras?.getBoolean(ClipDescription.EXTRA_IS_REMOTE_DEVICE) ?: false
    } else {
        false
    }

    val uri = if (type == ClipboardItemType.IMAGE || type == ClipboardItemType.VIDEO) {
        if (dataItem.uri.authority == ClipboardMediaProvider.AUTHORITY || !cloneUri) {
            dataItem.uri
        } else {
            var displayName = when (type) {
                ClipboardItemType.IMAGE -> "Image"
                ClipboardItemType.VIDEO -> "Video"
            }
            tryOrNull {
                context.contentResolver.query(dataItem.uri, MEDIA_PROJECTION)?.use { cursor ->
                    val displayNameColumn = cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME)
                    if (cursor.moveToNext()) {
                        cursor.getStringOrNull(displayNameColumn)?.let { displayName = it }
                    }
                }
            }
            val values = ContentValues(3).apply {
                put(OpenableColumns.DISPLAY_NAME, displayName)
                put(ClipboardMediaProvider.Columns.MediaUri, dataItem.uri.toString())
                put(ClipboardMediaProvider.Columns.MimeTypes, data.description.filterMimeTypes("*/*").joinToString(","))
            }
            context.contentResolver.insert(when (type) {
                ClipboardItemType.IMAGE -> ClipboardMediaProvider.IMAGE_CLIPS_URI
                ClipboardItemType.VIDEO -> ClipboardMediaProvider.VIDEO_CLIPS_URI
            }, values)
        }
    } else { null }

    val text = dataItem.text?.toString()
    val mimeTypes = when (type) {
        ClipboardItemType.TEXT -> TEXT_PLAIN
        ClipboardItemType.IMAGE, ClipboardItemType.VIDEO -> {
            List(data.description.mimeTypeCount) { data.description.getMimeType(it) }
        }
    }

    return ClipboardItem(0, type, text, uri?.toFlorisRef(), System.currentTimeMillis(), false, mimeTypes, isSensitive, isRemoteDevice)
}
