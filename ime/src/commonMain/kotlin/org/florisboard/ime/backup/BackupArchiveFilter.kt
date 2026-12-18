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

package org.florisboard.ime.backup

import androidx.compose.ui.state.ToggleableState
import kotlinx.serialization.Serializable
import org.florisboard.ime.extension.ExtensionType

@Serializable
data class BackupArchiveFilter(
    val inclPrefs: Boolean = true,
    val inclThemeExtensions: Boolean = true,
    val inclKeyboard3Extensions: Boolean = true,
    val inclClipboardTextItems: Boolean = false,
    val inclClipboardImageItems: Boolean = false,
    val inclClipboardVideoItems: Boolean = false,
) {
    fun inclClipboard(): ToggleableState {
        return when {
            inclClipboardTextItems && inclClipboardImageItems && inclClipboardVideoItems -> {
                ToggleableState.On
            }
            inclClipboardTextItems || inclClipboardImageItems || inclClipboardVideoItems -> {
                ToggleableState.Indeterminate
            }
            else -> {
                ToggleableState.Off
            }
        }
    }

    fun includesAnyExtension(): Boolean {
        return inclThemeExtensions || inclKeyboard3Extensions
    }

    fun includes(type: ExtensionType): Boolean {
        return when (type) {
            ExtensionType.THEME -> inclThemeExtensions
            ExtensionType.KEYBOARD3 -> inclKeyboard3Extensions
        }
    }

    fun atLeastOneSelected(): Boolean {
        return inclPrefs ||
            inclThemeExtensions ||
            inclKeyboard3Extensions ||
            inclClipboardTextItems ||
            inclClipboardImageItems ||
            inclClipboardVideoItems
    }
}
