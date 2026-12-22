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

package org.florisboard.ime.smartbar.quickaction

import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.matchers.shouldBe
import org.florisboard.ime.keyboard3.ImeActions

class QuickActionArrangementTest : FunSpec({
    context("contains behavior") {
        withData(
            Triple(
                QuickActionArrangement(
                    stickyAction = null,
                    dynamicActions = listOf(),
                    hiddenActions = listOf(),
                ),
                QuickAction.InsertK3Descriptor(ImeActions.Settings),
                false,
            ),
            Triple(
                QuickActionArrangement(
                    stickyAction = QuickAction.InsertK3Descriptor(ImeActions.Settings),
                    dynamicActions = listOf(),
                    hiddenActions = listOf(),
                ),
                QuickAction.InsertK3Descriptor(ImeActions.Settings),
                true,
            ),
            Triple(
                QuickActionArrangement(
                    stickyAction = null,
                    dynamicActions = listOf(QuickAction.InsertK3Descriptor(ImeActions.Settings)),
                    hiddenActions = listOf(),
                ),
                QuickAction.InsertK3Descriptor(ImeActions.Settings),
                true,
            ),
            Triple(
                QuickActionArrangement(
                    stickyAction = null,
                    dynamicActions = listOf(),
                    hiddenActions = listOf(QuickAction.InsertK3Descriptor(ImeActions.Settings)),
                ),
                QuickAction.InsertK3Descriptor(ImeActions.Settings),
                true,
            ),
        ) { [arrangement, action, expectedContains] ->
            arrangement.contains(action) shouldBe expectedContains
        }
    }

    context("distinct behavior") {
        withData(
            QuickActionArrangement(
                stickyAction = null,
                dynamicActions = listOf(),
                hiddenActions = listOf(),
            ) to QuickActionArrangement(
                stickyAction = null,
                dynamicActions = listOf(),
                hiddenActions = listOf(),
            ),
            QuickActionArrangement(
                stickyAction = QuickAction.InsertK3Descriptor(ImeActions.Settings),
                dynamicActions = listOf(),
                hiddenActions = listOf(),
            ) to QuickActionArrangement(
                stickyAction = QuickAction.InsertK3Descriptor(ImeActions.Settings),
                dynamicActions = listOf(),
                hiddenActions = listOf(),
            ),
            QuickActionArrangement(
                stickyAction = QuickAction.InsertK3Descriptor(ImeActions.Settings),
                dynamicActions = listOf(
                    QuickAction.InsertK3Descriptor(ImeActions.Settings),
                ),
                hiddenActions = listOf(),
            ) to QuickActionArrangement(
                stickyAction = QuickAction.InsertK3Descriptor(ImeActions.Settings),
                dynamicActions = listOf(),
                hiddenActions = listOf(),
            ),
            QuickActionArrangement(
                stickyAction = QuickAction.InsertK3Descriptor(ImeActions.Settings),
                dynamicActions = listOf(
                    QuickAction.InsertK3Descriptor(ImeActions.Settings),
                    QuickAction.InsertK3Descriptor(ImeActions.Settings),
                ),
                hiddenActions = listOf(),
            ) to QuickActionArrangement(
                stickyAction = QuickAction.InsertK3Descriptor(ImeActions.Settings),
                dynamicActions = listOf(),
                hiddenActions = listOf(),
            ),
            QuickActionArrangement(
                stickyAction = QuickAction.InsertK3Descriptor(ImeActions.Settings),
                dynamicActions = listOf(
                    QuickAction.InsertK3Descriptor(ImeActions.SelectAll),
                ),
                hiddenActions = listOf(
                    QuickAction.InsertK3Descriptor(ImeActions.ShowMediaPanel),
                ),
            ) to QuickActionArrangement(
                stickyAction = QuickAction.InsertK3Descriptor(ImeActions.Settings),
                dynamicActions = listOf(
                    QuickAction.InsertK3Descriptor(ImeActions.SelectAll),
                ),
                hiddenActions = listOf(
                    QuickAction.InsertK3Descriptor(ImeActions.ShowMediaPanel),
                ),
            ),
            QuickActionArrangement(
                stickyAction = null,
                dynamicActions = listOf(
                    QuickAction.InsertK3Descriptor(ImeActions.SelectAll),
                ),
                hiddenActions = listOf(
                    QuickAction.InsertK3Descriptor(ImeActions.SelectAll),
                    QuickAction.InsertK3Descriptor(ImeActions.ShowMediaPanel),
                ),
            ) to QuickActionArrangement(
                stickyAction = null,
                dynamicActions = listOf(
                    QuickAction.InsertK3Descriptor(ImeActions.SelectAll),
                ),
                hiddenActions = listOf(
                    QuickAction.InsertK3Descriptor(ImeActions.ShowMediaPanel),
                ),
            ),
            QuickActionArrangement(
                stickyAction = null,
                dynamicActions = listOf(
                    QuickAction.InsertK3Descriptor(ImeActions.SelectAll),
                ),
                hiddenActions = listOf(
                    QuickAction.InsertK3Descriptor(ImeActions.ShowMediaPanel),
                    QuickAction.InsertK3Descriptor(ImeActions.SelectAll),
                ),
            ) to QuickActionArrangement(
                stickyAction = null,
                dynamicActions = listOf(
                    QuickAction.InsertK3Descriptor(ImeActions.SelectAll),
                ),
                hiddenActions = listOf(
                    QuickAction.InsertK3Descriptor(ImeActions.ShowMediaPanel),
                ),
            ),
        ) { [beforeDistinct, afterDistinct] ->
            beforeDistinct.distinct() shouldBe afterDistinct
        }
    }
})
