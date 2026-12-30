package com.anfaro.courier.core.designsystem.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NavLabelFitTest {

    @Test
    fun wideSlotFitsMeasuredLabelAtFullSize() {
        // Short tab label (~55dp, e.g. "Breakdown") in a ~109dp slot:
        // chip grows to text + padding at full size.
        val (size, chip) = navLabelFit(measuredWidthDp = 55f, slotWidthDp = 109f)
        assertEquals(12.5f, size, 0.001f)
        assertEquals(79f, chip, 0.001f)
    }

    @Test
    fun longLabelInWideSlotShrinksProportionally() {
        // ~100dp label ("Salary breakdown") in a ~109dp slot: cap 101dp,
        // available text 77dp -> 12.5 * 77/100 ≈ 9.6sp, chip at cap.
        val (size, chip) = navLabelFit(measuredWidthDp = 100f, slotWidthDp = 109f)
        assertEquals(101f, chip, 0.001f)
        assertEquals(9.625f, size, 0.01f)
    }

    @Test
    fun narrowSlotShrinksFontInsteadOfOverflowing() {
        // Admin 5-tab slot ~65dp, cap 57dp; 52dp text needs 76dp.
        val (size, chip) = navLabelFit(measuredWidthDp = 52f, slotWidthDp = 65f)
        assertEquals(57f, chip, 0.001f)
        // available text width = 57-24=33 -> 12.5 * 33/52 ≈ 7.9 -> floor 9.5
        assertEquals(9.5f, size, 0.001f)
    }

    @Test
    fun shortLabelKeepsMinimumChip() {
        val (size, chip) = navLabelFit(measuredWidthDp = 20f, slotWidthDp = 90f)
        assertEquals(12.5f, size, 0.001f)
        assertEquals(52f, chip, 0.001f)
    }

    @Test
    fun chipNeverExceedsSlotCap() {
        val (_, chip) = navLabelFit(measuredWidthDp = 500f, slotWidthDp = 80f)
        assertTrue(chip <= 72f)
    }
}
