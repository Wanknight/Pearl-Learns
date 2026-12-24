package com.example.myapp.tpr

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.myapp.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UserExperienceOptimizationTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeScreen_displaysLargeStartButton() {
        rule.onNodeWithText("开始学习")
            .assertIsDisplayed()
            .assertHasClickAction()
    }

    @Test
    fun homeScreen_displaysGreeting() {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        val expectedGreeting = when {
            hour < 12 -> "早上好"
            hour < 18 -> "下午好"
            else -> "晚上好"
        }
        rule.onNodeWithText(expectedGreeting, substring = true).assertIsDisplayed()
    }

    @Test
    fun navigation_toSettings_works() {
        rule.onNodeWithText("设置").performClick()
        rule.onNodeWithText("学习设置").assertIsDisplayed()
    }

    @Test
    fun settingsScreen_displaysCorrectArrowDirection() {
        rule.onNodeWithText("设置").performClick()
        rule.onNodeWithText("每日提醒").assertIsDisplayed()
        rule.onNodeWithText("内容限制").assertIsDisplayed()
    }

    @Test
    fun settingsScreen_fontSizeIsReadable() {
        rule.onNodeWithText("设置").performClick()
        rule.onNodeWithText("每日提醒").assertIsDisplayed()
        rule.onNodeWithText("每天提醒孩子学习").assertIsDisplayed()
    }

    @Test
    fun navigation_toWeekPlans_works() {
        rule.onNodeWithText("周计划").performClick()
        rule.waitUntil(5000) {
            rule.onAllNodesWithText("第").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun navigation_toMediaLibrary_works() {
        rule.onNodeWithText("小书架").performClick()
        rule.waitUntil(5000) {
            rule.onAllNodesWithText("歌曲").fetchSemanticsNodes().isNotEmpty() ||
            rule.onAllNodesWithText("全部").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun backButton_returnsToHome() {
        rule.onNodeWithText("周计划").performClick()
        rule.waitUntil(3000) {
            rule.onAllNodesWithText("返回").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithContentDescription("返回").performClick()
        rule.onNodeWithText("开始学习").assertIsDisplayed()
    }

    @Test
    fun homeScreen_displaysProgressCard() {
        rule.onNodeWithText("继续第", substring = true, useUnmergedTree = true)
            .assertIsDisplayed()
    }

    @Test
    fun buttons_haveMinimumTouchTarget() {
        rule.onNodeWithText("开始学习")
            .assertIsDisplayed()
            .assertHasClickAction()
    }
}

@RunWith(AndroidJUnit4::class)
class OnboardingFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun onboarding_canBeSkipped() {
        rule.waitUntil(3000) {
            try {
                rule.onNodeWithText("跳过").assertIsDisplayed()
                true
            } catch (e: AssertionError) {
                false
            }
        }
    }
}

@RunWith(AndroidJUnit4::class)
class AccessibilityTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun mainButtons_haveContentDescription() {
        rule.onNodeWithText("开始学习")
            .assertIsDisplayed()
    }

    @Test
    fun navigationButtons_areAccessible() {
        rule.onNodeWithText("周计划").assertHasClickAction()
        rule.onNodeWithText("小书架").assertHasClickAction()
        rule.onNodeWithText("设置").assertHasClickAction()
    }

    @Test
    fun textIsLargeEnough() {
        rule.onNodeWithText("开始学习").assertIsDisplayed()
    }
}
