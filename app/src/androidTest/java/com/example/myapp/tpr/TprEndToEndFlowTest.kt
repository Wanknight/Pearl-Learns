package com.example.myapp.tpr

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.myapp.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TprEndToEndFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun startWeek_andAdvanceStoryboards() {
        // 首页 - 点击"开始学习"
        rule.onNodeWithText("开始学习").assertIsDisplayed().performClick()

        // 进入周学习页面 - 验证页面元素
        rule.onNodeWithText("周学习").assertIsDisplayed()
        rule.onNodeWithText("第1周").assertIsDisplayed()
        rule.onNodeWithText("第1天").assertIsDisplayed()
        rule.onNodeWithText("热身准备").assertIsDisplayed()

        // 点击"下一步"进入跟做学习
        rule.onNodeWithText("下一步").assertIsDisplayed().performClick()

        // 验证跟做学习页面
        rule.onNodeWithText("跟做学习").assertIsDisplayed()
        rule.onNodeWithText("按住看动作示范").assertIsDisplayed()

        // 点击返回回到首页
        rule.onNodeWithText("周学习").assertIsDisplayed()
    }

    @Test
    fun navigateToWeekPlanList() {
        // 首页 - 点击"周计划"
        rule.onNodeWithText("周计划").assertIsDisplayed().performClick()

        // 验证周计划列表页面显示
        rule.onNodeWithText("周计划").assertIsDisplayed()
    }

    @Test
    fun navigateToMediaLibrary() {
        // 首页 - 点击"小书架"
        rule.onNodeWithText("小书架").assertIsDisplayed().performClick()

        // 验证媒体库页面显示
        rule.onNodeWithText("小书架").assertIsDisplayed()
    }
}
