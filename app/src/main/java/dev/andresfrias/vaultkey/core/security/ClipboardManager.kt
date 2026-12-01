package dev.andresfrias.vaultkey.core.security

import android.content.ClipData
import android.content.ClipboardManager as AndroidClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SecureClipboardManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val clipboard =
        context.getSystemService(Context.CLIPBOARD_SERVICE) as AndroidClipboardManager
    private val scope = CoroutineScope(Dispatchers.Main.immediate)
    private var clearJob: Job? = null

    fun copySensitive(label: String, value: String, clearAfterSeconds: Int) {
        val clip = ClipData.newPlainText(label, value).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                description.extras = PersistableBundle().apply {
                    putBoolean("android.content.extra.IS_SENSITIVE", true)
                }
            }
        }
        clipboard.setPrimaryClip(clip)
        scheduleClear(value, clearAfterSeconds)
    }

    fun copy(label: String, value: String) {
        clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
    }

    private fun scheduleClear(expectedValue: String, seconds: Int) {
        clearJob?.cancel()
        if (seconds <= 0) return
        clearJob = scope.launch {
            delay(seconds * 1000L)
            val current = clipboard.primaryClip
                ?.getItemAt(0)
                ?.coerceToText(context)
                ?.toString()
            if (current == expectedValue) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    clipboard.clearPrimaryClip()
                } else {
                    clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
                }
            }
        }
    }
}
