package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.media.MediaImportHelper
import com.example.monetization.AdMonetizationStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.Date

@RunWith(RobolectricTestRunner::class)
class VideoAspectAndMonetizationTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("mostazafake_monetization_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        AdMonetizationStore.resetForTesting()
    }

    @Test
    fun computeDisplayAspectRatio_swapsWidthAndHeightOn90And270Rotation() {
        val portrait90 = MediaImportHelper.computeDisplayAspectRatio(1920, 1080, 90)
        assertNotNull(portrait90)
        assertEquals(9f / 16f, portrait90!!, 0.001f)

        val portrait270 = MediaImportHelper.computeDisplayAspectRatio(1920, 1080, 270)
        assertNotNull(portrait270)
        assertEquals(9f / 16f, portrait270!!, 0.001f)

        val landscape0 = MediaImportHelper.computeDisplayAspectRatio(1920, 1080, 0)
        assertNotNull(landscape0)
        assertEquals(16f / 9f, landscape0!!, 0.001f)

        val landscape180 = MediaImportHelper.computeDisplayAspectRatio(1920, 1080, 180)
        assertNotNull(landscape180)
        assertEquals(16f / 9f, landscape180!!, 0.001f)

        assertNull(MediaImportHelper.computeDisplayAspectRatio(0, 1080, 90))
        assertNull(MediaImportHelper.computeDisplayAspectRatio(1920, -10, 0))
    }

    @Test
    fun computeMediaBubbleAspectRatio_preservesNaturalOrientationAndClampsExtremes() {
        assertEquals(9f / 16f, MediaImportHelper.computeMediaBubbleAspectRatio(1080, 1920), 0.01f)
        assertEquals(16f / 9f, MediaImportHelper.computeMediaBubbleAspectRatio(1920, 1080), 0.01f)
        assertEquals(0.56f, MediaImportHelper.computeMediaBubbleAspectRatio(400, 2000), 0.001f)
        assertEquals(1.78f, MediaImportHelper.computeMediaBubbleAspectRatio(3000, 400), 0.001f)
        assertEquals(4f / 3f, MediaImportHelper.computeMediaBubbleAspectRatio(0, 0), 0.001f)
    }

    @Test
    fun adMonetizationStore_persistsPermanentRemovalAcrossReinitialization() {
        AdMonetizationStore.ensureInitialized(context)
        val initial = AdMonetizationStore.state.value
        assertFalse(initial.adsRemoved)
        assertTrue(AdMonetizationStore.shouldShowBanner(initial))
        assertEquals("0,02 €", initial.priceLabel)

        val updated = AdMonetizationStore.unlockAdFreePermanently(context, Date(1_766_000_000_000L))
        assertTrue(updated.adsRemoved)
        assertFalse(AdMonetizationStore.shouldShowBanner(updated))
        assertNotNull(updated.purchasedAtIso)

        // Simulate app restart
        AdMonetizationStore.resetForTesting()
        AdMonetizationStore.ensureInitialized(context)
        val reloaded = AdMonetizationStore.state.value
        assertTrue(reloaded.adsRemoved)
        assertFalse(AdMonetizationStore.shouldShowBanner(reloaded))
        assertEquals(updated.purchasedAtIso, reloaded.purchasedAtIso)
    }
}
