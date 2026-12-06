package com.alon.plantpulse.plantcare.application.model

data class WateringNotification(val plantId: Int,
                                val plantName: String,
                                val message: String,
                                val soundUri: String)