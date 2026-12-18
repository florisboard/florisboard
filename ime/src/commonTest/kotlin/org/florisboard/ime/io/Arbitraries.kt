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

package org.florisboard.ime.io

import io.kotest.property.Arb
import io.kotest.property.arbitrary.Codepoint
import io.kotest.property.arbitrary.arbitrary
import io.kotest.property.arbitrary.boolean
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.of
import io.kotest.property.arbitrary.string
import io.kotest.property.arbitrary.withEdgecases

// TODO this file is very barebones and needs more thought

private val FILE_PATH_ID_SEGMENT_CHARS: List<Codepoint> by lazy {
    buildList {
        addAll(('a'..'z').toList())
        addAll(('A'..'Z').toList())
        addAll(('0'..'9').toList())
        add('_')
    }.map { Codepoint(it.code) }
}

fun Arb.Companion.filePathSegment(range: IntRange = 1..20): Arb<String> =
    Arb.string(range, Arb.of(FILE_PATH_ID_SEGMENT_CHARS))
        .withEdgecases("a")

const val ABSOLUTE: Int = 1
const val RELATIVE: Int = 2

fun Arb.Companion.filePath(
    type: Int,
    range: IntRange = 0..6,
): Arb<String> = arbitrary {
    require(range.first >= 0)
    val numSegments = Arb.int(range).bind()
    val isAbsolute = (type and ABSOLUTE != 0)
    val isRelative = (type and RELATIVE != 0)
    require(isAbsolute || isRelative)
    val effectiveIsAbsolute = when {
        isAbsolute && isRelative -> Arb.boolean().bind()
        else -> isAbsolute
    }
    if (effectiveIsAbsolute && numSegments == 0) {
        return@arbitrary "/"
    }
    buildList {
        if (effectiveIsAbsolute) {
            add("")
        }
        repeat(numSegments) {
            val segment = Arb.filePathSegment().bind()
            add(segment)
        }
    }.joinToString("/")
}
