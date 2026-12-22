/*
 * Copyright (C) 2022-2025 The FlorisBoard Contributors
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

package org.florisboard.ime.smartbar.quickaction

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.florisboard.ime.keyboard3.ImeActions
import org.florisboard.ime.legacy.KeyCode
import org.florisboard.ime.legacy.KeyData
import org.k3lp.lib.text.K3Descriptor

@Serializable
sealed class QuickAction {
    abstract fun migrateToK3DescriptorOrNull(): InsertK3Descriptor?

    @Serializable
    @SerialName("insert_k3descriptor")
    data class InsertK3Descriptor(val descriptor: K3Descriptor) : QuickAction() {
        override fun migrateToK3DescriptorOrNull(): InsertK3Descriptor {
            return this
        }
    }

    @Deprecated("InsertKey is deprecated, and must exclusively be used in the preference migration logic!")
    @Serializable
    @SerialName("insert_key")
    data class InsertKey(val data: KeyData) : QuickAction() {
        override fun migrateToK3DescriptorOrNull(): InsertK3Descriptor? {
            return when (data.code) {
                KeyCode.UNDO -> InsertK3Descriptor(ImeActions.Undo)
                KeyCode.REDO -> InsertK3Descriptor(ImeActions.Redo)
                KeyCode.SETTINGS -> InsertK3Descriptor(ImeActions.Settings)
                KeyCode.TOGGLE_FLOATING_WINDOW -> InsertK3Descriptor(ImeActions.ToggleFloatingWindow)
                KeyCode.TOGGLE_RESIZE_MODE -> InsertK3Descriptor(ImeActions.ToggleResizeMode)
                KeyCode.IME_UI_MODE_CLIPBOARD -> InsertK3Descriptor(ImeActions.ShowClipboardPanel)
                KeyCode.IME_UI_MODE_MEDIA -> InsertK3Descriptor(ImeActions.ShowMediaPanel)
                KeyCode.TOGGLE_COMPACT_LAYOUT, KeyCode.COMPACT_LAYOUT_TO_RIGHT -> InsertK3Descriptor(ImeActions.ToggleCompactLayout)
                KeyCode.TOGGLE_AUTOCORRECT -> InsertK3Descriptor(ImeActions.ToggleAutocorrect)
                KeyCode.TOGGLE_INCOGNITO_MODE -> InsertK3Descriptor(ImeActions.TogglePersonalizedLearning)
                KeyCode.ARROW_UP -> InsertK3Descriptor(ImeActions.ArrowUp)
                KeyCode.ARROW_DOWN -> InsertK3Descriptor(ImeActions.ArrowDown)
                KeyCode.ARROW_LEFT -> InsertK3Descriptor(ImeActions.ArrowLeft)
                KeyCode.ARROW_RIGHT -> InsertK3Descriptor(ImeActions.ArrowRight)
                KeyCode.CLIPBOARD_CLEAR_PRIMARY_CLIP -> InsertK3Descriptor(ImeActions.ClipboardClearPrimaryClip)
                KeyCode.CLIPBOARD_COPY -> InsertK3Descriptor(ImeActions.ClipboardCopy)
                KeyCode.CLIPBOARD_CUT -> InsertK3Descriptor(ImeActions.ClipboardCut)
                KeyCode.CLIPBOARD_PASTE -> InsertK3Descriptor(ImeActions.ClipboardPaste)
                KeyCode.CLIPBOARD_SELECT_ALL -> InsertK3Descriptor(ImeActions.SelectAll)
                KeyCode.LANGUAGE_SWITCH -> InsertK3Descriptor(ImeActions.SwitchToNextSubtype)
                KeyCode.FORWARD_DELETE -> InsertK3Descriptor(ImeActions.Delete)
                KeyCode.IME_HIDE_UI -> InsertK3Descriptor(ImeActions.HideImeWindow)
                else -> null
            }
        }
    }

    @Deprecated("InsertText is deprecated, and must exclusively be used in the preference migration logic!")
    @Serializable
    @SerialName("insert_text")
    data class InsertText(val data: String) : QuickAction() {
        override fun migrateToK3DescriptorOrNull(): InsertK3Descriptor? {
            return null
        }
    }
}
