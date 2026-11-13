package com.shilapi.xcertplay

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowBuild
import com.shilapi.xcertplay.orchestration.WirelessHotspotMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], manifest = Config.NONE)
class PixelCarPlayProfileTest {
    @Test fun stableSixtyProfileMigratesOnceAndThenPreservesUserAdjustments() {
        ShadowBuild.setDevice("caiman")
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("pixel_carplay_profile", 0).edit()
            .putBoolean("initialized_v1", true).commit()
        AirPlayPersistence.saveFps(context, 120)
        AirPlayPersistence.saveWirelessHotspotMode(context, WirelessHotspotMode.LOCAL_ONLY_HOTSPOT)
        PixelCarPlayProfile.applyDefaults(context)
        assertEquals(60, AirPlayPersistence.loadFps(context))
        assertEquals(WirelessHotspotMode.WIFI_P2P, AirPlayPersistence.loadWirelessHotspotMode(context))
        assertTrue(AirPlayPersistence.loadSmoothVideo(context))
        assertTrue(AirPlayPersistence.loadDirectVideoOutput(context))
        assertEquals(1000, AirPlayPersistence.loadMediaBufferMillis(context, wireless = true))
        AirPlayPersistence.saveFps(context, 30)
        AirPlayPersistence.saveSmoothVideo(context, false)
        PixelCarPlayProfile.applyDefaults(context)
        assertEquals(30, AirPlayPersistence.loadFps(context))
        assertFalse(AirPlayPersistence.loadSmoothVideo(context))
    }

    @Test fun profileOnlyMatchesTheIntendedPixel() {
        assertTrue(PixelCarPlayProfile.matches("caiman"))
        assertFalse(PixelCarPlayProfile.matches("cheetah"))
        assertFalse(PixelCarPlayProfile.matches("geely_fx11"))
    }

    @Test fun bothLandscapeRotationsClearCameraAndKeepTouchViewportCentred() {
        assertEquals(204, PixelCarPlayProfile.sideInset(2856, 204, 0))
        assertEquals(204, PixelCarPlayProfile.sideInset(2856, 0, 204))
        assertEquals(2448, 2856 - 2 * PixelCarPlayProfile.sideInset(2856, 204, 0))
        assertEquals(0, PixelCarPlayProfile.sideInset(2856, 0, 0))
        assertEquals(100, PixelCarPlayProfile.sideInset(400, 204, 0))
    }

}
