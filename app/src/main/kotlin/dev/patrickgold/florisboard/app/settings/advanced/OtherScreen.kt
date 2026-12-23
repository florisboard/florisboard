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

package dev.patrickgold.florisboard.app.settings.advanced

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Adb
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import dev.patrickgold.florisboard.R
import dev.patrickgold.florisboard.app.AppPreferenceStore
import dev.patrickgold.florisboard.app.AppTheme
import dev.patrickgold.florisboard.app.LocalNavController
import dev.patrickgold.florisboard.app.Routes
import dev.patrickgold.florisboard.app.components.ScrollableScreenColumn
import dev.patrickgold.florisboard.app.components.SegmentedListColumn
import dev.patrickgold.florisboard.app.enumDisplayEntriesOf
import dev.patrickgold.florisboard.app.components.FlorisScreenNg
import dev.patrickgold.jetpref.datastore.model.collectAsState
import dev.patrickgold.jetpref.datastore.ui.ColorPickerPreference
import dev.patrickgold.jetpref.datastore.ui.ListPreference
import dev.patrickgold.jetpref.datastore.ui.Preference
import dev.patrickgold.jetpref.datastore.ui.SwitchPreference
import dev.patrickgold.jetpref.datastore.ui.isMaterialYou
import dev.patrickgold.jetpref.datastore.ui.listPrefEntries
import org.florisboard.ime.ImePreferenceStore
import org.florisboard.ime.localization.DisplayLanguageNamesIn
import org.florisboard.ime.localization.FlorisLocale
import org.florisboard.ime.resources.ImeRes
import org.florisboard.ime.resources.ic_keyboard_keys
import org.florisboard.lib.android.AndroidVersion
import org.florisboard.lib.compose.stringRes
import org.florisboard.lib.snygg.color.ColorMappings
import org.jetbrains.compose.resources.vectorResource

@Composable
fun OtherScreen() {
    val appPrefs by AppPreferenceStore
    val imePrefs by ImePreferenceStore
    val navController = LocalNavController.current
    val context = LocalContext.current

    FlorisScreenNg(
        title = stringRes(R.string.settings__other__title),
        previewFieldVisible = true,
    ) { contentPadding ->
        ScrollableScreenColumn(contentPadding) {
            SegmentedListColumn {
                val count = 6
                ListPreference(
                    appPrefs.settings.theme,
                    shapes = ListItemDefaults.segmentedShapes(0, count),
                    icon = Icons.Default.Palette,
                    title = stringRes(R.string.pref__other__settings_theme__label),
                    entries = enumDisplayEntriesOf(AppTheme::class),
                )
                ColorPickerPreference(
                    pref = appPrefs.settings.accentColor,
                    shapes = ListItemDefaults.segmentedShapes(1, count),
                    title = stringRes(R.string.pref__other__settings_accent_color__label),
                    defaultValueLabel = stringRes(R.string.action__default),
                    icon = Icons.Default.FormatColorFill,
                    defaultColors = ColorMappings.colors,
                    showAlphaSlider = false,
                    enableAdvancedLayout = true,
                    colorOverride = {
                        if (it.isMaterialYou(context)) {
                            Color.Unspecified
                        } else {
                            it
                        }
                    },
                )
                ListPreference(
                    appPrefs.settings.language,
                    shapes = ListItemDefaults.segmentedShapes(2, count),
                    icon = Icons.Default.Language,
                    title = stringRes(R.string.pref__other__settings_language__label),
                    entries = listPrefEntries {
                        listOf(
                            "auto",
                            "ar",
                            "bg",
                            "bs",
                            "ca",
                            "ckb",
                            "cs",
                            "da",
                            "de",
                            "el",
                            "en",
                            "eo",
                            "es",
                            "fa",
                            "fi",
                            "fr",
                            "hr",
                            "hu",
                            "in",
                            "it",
                            "iw",
                            "ja",
                            "ko-KR",
                            "ku",
                            "lv-LV",
                            "mk",
                            "nds-DE",
                            "nl",
                            "no",
                            "pl",
                            "pt",
                            "pt-BR",
                            "ru",
                            "sk",
                            "sl",
                            "sr",
                            "sv",
                            "tr",
                            "uk",
                            "zgh",
                            "zh-CN",
                        ).map { languageTag ->
                            if (languageTag == "auto") {
                                entry(
                                    key = "auto",
                                    label = stringRes(R.string.settings__system_default),
                                )
                            } else {
                                val displayLanguageNamesIn by imePrefs.localization.displayLanguageNamesIn.collectAsState()
                                val locale = FlorisLocale.fromTag(languageTag)
                                entry(
                                    locale.languageTag(), when (displayLanguageNamesIn) {
                                        DisplayLanguageNamesIn.SYSTEM_LOCALE -> locale.displayName()
                                        DisplayLanguageNamesIn.NATIVE_LOCALE -> locale.displayName(locale)
                                    }
                                )
                            }
                        }
                    },
                )
                SwitchPreference(
                    appPrefs.settings.showAppIcon,
                    shapes = ListItemDefaults.segmentedShapes(3, count),
                    icon = Icons.Default.Preview,
                    title = stringRes(R.string.pref__other__show_app_icon__label),
                    summary = when {
                        AndroidVersion.ATLEAST_API29_Q -> stringRes(R.string.pref__other__show_app_icon__summary_atleast_q)
                        else -> null
                    },
                    enabledIf = { AndroidVersion.ATMOST_API28_P },
                )
                Preference(
                    shapes = ListItemDefaults.segmentedShapes(4, count),
                    icon = vectorResource(ImeRes.drawable.ic_keyboard_keys),
                    title = stringRes(R.string.physical_keyboard__title),
                    onClick = { navController.navigate(Routes.Settings.PhysicalKeyboard) },
                )
                Preference(
                    shapes = ListItemDefaults.segmentedShapes(5, count),
                    icon = Icons.Default.Adb,
                    title = stringRes(R.string.devtools__title),
                    onClick = { navController.navigate(Routes.Devtools.Home) },
                )
            }

            SegmentedListColumn(title = stringRes(R.string.backup_and_restore__title)) {
                val count = 2
                Preference(
                    onClick = { navController.navigate(Routes.Settings.Backup) },
                    shapes = ListItemDefaults.segmentedShapes(0, count),
                    icon = Icons.Default.Archive,
                    title = stringRes(R.string.backup_and_restore__back_up__title),
                    summary = stringRes(R.string.backup_and_restore__back_up__summary),
                )
                Preference(
                    onClick = { navController.navigate(Routes.Settings.Restore()) },
                    shapes = ListItemDefaults.segmentedShapes(1, count),
                    icon = Icons.Default.SettingsBackupRestore,
                    title = stringRes(R.string.backup_and_restore__restore__title),
                    summary = stringRes(R.string.backup_and_restore__restore__summary),
                )
            }
        }
    }
}
