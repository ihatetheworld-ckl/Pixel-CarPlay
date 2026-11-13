package com.shilapi.xcertplay

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import androidx.core.content.ContextCompat
import com.shilapi.xcertplay.host.R
import com.shilapi.xcertplay.orchestration.WirelessHotspotMode
import java.io.ByteArrayOutputStream

/** Local Pixel 9 Pro experiment. Existing preferences remain editable after first launch. */
internal object PixelCarPlayProfile {
    const val INITIAL_VIDEO_DELAY_MILLIS = 50
    fun matches(device: String = Build.DEVICE): Boolean = device == "caiman"

    // A centred rectangular viewport clears the camera and both physical rounded ends.
    // The video and gesture layers share these bounds, preserving touch coordinates.
    fun sideInset(windowWidth: Int, cutoutLeft: Int, cutoutRight: Int): Int =
        maxOf(0, cutoutLeft, cutoutRight).coerceAtMost(windowWidth.coerceAtLeast(0) / 4)

    fun applyDefaults(context: Context) {
        if (!matches()) return
        val profile = context.getSharedPreferences("pixel_carplay_profile", Context.MODE_PRIVATE)
        if (profile.getBoolean("initialized_pixel60_v1", false)) return
        AirPlayPersistence.saveFps(context, 60)
        AirPlayPersistence.saveDisplayScalePercent(context, 60)
        AirPlayPersistence.saveWidthPhysicalMm(context, 180)
        AirPlayPersistence.saveMediaBufferMillis(context, wireless = true, millis = 1000)
        AirPlayPersistence.saveMediaBufferMillis(context, wireless = false, millis = 300)
        AirPlayPersistence.saveWirelessHotspotMode(context, WirelessHotspotMode.WIFI_P2P)
        // Channel 44 was rejected on this Pixel; 149 has established a verified 5 GHz group.
        AirPlayPersistence.saveWifiP2pPreferredChannel(context, 149)
        AirPlayPersistence.saveDirectVideoOutput(context, true)
        AirPlayPersistence.saveSmoothVideo(context, true)
        AirPlayPersistence.saveFpsCounter(context, false)
        AirPlayPersistence.saveManufacturer(context, "Google")
        AirPlayPersistence.saveModel(context, "Pixel 9 Pro")
        AirPlayPersistence.saveOemLabel(context, "Pixel")
        runCatching {
            val icon = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
            ContextCompat.getDrawable(context, R.drawable.ic_carplay)?.let { drawable ->
                drawable.setBounds(0, 0, icon.width, icon.height)
                drawable.draw(Canvas(icon))
                ByteArrayOutputStream().use { output ->
                    icon.compress(Bitmap.CompressFormat.PNG, 100, output)
                    AirPlayPersistence.saveCustomAirPlayIcon(context, output.toByteArray())
                }
            }
            icon.recycle()
        }
        profile.edit().putBoolean("initialized_pixel60_v1", true).apply()
    }
}
