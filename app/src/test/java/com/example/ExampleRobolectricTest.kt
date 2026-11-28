package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `app_name matches HabitFlow`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("HabitFlow", appName)
  }

  @Test
  fun `create habit and navigate tabs CUJ`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("empty_habits_state").assertIsDisplayed()

    composeTestRule.onNodeWithTag("add_habit_fab").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("habit_name_input").performTextInput("Drink Water")
    composeTestRule.onNodeWithTag("save_habit_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Drink Water").assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_analytics").performClick()
    composeTestRule.mainClock.advanceTimeBy(800)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("progress_chart_card").assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_milestones").performClick()
    composeTestRule.mainClock.advanceTimeBy(800)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("milestones_hero_card").assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_settings").performClick()
    composeTestRule.mainClock.advanceTimeBy(800)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("theme_mode_dark").assertIsDisplayed()
  }
}
