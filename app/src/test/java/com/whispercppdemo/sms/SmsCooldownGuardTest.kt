package com.whispercppdemo.sms

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SmsCooldownGuardTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("sawt_sms_cooldown_v107", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun normalizePhoneKey_normalizesAlgerianFormatsToSameKey() {
        val expected = "0699805369"
        assertEquals(expected, SmsCooldownGuard.normalizePhoneKey("0699805369"))
        assertEquals(expected, SmsCooldownGuard.normalizePhoneKey("+213699805369"))
        assertEquals(expected, SmsCooldownGuard.normalizePhoneKey("213699805369"))
        assertEquals(expected, SmsCooldownGuard.normalizePhoneKey("00213699805369"))
        assertEquals(expected, SmsCooldownGuard.normalizePhoneKey("+213 699-805-369"))
    }

    @Test
    fun normalizePhoneKey_preservesShortServiceCode() {
        assertEquals("63071", SmsCooldownGuard.normalizePhoneKey("63071"))
    }

    @Test
    fun tryAcquire_blocksRepeatWithin120SecondsEvenAcrossFormats() {
        val t0 = 1_796_916_157_079L // مرجع جلسة 0699805369 (_id=784)

        assertTrue(SmsCooldownGuard.tryAcquire(context, "0699805369", nowMs = t0))
        assertFalse(SmsCooldownGuard.tryAcquire(context, "+213699805369", nowMs = t0 + 24_030L))
        assertFalse(SmsCooldownGuard.tryAcquire(context, "0699805369", nowMs = t0 + 119_999L))
    }

    @Test
    fun tryAcquire_allowsAtOrAfter120SecondsBoundary_including0663687196Case() {
        val t0 = 1_770_128_299_792L // مرجع 63071 (_id=340)
        assertTrue(SmsCooldownGuard.tryAcquire(context, "63071", nowMs = t0))
        assertFalse(SmsCooldownGuard.tryAcquire(context, "63071", nowMs = t0 + 106_600L))
        assertTrue(SmsCooldownGuard.tryAcquire(context, "63071", nowMs = t0 + 120_000L))

        val bookingT0 = 1_797_809_620_094L // مرجع 0663687196 (_id=809)
        assertTrue(SmsCooldownGuard.tryAcquire(context, "0663687196", nowMs = bookingT0))
        assertTrue(SmsCooldownGuard.tryAcquire(context, "0663687196", nowMs = bookingT0 + 175_090L))
    }

    @Test
    fun tryAcquire_isolatesDifferentNumbersAndRejectsEmpty() {
        val t0 = 1_796_916_116_879L // مرجع 0673137040 (_id=783)

        assertTrue(SmsCooldownGuard.tryAcquire(context, "0673137040", nowMs = t0))
        assertTrue(SmsCooldownGuard.tryAcquire(context, "0699805369", nowMs = t0 + 5_000L))
        assertFalse(SmsCooldownGuard.tryAcquire(context, "", nowMs = t0 + 10_000L))
        assertFalse(SmsCooldownGuard.tryAcquire(context, "   ", nowMs = t0 + 10_000L))
    }
}
