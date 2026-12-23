package com.alon.plantpulse.home.ui

interface AppHomeNavigator {

    /**
     * Returns the XML resource ID of the complete app navigation graph
     * defined in the :app module.
     */
    fun getAppNavGraphId(): Int

    fun navigateToSettings()
}