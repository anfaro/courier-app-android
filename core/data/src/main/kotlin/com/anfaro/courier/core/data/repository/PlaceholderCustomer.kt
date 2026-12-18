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
        createdAt = now,
        updatedAt = now,
    )
}
