package com.alon.plantpulse

import android.app.Activity
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.findNavController
import com.alon.plantpulse.home.ui.AppHomeNavigator
import javax.inject.Inject

class AppHomeNavigatorImpl @Inject constructor(
    private val activity: Activity
) : AppHomeNavigator {

    override fun getAppNavGraphId(): Int {
        return R.navigation.app_nav_graph
    }

    override fun navigateToSettings() {
        val navController = (activity as AppCompatActivity)
            .findNavController(com.alon.plantpulse.home.ui.R.id.nav_host_fragment)

        // Navigate to the start destination of the settings graph
        navController.navigate(com.alon.plantpulse.settings.ui.R.id.settings_nav_graph)
    }
}