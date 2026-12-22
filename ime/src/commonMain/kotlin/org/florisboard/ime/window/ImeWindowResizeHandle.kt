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

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection

enum class ImeWindowResizeHandle(
    val left: Boolean = false,
    val top: Boolean = false,
    val right: Boolean = false,
    val bottom: Boolean = false,
) {
    LEFT(left = true),
    TOP_LEFT(top = true, left = true),
    TOP(top = true),
    TOP_RIGHT(top = true, right = true),
    RIGHT(right = true),
    BOTTOM_RIGHT(bottom = true, right = true),
    BOTTOM(bottom = true),
    BOTTOM_LEFT(bottom = true, left = true);

    fun shape(thickness: Dp, cornerRadius: Dp): Shape {
        return object : Shape {
            override fun createOutline(
                size: Size,
                layoutDirection: LayoutDirection,
                density: Density,
            ): Outline = with(density) {
                val path = Path()
                val radius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())

                if (top || bottom) {
                    val topLeftOffset = if (bottom) Offset(0f, size.height - thickness.toPx()) else Offset.Zero
                    path.addRoundRect(
                        RoundRect(
                            left = topLeftOffset.x,
                            top = topLeftOffset.y,
                            right = topLeftOffset.x + size.width,
                            bottom = topLeftOffset.y + thickness.toPx(),
                            cornerRadius = radius,
                        )
                    )
                }

                if (left || right) {
                    val topLeftOffset = if (right) Offset(size.width - thickness.toPx(), 0f) else Offset.Zero
                    path.addRoundRect(
                        RoundRect(
                            left = topLeftOffset.x,
                            top = topLeftOffset.y,
                            right = topLeftOffset.x + thickness.toPx(),
                            bottom = topLeftOffset.y + size.height,
                            cornerRadius = radius,
                        )
                    )
                }

                return Outline.Generic(path)
            }
        }
    }
}
