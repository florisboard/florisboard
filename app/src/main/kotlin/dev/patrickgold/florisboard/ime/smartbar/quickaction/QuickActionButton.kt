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

package dev.patrickgold.florisboard.ime.smartbar.quickaction

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dev.patrickgold.compose.tooltip.PlainTooltip
import dev.patrickgold.florisboard.R
import dev.patrickgold.florisboard.ime.keyboard3.ImeState
import dev.patrickgold.florisboard.ime.keyboard3.LocalImeController
import dev.patrickgold.florisboard.ime.keyboard3.ui.Display3
import dev.patrickgold.florisboard.ime.keyboard3.ui.ImeKeyButton
import dev.patrickgold.florisboard.ime.keyboard3.ui.rememberDerivedEnabledState
import dev.patrickgold.florisboard.ime.theme.FlorisImeUi
import org.florisboard.ime.keyboard3.ImeActions
import org.florisboard.ime.smartbar.quickaction.QuickAction
import org.florisboard.lib.compose.stringRes
import org.florisboard.lib.snygg.ui.SnyggText

enum class QuickActionBarType {
    INTERACTIVE_BUTTON,
    INTERACTIVE_TILE,
    EDITOR_TILE;
}

@Composable
fun QuickActionButton(
    action: QuickAction,
    modifier: Modifier = Modifier,
    type: QuickActionBarType = QuickActionBarType.INTERACTIVE_BUTTON,
) {
    val imeController = LocalImeController.current
    val imeState by imeController.activeState.collectAsState()
    val descriptor  = remember(action) {
        if (action is QuickAction.InsertK3Descriptor) {
            action.descriptor
        } else {
            ImeActions.NoopSpacer
        }
    }
    val derivedEnabledState by rememberDerivedEnabledState(descriptor)
    val isEnabled = type != QuickActionBarType.EDITOR_TILE && derivedEnabledState
    val elementName = when (type) {
        QuickActionBarType.INTERACTIVE_BUTTON -> FlorisImeUi.SmartbarActionKey
        QuickActionBarType.INTERACTIVE_TILE -> FlorisImeUi.SmartbarActionTile
        QuickActionBarType.EDITOR_TILE -> FlorisImeUi.SmartbarActionsEditorTile
    }.elementName

    PlainTooltip(action.computeTooltip(imeState), enabled = type == QuickActionBarType.INTERACTIVE_BUTTON) {
        ImeKeyButton(
            elementName = elementName,
            output = descriptor,
            isEnabled = isEnabled,
            modifier = modifier.aspectRatio(1f),
        ) { display ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // Render foreground
                Display3(
                    display = display,
                    elementName = "$elementName-icon",
                )
                // Render additional info if this is a tile
                if (type != QuickActionBarType.INTERACTIVE_BUTTON) {
                    SnyggText(
                        elementName = "$elementName-text",
                        text = action.computeDisplayName(imeState),
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickAction.computeDisplayName(imeState: ImeState): String {
    return when (this) {
        is QuickAction.InsertK3Descriptor -> stringRes(when (descriptor) {
            ImeActions.Delete -> R.string.quick_action__forward_delete
            ImeActions.ArrowDown -> R.string.quick_action__arrow_down
            ImeActions.ArrowLeft -> R.string.quick_action__arrow_left
            ImeActions.ArrowRight -> R.string.quick_action__arrow_right
            ImeActions.ArrowUp -> R.string.quick_action__arrow_up
            ImeActions.ClipboardClearPrimaryClip -> R.string.quick_action__clipboard_clear_primary_clip
            ImeActions.ClipboardCopy -> R.string.quick_action__clipboard_copy
            ImeActions.ClipboardCut -> R.string.quick_action__clipboard_cut
            ImeActions.ClipboardPaste -> R.string.quick_action__clipboard_paste
            ImeActions.SelectAll -> R.string.quick_action__clipboard_select_all
            ImeActions.Share -> R.string.quick_action__share
            ImeActions.Settings -> R.string.quick_action__settings
            ImeActions.ShowMediaPanel -> R.string.quick_action__ime_ui_mode_media
            ImeActions.ShowClipboardPanel -> R.string.quick_action__ime_ui_mode_clipboard
            ImeActions.HideImeWindow -> R.string.quick_action__ime_hide_ui
            ImeActions.SwitchToNextSubtype -> R.string.quick_action__language_switch
            ImeActions.ToggleActionsOverflow -> R.string.quick_action__toggle_actions_overflow
            ImeActions.ToggleAutocorrect -> R.string.quick_action__toggle_autocorrect
            // TODO: In the future this will be merged into the resize keyboard panel, for now it is a separate action
            ImeActions.ToggleCompactLayout -> R.string.quick_action__one_handed_mode
            ImeActions.ToggleFloatingWindow -> R.string.quick_action__floating_window_mode
            ImeActions.TogglePersonalizedLearning -> R.string.quick_action__toggle_incognito_mode
            ImeActions.ToggleResizeMode -> R.string.quick_action__resize_mode
            ImeActions.Undo -> R.string.quick_action__undo
            ImeActions.Redo -> R.string.quick_action__redo
            ImeActions.ExternalVoiceInput -> R.string.quick_action__voice_input
            ImeActions.NoopDragMarker -> if (imeState.flags.debugShowDragAndDropHelpers) {
                R.string.quick_action__drag_marker
            } else {
                R.string.general__empty_string
            }
            ImeActions.NoopSpacer -> R.string.quick_action__noop
            else -> R.string.general__invalid_fatal
        })
        else -> "unsupported"
    }
}

@Composable
private fun QuickAction.computeTooltip(imeState: ImeState): String {
    return when (this) {
        is QuickAction.InsertK3Descriptor -> stringRes(when (descriptor) {
            ImeActions.ArrowDown -> R.string.quick_action__arrow_down__tooltip
            ImeActions.ArrowLeft -> R.string.quick_action__arrow_left__tooltip
            ImeActions.ArrowRight -> R.string.quick_action__arrow_right__tooltip
            ImeActions.ArrowUp -> R.string.quick_action__arrow_up__tooltip
            ImeActions.ClipboardClearPrimaryClip -> R.string.quick_action__clipboard_clear_primary_clip__tooltip
            ImeActions.ClipboardCopy -> R.string.quick_action__clipboard_copy__tooltip
            ImeActions.ClipboardCut -> R.string.quick_action__clipboard_cut__tooltip
            ImeActions.ClipboardPaste -> R.string.quick_action__clipboard_paste__tooltip
            ImeActions.SelectAll -> R.string.quick_action__clipboard_select_all__tooltip
            ImeActions.Share -> R.string.quick_action__share__tooltip
            ImeActions.Settings -> R.string.quick_action__settings__tooltip
            ImeActions.ShowMediaPanel -> R.string.quick_action__ime_ui_mode_media__tooltip
            ImeActions.ShowClipboardPanel -> R.string.quick_action__ime_ui_mode_clipboard__tooltip
            ImeActions.HideImeWindow -> R.string.quick_action__ime_hide_ui__tooltip
            ImeActions.SwitchToNextSubtype -> R.string.quick_action__language_switch__tooltip
            ImeActions.ToggleActionsOverflow -> R.string.quick_action__toggle_actions_overflow__tooltip
            ImeActions.ToggleAutocorrect -> R.string.quick_action__toggle_autocorrect__tooltip
            // TODO: In the future this will be merged into the resize keyboard panel, for now it is a separate action
            ImeActions.ToggleCompactLayout -> R.string.quick_action__one_handed_mode__tooltip
            ImeActions.ToggleFloatingWindow -> R.string.quick_action__floating_window_mode__tooltip
            ImeActions.TogglePersonalizedLearning -> R.string.quick_action__toggle_incognito_mode__tooltip
            ImeActions.ToggleResizeMode -> R.string.quick_action__resize_mode__tooltip
            ImeActions.Undo -> R.string.quick_action__undo__tooltip
            ImeActions.Redo -> R.string.quick_action__redo__tooltip
            ImeActions.ExternalVoiceInput -> R.string.quick_action__voice_input__tooltip
            ImeActions.NoopDragMarker -> if (imeState.flags.debugShowDragAndDropHelpers) {
                R.string.quick_action__drag_marker__tooltip
            } else {
                R.string.general__empty_string
            }
            ImeActions.NoopSpacer -> R.string.quick_action__noop__tooltip
            else -> R.string.general__invalid_fatal
        })
        else -> "unsupported"
    }
}
