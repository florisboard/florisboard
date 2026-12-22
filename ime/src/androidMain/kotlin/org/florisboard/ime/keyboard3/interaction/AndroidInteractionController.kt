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

import android.content.Context
import android.media.AudioManager
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewConfiguration
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.florisboard.ime.ImePreferenceModel
import org.florisboard.ime.keyboard3.ImeActions
import org.florisboard.lib.android.AndroidVersion
import org.florisboard.lib.android.systemServiceOrNull
import org.k3lp.lib.text.K3StringOrDescriptor
import java.lang.ref.WeakReference
import kotlin.time.Duration.Companion.milliseconds

private class AndroidInteractionController(
    val context: WeakReference<Context>,
    val composeView: WeakReference<View>,
    val audioManager: WeakReference<AudioManager>,
    imePrefs: ImePreferenceModel,
    systemTimingOptionsFlow: StateFlow<InteractionTimingOptions>,
    scope: CoroutineScope,
) : InteractionController(imePrefs, systemTimingOptionsFlow, scope) {
    override fun performAudioFeedback(kind: InteractionKind, output: K3StringOrDescriptor?) {
        val feedbackOptions = activeFeedbackOptions.value
        val composeView = composeView.get() ?: return
        if (!composeView.isSoundEffectsEnabled) return
        val audioManager = audioManager.get() ?: return
        val effect = when (output) {
            ImeActions.Backspace -> AudioManager.FX_KEYPRESS_DELETE
            ImeActions.Enter -> AudioManager.FX_KEYPRESS_RETURN
            InteractionTimingOptions.ASCII_SPACE -> AudioManager.FX_KEYPRESS_SPACEBAR
            else -> AudioManager.FX_KEYPRESS_STANDARD
        }
        val factor = when (kind) {
            InteractionKind.KeyPress -> 1.0
            InteractionKind.KeyRelease -> 0.7
            InteractionKind.KeyRepeat -> 0.4
            InteractionKind.LongPress -> 0.7
            InteractionKind.GestureSwipe -> 0.7
            InteractionKind.TextHandleMove -> 0.4
        }
        val volume = (feedbackOptions.getAudioVolume() * factor) / 100.0
        if (volume in 0.01..1.00) {
            audioManager.playSoundEffect(effect, volume.toFloat())
        }
    }

    override fun performHapticFeedback(kind: InteractionKind, output: K3StringOrDescriptor?) {
        val composeView = composeView.get() ?: return
        if (!composeView.isHapticFeedbackEnabled) return
        val hfc = when (kind) {
            InteractionKind.KeyPress -> HFC_KEYBOARD_PRESS
            InteractionKind.KeyRelease -> HFC_KEYBOARD_RELEASE
            InteractionKind.KeyRepeat -> HFC_TEXT_HANDLE_MOVE
            InteractionKind.LongPress -> HFC_LONG_PRESS
            InteractionKind.GestureSwipe -> 0
            InteractionKind.TextHandleMove -> HFC_TEXT_HANDLE_MOVE
        }
        composeView.performHapticFeedback(hfc)
    }

    override suspend fun showToast(
        text: String,
        type: ToastType,
    ): ToastHandle {
        val context = context.get() ?: return ToastHandleImpl.NoToast
        val duration = when (type) {
            ToastType.SHORT -> Toast.LENGTH_SHORT
            ToastType.LONG -> Toast.LENGTH_LONG
        }
        return withContext(Dispatchers.Main.immediate) {
            val toast = Toast.makeText(context, text, duration)
            toast.show()
            ToastHandleImpl(toast)
        }
    }

    companion object {
        private val HFC_KEYBOARD_PRESS: Int = when {
            AndroidVersion.ATLEAST_API27_O_MR1 -> HapticFeedbackConstants.KEYBOARD_PRESS
            else -> HapticFeedbackConstants.KEYBOARD_TAP
        }

        private val HFC_KEYBOARD_RELEASE: Int = when {
            AndroidVersion.ATLEAST_API27_O_MR1 -> HapticFeedbackConstants.KEYBOARD_RELEASE
            else -> HapticFeedbackConstants.KEYBOARD_TAP
        }

        private const val HFC_LONG_PRESS: Int = HapticFeedbackConstants.LONG_PRESS

        // TODO TEXT_HANDLE_MOVE is system-wise bound to normal touch haptics, not keyboard haptics
        private val HFC_TEXT_HANDLE_MOVE: Int = when {
            AndroidVersion.ATLEAST_API27_O_MR1 -> HapticFeedbackConstants.TEXT_HANDLE_MOVE
            else -> HapticFeedbackConstants.KEYBOARD_TAP
        }
    }

    private class ToastHandleImpl(val toast: Toast?) : ToastHandle {
        override suspend fun hide() {
            toast?.cancel()
        }

        companion object {
            val NoToast = ToastHandleImpl(null)
        }
    }
}

@Composable
fun rememberAndroidInteractionController(
    imePrefs: ImePreferenceModel,
): InteractionController {
    val composeView = LocalView.current
    val context = LocalContext.current
    val audioManager = context.systemServiceOrNull(AudioManager::class)
    val scope = rememberCoroutineScope()

    val systemTimingOptionsFlow = MutableStateFlow(androidTimingOptions())
    LifecycleResumeEffect(Unit) {
        systemTimingOptionsFlow.value = androidTimingOptions()
        onPauseOrDispose { }
    }

    return remember {
        AndroidInteractionController(
            WeakReference(context),
            WeakReference(composeView),
            WeakReference(audioManager),
            imePrefs,
            systemTimingOptionsFlow.asStateFlow(),
            scope,
        )
    }
}

private fun androidTimingOptions(): InteractionTimingOptions {
    return InteractionTimingOptions(
        keyRepeatTimeout = ViewConfiguration.getKeyRepeatTimeout().milliseconds,
        keyRepeatDelay = ViewConfiguration.getKeyRepeatDelay().milliseconds,
        longPressTimeout = ViewConfiguration.getLongPressTimeout().milliseconds,
        // no system constant available for multi tap timeout on Android
        multiTapTimeout = InteractionTimingOptions.Default.multiTapTimeout,
        multiPressTimeout = when {
            AndroidVersion.ATLEAST_API31_S -> ViewConfiguration.getMultiPressTimeout()
            else -> 300
        }.milliseconds,
        doubleTapTimeout = ViewConfiguration.getDoubleTapTimeout().milliseconds,
    )
}
