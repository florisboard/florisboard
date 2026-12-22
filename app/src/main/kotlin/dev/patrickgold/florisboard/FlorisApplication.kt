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

package dev.patrickgold.florisboard

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.os.Handler
import android.util.Log
import androidx.core.os.UserManagerCompat
import dev.patrickgold.florisboard.app.AppPreferenceModel
import dev.patrickgold.florisboard.app.AppPreferenceStore
import dev.patrickgold.florisboard.app.NoBackupPreferenceModel
import dev.patrickgold.florisboard.app.NoBackupPreferenceStore
import dev.patrickgold.florisboard.ime.clipboard.AndroidClipboardController
import dev.patrickgold.florisboard.ime.core.SubtypeManager
import dev.patrickgold.florisboard.ime.dictionary.DictionaryManager
import dev.patrickgold.florisboard.ime.keyboard3.ImeController
import dev.patrickgold.florisboard.ime.media.emoji.FlorisEmojiCompat
import dev.patrickgold.florisboard.ime.nlp.NlpManager
import dev.patrickgold.florisboard.ime.text.gestures.GlideTypingManager
import dev.patrickgold.florisboard.ime.theme.ThemeController
import dev.patrickgold.florisboard.lib.crashutility.CrashUtility
import dev.patrickgold.jetpref.datastore.runtime.initAndroid
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.florisboard.ime.ImePreferenceModel
import org.florisboard.ime.ImePreferenceStore
import org.florisboard.ime.devtools.Flog
import org.florisboard.ime.devtools.LogTopic
import org.florisboard.ime.devtools.flogError
import org.florisboard.ime.extension.ExtensionController
import org.florisboard.ime.io.AndroidStorageController
import org.florisboard.ime.theme.SystemThemeMode
import org.florisboard.lib.kotlin.io.deleteContentsRecursively
import org.florisboard.lib.kotlin.tryOrNull
import org.florisboard.libnative.dummyAdd
import java.lang.ref.WeakReference

/**
 * Global weak reference for the [FlorisApplication] class. This is needed as in certain scenarios an application
 * reference is needed, but the Android framework hasn't finished setting up
 */
private var FlorisApplicationReference = WeakReference<FlorisApplication?>(null)

// TODO this class is a mess
@Suppress("unused")
class FlorisApplication : Application() {
    companion object {
        init {
            try {
                System.loadLibrary("fl_native")
            } catch (_: Exception) {
            }
        }

        fun getHack(): FlorisApplication = FlorisApplicationReference.get()!!
    }

    private val mainHandler by lazy { Handler(mainLooper) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val preferenceStoreLoaded = MutableStateFlow(false)

    lateinit var storageController: AndroidStorageController
    lateinit var clipboardController: AndroidClipboardController
    lateinit var extensionController: ExtensionController
    lateinit var imeController: ImeController
    lateinit var themeController: ThemeController

    val glideTypingManager = lazy { GlideTypingManager(this) }
    val nlpManager = lazy { NlpManager(this) }
    val subtypeManager = lazy { SubtypeManager(this) }

    override fun onCreate() {
        super.onCreate()
        FlorisApplicationReference = WeakReference(this)

        try {
            Flog.install(
                isFloggingEnabled = BuildConfig.DEBUG,
                flogTopics = LogTopic.ALL,
                flogLevels = Flog.LEVEL_ALL,
                flogOutputs = Flog.OUTPUT_CONSOLE,
            )
            CrashUtility.install(this)

            storageController = AndroidStorageController(this)
            clipboardController = AndroidClipboardController(this)
            extensionController = ExtensionController(storageController)
            imeController = ImeController(storageController, clipboardController)
            themeController = ThemeController(
                storageController,
                extensionController,
                initialSystemThemeMode = resources.configuration.determineSystemThemeMode(),
            )

            FlorisEmojiCompat.init(this)
            flogError { "dummy result: ${dummyAdd(3,4)}" }

            if (!UserManagerCompat.isUserUnlocked(this)) {
                cacheDir?.deleteContentsRecursively()
                registerReceiver(BootComplete(), IntentFilter(Intent.ACTION_USER_UNLOCKED))
                return
            }

            init()
        } catch (e: Exception) {
            CrashUtility.stageException(e)
            return
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        themeController.activeSystemThemeMode.value = newConfig.determineSystemThemeMode()
    }

    fun init() {
        cacheDir?.deleteContentsRecursively()
        scope.launch {
            // TODO we need to duplicate the old pref file if exists to the new files here to allow migration!
            val resultAppPrefs = AppPreferenceStore.initAndroid(
                context = this@FlorisApplication,
                datastoreName = AppPreferenceModel.NAME,
            )
            Log.i("PREFS", resultAppPrefs.toString())
            val resultNoBackupPrefs = NoBackupPreferenceStore.initAndroid(
                context = this@FlorisApplication,
                datastoreName = NoBackupPreferenceModel.NAME,
            )
            Log.i("PREFS", resultNoBackupPrefs.toString())
            val resultImePrefs = ImePreferenceStore.initAndroid(
                context = this@FlorisApplication,
                datastoreName = ImePreferenceModel.NAME,
            )
            Log.i("PREFS", resultImePrefs.toString())
            preferenceStoreLoaded.value = true
        }
        clipboardController.initializeForContext(this)
        DictionaryManager.init(this)
    }

    private fun Configuration.determineSystemThemeMode(): SystemThemeMode {
        return when (uiMode and Configuration.UI_MODE_NIGHT_MASK) {
            Configuration.UI_MODE_NIGHT_YES -> SystemThemeMode.NIGHT
            Configuration.UI_MODE_NIGHT_NO -> SystemThemeMode.DAY
            else -> SystemThemeMode.UNKNOWN
        }
    }

    private inner class BootComplete : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent == null) return
            if (intent.action == Intent.ACTION_USER_UNLOCKED) {
                try {
                    unregisterReceiver(this)
                } catch (e: Exception) {
                    flogError { e.toString() }
                }
                storageController.notifyUserUnlocked()
                mainHandler.post {
                    init()
                }
            }
        }
    }
}

tailrec fun Context.inferFlorisApplication(): FlorisApplication {
    return when (this) {
        is FlorisApplication -> this
        is ContextWrapper -> when {
            this.baseContext != null -> this.baseContext.inferFlorisApplication()
            else -> FlorisApplicationReference.get()!!
        }
        else -> tryOrNull { this.applicationContext as FlorisApplication } ?: FlorisApplicationReference.get()!!
    }
}

fun Context.appContext() = lazyOf(this.inferFlorisApplication())

fun Context.glideTypingManager() = this.inferFlorisApplication().glideTypingManager

fun Context.nlpManager() = this.inferFlorisApplication().nlpManager

fun Context.subtypeManager() = this.inferFlorisApplication().subtypeManager
