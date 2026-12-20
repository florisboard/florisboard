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

import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.StateFlow

/**
 * Provides the [ClipboardController] instance this composition tree is associated with.
 */
val LocalClipboardController = staticCompositionLocalOf<ClipboardController> {
    error("No clipboard controller is associated with this composition tree.")
}

interface ClipboardController {
    val activePrimaryClip: StateFlow<ClipboardItem?>

    val activeHistory: StateFlow<ClipboardHistory>

    fun setPrimaryClip(item: ClipboardItem)

    fun clearPrimaryClip()

    fun insertClip(item: ClipboardItem)

    fun insertClips(items: List<ClipboardItem>)

    fun deleteClip(item: ClipboardItem)

    fun deleteClips(items: List<ClipboardItem>)

    fun deleteAllUnpinnedClips()

    fun deleteAllClips()

    fun pinClip(item: ClipboardItem)

    fun unpinClip(item: ClipboardItem)
}
