package com.alon.plantpulse.usergarden.domain

/**
 * Represents the soil temperature range required for seeds to germinate.
 *
 * @property min The minimum soil temperature.
 * @property max The maximum soil temperature.
 */
data class GerminationSoilTemp(val min: Int, val max: Int)
