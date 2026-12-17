package com.valry.app.data.local.dao

/**
 * Selects only the items whose preceding IGNORE insert returned `-1L` (primary key or unique
 * conflict), so Room DAOs can update existing rows in-place without triggering SQLite
 * `INSERT OR REPLACE` cascade/restrict foreign-key violations.
 */
internal fun <T> itemsToUpdateAfterIgnore(
    items: List<T>,
    insertResults: List<Long>,
): List<T> = items.filterIndexed { index, _ -> insertResults.getOrNull(index) == -1L }
