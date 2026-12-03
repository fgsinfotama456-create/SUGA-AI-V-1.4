package com.suga.panel.ui

import android.graphics.Bitmap
import android.graphics.Color as AColor
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.suga.panel.PanelViewModel
import kotlinx.coroutines.delay

private fun qrBitmap(text: String, size: Int = 720): Bitmap {
    val matrix = QRCodeWriter().encode(
        text, BarcodeFormat.QR_CODE, size, size, mapOf(EncodeHintType.MARGIN to 1)
    )
    val pixels = IntArray(size * size) { i ->
        if (matrix[i % size, i / size]) AColor.BLACK else AColor.WHITE
    }
    return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
}

private fun formatUptime(sec: Long): String {
    val d = sec / 86400
    val h = sec % 86400 / 3600
    val m = sec % 3600 / 60
    return when {
        d > 0 -> "${d}h ${h}j ${m}m"
        h > 0 -> "${h}j ${m}m"
        else -> "${m}m ${sec % 60}d"
    }
}

@Composable
fun DashboardScreen(vm: PanelViewModel) {
    val status by vm.status.collectAsStateWithLifecycle()
    val qr by vm.qr.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        while (true) {
            vm.refreshStatus()
            delay(5000)
        }
    }

    val s = status
    if (s == null) {
        Text("Memuat…", modifier = Modifier.padding(16.dp))
        return
    }

    val connection = s.whatsapp.connection
    val connectionColor = when (connection) {
        "open" -> Color(0xFF2E7D32)
        "connecting" -> Color(0xFFF9A825)
        else -> MaterialTheme.colorScheme.error
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("WhatsApp", style = MaterialTheme.typography.labelLarge)
                    Text(
                        connection.uppercase(),
                        style = MaterialTheme.typography.headlineSmall,
                        color = connectionColor,
                        fontWeight = FontWeight.Bold
                    )
                    Text("Aktif sejak ${formatUptime(s.uptimeSec)} lalu")
                    Text("Provider: ${s.activeProvider}")
                    Text("Voice note: ${if (s.voiceEnabled) "aktif" else "nonaktif"}")
                    Text("Jeda balasan kontak: ${s.config.contactDebounceMs} ms")
                    Text("Chat: ${s.chats.total} (nonaktif: ${s.chats.disabled})")
                }
            }
        }

        qr?.let { code ->
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(16.dp),
                        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Scan QR untuk login", style = MaterialTheme.typography.titleMedium)
                        val bitmap = remember(code) { qrBitmap(code) }
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "QR login WhatsApp",
                            modifier = Modifier.size(260.dp)
                        )
                        Text(
                            "Scan dari WhatsApp di HP lain: Perangkat tertaut > Tautkan perangkat.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        items(s.providers, key = { it.id }) { p ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(p.label, style = MaterialTheme.typography.titleMedium)
                    Text(p.model, style = MaterialTheme.typography.bodySmall)
                    Text("Request: ${p.requests} (sukses ${p.success}, gagal ${p.errors})")
                    Text("Limit: ${p.limitPerMinute}/menit")
                }
            }
        }
    }
}
