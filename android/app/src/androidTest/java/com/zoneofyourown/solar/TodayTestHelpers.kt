package com.zoneofyourown.solar

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.ComposeTestRule

internal fun ComposeTestRule.assertTodayCoordinates(value: String, source: String? = null) {
    onNodeWithTag("today-details").performScrollTo().performClick()
    onNodeWithTag("coordinates").assertTextEquals(value)
    source?.let { onNodeWithTag("location-source").assertTextEquals(it) }
    onNodeWithTag("today-details-done").performClick()
}

internal fun ComposeTestRule.assertTodayZone(value: String) {
    onNodeWithTag("today-details").performScrollTo().performClick()
    onNodeWithText(value, substring = true).assertExists()
    onNodeWithTag("today-details-done").performClick()
}
