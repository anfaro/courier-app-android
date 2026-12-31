package com.anfaro.courier.core.designsystem.components

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Test

class SheetPresenceTest {

    @Test
    fun refcountBalancesMountsAndGones() {
        val presence = SheetPresenceState(CoroutineScope(Dispatchers.Unconfined))
        presence.onSheetMounted()
        presence.onSheetMounted()
        assertEquals(2, presence.activeSheets)
        presence.onSheetGone()
        assertEquals(1, presence.activeSheets)
        presence.onSheetGone()
        assertEquals(0, presence.activeSheets)
        // Double-gone (e.g. disposal notify after a normal hide) is a no-op.
        presence.onSheetGone()
        assertEquals(0, presence.activeSheets)
    }
}
