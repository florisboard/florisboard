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

package dev.patrickgold.florisboard.app.settings.clipboard

import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.Composable
import dev.patrickgold.florisboard.R
import dev.patrickgold.florisboard.app.components.ScrollableScreenColumn
import dev.patrickgold.florisboard.app.components.SegmentedListColumn
import dev.patrickgold.florisboard.app.enumDisplayEntriesOf
import dev.patrickgold.florisboard.app.components.FlorisScreenNg
import dev.patrickgold.jetpref.datastore.ui.DialogSliderPreference
import dev.patrickgold.jetpref.datastore.ui.ExperimentalJetPrefDatastoreUi
import dev.patrickgold.jetpref.datastore.ui.ListPreference
import dev.patrickgold.jetpref.datastore.ui.SwitchPreference
import org.florisboard.ime.ImePreferenceStore
import org.florisboard.ime.clipboard.ClipboardHistory
import org.florisboard.ime.clipboard.ClipboardSyncBehavior
import org.florisboard.lib.android.AndroidVersion
import org.florisboard.lib.compose.pluralsRes
import org.florisboard.lib.compose.stringRes

@OptIn(ExperimentalJetPrefDatastoreUi::class)
@Composable
fun ClipboardScreen() {
    val imePrefs by ImePreferenceStore

    FlorisScreenNg(
        title = stringRes(R.string.settings__clipboard__title),
        previewFieldVisible = true,
    ) { contentPadding ->
        ScrollableScreenColumn(contentPadding) {
            SegmentedListColumn {
                val count = 3
                SwitchPreference(
                    imePrefs.clipboard.useInternalClipboard,
                    shapes = ListItemDefaults.segmentedShapes(0, count),
                    title = stringRes(R.string.pref__clipboard__use_internal_clipboard__label),
                    summary = stringRes(R.string.pref__clipboard__use_internal_clipboard__summary),
                )
                ListPreference(
                    imePrefs.clipboard.syncToFloris,
                    shapes = ListItemDefaults.segmentedShapes(1, count),
                    title = stringRes(R.string.pref__clipboard__sync_from_system_clipboard__label),
                    entries = enumDisplayEntriesOf(ClipboardSyncBehavior::class),
                    enabledIf = { imePrefs.clipboard.useInternalClipboard isEqualTo true },
                )
                ListPreference(
                    imePrefs.clipboard.syncToSystem,
                    shapes = ListItemDefaults.segmentedShapes(2, count),
                    title = stringRes(R.string.pref__clipboard__sync_to_system_clipboard__label),
                    entries = enumDisplayEntriesOf(ClipboardSyncBehavior::class),
                    enabledIf = { imePrefs.clipboard.useInternalClipboard isEqualTo true },
                )
            }

            SegmentedListColumn(title = stringRes(R.string.pref__clipboard__group_clipboard_suggestion__label)) {
                val count = 2
                SwitchPreference(
                    imePrefs.clipboard.suggestionEnabled,
                    shapes = ListItemDefaults.segmentedShapes(0, count),
                    title = stringRes(R.string.pref__clipboard__suggestion_enabled__label),
                    summary = stringRes(R.string.pref__clipboard__suggestion_enabled__summary),
                )
                DialogSliderPreference(
                    imePrefs.clipboard.suggestionTimeout,
                    shapes = ListItemDefaults.segmentedShapes(1, count),
                    title = stringRes(R.string.pref__clipboard__suggestion_timeout__label),
                    valueLabel = { stringRes(R.string.pref__clipboard__suggestion_timeout__summary, "v" to it) },
                    min = 30,
                    max = 300,
                    stepIncrement = 5,
                    enabledIf = { imePrefs.clipboard.suggestionEnabled isEqualTo true },
                )
            }

            SegmentedListColumn(title = stringRes(R.string.pref__clipboard__group_clipboard_history__label)) {
                val countOffset = if (AndroidVersion.ATLEAST_API33_T) 3 else 0
                val count = 9 + countOffset
                SwitchPreference(
                    imePrefs.clipboard.historyEnabled,
                    shapes = ListItemDefaults.segmentedShapes(0, count),
                    title = stringRes(R.string.pref__clipboard__enable_clipboard_history__label),
                    summary = stringRes(R.string.pref__clipboard__enable_clipboard_history__summary),
                )
                DialogSliderPreference(
                    primaryPref = imePrefs.clipboard.historyNumGridColumnsPortrait,
                    secondaryPref = imePrefs.clipboard.historyNumGridColumnsLandscape,
                    shapes = ListItemDefaults.segmentedShapes(1, count),
                    title = stringRes(R.string.pref__clipboard__num_history_grid_columns__label),
                    primaryLabel = stringRes(R.string.screen_orientation__portrait),
                    secondaryLabel = stringRes(R.string.screen_orientation__landscape),
                    valueLabel = { numGridColumns ->
                        if (numGridColumns == ClipboardHistory.NUM_GRID_COLUMNS_AUTO) {
                            stringRes(R.string.general__auto)
                        } else {
                            numGridColumns.toString()
                        }
                    },
                    min = 0,
                    max = 10,
                    stepIncrement = 1,
                    enabledIf = { imePrefs.clipboard.historyEnabled isEqualTo true },
                )
                SwitchPreference(
                    imePrefs.clipboard.historyAutoCleanOldEnabled,
                    shapes = ListItemDefaults.segmentedShapes(2, count),
                    title = stringRes(R.string.pref__clipboard__clean_up_old__label),
                    enabledIf = { imePrefs.clipboard.historyEnabled isEqualTo true },
                )
                DialogSliderPreference(
                    imePrefs.clipboard.historyAutoCleanOldAfter,
                    shapes = ListItemDefaults.segmentedShapes(3, count),
                    title = stringRes(R.string.pref__clipboard__clean_up_after__label),
                    valueLabel = { pluralsRes(R.plurals.unit__minutes__written, it, "v" to it) },
                    min = 0,
                    max = 120,
                    stepIncrement = 5,
                    enabledIf = { imePrefs.clipboard.historyEnabled isEqualTo true && imePrefs.clipboard.historyAutoCleanOldEnabled isEqualTo true },
                )
                if (AndroidVersion.ATLEAST_API33_T) {
                    SwitchPreference(
                        imePrefs.clipboard.historyAutoCleanSensitiveEnabled,
                        shapes = ListItemDefaults.segmentedShapes(4, count),
                        title = stringRes(R.string.pref__clipboard__auto_clean_sensitive__label),
                        enabledIf = { imePrefs.clipboard.historyEnabled isEqualTo true },
                    )
                    DialogSliderPreference(
                        imePrefs.clipboard.historyAutoCleanSensitiveAfter,
                        shapes = ListItemDefaults.segmentedShapes(5, count),
                        title = stringRes(R.string.pref__clipboard__auto_clean_sensitive_after__label),
                        valueLabel = { pluralsRes(R.plurals.unit__seconds__written, it, "v" to it) },
                        min = 0,
                        max = 300,
                        stepIncrement = 10,
                        enabledIf = { imePrefs.clipboard.historyEnabled isEqualTo true && imePrefs.clipboard.historyAutoCleanSensitiveEnabled isEqualTo true },
                    )
                    SwitchPreference(
                        imePrefs.clipboard.historyShowSensitiveEnabled,
                        shapes = ListItemDefaults.segmentedShapes(6, count),
                        title = stringRes(R.string.pref__clipboard__show_sensitive__label),
                        summary = stringRes(R.string.pref__clipboard__show_sensitive__summary),
                        enabledIf = { imePrefs.clipboard.historyEnabled isEqualTo true || imePrefs.clipboard.suggestionEnabled isEqualTo true },
                    )
                }
                SwitchPreference(
                    imePrefs.clipboard.historySizeLimitEnabled,
                    shapes = ListItemDefaults.segmentedShapes(4 + countOffset, count),
                    title = stringRes(R.string.pref__clipboard__limit_history_size__label),
                    enabledIf = { imePrefs.clipboard.historyEnabled isEqualTo true },
                )
                DialogSliderPreference(
                    imePrefs.clipboard.historySizeLimit,
                    shapes = ListItemDefaults.segmentedShapes(5 + countOffset, count),
                    title = stringRes(R.string.pref__clipboard__max_history_size__label),
                    valueLabel = { pluralsRes(R.plurals.unit__items__written, it, "v" to it) },
                    min = 5,
                    max = 100,
                    stepIncrement = 5,
                    enabledIf = { imePrefs.clipboard.historyEnabled isEqualTo true && imePrefs.clipboard.historySizeLimitEnabled isEqualTo true },
                )

                SwitchPreference(
                    imePrefs.clipboard.historyHideOnPaste,
                    shapes = ListItemDefaults.segmentedShapes(6 + countOffset, count),
                    title = stringRes(R.string.pref__clipboard__history_hide_on_paste__label),
                    enabledIf = { imePrefs.clipboard.historyEnabled isEqualTo true }
                )
                SwitchPreference(
                    imePrefs.clipboard.historyHideOnNextTextField,
                    shapes = ListItemDefaults.segmentedShapes(7 + countOffset, count),
                    title = stringRes(R.string.pref__clipboard__history_hide_on_next_text_field__label),
                    enabledIf = { imePrefs.clipboard.historyEnabled isEqualTo true }
                )

                SwitchPreference(
                    imePrefs.clipboard.clearPrimaryClipAffectsHistoryIfUnpinned,
                    shapes = ListItemDefaults.segmentedShapes(8 + countOffset, count),
                    title = stringRes(R.string.pref__clipboard__clear_primary_clip_affects_history_if_unpinned__label),
                    summary = stringRes(R.string.pref__clipboard__clear_primary_clip_affects_history_if_unpinned__summary),
                    enabledIf = { imePrefs.clipboard.historyEnabled isEqualTo true },
                )
            }
        }
    }
}
