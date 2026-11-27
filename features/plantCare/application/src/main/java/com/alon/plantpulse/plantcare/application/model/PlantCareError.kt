package com.alon.plantpulse.plantcare.application.model

sealed class PlantCareError {

    data class Internal(val error: Throwable) : PlantCareError()

    object LightSensorNotExist : PlantCareError()

    object EmptyReminderMessage : PlantCareError()

    data class PermissionDenied(val error: Throwable) : PlantCareError()
}