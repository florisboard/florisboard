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

import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import org.florisboard.ime.window.ImeFormFactor.Type

actual fun ImeFormFactor.Companion.guess(boundsDp: DpRect): ImeFormFactor {
    // TODO proper impl
    val typeGuess = if (boundsDp.width < boundsDp.height) Type.PHONE_PORTRAIT else Type.PHONE_LANDSCAPE
    return ImeFormFactor(typeGuess)
}
