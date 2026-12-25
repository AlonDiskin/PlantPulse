package com.alon.plantpulse.usergarden.domain

/**
 * Represents the recommended distance range between plants in a row.
 *
 * @property min The minimum recommended spacing.
 * @property max The maximum recommended spacing.
 */
data class RowSpacing(val min: Int, val max: Int)
