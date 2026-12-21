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

package org.florisboard.ime.editor

sealed interface EditorType {
    val supportsRichInput: Boolean
        get() = false

    val isEmailAddress: Boolean
        get() = false

    val isPassword: Boolean
        get() = false

    val isUri: Boolean
        get() = false

    val isWeb: Boolean
        get() = false

    val isMultiline: Boolean
        get() = false

    val shouldAutoCorrect: Boolean
        get() = false

    val capsMode: EditorCapsMode
        get() = EditorCapsMode.NONE

    data object Unspecified : EditorType

    data class Text(
        override val isEmailAddress: Boolean,
        override val isPassword: Boolean,
        override val isUri: Boolean,
        override val isWeb: Boolean,
        override val isMultiline: Boolean,
        override val shouldAutoCorrect: Boolean,
        override val capsMode: EditorCapsMode,
    ) : EditorType {
        override val supportsRichInput: Boolean
            get() = true
    }

    data class Number(
        override val isPassword: Boolean,
        val supportsSignedInput: Boolean,
        val supportsDecimalInput: Boolean,
    ) : EditorType {
        override val supportsRichInput: Boolean
            get() = true
    }

    data object Phone : EditorType {
        override val supportsRichInput: Boolean
            get() = true
    }

    data class DateTime(
        val supportsDateInput: Boolean,
        val supportsTimeInput: Boolean,
    ) : EditorType {
        override val supportsRichInput: Boolean
            get() = true
    }

    companion object
}
