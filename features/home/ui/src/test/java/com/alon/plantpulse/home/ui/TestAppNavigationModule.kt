package com.alon.plantpulse.home.ui

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.mockk.every
import io.mockk.mockk
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object TestAppNavigationModule {

    @Singleton
    @Provides
    fun provideAppHomeNavigator(): AppHomeNavigator {
        val mock = mockk<AppHomeNavigator>()

        every { mock.getAppNavGraphId() } returns R.navigation.fake_app_nav_graph
        every { mock.navigateToSettings() } returns Unit

        return mock
    }
}
