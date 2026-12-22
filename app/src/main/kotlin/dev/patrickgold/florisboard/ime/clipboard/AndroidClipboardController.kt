/*
 * Copyright (C) 2021-2026 The FlorisBoard Contributors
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

package dev.patrickgold.florisboard.ime.clipboard

import android.content.ClipData
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.florisboard.ime.ImePreferenceStore
import org.florisboard.ime.clipboard.ClipboardController
import org.florisboard.ime.clipboard.ClipboardHistory
import org.florisboard.ime.clipboard.ClipboardHistoryDao
import org.florisboard.ime.clipboard.ClipboardHistoryDatabase
import org.florisboard.ime.clipboard.ClipboardItem
import org.florisboard.ime.clipboard.ClipboardItemType
import org.florisboard.ime.clipboard.ClipboardSyncBehavior
import org.florisboard.ime.clipboard.new
import org.florisboard.ime.io.toAndroidUri
import org.florisboard.lib.android.AndroidClipboardManager
import org.florisboard.lib.android.AndroidClipboardManager_OnPrimaryClipChangedListener
import org.florisboard.lib.android.clearPrimaryClipAnyApi
import org.florisboard.lib.android.setOrClearPrimaryClip
import org.florisboard.lib.android.systemService
import org.florisboard.lib.kotlin.tryOrNull
import kotlin.time.Duration.Companion.seconds

class AndroidClipboardController(
    val context: Context,
) : ClipboardController, AndroidClipboardManager_OnPrimaryClipChangedListener {
    private val imePrefs by ImePreferenceStore
    private val systemClipboardManager = context.systemService(AndroidClipboardManager::class)

    private val ioScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val cleanUpJob: Job
    private var clipHistoryDb: ClipboardHistoryDatabase? = null
    private val clipHistoryDao: ClipboardHistoryDao? get() = clipHistoryDb?.clipboardItemDao()

    override val activeHistory: StateFlow<ClipboardHistory>
        field = MutableStateFlow(ClipboardHistory.EMPTY)

    private val primaryClipLastFromCallbackGuard = Mutex(locked = false)
    private var primaryClipLastFromCallback: ClipData? = null
    override val activePrimaryClip: StateFlow<ClipboardItem?>
        field = MutableStateFlow(null)

    init {
        systemClipboardManager.addPrimaryClipChangedListener(this)
        cleanUpJob = ioScope.launch {
            while (isActive) {
                delay(60.seconds)
                enforceExpiryDate(activeHistory.value)
            }
        }
    }

    fun initializeForContext(context: Context) {
        ioScope.launch {
            if (clipHistoryDb == null) {
                clipHistoryDb = ClipboardHistoryDatabase.new(context.applicationContext)
                withContext(Dispatchers.Main) {
                    clipHistoryDao?.getAllAsFlow()?.collect { items ->
                        updateHistory(items)
                    }
                }
            }
        }
    }

    override fun setPrimaryClip(item: ClipboardItem) {
        insertOrMoveBeginning(item)
        updatePrimaryClipWithoutAffectingHistory(item)
    }

    override fun clearPrimaryClip() {
        val prevPrimaryClip = updatePrimaryClipWithoutAffectingHistory(null)
        val affectsHistory = imePrefs.clipboard.clearPrimaryClipAffectsHistoryIfUnpinned.get()
        if (affectsHistory && prevPrimaryClip?.isPinned == false) {
            deleteClip(prevPrimaryClip)
        }
    }

    private fun updateHistory(items: List<ClipboardItem>) {
        val itemsSorted = items.sortedByDescending { it.creationTimestampMs }
        val clipHistory = ClipboardHistory(itemsSorted)
        enforceHistoryLimit(clipHistory)
        activeHistory.value = clipHistory
    }

    /**
     * Sets the current primary clip without updating the internal clipboard history.
     */
    @Suppress("UsePropertyAccessSyntax")
    private fun updatePrimaryClipWithoutAffectingHistory(item: ClipboardItem?): ClipboardItem? {
        val prevPrimaryClip = activePrimaryClip.getAndUpdate { item }
        if (imePrefs.clipboard.useInternalClipboard.get()) {
            val syncBehavior = imePrefs.clipboard.syncToSystem.get()
            val clipData = item?.toClipData(context)
            if (clipData != null && syncBehavior.shouldSyncSet) {
                systemClipboardManager.setPrimaryClip(clipData)
            } else if (clipData == null && syncBehavior.shouldSyncClear) {
                systemClipboardManager.clearPrimaryClipAnyApi()
            }
        } else {
            systemClipboardManager.setOrClearPrimaryClip(item?.toClipData(context))
        }
        return prevPrimaryClip
    }

    /**
     * Called by system clipboard when the system primary clip has changed.
     */
    override fun onPrimaryClipChanged() {
        val syncBehavior = imePrefs.clipboard.syncToFloris.get()
        if (!imePrefs.clipboard.useInternalClipboard.get() || syncBehavior != ClipboardSyncBehavior.NO_EVENTS) {
            val systemPrimaryClip = systemClipboardManager.primaryClip
            ioScope.launch {
                val isDuplicate: Boolean
                primaryClipLastFromCallbackGuard.withLock {
                    val a = primaryClipLastFromCallback?.getItemAt(0)
                    val b = systemPrimaryClip?.getItemAt(0)
                    isDuplicate = when {
                        a === b -> true
                        a == null || b == null -> false
                        else -> a.text == b.text && a.uri == b.uri
                    }
                    primaryClipLastFromCallback = systemPrimaryClip
                }
                if (isDuplicate) return@launch

                val internalPrimaryClip = activePrimaryClip.value

                if (systemPrimaryClip == null) {
                    if (syncBehavior.shouldSyncClear) {
                        activePrimaryClip.value = null
                    }
                    return@launch
                }

                if (systemPrimaryClip.getItemAt(0).let { it.text == null && it.uri == null }) {
                    if (syncBehavior.shouldSyncClear) {
                        activePrimaryClip.value = null
                    }
                    return@launch
                }

                if (!syncBehavior.shouldSyncSet) {
                    return@launch
                }

                val isEqual = internalPrimaryClip?.isEqualTo(systemPrimaryClip) == true
                if (!isEqual) {
                    val item = ClipboardItem.fromClipData(context, systemPrimaryClip, cloneUri = true)
                    activePrimaryClip.value = item
                    insertOrMoveBeginning(item)
                }
            }
        }
    }

    /**
     * Adds a new item to the clipboard history (if enabled).
     */
    private fun insertOrMoveBeginning(newItem: ClipboardItem) {
        if (imePrefs.clipboard.historyEnabled.get()) {
            val historyElement = activeHistory.value.all.firstOrNull { item ->
                item.type == ClipboardItemType.TEXT && item.text == newItem.text && item.isSensitive == newItem.isSensitive
            }
            if (historyElement != null) {
                moveToTheBeginning(
                    oldItem = historyElement,
                    newItem = if (historyElement.isPinned) {
                        newItem.copy(isPinned = true)
                    } else {
                        newItem
                    }
                )
            } else {
                insertClip(newItem)
            }
        }
    }

    private fun enforceHistoryLimit(clipHistory: ClipboardHistory) {
        if (imePrefs.clipboard.historySizeLimitEnabled.get()) {
            val nonPinnedItems = clipHistory.recent + clipHistory.other
            val nToRemove = nonPinnedItems.size - imePrefs.clipboard.historySizeLimit.get()
            if (nToRemove > 0) {
                val itemsToRemove = nonPinnedItems.asReversed().filterIndexed { n, _ -> n < nToRemove }
                ioScope.launch {
                    clipHistoryDao?.delete(itemsToRemove)
                }
            }
        }
    }

    private fun enforceExpiryDate(clipHistory: ClipboardHistory) {
        val itemsToRemove = mutableSetOf<ClipboardItem>()
        if (imePrefs.clipboard.historyAutoCleanOldEnabled.get()) {
            val nonPinnedItems = clipHistory.recent + clipHistory.other
            val expiryTime = System.currentTimeMillis() - (imePrefs.clipboard.historyAutoCleanOldAfter.get() * 60 * 1000)
            itemsToRemove.addAll(nonPinnedItems.filter { it.creationTimestampMs < expiryTime })
        }
        if (imePrefs.clipboard.historyAutoCleanSensitiveEnabled.get()) {
            val sensitiveData = clipHistory.all.filter { it.isSensitive }
            val expiryTime = System.currentTimeMillis() - (imePrefs.clipboard.historyAutoCleanSensitiveAfter.get() * 1000)
            itemsToRemove.addAll(sensitiveData.filter { it.creationTimestampMs < expiryTime })
        }
        if (itemsToRemove.isNotEmpty()) {
            ioScope.launch {
                clipHistoryDao?.delete(itemsToRemove.toList())
            }
        }
    }

    private fun moveToTheBeginning(oldItem: ClipboardItem, newItem: ClipboardItem) {
        ioScope.launch {
            clipHistoryDao?.delete(oldItem.id)
            clipHistoryDao?.insert(newItem)
        }
    }

    override fun insertClip(item: ClipboardItem) {
        ioScope.launch {
            val id = clipHistoryDao?.insert(item)
            item.id = id ?: 0
        }
    }

    /**
     * Restore the clipboard history from a [List]
     *
     * @param items the [ClipboardItem] list with the new items
     */
    override fun insertClips(items: List<ClipboardItem>) {
        ioScope.launch {
            val currentHistory = activeHistory.value.all.map { it.copy(id = 0) }
            for (item in items) {
                if (!currentHistory.contains(item.copy(id = 0))) {
                    insertClip(item.copy(id = 0))
                }
            }
        }
    }

    override fun deleteClip(item: ClipboardItem) {
        ioScope.launch {
            clipHistoryDao?.delete(item.id)
            tryOrNull {
                val uri = item.mediaRef?.toAndroidUri()
                if (uri != null) {
                    context.contentResolver.delete(uri, null, null)
                }
            }
        }
    }

    override fun deleteClips(items: List<ClipboardItem>) {
        ioScope.launch {
            for (item in items) {
                item.close(context)
            }
            clipHistoryDao?.delete(items)
        }
    }

    /**
     * Clears all unpinned items from the clipboard history
     */
    override fun deleteAllUnpinnedClips() {
        ioScope.launch {
            for (item in activeHistory.value.unpinned) {
                item.close(context)
            }
            clipHistoryDao?.deleteAllUnpinned()
        }
    }

    /**
     * Clears the full clipboard history
     */
    override fun deleteAllClips() {
        ioScope.launch {
            for (item in activeHistory.value.all) {
                item.close(context)
            }
            clipHistoryDao?.deleteAll()
        }
    }

    override fun pinClip(item: ClipboardItem) {
        ioScope.launch {
            clipHistoryDao?.update(item.copy(isPinned = true))
        }
    }

    override fun unpinClip(item: ClipboardItem) {
        ioScope.launch {
            clipHistoryDao?.update(item.copy(isPinned = false))
        }
    }

    /**
     * Cleans up.
     *
     * Unregisters the system clipboard listener, cancels clipboard clean ups.
     */
    fun close() {
        systemClipboardManager.removePrimaryClipChangedListener(this)
        cleanUpJob.cancel()
    }
}

/**
 * Taken from ClipboardDescription.java from the AOSP
 *
 * Helper to compare two MIME types, where one may be a pattern.
 * @param concreteType A fully-specified MIME type.
 * @param desiredType A desired MIME type that may be a pattern such as * / *.
 * @return Returns true if the two MIME types match.
 */
fun compareMimeTypes(concreteType: String, desiredType: String): Boolean {
    val typeLength = desiredType.length
    if (typeLength == 3 && desiredType == "*/*") {
        return true
    }
    val slashpos = desiredType.indexOf('/')
    if (slashpos > 0) {
        if (typeLength == slashpos + 2 && desiredType[slashpos + 1] == '*') {
            if (desiredType.regionMatches(0, concreteType, 0, slashpos + 1)) {
                return true
            }
        } else if (desiredType == concreteType) {
            return true
        }
    }
    return false
}
