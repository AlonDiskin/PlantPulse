package com.alon.plantpulse.plantcare.ui.model

import java.io.Serializable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/**
 * UI state for the Watering Reminder screen.
 */
data class WateringReminderEditUiState(
    val plantName: String,
    val customMessage: String,
    val recommendedWatering: String,
    val selectedDate: LocalDate,
    val selectedTime: LocalTime,
    val recurrenceType: RecurrenceType,
    val selectedWeeklyRoutine: Set<DayOfWeek>,
    val selectedFixedInterval: FixedRecurrenceInterval,
    val selectedSoundTitle: String,
    val selectedSoundUri: String,
) : Serializable

enum class RecurrenceType {
    NONE,
    ROUTINE,
    INTERVAL
}

enum class FixedRecurrenceInterval {
    EVERY_WEEK,
    EVERY_TWO_WEEKS,
    EVERY_THREE_WEEKS
}
