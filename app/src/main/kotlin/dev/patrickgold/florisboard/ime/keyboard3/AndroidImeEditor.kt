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

package dev.patrickgold.florisboard.ime.keyboard3

import android.content.ClipDescription
import android.content.ContentUris
import android.content.Intent
import android.os.SystemClock
import android.text.TextUtils
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import dev.patrickgold.florisboard.FlorisApplication
import dev.patrickgold.florisboard.ime.clipboard.provider.ClipboardFileStorage
import org.florisboard.ime.clipboard.ClipboardItem
import org.florisboard.ime.devtools.flogDebug
import org.florisboard.ime.editor.EditorAction
import org.florisboard.ime.editor.EditorCapsMode
import org.florisboard.ime.editor.FlorisEditorInfo
import org.florisboard.ime.editor.fromAndroidCapsMode
import org.florisboard.ime.editor.toAndroidCapsMode
import org.florisboard.ime.io.toAndroidUri
import org.florisboard.ime.keyboard3.ImeEditor
import org.florisboard.ime.keyboard3.ImeEditor.Key
import org.florisboard.lib.android.AndroidVersion
import org.k3lp.runtime.K3Content
import org.k3lp.runtime.K3SurroundingText
import org.k3lp.runtime.K3TextRange
import java.lang.ref.WeakReference
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract

open class AndroidImeEditor(
    val ic: WeakReference<InputConnection>,
    override val info: FlorisEditorInfo,
) : ImeEditor {
    override val supportsRichInput: Boolean
        get() = info.type.supportsRichInput

    override fun getSurroundingText(charsBefore: Int, charsAfter: Int): K3SurroundingText {
        val ic = ic.get() ?: return K3SurroundingText.Empty
        // TODO maybe use eet for getSurroundingText??
//        val eet = ic.getExtractedText(
//            ExtractedTextRequest().apply {
//                token = -1
//                flags = 0
//                hintMaxLines = 10
//                hintMaxChars = 10000
//            },
//            0,
//        )
//        eet.
        val textBeforeCursor = ic.getTextBeforeCursor(charsBefore, 0) ?: return K3SurroundingText.Empty
        val textAfterCursor = ic.getTextAfterCursor(charsAfter, 0) ?: return K3SurroundingText.Empty
        val textSelected = ic.getSelectedText(0) ?: ""
        //val surroundingText = TextUtils.concat(textBeforeCursor, textSelected, textAfterCursor)
        return K3SurroundingText(
            textBefore = textBeforeCursor.toString(),
            textSelected = textSelected.toString(),
            textAfter = textAfterCursor.toString(),
        )
    }

    override fun getEffectiveCapsMode(content: K3Content): EditorCapsMode {
        val textBefore = content.surroundingText.textBefore
        return EditorCapsMode.fromAndroidCapsMode(
            TextUtils.getCapsMode(textBefore, textBefore.length, info.type.capsMode.toAndroidCapsMode())
        )
    }

    override fun replaceSelection(text: String, newComposition: K3TextRange?) {
        val ic = ic.get() ?: return
        ic.batchEdit {
            ic.finishComposingText()
            ic.commitText(text, 1)
            if (newComposition != null) {
                ic.setCompositionAssumingNoneSet(newComposition)
            }
        }
    }

    override fun replaceText(
        range: IntRange,
        text: String,
        newSelection: K3TextRange,
        newComposition: K3TextRange?,
    ) {
        val ic = ic.get() ?: return
        val isNewCursorBeforeText = newSelection.isCollapsed() && newSelection.start <= range.first
        val isNewCursorAfterText = newSelection.isCollapsed() && newSelection.end >= range.first + text.length
        val isNewCursorWithinText = !isNewCursorBeforeText && !isNewCursorAfterText
        val newCursorPosition = when {
            isNewCursorAfterText -> newSelection.end - (range.first + text.length) + 1
            isNewCursorBeforeText -> newSelection.start - range.first
            else -> 1 // isNewCursorWithinText
        }
        flogDebug { "isNewCursor beforeText=$isNewCursorBeforeText afterText=$isNewCursorAfterText withinText=$isNewCursorWithinText, newCursorPosition = $newCursorPosition, newSelection = $newSelection" }
        ic.batchEdit {
            if (AndroidVersion.ATLEAST_API34_U) {
                ic.replaceText(range.first, range.last + 1, text, newCursorPosition, null)
            } else {
                ic.finishComposingText()
                ic.setSelection(range.first, range.last + 1)
                ic.commitText(text, newCursorPosition)
            }
            if (isNewCursorWithinText) {
                ic.setSelection(newSelection.start, newSelection.end)
            }
            if (newComposition != null) {
                ic.setCompositionAssumingNoneSet(newComposition)
            }
        }
    }

    override fun performClipboardCopy(): Boolean {
        val ic = ic.get() ?: return false
        return ic.performContextMenuAction(android.R.id.copy)
    }

    override fun performClipboardCut(): Boolean {
        val ic = ic.get() ?: return false
        return ic.performContextMenuAction(android.R.id.cut)
    }

    override fun performClipboardPaste(): Boolean {
        val ic = ic.get() ?: return false
        return ic.performContextMenuAction(android.R.id.paste)
    }

    override fun performClipboardPasteMedia(item: ClipboardItem): Boolean {
        val ic = ic.get() ?: return false
        val androidEditorInfo = info.platformInfo as? EditorInfo ?: return false
        val uri = item.mediaRef?.toAndroidUri() ?: return false
        val mimeTypes = item.mimeTypes
        val id = ContentUris.parseId(uri)
        val appContext = FlorisApplication.getHack() // TODO this is a hack
        val file = ClipboardFileStorage.getFileForId(appContext, id)
        if (!file.exists()) return false
        val inputContentInfo = InputContentInfoCompat(
            uri,
            ClipDescription("clipboard media file", mimeTypes.toTypedArray()),
            null,
        )
        ic.finishComposingText()
        val flags = InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION
        return InputConnectionCompat.commitContent(ic, androidEditorInfo, inputContentInfo, flags, null)
    }

    override fun performSelectAll(): Boolean {
        val ic = ic.get() ?: return false
        ic.finishComposingText()
        return if (supportsRichInput) {
            ic.performContextMenuAction(android.R.id.selectAll)
        } else {
            sendDownUpKeyEvent(KeyEvent.KEYCODE_A, meta(ctrl = true))
        }
    }

    override fun performTextShare(): Boolean {
        val selectedText = getSurroundingText(0, 0).textSelected

        if (selectedText.isEmpty()) return false

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, selectedText)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val chooser = Intent.createChooser(intent, null).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return try {
            val appContext = FlorisApplication.getHack()  // TODO this is a hack
            appContext.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    override fun performUndo(): Boolean {
        return sendDownUpKeyEvent(KeyEvent.KEYCODE_Z, meta(ctrl = true))
    }

    override fun performRedo(): Boolean {
        return sendDownUpKeyEvent(KeyEvent.KEYCODE_Z, meta(ctrl = true, shift = true))
    }

    override fun performEditorAction(action: EditorAction) {
        val ic = ic.get() ?: return
        ic.performEditorAction(action.id)
    }

    override fun sendKeyEvent(key: Key): Boolean {
        return when (key) {
            Key.BACKSPACE -> sendDownUpKeyEvent(KeyEvent.KEYCODE_DEL)
            Key.FORWARD_DELETE -> sendDownUpKeyEvent(KeyEvent.KEYCODE_FORWARD_DEL)
            Key.ENTER -> sendDownUpKeyEvent(KeyEvent.KEYCODE_ENTER)
            Key.DPAD_DOWN -> sendDownUpKeyEvent(KeyEvent.KEYCODE_DPAD_DOWN)
            Key.DPAD_LEFT -> sendDownUpKeyEvent(KeyEvent.KEYCODE_DPAD_LEFT)
            Key.DPAD_RIGHT -> sendDownUpKeyEvent(KeyEvent.KEYCODE_DPAD_RIGHT)
            Key.DPAD_UP -> sendDownUpKeyEvent(KeyEvent.KEYCODE_DPAD_UP)
        }
    }

    private fun meta(
        ctrl: Boolean = false,
        alt: Boolean = false,
        shift: Boolean = false,
    ): Int {
        var metaState = 0
        if (ctrl) {
            metaState = KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
        }
        if (alt) {
            metaState = metaState or KeyEvent.META_ALT_ON or KeyEvent.META_ALT_LEFT_ON
        }
        if (shift) {
            metaState = metaState or KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
        }
        return metaState
    }

    private fun InputConnection.sendDownKeyEvent(keyCode: Int, metaState: Int, downTime: Long) {
        sendKeyEvent(
            KeyEvent(
                downTime, downTime,
                KeyEvent.ACTION_DOWN, keyCode, 0, metaState, KeyCharacterMap.VIRTUAL_KEYBOARD, 0,
                KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
            )
        )
    }

    private fun InputConnection.sendUpKeyEvent(keyCode: Int, metaState: Int, downTime: Long, upTime: Long) {
        sendKeyEvent(
            KeyEvent(
                downTime, upTime,
                KeyEvent.ACTION_UP, keyCode, 0, metaState, KeyCharacterMap.VIRTUAL_KEYBOARD, 0,
                KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
            )
        )
    }

    fun sendDownUpKeyEvent(keyCode: Int, metaState: Int = 0): Boolean {
        val ic = ic.get() ?: return false
        val downTime = SystemClock.uptimeMillis()
        ic.sendDownKeyEvent(keyCode, metaState, downTime)
        val upTime = SystemClock.uptimeMillis()
        ic.sendUpKeyEvent(keyCode, metaState, downTime, upTime)
        return true
    }

    override fun setComposition(newComposition: K3TextRange?) {
        val ic = ic.get() ?: return
        if (newComposition == null || newComposition.isCollapsed()) {
            ic.finishComposingText()
        } else {
            ic.setComposingRegion(newComposition.start, newComposition.end)
        }
    }

    private fun InputConnection.setCompositionAssumingNoneSet(newComposition: K3TextRange) {
        if (newComposition.isCollapsed()) return
        setComposingRegion(newComposition.start, newComposition.end)
    }

    private inline fun InputConnection.batchEdit(block: () -> Unit) {
        contract {
            callsInPlace(block, InvocationKind.EXACTLY_ONCE)
        }
        beginBatchEdit()
        try {
            block()
        } finally {
            endBatchEdit()
        }
    }

    companion object {
        /**
         * The input connection update cursor flags.
         *
         * MUST NOT contain filter flags, as these behave strangely with some editors!!
         */
        const val CURSOR_UPDATES = InputConnection.CURSOR_UPDATE_MONITOR or InputConnection.CURSOR_UPDATE_IMMEDIATE

        val Disconnected = AndroidImeEditor(
            ic = WeakReference(null),
            info = FlorisEditorInfo.Unspecified,
        )
    }
}
