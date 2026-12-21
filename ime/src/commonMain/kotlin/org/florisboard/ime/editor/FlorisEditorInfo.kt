/*
 * Copyright (C) 2022-2026 The FlorisBoard Contributors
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

package org.florisboard.ime.editor

import org.k3lp.runtime.K3SurroundingText
import org.k3lp.runtime.K3TextRange

data class FlorisEditorInfo(
    val type: EditorType,
    val enterAction: EditorAction?,
    val fullscreenAction: EditorAction?,
    val packageName: String?,
    val initialCapsMode: EditorCapsMode,
    val initialSelection: K3TextRange,
    val initialSurroundingText: K3SurroundingText,
    val contentMimeTypes: List<String>,
//    val forceAscii: Boolean = false,
//    val noExtractUi: Boolean = false,
//    val navigateNext: Boolean = false,
//    val navigatePrevious: Boolean = false,
//    val noFullscreen: Boolean = false,
    val noPersonalizedLearning: Boolean,
    val platformInfo: Any? = null,
) {
    companion object {
        val Unspecified: FlorisEditorInfo = FlorisEditorInfo(
            type = EditorType.Unspecified,
            enterAction = null,
            fullscreenAction = null,
            packageName = null,
            initialCapsMode = EditorCapsMode.NONE,
            initialSelection = K3TextRange.Zero,
            initialSurroundingText = K3SurroundingText.Empty,
            contentMimeTypes = emptyList(),
            noPersonalizedLearning = false,
            platformInfo = null,
        )
    }
}
