package com.example.myapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.ui.theme.CraftedPalette
import com.example.myapp.ui.theme.PearlBodyFont
import com.example.myapp.ui.theme.PearlDisplayFont
import kotlinx.coroutines.delay

@Composable
fun EyeRestReminderDialog(
    onRestComplete: () -> Unit
) {
    var restSeconds by rememberSaveable { mutableIntStateOf(15) }

    LaunchedEffect(Unit) {
        while (restSeconds > 0) {
            delay(1000L)
            restSeconds--
        }
    }

    AlertDialog(
        onDismissRequest = { if (restSeconds == 0) onRestComplete() },
        containerColor = PictureBookUiConstants.CARD_SURFACE,
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                WashiTapeBadge(
                    text = "🌿 护眼休息小驿站",
                    tapeColor = CraftedPalette.MintFelt,
                    inkColor = PictureBookUiConstants.SUCCESS_TEXT_COLOR
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "小眼睛休息一下吧",
                    fontFamily = PearlDisplayFont,
                    fontSize = 23.sp,
                    color = PictureBookUiConstants.TEXT_COLOR,
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PearlMascotAvatar(
                    mood = PearlMood.SLEEP,
                    size = 116.dp
                )
                Text(
                    text = "已经连续玩满 15 分钟啦！和小珍珠一起眨眨眼睛，看看窗外远处的绿树或喝口水吧。",
                    fontFamily = PearlBodyFont,
                    fontSize = 16.sp,
                    lineHeight = 23.sp,
                    color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            PictureBookButton(
                text = if (restSeconds > 0) "远眺放松中 (${restSeconds}s)" else "眼睛休息好啦",
                enabled = restSeconds == 0,
                bgColor = PictureBookUiConstants.HERO_COLOR,
                size = ButtonSize.SMALL,
                onClick = onRestComplete,
                modifier = Modifier.fillMaxWidth()
            )
        }
    )
}
