package com.suga.panel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val HeaderBg = Color(0xFF111318)
private val HeaderGold = Color(0xFFD9BC8C)

/** Header: "SUGA AI" di kiri, jam (mengikuti waktu perangkat) di kanan. */
@Composable
fun AppHeader() {
    val format = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    var time by remember { mutableStateOf(format.format(Date())) }

    LaunchedEffect(Unit) {
        while (true) {
            time = format.format(Date())
            delay(1000)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(HeaderBg)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "SUGA AI",
            color = HeaderGold,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 3.sp,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = time,
            color = HeaderGold.copy(alpha = 0.85f),
            fontSize = 16.sp,
            fontWeight = FontWeight.Light,
            letterSpacing = 1.sp
        )
    }
}
