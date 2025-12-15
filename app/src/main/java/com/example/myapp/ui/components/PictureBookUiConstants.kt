package com.example.myapp.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.ui.theme.PaperBackground
import com.example.myapp.ui.theme.PrimaryColor
import com.example.myapp.ui.theme.SecondaryColor
import com.example.myapp.ui.theme.StrokeColor
import com.example.myapp.ui.theme.TextPrimary

// 卡通绘本风全局样式常量
object PictureBookUiConstants {
    // 绘本色彩（低饱和暖色系）
    val PAPER_BACKGROUND = PaperBackground // 米黄纸纹背景
    val PRIMARY_COLOR = PrimaryColor    // 暖粉（主色）
    val SECONDARY_COLOR = SecondaryColor  // 浅蓝（次要色）
    val STROKE_COLOR = StrokeColor     // 浅咖手绘笔触色
    val TEXT_COLOR = TextPrimary       // 深咖文字（护眼）

    // 尺寸（儿童适配：大尺寸+超大圆角）
    val BUTTON_MIN_SIZE: Dp = 56.dp              // 按钮最小尺寸（比常规大8dp）
    val CARD_CORNER_RADIUS: Dp = 32.dp           // 卡片圆角
    val STROKE_WIDTH: Dp = 2.dp                  // 手绘笔触宽度
    val SHADOW_ELEVATION: Dp = 2.dp              // 柔和阴影
    val TEXT_MIN_SIZE = 18.sp                    // 文字最小尺寸

    // 动画（低速度，贴合绘本节奏）
    val ANIM_DURATION = 300     // 动画时长（偏慢，单位：毫秒）
    val SCALE_RANGE = 0.95f..1.05f           // 按钮缩放范围（轻微）
}