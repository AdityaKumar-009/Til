package com.flivoro.tile8auncher

import android.content.Context
import android.graphics.Matrix
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.flivoro.tile8auncher.features.LauncherFeatureStore
import com.flivoro.tile8auncher.features.LauncherUiMode
import com.flivoro.tile8auncher.features.PhoneBackgroundStyle
import com.flivoro.tile8auncher.ui.phone.inversePhonePhotoProjection
import com.flivoro.tile8auncher.ui.phone.phonePhotoPlane
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PhonePhotoProjectionTest {
    @Test fun wallpaperCoordinatesRemainFixedUnderCombinedTileTransforms() {
        val retreat = phonePhotoPlane(140f, 90f, scale = .88f, translationX = -18f)
        val story = phonePhotoPlane(140f, 90f, scale = .92f, rotationZ = 13f)
        val native = phonePhotoPlane(140f, 90f, scale = 1.6f,
            translationX = 72f, translationY = -31f)
        val press = phonePhotoPlane(140f, 90f, scale = .97f, rotationX = 8f, rotationY = -12f)
        val inverse = inversePhonePhotoProjection(retreat, story, native, press)
        assertNotNull(inverse)
        val composed = Matrix(retreat).apply {
            preConcat(story)
            preConcat(native)
            preConcat(press)
            preConcat(checkNotNull(inverse))
        }
        val original = floatArrayOf(0f, 0f, 30f, 18f, 70f, 45f, 140f, 90f)
        val actual = original.copyOf()
        composed.mapPoints(actual)
        for (i in original.indices) assertEquals(original[i], actual[i], .02f)
    }

    @Test fun accentOnlyBackgroundIsIndependentForBothPhoneModes() {
        val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
        val classic = LauncherUiMode.PHONE_8
        val mobile = LauncherUiMode.MOBILE_10
        val originalClassic = LauncherFeatureStore.backgroundStyle(context, classic)
        val originalMobile = LauncherFeatureStore.backgroundStyle(context, mobile)
        try {
            LauncherFeatureStore.setBackgroundStyle(context, classic, PhoneBackgroundStyle.TILE_PICTURE)
            LauncherFeatureStore.setBackgroundStyle(context, mobile, PhoneBackgroundStyle.NO_WALLPAPER)
            assertEquals(PhoneBackgroundStyle.TILE_PICTURE, LauncherFeatureStore.backgroundStyle(context, classic))
            assertEquals(PhoneBackgroundStyle.NO_WALLPAPER, LauncherFeatureStore.backgroundStyle(context, mobile))
            LauncherFeatureStore.setBackgroundStyle(context, classic, PhoneBackgroundStyle.NO_WALLPAPER)
            LauncherFeatureStore.setBackgroundStyle(context, mobile, PhoneBackgroundStyle.FULL_SCREEN)
            assertEquals(PhoneBackgroundStyle.NO_WALLPAPER, LauncherFeatureStore.backgroundStyle(context, classic))
            assertEquals(PhoneBackgroundStyle.FULL_SCREEN, LauncherFeatureStore.backgroundStyle(context, mobile))
        } finally {
            LauncherFeatureStore.setBackgroundStyle(context, classic, originalClassic)
            LauncherFeatureStore.setBackgroundStyle(context, mobile, originalMobile)
        }
    }
}
