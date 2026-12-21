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

import androidx.core.view.inputmethod.EditorInfoCompat
import org.k3lp.runtime.K3SurroundingText
import org.k3lp.runtime.K3TextRange
import android.view.inputmethod.EditorInfo
import androidx.emoji2.text.EmojiCompat

fun EditorInfo.toFlorisEditorInfo(): FlorisEditorInfo {
    val action = inferAction()
    return FlorisEditorInfo(
        type = EditorType.fromAndroidInputType(inputType),
        enterAction = action.takeIf { imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION == 0 },
        fullscreenAction = action.takeIf { imeOptions and EditorInfo.IME_FLAG_NO_ACCESSORY_ACTION == 0 },
        packageName = packageName,
        initialCapsMode = EditorCapsMode.fromAndroidCapsMode(initialCapsMode),
        initialSelection = inferInitialSelection(),
        initialSurroundingText = inferInitialSurroundingText(),
        contentMimeTypes = EditorInfoCompat.getContentMimeTypes(this).asList(),
        noPersonalizedLearning = imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING != 0,
        platformInfo = this,
    )
}

private fun EditorInfo.inferAction(): EditorAction? {
    val actionId = if (actionId != 0) actionId else (imeOptions and EditorInfo.IME_MASK_ACTION)
    val actionLabel = actionLabel
    return when (actionId) {
        EditorInfo.IME_ACTION_NONE -> null
        EditorInfo.IME_ACTION_UNSPECIFIED -> EditorAction.Unspecified(actionId, actionLabel)
        EditorInfo.IME_ACTION_DONE -> EditorAction.Done(actionId, actionLabel)
        EditorInfo.IME_ACTION_GO -> EditorAction.Go(actionId, actionLabel)
        EditorInfo.IME_ACTION_SEARCH -> EditorAction.Search(actionId, actionLabel)
        EditorInfo.IME_ACTION_SEND -> EditorAction.Send(actionId, actionLabel)
        EditorInfo.IME_ACTION_PREVIOUS -> EditorAction.Previous(actionId, actionLabel)
        EditorInfo.IME_ACTION_NEXT -> EditorAction.Next(actionId, actionLabel)
        else -> EditorAction.Custom(actionId, actionLabel)
    }
}

private fun EditorInfo.inferInitialSelection(): K3TextRange {
    return if (initialSelStart >= 0 && initialSelEnd >= 0) {
        K3TextRange(initialSelStart, initialSelEnd)
    } else {
        K3TextRange.Zero
    }
}

private fun EditorInfo.inferInitialSurroundingText(): K3SurroundingText {
    return K3SurroundingText(
        textBefore = EditorInfoCompat.getInitialTextBeforeCursor(this, 20, 0)?.toString() ?: "",
        textSelected = EditorInfoCompat.getInitialSelectedText(this, 0)?.toString() ?: "",
        textAfter = EditorInfoCompat.getInitialTextAfterCursor(this, 20, 0)?.toString() ?: "",
    )
}

val FlorisEditorInfo.emojiCompatMetadataVersion: Int
    get() = (platformInfo as? EditorInfo)
        ?.extras?.getInt(EmojiCompat.EDITOR_INFO_METAVERSION_KEY, 0)
        ?: 0

val FlorisEditorInfo.emojiCompatReplaceAll: Boolean
    get() = (platformInfo as? EditorInfo)
        ?.extras?.getBoolean(EmojiCompat.EDITOR_INFO_REPLACE_ALL_KEY, false)
        ?: false
