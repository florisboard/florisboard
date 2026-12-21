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

import android.text.InputType

fun EditorCapsMode.Companion.fromAndroidCapsMode(inputType: Int): EditorCapsMode {
    return when {
        inputType and InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS != 0 -> EditorCapsMode.ALL
        inputType and InputType.TYPE_TEXT_FLAG_CAP_WORDS != 0 -> EditorCapsMode.WORDS
        inputType and InputType.TYPE_TEXT_FLAG_CAP_SENTENCES != 0 -> EditorCapsMode.SENTENCES
        else -> EditorCapsMode.NONE
    }
}

fun EditorCapsMode.toAndroidCapsMode(): Int {
    return when (this) {
        EditorCapsMode.ALL -> InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
        EditorCapsMode.WORDS -> InputType.TYPE_TEXT_FLAG_CAP_WORDS
        EditorCapsMode.SENTENCES -> InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        else -> 0
    }
}
