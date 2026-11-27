package com.alon.plantpulse.plantcare.di

import com.alon.plantpule.plantcare.device.LightSensorGatewayImpl
import com.alon.plantpule.plantcare.device.NotificationLauncherImpl
import com.alon.plantpule.plantcare.device.ReminderSchedulerGatewayImpl
import com.alon.plantpulse.plantcare.application.interfaces.LightSensorGateway
import com.alon.plantpulse.plantcare.application.interfaces.NotificationLauncher
import com.alon.plantpulse.plantcare.application.interfaces.ReminderSchedulerGateway
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DeviceModule {
    @Singleton
    @Binds
    abstract fun bindPlantLightMeter(impl: LightSensorGatewayImpl): LightSensorGateway

    @Singleton
    @Binds
    abstract fun bindReminderScheduler(impl: ReminderSchedulerGatewayImpl): ReminderSchedulerGateway

    @Singleton
    @Binds
    abstract fun bindNotificationLauncher(impl: NotificationLauncherImpl): NotificationLauncher
}