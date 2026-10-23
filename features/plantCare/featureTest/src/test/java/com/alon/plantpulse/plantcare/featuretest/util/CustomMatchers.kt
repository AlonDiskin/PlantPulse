package com.alon.plantpulse.plantcare.featuretest.util

import android.view.View
import androidx.test.espresso.matcher.BoundedMatcher
import com.google.android.material.chip.ChipGroup
import org.hamcrest.Description
import org.hamcrest.Matcher

fun hasCheckedChipId(expectedId: Int): Matcher<View> {
    return object : BoundedMatcher<View, ChipGroup>(ChipGroup::class.java) {
        override fun describeTo(description: Description) {
            description.appendText("ChipGroup with checkedChipId: $expectedId")
        }

        override fun matchesSafely(chipGroup: ChipGroup): Boolean {
            return chipGroup.checkedChipId == expectedId
        }
    }
}