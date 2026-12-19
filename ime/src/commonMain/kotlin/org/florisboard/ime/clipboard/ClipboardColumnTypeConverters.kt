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

import androidx.room3.ColumnTypeConverter
import org.florisboard.ime.io.FlorisRef

internal class ClipboardColumnTypeConverters {
    @ColumnTypeConverter
    fun florisRefFromString(value: String?): FlorisRef? {
        return value?.let { FlorisRef.from(it) }
    }

    @ColumnTypeConverter
    fun stringFromFlorisRef(value: FlorisRef?): String {
        return value.toString()
    }

    @ColumnTypeConverter
    fun itemTypeToInt(value: ClipboardItemType?): Int? {
        return value?.value
    }

    @ColumnTypeConverter
    fun intToItemType(value: Int?): ClipboardItemType? {
        return value?.let { ClipboardItemType.fromInt(it) }
    }

    /**
     * Only works because the string array is a mimetype.
     * DOES NOT USE A GENERALIZED FORMAT.
     */
    @ColumnTypeConverter
    fun mimeTypesToString(mimeTypes: List<String>): String {
        return mimeTypes.joinToString(",")
    }

    @ColumnTypeConverter
    fun stringToMimeTypes(value: String): List<String> {
        return value.split(",")
    }
}
