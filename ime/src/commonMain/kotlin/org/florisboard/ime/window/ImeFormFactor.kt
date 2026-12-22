/*
 * Copyright (C) 2025-2026 The FlorisBoard Contributors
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

import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp

/**
 * The form factor describes the size class of a window, and takes a guess at the type of device and orientation.
 *
 * @property typeGuess The type guess of device and orientation on a best-effort basis. May be incorrect.
 */
data class ImeFormFactor(
    val typeGuess: Type,
) {
    /**
     * Identifies a type guess.
     */
    enum class Type {
        PHONE_PORTRAIT,
        PHONE_LANDSCAPE,
        TABLET_PORTRAIT,
        TABLET_LANDSCAPE,
        LARGE_TABLET,
        DESKTOP;
    }

    companion object {
        /**
         * The form factor for a zero-size window.
         */
        val Zero = guess(DpRect(0.dp, 0.dp, 0.dp, 0.dp))
    }
}

/**
 * Constructs a new form factor based on a given root window size.
 *
 * @param boundsDp The root window bounds in dp.
 */
expect fun ImeFormFactor.Companion.guess(boundsDp: DpRect): ImeFormFactor
