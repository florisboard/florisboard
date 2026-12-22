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

package org.florisboard.ime.window

import android.content.res.Configuration
import android.inputmethodservice.InputMethodService

/**
 * Called by the accompanying IME service class to request the current window insets.
 *
 * The window controller will honor the request for computation only if it knows where the window is
 * located within the root window. If unknown, no response will be given.
 *
 * The response's touchable insets mode will always be [InputMethodService.Insets.TOUCHABLE_INSETS_REGION],
 * even if the touchable area needs to be fullscreen, or matches the visible/content top. This is due to a
 * bug that affects other modes, where no touch input is propagated to the root window in some cases.
 *
 * If the current window spec is of floating mode, the reported visible/content bounds will be empty. This
 * causes the underlying application to not resize at all when the floating window is shown.
 *
 * @param outInsets The out insets to write the response into.
 * @param isFullscreenInputRequired Flag indicating if, despite the current window config not requiring
 *  it, a fullscreen touch area should be reported back. This can be used e.g. for bottom sheets that
 *  cover a good portion of the screen, or other overlays requiring touch interaction.
 */
fun ImeWindowController.onComputeInsets(
    outInsets: InputMethodService.Insets,
    isFullscreenInputRequired: Boolean,
) {
    val rootInsets = activeRootInsets.value
    val windowInsets = activeWindowInsets.value ?: return
    val rootBounds = rootInsets.boundsPx
    val windowBounds = windowInsets.boundsPx
    val windowSpec = activeWindowSpec.value
    val editorState = editor.state.value

    when (windowSpec) {
        is ImeWindowSpec.Fixed -> {
            outInsets.contentTopInsets = windowBounds.top
            outInsets.visibleTopInsets = windowBounds.top
        }
        is ImeWindowSpec.Floating -> {
            outInsets.contentTopInsets = rootBounds.bottom
            outInsets.visibleTopInsets = rootBounds.bottom
        }
    }
    when {
        isFullscreenInputRequired || editorState.isEnabled -> {
            outInsets.touchableRegion.set(
                rootBounds.left,
                rootBounds.top,
                rootBounds.right,
                rootBounds.bottom,
            )
        }
        else -> {
            outInsets.touchableRegion.set(
                windowBounds.left,
                windowBounds.top,
                windowBounds.right,
                windowBounds.bottom,
            )
        }
    }
    outInsets.touchableInsets = InputMethodService.Insets.TOUCHABLE_INSETS_REGION
}

fun ImeWindowController.onConfigurationChanged(
    @Suppress("UNUSED_PARAMETER") newConfig: Configuration,
) {
    // As of writing newConfig is unused, but kept for forward-compatibility.
    editor.disable()
}
