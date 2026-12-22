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

package org.florisboard.ime.devtools

@Suppress("FunctionName")
internal actual fun __doLogToConsole(
    level: FlogLevel,
    tag: String,
    msg: String
) {
    val [level, stream] = when {
        level isSet Flog.LEVEL_ERROR -> "E" to System.err
        level isSet Flog.LEVEL_WARNING -> "W" to System.out
        level isSet Flog.LEVEL_INFO -> "I" to System.out
        level isSet Flog.LEVEL_DEBUG -> "D" to System.out
        else -> return
    }
    stream.println("$level/$tag: $msg")
}
