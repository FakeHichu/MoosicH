package com.moosich.player.repository

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import androidx.core.content.ContextCompat
import com.moosich.player.model.SkinConfig
import java.util.Calendar
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

enum class SkinRule { Day, Night, Headphones }

data class SkinSelection(
    val skin: SkinConfig,
    val targets: Map<SkinRule, String>,
    val paused: Boolean,
    val applied: SkinRule?,
    val usesDefault: Boolean = false
)

internal fun selectSkinRule(
    hour: Int,
    connected: Boolean,
    targets: Map<SkinRule, String>,
    paused: Boolean
): SkinRule? {
    if (paused) return null
    if (connected && SkinRule.Headphones in targets) return SkinRule.Headphones
    val period = if (hour in 7..18) SkinRule.Day else SkinRule.Night
    return period.takeIf { it in targets }
}

internal fun Context.localHour() = callbackFlow<Int> {
    fun refresh() = trySend(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
    val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) { refresh() }
    }
    val filter = IntentFilter(Intent.ACTION_TIME_TICK).apply {
        addAction(Intent.ACTION_TIME_CHANGED)
        addAction(Intent.ACTION_TIMEZONE_CHANGED)
    }
    ContextCompat.registerReceiver(this@localHour, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    refresh()
    awaitClose { unregisterReceiver(receiver) }
}.distinctUntilChanged()

internal fun Context.headphonesConnected() = callbackFlow<Boolean> {
    val audio = requireNotNull(getSystemService(AudioManager::class.java))
    fun refresh() {
        trySend(audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any {
            when (it.type) {
                AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLUETOOTH_SCO, AudioDeviceInfo.TYPE_BLE_HEADSET -> true
                else -> false
            }
        })
    }
    val callback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) = refresh()
        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) = refresh()
    }
    audio.registerAudioDeviceCallback(callback, null)
    refresh()
    awaitClose { audio.unregisterAudioDeviceCallback(callback) }
}.distinctUntilChanged()
