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

package org.florisboard.ime.keyboard3.interaction

import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import org.florisboard.ime.ImePreferenceModel
import org.florisboard.lib.kotlin.CurlyArg
import org.florisboard.lib.kotlin.curlyFormat
import org.k3lp.lib.text.K3StringOrDescriptor
import kotlin.time.Duration.Companion.milliseconds

val LocalInteractionController = staticCompositionLocalOf<InteractionController> {
    error("no touch feedback handler provided")
}

abstract class InteractionController(
    imePrefs: ImePreferenceModel,
    systemTimingOptionsFlow: StateFlow<InteractionTimingOptions>,
    scope: CoroutineScope,
) {
    val activeSystemTimingOptions: StateFlow<InteractionTimingOptions> = systemTimingOptionsFlow

    val activeTimingOptions = combine(
        activeSystemTimingOptions,
        imePrefs.keyboard.longPressTimeoutUseSystem.asFlow(),
        imePrefs.keyboard.longPressTimeout.asFlow(),
        imePrefs.keyboard.multiTapTimeoutUseSystem.asFlow(),
        imePrefs.keyboard.multiTapTimeout.asFlow(),
    ) { system, longPressTimeoutUseSystem, longPressTimeout, multiTapTimeOutUseSystem, multiTapTimeout ->
        InteractionTimingOptions(
            keyRepeatTimeout = system.keyRepeatTimeout,
            keyRepeatDelay = system.keyRepeatDelay,
            longPressTimeout = when {
                longPressTimeoutUseSystem -> system.longPressTimeout
                else -> longPressTimeout.milliseconds
            },
            multiTapTimeout = when {
                multiTapTimeOutUseSystem -> system.multiTapTimeout
                else -> multiTapTimeout.milliseconds
            },
            multiPressTimeout = system.multiPressTimeout,
            doubleTapTimeout = system.doubleTapTimeout,
        )
    }.stateIn(scope, SharingStarted.Eagerly, InteractionTimingOptions.Default)

    val activeFeedbackOptions = combine<Any, InteractionFeedbackOptions>(
        // Audio
        imePrefs.inputFeedback.audioEnabled.asFlow(),
        imePrefs.inputFeedback.audioVolume.asFlow(),
        imePrefs.inputFeedback.audioFeatKeyPress.asFlow(),
        imePrefs.inputFeedback.audioFeatKeyPress.asFlow(), // TODO should be release
        imePrefs.inputFeedback.audioFeatKeyRepeatedAction.asFlow(),
        imePrefs.inputFeedback.audioFeatKeyLongPress.asFlow(),
        imePrefs.inputFeedback.audioFeatGestureSwipe.asFlow(),
        imePrefs.inputFeedback.audioFeatGestureMovingSwipe.asFlow(),
        // Haptic
        imePrefs.inputFeedback.hapticEnabled.asFlow(),
        imePrefs.inputFeedback.hapticFeatKeyPress.asFlow(),
        imePrefs.inputFeedback.hapticFeatKeyPress.asFlow(), // TODO should be release
        imePrefs.inputFeedback.hapticFeatKeyRepeatedAction.asFlow(),
        imePrefs.inputFeedback.hapticFeatKeyLongPress.asFlow(),
        imePrefs.inputFeedback.hapticFeatGestureSwipe.asFlow(),
        imePrefs.inputFeedback.hapticFeatGestureMovingSwipe.asFlow(),
    ) { values ->
        val audioEnabled = values[0] as Boolean
        val audioVolume = values[1] as Int
        val audioKeyPress = values[2] as Boolean
        val audioKeyRelease = values[3] as Boolean
        val audioKeyRepeat = values[4] as Boolean
        val audioLongPress = values[5] as Boolean
        val audioGestureSwipe = values[6] as Boolean
        val audioTextHandleMove = values[7] as Boolean
        val hapticEnabled = values[8] as Boolean
        val hapticKeyPress = values[9] as Boolean
        val hapticKeyRelease = values[10] as Boolean
        val hapticKeyRepeat = values[11] as Boolean
        val hapticLongPress = values[12] as Boolean
        val hapticGestureSwipe = values[13] as Boolean
        val hapticTextHandleMove = values[14] as Boolean

        buildInteractionFeedbackOptions {
            if (audioEnabled) {
                setAudioVolume(audioVolume)
                if (audioKeyPress) enableAudioFeedback(InteractionKind.KeyPress)
                if (audioKeyRelease) enableAudioFeedback(InteractionKind.KeyRelease)
                if (audioKeyRepeat) enableAudioFeedback(InteractionKind.KeyRepeat)
                if (audioLongPress) enableAudioFeedback(InteractionKind.LongPress)
                if (audioGestureSwipe) enableAudioFeedback(InteractionKind.GestureSwipe)
                if (audioTextHandleMove) enableAudioFeedback(InteractionKind.TextHandleMove)
            }
            if (hapticEnabled) {
                if (hapticKeyPress) enableHapticFeedback(InteractionKind.KeyPress)
                if (hapticKeyRelease) enableHapticFeedback(InteractionKind.KeyRelease)
                if (hapticKeyRepeat) enableHapticFeedback(InteractionKind.KeyRepeat)
                if (hapticLongPress) enableHapticFeedback(InteractionKind.LongPress)
                if (hapticGestureSwipe) enableHapticFeedback(InteractionKind.GestureSwipe)
                if (hapticTextHandleMove) enableHapticFeedback(InteractionKind.TextHandleMove)
            }
        }
    }.stateIn(scope, SharingStarted.Eagerly, InteractionFeedbackOptions.Fallback)

    fun performFeedback(
        kind: InteractionKind,
        output: K3StringOrDescriptor? = null,
    ) {
        val feedbackOptions = activeFeedbackOptions.value
        if (feedbackOptions.isAudioFeedbackEnabled(kind)) {
            performAudioFeedback(kind, output)
        }
        if (feedbackOptions.isHapticFeedbackEnabled(kind)) {
            performHapticFeedback(kind, output)
        }
    }

    abstract fun performAudioFeedback(
        kind: InteractionKind,
        output: K3StringOrDescriptor? = null,
    )

    abstract fun performHapticFeedback(
        kind: InteractionKind,
        output: K3StringOrDescriptor? = null,
    )

    abstract suspend fun showToast(text: String, type: ToastType): ToastHandle

    enum class ToastType {
        SHORT,
        LONG;
    }

    interface ToastHandle {
        suspend fun hide()
    }
}

suspend fun InteractionController.showShortToast(
    text: String,
): InteractionController.ToastHandle {
    return showToast(text, InteractionController.ToastType.SHORT)
}

suspend fun InteractionController.showShortToast(
    format: String,
    vararg args: CurlyArg,
): InteractionController.ToastHandle {
    val text = format.curlyFormat(*args)
    return showToast(text, InteractionController.ToastType.SHORT)
}

suspend fun InteractionController.showLongToast(
    text: String,
): InteractionController.ToastHandle {
    return showToast(text, InteractionController.ToastType.LONG)
}

suspend fun InteractionController.showLongToast(
    format: String,
    vararg args: CurlyArg,
): InteractionController.ToastHandle {
    val text = format.curlyFormat(*args)
    return showToast(text, InteractionController.ToastType.LONG)
}
