package com.alon.plantpulse.plantcare.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alon.plantpulse.common.application.Result
import com.alon.plantpulse.plantcare.application.model.AlertSettings
import com.alon.plantpulse.plantcare.application.model.NotificationSound
import com.alon.plantpulse.plantcare.application.model.RecurrencePattern
import com.alon.plantpulse.plantcare.application.model.WateringReminderStatus
import com.alon.plantpulse.plantcare.application.model.WateringSchedule
import com.alon.plantpulse.plantcare.application.usecase.CancelWateringReminderUseCase
import com.alon.plantpulse.plantcare.application.usecase.GetWateringReminderStatusUseCase
import com.alon.plantpulse.plantcare.application.usecase.ScheduleWateringReminderUseCase
import com.alon.plantpulse.plantcare.ui.model.FixedRecurrenceInterval
import com.alon.plantpulse.plantcare.ui.model.RecurrenceType
import com.alon.plantpulse.plantcare.ui.model.WateringReminderEditUiState
import com.alon.plantpulse.plantcare.ui.model.WateringReminderStatusUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject

@HiltViewModel
class WateringReminderViewModel @Inject constructor(
    private val getStatusUseCase: GetWateringReminderStatusUseCase,
    private val scheduleUseCase: ScheduleWateringReminderUseCase,
    private val cancelUseCase: CancelWateringReminderUseCase,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    companion object {
        private const val KEY_EDIT_UI_STATE = "watering_reminder_ui_state"
    }

    private val plantId: Int = checkNotNull(savedStateHandle["plantId"])
    private val _statusUiState: MutableLiveData<WateringReminderStatusUiState> = MutableLiveData(initStatusState())
    val statusUiState: LiveData<WateringReminderStatusUiState> = _statusUiState

    // The Source of Truth for the UI, persisted in SavedStateHandle
    private val _editUiState: MutableLiveData<WateringReminderEditUiState> = savedStateHandle.getLiveData(KEY_EDIT_UI_STATE)
    val editUiState: LiveData<WateringReminderEditUiState> = _editUiState

    init {
        viewModelScope.launch {
            getStatusUseCase(plantId).collect { result ->
                when(result) {
                    is Result.Success -> {
                        if (_editUiState.value == null) {
                            // If no edit state exist, seed the initial edit state and update status state accordingly
                            _editUiState.value = initEditState(result.data)

                        }
                        // Sync status
                        updateStatusState {
                            it.copy(isLoading = false, isScheduled = result.data is WateringReminderStatus.Scheduled)
                        }
                    }

                    is Result.Failure -> {
                        updateStatusState {
                            it.copy(isLoading = false, error = result.error)
                        }
                    }
                }
            }
        }
    }

    fun updateMessage(message: String) = updateEditState {
        it.copy(customMessage = message)
    }

    fun updateReminderDate(date: LocalDate) = updateEditState {
        it.copy(selectedDate = date)
    }

    fun updateReminderTime(time: LocalTime) = updateEditState {
        it.copy(selectedTime = time)
    }

    fun updateRecurrenceType(type: RecurrenceType) = updateEditState {
        it.copy(recurrenceType = type)
    }

    fun updateWeeklyRoutine(days: Set<DayOfWeek>) = updateEditState {
        it.copy(selectedWeeklyRoutine = days)
    }

    fun updateFixedInterval(interval: FixedRecurrenceInterval) = updateEditState {
        it.copy(selectedFixedInterval = interval)
    }

    fun updateSound(title: String, uri: String) = updateEditState {
        it.copy(selectedSoundTitle = title, selectedSoundUri = uri)
    }

    fun scheduleReminder() {
        if (!_statusUiState.value!!.isRescheduling) {
            updateStatusState {
                it.copy(isRescheduling = true)
            }
            viewModelScope.launch {
                val schedule = createSchedule()
                when(val res = scheduleUseCase(schedule)) {
                    is Result.Success -> {
                        updateStatusState {
                            it.copy(isRescheduling = false, isScheduled = true)
                        }
                    }
                    is Result.Failure -> {
                        updateStatusState {
                            it.copy(isRescheduling = false, error = res.error)
                        }
                    }
                }
            }
        }
    }

    fun cancelReminder() {
        if (!_statusUiState.value!!.isRescheduling) {
            updateStatusState {
                it.copy(isRescheduling = true)
            }
            viewModelScope.launch {
                when (val res = cancelUseCase(plantId)) {
                    is Result.Success -> {
                        updateStatusState {
                            it.copy(isRescheduling = false, isRescheduled = true)
                        }
                    }
                    is Result.Failure -> {
                        updateStatusState {
                            it.copy(isRescheduling = false,isRescheduled = false, error = res.error)
                        }
                    }
                }
            }
        }
    }

    private fun updateEditState(action: (WateringReminderEditUiState) -> WateringReminderEditUiState) {
        val newState = action(_editUiState.value!!)
        savedStateHandle[KEY_EDIT_UI_STATE] = newState
    }

    private fun updateStatusState(action: (WateringReminderStatusUiState) -> WateringReminderStatusUiState) {
        _statusUiState.value = action(_statusUiState.value!!)
    }

    private fun initStatusState() = WateringReminderStatusUiState()

    private fun initEditState(status: WateringReminderStatus): WateringReminderEditUiState {
        return when (status) {
            is WateringReminderStatus.NotScheduled -> {
                WateringReminderEditUiState(
                    plantName = status.plantName,
                    customMessage = "",
                    recommendedWatering = "Recommended: Every ${status.recommendedFrequency.minDays}-${status.recommendedFrequency.maxDays} days",
                    selectedDate = LocalDate.now(),
                    selectedTime = LocalTime.of(9, 0),
                    recurrenceType = RecurrenceType.NONE,
                    selectedWeeklyRoutine = emptySet(),
                    selectedFixedInterval = FixedRecurrenceInterval.EVERY_WEEK,
                    selectedSoundTitle = status.defaultSound.title,
                    selectedSoundUri = status.defaultSound.uriString
                )
            }

            is WateringReminderStatus.Scheduled -> {
                val schedule = status.schedule
                WateringReminderEditUiState(
                    plantName = schedule.plantName,
                    customMessage = schedule.alertSettings.message,
                    recommendedWatering = "Recommended: Every ${status.recommendedFrequency.minDays}-${status.recommendedFrequency.maxDays} days",
                    selectedDate = schedule.triggerDateTime.toLocalDate(),
                    selectedTime = schedule.triggerDateTime.toLocalTime(),
                    recurrenceType = when (schedule.recurrence) {
                        is RecurrencePattern.None -> RecurrenceType.NONE
                        is RecurrencePattern.WeeklyRoutine -> RecurrenceType.ROUTINE
                        is RecurrencePattern.FixedInterval -> RecurrenceType.INTERVAL
                    },
                    selectedWeeklyRoutine = (schedule.recurrence as? RecurrencePattern.WeeklyRoutine)?.daysOfWeek ?: emptySet(),
                    selectedFixedInterval = when ((schedule.recurrence as? RecurrencePattern.FixedInterval)?.weeksInterval) {
                        RecurrencePattern.WeekOffset.EVERY_WEEK -> FixedRecurrenceInterval.EVERY_WEEK
                        RecurrencePattern.WeekOffset.EVERY_TWO_WEEKS -> FixedRecurrenceInterval.EVERY_TWO_WEEKS
                        RecurrencePattern.WeekOffset.EVERY_THREE_WEEKS -> FixedRecurrenceInterval.EVERY_THREE_WEEKS
                        else -> FixedRecurrenceInterval.EVERY_WEEK
                    },
                    selectedSoundTitle = schedule.alertSettings.sound.title,
                    selectedSoundUri = schedule.alertSettings.sound.uriString
                )
            }
        }
    }

    private fun createSchedule(): WateringSchedule {
        val editState = checkNotNull(_editUiState.value)
        val triggerDateTime = LocalDateTime.of(editState.selectedDate, editState.selectedTime)
        val recurrence = when (editState.recurrenceType) {
            RecurrenceType.NONE -> RecurrencePattern.None
            RecurrenceType.ROUTINE -> RecurrencePattern.WeeklyRoutine(editState.selectedWeeklyRoutine)
            RecurrenceType.INTERVAL -> {
                val weekOffset = when (editState.selectedFixedInterval) {
                    FixedRecurrenceInterval.EVERY_WEEK -> RecurrencePattern.WeekOffset.EVERY_WEEK
                    FixedRecurrenceInterval.EVERY_TWO_WEEKS -> RecurrencePattern.WeekOffset.EVERY_TWO_WEEKS
                    FixedRecurrenceInterval.EVERY_THREE_WEEKS -> RecurrencePattern.WeekOffset.EVERY_THREE_WEEKS
                }
                RecurrencePattern.FixedInterval(weekOffset)
            }
        }
        val sound = NotificationSound(editState.selectedSoundUri, editState.selectedSoundTitle)
        val alertSettings = AlertSettings(editState.customMessage, sound)

        return WateringSchedule(
            plantId = plantId,
            plantName = editState.plantName,
            triggerDateTime = triggerDateTime,
            recurrence = recurrence,
            alertSettings = alertSettings
        )
    }
}
