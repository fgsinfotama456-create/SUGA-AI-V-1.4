package com.suga.panel.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.suga.panel.PanelViewModel
import com.suga.panel.data.SettingItem

private fun SettingItem.isChanged(edits: Map<String, String>): Boolean {
    val edited = edits[key] ?: return false
    return if (secret) edited.isNotBlank() else edited != (value ?: "")
}

private fun SettingItem.note(): String = listOfNotNull(
    hint,
    if (restart) "Perlu restart bot" else null,
    if (pendingRestart) "Menunggu restart" else null,
    if (!secret && defaultValue != null) "Bawaan: ${defaultValue.ifEmpty { "(kosong)" }}" else null
).joinToString(" • ")

/** Semua setelan .env yang boleh diubah. Daftar dan batasnya datang dari server. */
@Composable
fun EnvSettingsScreen(vm: PanelViewModel, onBack: () -> Unit) {
    val data by vm.settings.collectAsStateWithLifecycle()
    val busy by vm.settingsBusy.collectAsStateWithLifecycle()
    val edits = remember { mutableStateMapOf<String, String>() }
    val expanded = remember { mutableStateMapOf<String, Boolean>() }

    BackHandler(onBack = onBack)
    LaunchedEffect(Unit) { vm.loadSettings() }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("‹ Kembali") }
            Text("Setelan bot (.env)", style = MaterialTheme.typography.titleMedium)
        }
        HorizontalDivider()

        val current = data
        if (current == null) {
            Text("Memuat…", Modifier.padding(16.dp))
        } else {
            val changed = current.settings.filter { it.isChanged(edits) }

            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Setelan tanpa label langsung berlaku. Yang berlabel \"Perlu restart bot\" " +
                        "disimpan dulu dan dipakai setelah bot dijalankan ulang. " +
                        "Perubahan tersimpan di server dan menimpa isi .env.",
                    style = MaterialTheme.typography.bodySmall
                )

                current.settings.groupBy { it.group }.forEach { (group, items) ->
                    val open = expanded[group] ?: false
                    val changedCount = items.count { it.isChanged(edits) }

                    Card(Modifier.fillMaxWidth().clickable { expanded[group] = !open }) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                buildString {
                                    append(group)
                                    append(" (${items.size})")
                                    if (changedCount > 0) append("  •  $changedCount diubah")
                                },
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(if (open) "▲" else "▼")
                        }
                    }

                    if (open) {
                        items.forEach { item ->
                            SettingRow(item, edits, current.secretsEditable)
                        }
                    }
                }
            }

            HorizontalDivider()
            Button(
                onClick = {
                    vm.saveSettings(changed.associate { it.key to (edits[it.key] ?: "") }) {
                        edits.clear()
                    }
                },
                enabled = changed.isNotEmpty() && !busy,
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            ) {
                Text(if (busy) "Menyimpan…" else "Simpan perubahan (${changed.size})")
            }
        }
    }
}

@Composable
private fun SettingRow(item: SettingItem, edits: MutableMap<String, String>, secretsEditable: Boolean) {
    val shown = edits[item.key] ?: (if (item.secret) "" else item.value ?: "")
    val note = item.note()

    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        when (item.type) {
            "bool" -> {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(item.label)
                        if (note.isNotEmpty()) Text(note, style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = shown == "true",
                        onCheckedChange = { edits[item.key] = it.toString() }
                    )
                }
            }

            "enum" -> {
                Text(item.label)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item.options.orEmpty().forEach { option ->
                        if (shown == option) {
                            Button(onClick = { edits[item.key] = option }) { Text(option) }
                        } else {
                            OutlinedButton(onClick = { edits[item.key] = option }) { Text(option) }
                        }
                    }
                }
                if (note.isNotEmpty()) Text(note, style = MaterialTheme.typography.bodySmall)
            }

            else -> {
                val keyboard = when (item.type) {
                    "int" -> KeyboardType.Number
                    "float" -> KeyboardType.Decimal
                    "secret" -> KeyboardType.Password
                    else -> KeyboardType.Text
                }

                OutlinedTextField(
                    value = shown,
                    onValueChange = { text ->
                        edits[item.key] = when (item.type) {
                            "int" -> text.filter(Char::isDigit)
                            "float" -> text.filter { it.isDigit() || it == '.' }
                            else -> text
                        }
                    },
                    label = { Text(item.label) },
                    placeholder = {
                        if (item.secret) {
                            Text(if (item.configured == true) "Terpasang: ${item.value ?: "-"}" else "Belum diisi")
                        }
                    },
                    supportingText = {
                        Text(
                            if (item.secret) {
                                if (secretsEditable) "Kosongkan jika tidak diubah. Server hanya menerima lewat HTTPS/localhost."
                                else "Mengubah key dinonaktifkan di server (API_KEY_EDIT=true)."
                            } else note
                        )
                    },
                    enabled = !item.secret || secretsEditable,
                    singleLine = true,
                    visualTransformation = if (item.secret) PasswordVisualTransformation() else VisualTransformation.None,
                    keyboardOptions = KeyboardOptions(keyboardType = keyboard),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
