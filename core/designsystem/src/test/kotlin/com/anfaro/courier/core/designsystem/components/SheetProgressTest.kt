package com.anfaro.courier.core.designsystem.components

import org.junit.Assert.assertEquals
import org.junit.Test

class SheetProgressTest {

    @Test
    fun expandedOffsetIsFullProgress() {
        assertEquals(1f, sheetProgressForOffset(500f, 500f, 300), 0.001f)
    }

    @Test
    fun halfwayDownIsHalfProgress() {
        assertEquals(0.5f, sheetProgressForOffset(650f, 500f, 300), 0.001f)
    }

    @Test
    fun fullyHiddenIsZeroAndClampsBeyond() {
        assertEquals(0f, sheetProgressForOffset(800f, 500f, 300), 0.001f)
        assertEquals(0f, sheetProgressForOffset(900f, 500f, 300), 0.001f)
    }

    @Test
    fun aboveExpandedClampsToOne() {
        assertEquals(1f, sheetProgressForOffset(400f, 500f, 300), 0.001f)
    }

    @Test
    fun unknownBaselineReadsFullButTeardownGeometryReadsGone() {
        assertEquals(1f, sheetProgressForOffset(700f, null, 300), 0.001f)
        assertEquals(0f, sheetProgressForOffset(700f, 500f, 0), 0.001f)
    }

    @Test
    fun nanOffsetReadsGoneNotNaN() {
        assertEquals(0f, sheetProgressForOffset(Float.NaN, 500f, 300), 0.001f)
    }
}
