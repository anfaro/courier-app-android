package com.anfaro.courier.core.data.model

/**
 * One located, recorded stop of a finalized session day, in
 * chronological order, for the Map History screen. Built from the
 * session timeline derivation in feature:sessions; consumed by
 * feature:map. Coordinates come from the customer's pin — stops
 * without a valid pin (placeholder, missing/invalid coordinates)
 * never appear here.
 */
data class TimelineMapStop(
    val stopIndex: Int,
    val customerId: String,
    val customerName: String,
    val latitude: Double,
    val longitude: Double,
    /** Raw delivery status value (pending/delivered/returned/rescheduled). */
    val status: String,
    /** Epoch millis when the delivery entered its current status. */
    val statusAt: Long,
    val packages: Int,
    /** Minutes from the previous recorded stop, null for the first. */
    val legMinutes: Long?,
    /** Straight-line km from the previous recorded stop, null when the
     *  previous stop had no pin (or for the first stop). */
    val legKm: Double?,
    /**
     * True when the road line must break before this stop: the previous
     * recorded stop had no pin, so this stop is not road-connected to
     * the one before it in the located sequence.
     */
    val breakBefore: Boolean = false,
)

/** Map History payload for one finalized session day. */
data class TimelineMapData(
    val sessionId: String?,
    /** Pre-formatted session date label for the map app bar subtitle. */
    val sessionDateLabel: String,
    /**
     * Straight-line total distance label (e.g. "≈42.5 km") matching the
     * Day Timeline summary, or null when no leg has both pins.
     */
    val totalDistanceLabel: String? = null,
    val stops: List<TimelineMapStop>,
    /** Recorded stops with a usable pin (= stops.size). */
    val locatedStops: Int,
    /** All recorded stops of the day, located or not. */
    val recordedStops: Int,
)
