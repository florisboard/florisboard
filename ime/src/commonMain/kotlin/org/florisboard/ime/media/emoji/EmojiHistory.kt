/*
 * Copyright (C) 2024-2025 The FlorisBoard Contributors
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

package org.florisboard.ime.media.emoji

import dev.patrickgold.jetpref.datastore.model.PreferenceSerializer
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.florisboard.ime.ImePreferenceModel
import org.florisboard.ime.devtools.flogError

@Serializable
data class EmojiHistory(
    val pinned: List<@Serializable(with = Emoji.ValueOnlySerializer::class) Emoji>,
    val recent: List<@Serializable(with = Emoji.ValueOnlySerializer::class) Emoji>,
) {
    fun edit(): Editor {
        return Editor(pinned.toMutableList(), recent.toMutableList())
    }

    data class Editor(
        val pinned: MutableList<Emoji>,
        val recent: MutableList<Emoji>,
    ) {
        fun build(): EmojiHistory {
            return EmojiHistory(pinned.toList(), recent.toList())
        }
    }

    enum class UpdateStrategy(val isAutomatic: Boolean, val isPrepend: Boolean) {
        AUTO_SORT_PREPEND(isAutomatic = true, isPrepend = true),
        AUTO_SORT_APPEND(isAutomatic = true, isPrepend = false),
        MANUAL_SORT_PREPEND(isAutomatic = false, isPrepend = true),
        MANUAL_SORT_APPEND(isAutomatic = false, isPrepend = false);
    }

    object Serializer : PreferenceSerializer<EmojiHistory> {
        override fun serialize(value: EmojiHistory): String {
            return Json.encodeToString(value)
        }

        override fun deserialize(value: String): EmojiHistory {
            try {
                return Json.decodeFromString(value)
            } catch (e: Exception) {
                flogError { "Failed to deserialize EmojiHistory: $e" }
                return Empty
            }
        }
    }

    companion object {
        val Empty = EmojiHistory(emptyList(), emptyList())

        @Suppress("ConstPropertyName")
        const val MaxSizeUnlimited: Int = 0
    }
}

object EmojiHistoryHelper {
    private var emojiGuard = Mutex(locked = false)

    suspend fun markEmojiUsed(imePrefs: ImePreferenceModel, emoji: Emoji): Unit = emojiGuard.withLock {
        if (!imePrefs.emoji.historyEnabled.get()) {
            return
        }

        val dataMut = imePrefs.emoji.historyData.get().edit()
        val pinnedUS = imePrefs.emoji.historyPinnedUpdateStrategy.get()
        val recentUS = imePrefs.emoji.historyRecentUpdateStrategy.get()
        val pinnedMaxSize = imePrefs.emoji.historyPinnedMaxSize.get().let { maxSize ->
            if (maxSize == EmojiHistory.MaxSizeUnlimited) Int.MAX_VALUE else maxSize
        }
        val recentMaxSize = imePrefs.emoji.historyRecentMaxSize.get().let { maxSize ->
            if (maxSize == EmojiHistory.MaxSizeUnlimited) Int.MAX_VALUE else maxSize
        }

        val pinnedIndex = dataMut.pinned.indexOf(emoji)
        if (pinnedIndex != -1) {
            if (pinnedUS.isAutomatic) {
                dataMut.pinned.removeAt(pinnedIndex)
                dataMut.pinned.addWithStrategy(pinnedUS, emoji)
            } else {
                // manual sort, keep item in place
            }
        } else {
            val recentIndex = dataMut.recent.indexOf(emoji)
            if (recentIndex != -1) {
                if (recentUS.isAutomatic) {
                    dataMut.recent.removeAt(recentIndex)
                    dataMut.recent.addWithStrategy(recentUS, emoji)
                } else {
                    // manual sort, keep item in place
                }
            } else {
                dataMut.recent.addWithStrategy(recentUS, emoji)
            }
        }

        imePrefs.emoji.historyData.set(
            EmojiHistory(
                pinned = dataMut.pinned.takeWithStrategy(pinnedUS, pinnedMaxSize),
                recent = dataMut.recent.takeWithStrategy(recentUS, recentMaxSize),
            )
        )
    }

    suspend fun pinEmoji(imePrefs: ImePreferenceModel, emoji: Emoji): Unit = emojiGuard.withLock {
        if (!imePrefs.emoji.historyEnabled.get()) {
            return
        }

        val dataMut = imePrefs.emoji.historyData.get().edit()
        val pinnedUS = imePrefs.emoji.historyPinnedUpdateStrategy.get()

        val recentIndex = dataMut.recent.indexOf(emoji)
        if (recentIndex != -1) {
            dataMut.recent.removeAt(recentIndex)
            dataMut.pinned.addWithStrategy(pinnedUS, emoji)
        }

        imePrefs.emoji.historyData.set(dataMut.build())
    }

    suspend fun unpinEmoji(imePrefs: ImePreferenceModel, emoji: Emoji): Unit = emojiGuard.withLock {
        if (!imePrefs.emoji.historyEnabled.get()) {
            return
        }

        val dataMut = imePrefs.emoji.historyData.get().edit()
        val recentUS = imePrefs.emoji.historyRecentUpdateStrategy.get()

        val pinnedIndex = dataMut.pinned.indexOf(emoji)
        if (pinnedIndex != -1) {
            dataMut.pinned.removeAt(pinnedIndex)
            dataMut.recent.addWithStrategy(recentUS, emoji)
        }

        imePrefs.emoji.historyData.set(dataMut.build())
    }

    suspend fun moveEmoji(imePrefs: ImePreferenceModel, emoji: Emoji, offset: Int): Unit = emojiGuard.withLock {
        if (!imePrefs.emoji.historyEnabled.get() || offset == 0) {
            return
        }

        val dataMut = imePrefs.emoji.historyData.get().edit()

        val pinnedIndex = dataMut.pinned.indexOf(emoji)
        if (pinnedIndex != -1) {
            dataMut.pinned.move(pinnedIndex, offset)
        } else {
            val recentIndex = dataMut.recent.indexOf(emoji)
            if (recentIndex != -1) {
                dataMut.recent.move(recentIndex, offset)
            }
        }

        imePrefs.emoji.historyData.set(dataMut.build())
    }

    suspend fun removeEmoji(imePrefs: ImePreferenceModel, emoji: Emoji): Unit = emojiGuard.withLock {
        if (!imePrefs.emoji.historyEnabled.get()) {
            return
        }

        val dataMut = imePrefs.emoji.historyData.get().edit()

        val pinnedIndex = dataMut.pinned.indexOf(emoji)
        if (pinnedIndex != -1) {
            dataMut.pinned.removeAt(pinnedIndex)
        } else {
            val recentIndex = dataMut.recent.indexOf(emoji)
            if (recentIndex != -1) {
                dataMut.recent.removeAt(recentIndex)
            }
        }

        imePrefs.emoji.historyData.set(dataMut.build())
    }

    suspend fun deleteHistory(imePrefs: ImePreferenceModel): Unit = emojiGuard.withLock {
        if (!imePrefs.emoji.historyEnabled.get()) {
            return
        }
        val dataMut = imePrefs.emoji.historyData.get().edit()
        imePrefs.emoji.historyData.set(EmojiHistory(pinned = dataMut.pinned, listOf()))
    }

    suspend fun deletePinned(imePrefs: ImePreferenceModel): Unit = emojiGuard.withLock {
        if (!imePrefs.emoji.historyEnabled.get()) {
            return
        }
        val dataMut = imePrefs.emoji.historyData.get().edit()
        imePrefs.emoji.historyData.set(EmojiHistory(pinned = listOf(), dataMut.recent))
    }

    private fun MutableList<Emoji>.addWithStrategy(strategy: EmojiHistory.UpdateStrategy, emoji: Emoji) {
        if (strategy.isPrepend) {
            add(0, emoji)
        } else {
            add(emoji)
        }
    }

    private fun MutableList<Emoji>.takeWithStrategy(
        strategy: EmojiHistory.UpdateStrategy,
        n: Int,
    ): List<Emoji> {
        return if (strategy.isPrepend) {
            take(n)
        } else {
            takeLast(n)
        }
    }

    private fun MutableList<Emoji>.move(itemIndex: Int, offset: Int) {
        val newIndex = (itemIndex + offset).coerceIn(0..<size)
        val item = removeAt(itemIndex)
        if (newIndex == size) {
            add(item)
        } else {
            add(newIndex, item)
        }
    }
}
