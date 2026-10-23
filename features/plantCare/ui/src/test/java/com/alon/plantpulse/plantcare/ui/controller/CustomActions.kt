package com.alon.plantpulse.plantcare.ui.controller

import android.view.View
import android.widget.HorizontalScrollView
import android.widget.ListView
import android.widget.ScrollView
import androidx.core.widget.NestedScrollView
import androidx.test.espresso.ViewAction
import androidx.test.espresso.action.ScrollToAction
import androidx.test.espresso.matcher.ViewMatchers.*
import org.hamcrest.CoreMatchers.allOf
import org.hamcrest.CoreMatchers.anyOf
import org.hamcrest.Matcher
import androidx.test.espresso.UiController
import androidx.test.espresso.action.ViewActions.click

fun nestedScrollTo(): ViewAction {
    return object : ViewAction {
        override fun getConstraints(): Matcher<View> {
            return allOf(
                withEffectiveVisibility(Visibility.VISIBLE),
//                isDescendantOfA(
//                    anyOf(
//                        isAssignableFrom(NestedScrollView::class.java),
//                        isAssignableFrom(ScrollView::class.java),
//                        isAssignableFrom(HorizontalScrollView::class.java),
//                        isAssignableFrom(ListView::class.java)
//                    )
//                )
            )
        }

        override fun getDescription(): String {
            return "Scroll to view inside a NestedScrollView"
        }

        override fun perform(uiController: androidx.test.espresso.UiController, view: View) {
            // Delegate the actual scrolling mechanics to Espresso's built-in ScrollToAction
            ScrollToAction().perform(uiController, view)
        }
    }
}

fun forceClick(): ViewAction {
    return object : ViewAction {
        override fun getConstraints(): Matcher<View> = isEnabled()

        override fun getDescription(): String = "Click view even if less than 90% is visible"

        override fun perform(uiController: UiController, view: View) {
            click().perform(uiController, view)
        }
    }
}