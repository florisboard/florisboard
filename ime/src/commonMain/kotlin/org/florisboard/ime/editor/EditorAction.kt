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

sealed interface EditorAction {
    val id: Int

    val label: CharSequence?

    data class Unspecified(
        override val id: Int,
        override val label: CharSequence?,
    ) : EditorAction

    data class Done(
        override val id: Int,
        override val label: CharSequence? = null,
    ) : EditorAction

    data class Go(
        override val id: Int,
        override val label: CharSequence? = null,
    ) : EditorAction

    data class Search(
        override val id: Int,
        override val label: CharSequence? = null,
    ) : EditorAction

    data class Send(
        override val id: Int,
        override val label: CharSequence? = null,
    ) : EditorAction

    data class Next(
        override val id: Int,
        override val label: CharSequence? = null,
    ) : EditorAction

    data class Previous(
        override val id: Int,
        override val label: CharSequence? = null,
    ) : EditorAction

    data class Custom(
        override val id: Int,
        override val label: CharSequence? = null,
    ) : EditorAction
}
