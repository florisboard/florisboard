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

package dev.patrickgold.florisboard.app

import androidx.compose.ui.graphics.Color
import dev.patrickgold.florisboard.app.settings.theme.ThemeEditorDisplayKbdAfterDialog
import dev.patrickgold.florisboard.app.settings.theme.ThemeEditorLevel
import dev.patrickgold.jetpref.datastore.annotations.Preferences
import dev.patrickgold.jetpref.datastore.jetprefDataStoreOf
import dev.patrickgold.jetpref.datastore.model.PreferenceMigrationEntry
import dev.patrickgold.jetpref.datastore.model.PreferenceModel
import dev.patrickgold.jetpref.material.ui.ColorRepresentation
import org.florisboard.ime.ColorPreferenceSerializer

val AppPreferenceStore = jetprefDataStoreOf(AppPreferenceModel::class)

@Preferences
abstract class AppPreferenceModel : PreferenceModel() {
    companion object {
        const val NAME = "fl-app-prefs"
    }

    val settings = Settings()
    inner class Settings {
        val theme = enum(
            key = "settings__theme",
            default = AppTheme.AUTO,
        )
        val accentColor = custom(
            key = "settings__accent_color",
            default = Color.Unspecified,
            serializer = ColorPreferenceSerializer,
        )
        val language = string(
            key = "settings__language",
            default = "auto",
        )
        val showAppIcon = boolean(
            key = "settings__show_app_icon",
            default = true,
        )
    }

    val themeEditor = ThemeEditor()
    inner class ThemeEditor {
        val colorRepresentation = enum(
            key = "theme_editor__color_representation",
            default = ColorRepresentation.HEX,
        )
        val displayKbdAfterDialogs = enum(
            key = "theme_editor__display_kbd_after_dialogs",
            default = ThemeEditorDisplayKbdAfterDialog.REMEMBER,
        )
        val level = enum(
            key = "theme_editor__level",
            default = ThemeEditorLevel.ADVANCED,
        )
    }

    override fun migrate(entry: PreferenceMigrationEntry): PreferenceMigrationEntry {
        return when (entry.key) {

            // Migrate pre app/ime pref split keys
            // Keep migration rule until: 0.8 dev cycle
            "other__settings_theme" -> {
                entry.transform(key = "settings__theme")
            }
            "other__accent_color" -> {
                entry.transform(key = "settings__accent_color")
            }
            "other__settings_language" -> {
                entry.transform(key = "settings__language")
            }
            "other__show_app_icon" -> {
                entry.transform(key = "settings__show_app_icon")
            }
            "theme__editor_color_representation" -> {
                entry.transform(key = "theme_editor__color_representation")
            }
            "theme__editor_display_kbd_after_dialogs" -> {
                entry.transform(key = "theme_editor__display_kbd_after_dialogs")
            }
            "theme__editor_level" -> {
                entry.transform(key = "theme_editor__level")
            }

            // Default: keep entry
            else -> entry.keepAsIs()
        }
    }
}
