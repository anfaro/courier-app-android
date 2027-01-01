package com.anfaro.courier.core.data

import com.anfaro.courier.core.data.repository.PlaceholderCustomer
import com.anfaro.courier.core.data.repository.SystemCustomers
import com.anfaro.courier.core.data.repository.SessionRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionDeliveryGuardTest {
    @Test
    fun deliveredAndReturnedAreTerminal() {
        assertTrue(SessionRepository.isTerminalStatus(SessionRepository.STATUS_DELIVERED))
        assertTrue(SessionRepository.isTerminalStatus(SessionRepository.STATUS_RETURNED))
        assertFalse(SessionRepository.isTerminalStatus(SessionRepository.STATUS_PENDING))
        assertFalse(SessionRepository.isTerminalStatus(SessionRepository.STATUS_RESCHEDULED))
    }

    @Test
    fun terminalDeliveriesCannotChangeStatusOrPackages() {
        assertFalse(
            SessionRepository.canModifyDelivery("delivered", "pending", "2", "2"),
        )
        assertFalse(
            SessionRepository.canModifyDelivery("returned", "delivered", "1", "1"),
        )
        assertFalse(
            SessionRepository.canModifyDelivery("delivered", "delivered", "2", "3"),
        )
        // Identical values are a no-op and stay allowed.
        assertTrue(
            SessionRepository.canModifyDelivery("delivered", "delivered", "2", "2"),
        )
    }

    @Test
    fun nonTerminalDeliveriesCanChange() {
        assertTrue(SessionRepository.canModifyDelivery("pending", "delivered", "2", "2"))
        assertTrue(SessionRepository.canModifyDelivery("pending", "returned", "2", "2"))
        assertTrue(SessionRepository.canModifyDelivery("rescheduled", "delivered", "1", "2"))
    }

    @Test
    fun geocodeCapturedOnlyForNewDeliveredWithoutPinWhenEnabled() {
        assertTrue(
            SessionRepository.shouldCaptureGeocode("delivered", "pending", true, false),
        )
        assertTrue(
            SessionRepository.shouldCaptureGeocode("delivered", "rescheduled", true, false),
        )
        assertFalse(
            SessionRepository.shouldCaptureGeocode("delivered", "pending", false, false),
        )
        // A known-accurate pin needs no capture, and manual pins never do.
        assertFalse(
            SessionRepository.shouldCaptureGeocode(
                "delivered", "pending", true, true,
                existingAccuracy = 20, geocodeSource = "auto",
            ),
        )
        assertFalse(
            SessionRepository.shouldCaptureGeocode(
                "delivered", "pending", true, true,
                existingAccuracy = 4000, geocodeSource = "manual",
            ),
        )
        // Unknown-accuracy legacy pins are eligible for correction.
        assertTrue(
            SessionRepository.shouldCaptureGeocode("delivered", "pending", true, true),
        )
        assertFalse(
            SessionRepository.shouldCaptureGeocode("delivered", "delivered", true, false),
        )
        assertFalse(
            SessionRepository.shouldCaptureGeocode("returned", "pending", true, false),
        )
    }

    @Test
    fun assignmentCountsMustBeWithinPlaceholder() {
        assertTrue(SessionRepository.isValidAssignment(1, 60))
        assertTrue(SessionRepository.isValidAssignment(2, 60))
        assertTrue(SessionRepository.isValidAssignment(60, 60))
        assertFalse(SessionRepository.isValidAssignment(0, 60))
        assertFalse(SessionRepository.isValidAssignment(61, 60))
        assertFalse(SessionRepository.isValidAssignment(1, 0))
    }

    @Test
    fun placeholderIdIsSevenChars() {
        assertTrue(PlaceholderCustomer.ID.length == 7)
        assertTrue(PlaceholderCustomer.isPlaceholder(PlaceholderCustomer.ID))
        assertTrue(SystemCustomers.isSystemKind("backfill_unknown"))
        assertTrue(SystemCustomers.isSystemKind("placeholder"))
        assertFalse(SystemCustomers.isSystemKind("normal"))
        assertFalse(SystemCustomers.isSystemKind(null))
        assertEquals("normal", SystemCustomers.normalize("bogus"))
        assertFalse(PlaceholderCustomer.isPlaceholder("ABC1234"))
        // Server requires a non-blank address on customer payloads.
        assertTrue(PlaceholderCustomer.ADDRESS.isNotBlank())
        assertTrue(PlaceholderCustomer.entity(0L).address.isNotBlank())
    }

    @Test
    fun splitCountsMustBePartial() {
        assertTrue(SessionRepository.isValidSplit(1, 3))
        assertTrue(SessionRepository.isValidSplit(2, 3))
        assertFalse(SessionRepository.isValidSplit(0, 3))
        assertFalse(SessionRepository.isValidSplit(3, 3))
        assertFalse(SessionRepository.isValidSplit(4, 3))
        assertFalse(SessionRepository.isValidSplit(1, 1))
    }

    @Test
    fun `auto geocode captures when no pin and skips manual pins`() {
        assertTrue(
            SessionRepository.shouldCaptureGeocode(
                targetStatus = "delivered", previousStatus = "pending",
                geocodeEnabled = true, hasPin = false,
            ),
        )
        assertFalse(
            SessionRepository.shouldCaptureGeocode(
                targetStatus = "delivered", previousStatus = "pending",
                geocodeEnabled = true, hasPin = true,
                existingAccuracy = 10, geocodeSource = "manual",
            ),
        )
    }

    @Test
    fun `statusAt stamps on entering a non-pending status`() {
        assertEquals(1000L, SessionRepository.resolveStatusAt("pending", "delivered", null, 1000L))
        assertEquals(1000L, SessionRepository.resolveStatusAt("pending", "returned", null, 1000L))
        assertEquals(1000L, SessionRepository.resolveStatusAt("rescheduled", "delivered", 500L, 1000L))
    }

    @Test
    fun `statusAt preserves on package-only edits and clears back to pending`() {
        // Package-only edit while status is unchanged keeps the stamp.
        assertEquals(500L, SessionRepository.resolveStatusAt("delivered", "delivered", 500L, 1000L))
        // Legacy row without a stamp gets one now rather than staying null.
        assertEquals(1000L, SessionRepository.resolveStatusAt("delivered", "delivered", null, 1000L))
        assertNull(SessionRepository.resolveStatusAt("rescheduled", "pending", 500L, 1000L))
        assertNull(SessionRepository.resolveStatusAt("pending", "pending", null, 1000L))
    }

    @Test
    fun `auto geocode correction requires clearly better accuracy`() {
        // Coarse stored pin (4000m) + good new fix (50m) -> accept.
        assertTrue(
            SessionRepository.isAcceptableAutoFix(
                hasPin = true, existingAccuracy = 4000,
                geocodeSource = "auto", newAccuracy = 50,
            ),
        )
        // Coarse new fix over a decent stored pin -> reject.
        assertFalse(
            SessionRepository.isAcceptableAutoFix(
                hasPin = true, existingAccuracy = 40,
                geocodeSource = "auto", newAccuracy = 3000,
            ),
        )
        // Manual pin is never replaced.
        assertFalse(
            SessionRepository.isAcceptableAutoFix(
                hasPin = true, existingAccuracy = 4000,
                geocodeSource = "manual", newAccuracy = 10,
            ),
        )
        // Unknown-accuracy fix over an existing pin -> reject.
        assertFalse(
            SessionRepository.isAcceptableAutoFix(
                hasPin = true, existingAccuracy = 4000,
                geocodeSource = "auto", newAccuracy = null,
            ),
        )
    }
}
