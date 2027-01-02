package com.anfaro.courier.core.data.repository

import com.anfaro.courier.core.database.entity.CustomerEntity

/**
 * Singleton placeholder customer representing not-yet-assigned packages
 * in an incoming.
 *
 * A real customer row is required because `session_deliveries.customer_id`
 * is a foreign key to `customers.id` (and sync validates the customer
 * exists). This well-known ID is shared by everyone; the row is created
 * lazily on first use and synced like any customer, then filtered out of
 * customer-facing lists/pickers in the UI layer.
 */
object PlaceholderCustomer {
    const val ID = "PLACEH0"
    const val NAME = "Placeholder"
    const val ADDRESS = "Unassigned packages"

    fun isPlaceholder(customerId: String?): Boolean = customerId == ID

    fun entity(now: Long): CustomerEntity = CustomerEntity(
        id = ID,
        name = NAME,
        address = ADDRESS,
        kind = SystemCustomers.PLACEHOLDER,
        createdAt = now,
        updatedAt = now,
    )
}

/**
 * Customer classification synced with the backend (`customers.kind`).
 * Non-`normal` rows are system buckets: hidden from customer lists,
 * search, pickers, stats, Top Customers, timeline/map pins, visits and
 * auto-geocode — but their deliveries still count toward session
 * totals and salary pay.
 */
object SystemCustomers {
    const val NORMAL = "normal"
    const val PLACEHOLDER = "placeholder"
    const val BACKFILL_UNKNOWN = "backfill_unknown"
    const val BACKFILL_OUT_OF_AREA = "backfill_out_of_area"
    const val BACKFILL_UNCLEAR = "backfill_unclear"
    const val TEMPLATE = "template"

    val BACKFILL_KINDS = listOf(BACKFILL_UNKNOWN, BACKFILL_OUT_OF_AREA, BACKFILL_UNCLEAR)

    fun normalize(kind: String?): String = when (kind) {
        PLACEHOLDER, BACKFILL_UNKNOWN, BACKFILL_OUT_OF_AREA,
        BACKFILL_UNCLEAR, TEMPLATE -> kind
        else -> NORMAL
    }

    fun isSystemKind(kind: String?): Boolean = normalize(kind) != NORMAL

    fun isSystemCustomer(customer: CustomerEntity?): Boolean =
        customer != null && (PlaceholderCustomer.isPlaceholder(customer.id) || isSystemKind(customer.kind))

    fun isSystemId(customerId: String?, kindById: Map<String, String>): Boolean =
        PlaceholderCustomer.isPlaceholder(customerId) ||
            (customerId != null && isSystemKind(kindById[customerId]))

    fun kindById(customers: Iterable<CustomerEntity>): Map<String, String> =
        customers.associate { it.id to normalize(it.kind) }
}
