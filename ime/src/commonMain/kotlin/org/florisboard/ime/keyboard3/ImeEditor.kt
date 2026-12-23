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

package org.florisboard.ime.keyboard3

import org.florisboard.ime.clipboard.ClipboardItem
import org.florisboard.ime.editor.EditorAction
import org.florisboard.ime.editor.EditorCapsMode
import org.florisboard.ime.editor.FlorisEditorInfo
import org.k3lp.runtime.K3Content
import org.k3lp.runtime.K3Editor
import org.k3lp.runtime.K3SurroundingText
import org.k3lp.runtime.K3TextRange

interface ImeEditor : K3Editor {
    val info: FlorisEditorInfo

    val supportsRichInput: Boolean
        get() = info.type.supportsRichInput

    fun getSurroundingText(charsBefore: Int, charsAfter: Int): K3SurroundingText

    fun getEffectiveCapsMode(content: K3Content): EditorCapsMode

    fun performClipboardCopy(): Boolean

    fun performClipboardCut(): Boolean

    fun performClipboardPaste(): Boolean

    fun performClipboardPasteMedia(item: ClipboardItem): Boolean

    fun performSelectAll(): Boolean

    fun performTextShare(): Boolean

    fun performUndo(): Boolean

    fun performRedo(): Boolean

    fun performEditorAction(action: EditorAction)

    fun sendKeyEvent(key: Key): Boolean

    enum class Key {
        BACKSPACE,
        FORWARD_DELETE,
        ENTER,
        DPAD_DOWN,
        DPAD_LEFT,
        DPAD_RIGHT,
        DPAD_UP,
    }

    /**
     * Dummy implementation of ImeEditor representing a disconnected state.
     */
    object Disconnected : ImeEditor {
        override val info: FlorisEditorInfo
            get() = FlorisEditorInfo.Unspecified

        override fun getSurroundingText(
            charsBefore: Int,
            charsAfter: Int
        ): K3SurroundingText = K3SurroundingText.Empty

        override fun getEffectiveCapsMode(content: K3Content): EditorCapsMode = EditorCapsMode.NONE

        override fun performClipboardCopy(): Boolean = false

        override fun performClipboardCut(): Boolean = false

        override fun performClipboardPaste(): Boolean = false

        override fun performClipboardPasteMedia(item: ClipboardItem): Boolean = false

        override fun performSelectAll(): Boolean = false

        override fun performTextShare(): Boolean = false

        override fun performUndo(): Boolean = false

        override fun performRedo(): Boolean = false

        override fun performEditorAction(action: EditorAction) { }

        override fun sendKeyEvent(key: Key): Boolean = false

        override fun replaceSelection(text: String, newComposition: K3TextRange?) { }

        override fun replaceText(
            range: IntRange,
            text: String,
            newSelection: K3TextRange,
            newComposition: K3TextRange?
        ) { }

        override fun setComposition(newComposition: K3TextRange?) { }
    }
}
