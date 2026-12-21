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

import android.text.InputType

fun EditorType.Companion.fromAndroidInputType(inputType: Int): EditorType {
    val klass = inputType and InputType.TYPE_MASK_CLASS
    val variation = inputType and InputType.TYPE_MASK_VARIATION
    val flags = inputType and InputType.TYPE_MASK_FLAGS

    return when (klass) {
        InputType.TYPE_CLASS_TEXT -> {
            val isPassword = variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            val isEmailAddress = variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS
            val isUri = variation == InputType.TYPE_TEXT_VARIATION_URI
            val isWeb = variation == InputType.TYPE_TEXT_VARIATION_WEB_EDIT_TEXT ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            val isMultiline = flags and InputType.TYPE_TEXT_FLAG_MULTI_LINE != 0
            val shouldAutoCorrect = flags and InputType.TYPE_TEXT_FLAG_AUTO_CORRECT != 0
            val capsMode = EditorCapsMode.fromAndroidCapsMode(flags)
            // TODO TYPE_TEXT_FLAG_AUTO_COMPLETE, TYPE_TEXT_FLAG_AUTO_CORRECT, TYPE_TEXT_FLAG_NO_SUGGESTIONS
            EditorType.Text(isPassword, isEmailAddress, isUri, isWeb, isMultiline, shouldAutoCorrect, capsMode)
        }

        InputType.TYPE_CLASS_NUMBER -> {
            val isPassword = variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            val supportsSignedInput = flags and InputType.TYPE_NUMBER_FLAG_SIGNED != 0
            val supportsDecimalInput = flags and InputType.TYPE_NUMBER_FLAG_DECIMAL != 0
            EditorType.Number(isPassword, supportsSignedInput, supportsDecimalInput)
        }

        InputType.TYPE_CLASS_PHONE -> EditorType.Phone

        InputType.TYPE_CLASS_DATETIME -> {
            val supportsDateInput = variation == InputType.TYPE_DATETIME_VARIATION_NORMAL ||
                variation == InputType.TYPE_DATETIME_VARIATION_DATE
            val supportsTimeInput = variation == InputType.TYPE_DATETIME_VARIATION_NORMAL ||
                variation == InputType.TYPE_DATETIME_VARIATION_TIME
            EditorType.DateTime(supportsDateInput, supportsTimeInput)
        }

        else -> EditorType.Unspecified
    }
}
