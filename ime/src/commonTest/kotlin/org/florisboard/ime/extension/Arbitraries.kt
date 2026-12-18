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

package org.florisboard.ime.extension

import io.kotest.property.Arb
import io.kotest.property.arbitrary.Codepoint
import io.kotest.property.arbitrary.arbitrary
import io.kotest.property.arbitrary.char
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.of
import io.kotest.property.arbitrary.string
import io.kotest.property.arbitrary.withEdgecases

private val EXTENSION_ID_SEGMENT_CHARS: List<Codepoint> by lazy {
    buildList {
        addAll(('a'..'z').toList())
        addAll(('0'..'9').toList())
        add('_')
    }.map { Codepoint(it.code) }
}

fun Arb.Companion.extensionIdSegment(): Arb<String> = arbitrary {
    val firstChar = Arb.char('a'..'z').bind()
    val nextChars = Arb.string(0..10, Arb.of(EXTENSION_ID_SEGMENT_CHARS)).bind()
    buildString {
        append(firstChar)
        append(nextChars)
    }
}.withEdgecases("a", "a0", "a_")

/**
 * Generates an extension ID adhering to the regex specified by [org.florisboard.ime.extension.ExtensionMeta.id].
 */
fun Arb.Companion.extensionId(range: IntRange = 1..4): Arb<String> = arbitrary {
    require(range.first >= 1)
    val numSegments = Arb.int(range).bind()
    buildList {
        repeat(numSegments) {
            val segment = Arb.extensionIdSegment().bind()
            add(segment)
        }
    }.joinToString(".")
}.withEdgecases("a", "a0", "a_")
