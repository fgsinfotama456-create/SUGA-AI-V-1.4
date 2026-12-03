package com.suga.panel.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.suga.panel.PanelViewModel
import com.suga.panel.data.HistoryDto
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatTime(ms: Long): String =
    SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date(ms))

@Composable
fun ChatsScreen(vm: PanelViewModel) {
    val chats by vm.chats.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        while (true) {
            vm.refreshChats()
            delay(10_000)
        }
    }

    if (chats.isEmpty()) {
        Text(
            "Belum ada percakapan tercatat.",
            modifier = Modifier.padding(16.dp)
        )
    } else {
        LazyColumn(Modifier.fillMaxSize()) {
            items(chats, key = { it.jid }) { chat ->
                ListItem(
                    modifier = Modifier.clickable { vm.openHistory(chat.jid) },
                    headlineContent = {
                        Text(chat.name ?: chat.jid.substringBefore("@"))
                    },
                    supportingContent = {
                        Text(
                            "${if (chat.isGroup) "Grup" else "Pribadi"} · " +
                                "${chat.messages} pesan · ${formatTime(chat.lastActive)}"
                        )
                    },
                    trailingContent = {
                        Switch(
                            checked = chat.enabled,
                            onCheckedChange = { vm.toggleChat(chat.jid, it) }
                        )
                    }
                )
                HorizontalDivider()
            }
        }
    }

    history?.let { HistoryDialog(it, vm) }
}

@Composable
private fun HistoryDialog(data: HistoryDto, vm: PanelViewModel) {
    var confirmReset by remember { mutableStateOf(false) }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset riwayat?") },
            text = { Text("Riwayat percakapan ini akan dihapus dari memori bot.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    vm.resetChat(data.jid)
                }) { Text("Reset") }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Batal") }
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = { vm.closeHistory() },
        title = { Text("Riwayat chat") },
        text = {
            if (data.history.isEmpty()) {
                Text("Riwayat kosong.")
            } else {
                LazyColumn(Modifier.heightIn(max = 380.dp)) {
                    items(data.history) { entry ->
                        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Text(
                                entry.speaker ?: entry.role,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(entry.content, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { vm.closeHistory() }) { Text("Tutup") } },
        dismissButton = { TextButton(onClick = { confirmReset = true }) { Text("Reset riwayat") } }
    )
}
