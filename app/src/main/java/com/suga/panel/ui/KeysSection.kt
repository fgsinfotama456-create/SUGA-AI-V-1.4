package com.suga.panel.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.suga.panel.PanelViewModel
import com.suga.panel.data.KeySlotDto

/** Bagian "Kunci API (Groq)" di halaman Pengaturan: lihat (tersamar), ubah, hapus. */
@Composable
fun KeysSection(vm: PanelViewModel) {
    val keys by vm.keys.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<KeySlotDto?>(null) }
    var deleting by remember { mutableStateOf<KeySlotDto?>(null) }

    Text("Kunci API (Groq)", style = MaterialTheme.typography.titleMedium)

    val data = keys
    if (data == null) {
        Text("Memuat…", style = MaterialTheme.typography.bodySmall)
    } else {
        if (!data.editable) {
            Text(
                "Mengubah key dinonaktifkan di server. Isi API_KEY_EDIT=true di .env lalu restart bot.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        data.slots.forEach { slot ->
            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(slot.label, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (slot.configured) "Key: ${slot.maskedKey ?: "-"}" else "Belum diisi",
                        style = MaterialTheme.typography.bodySmall
                    )
                    slot.model?.let {
                        Text("Model: $it", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { vm.clearKeyError(); editing = slot },
                            enabled = data.editable
                        ) { Text(if (slot.configured) "Ubah" else "Isi") }

                        if (slot.configured) {
                            OutlinedButton(
                                onClick = { deleting = slot },
                                enabled = data.editable
                            ) { Text("Hapus") }
                        }
                    }
                }
            }
        }
    }

    editing?.let { slot ->
        KeyEditDialog(vm, slot) { editing = null }
    }

    deleting?.let { slot ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Hapus key ${slot.label}?") },
            text = { Text("Key ini akan dihapus dari bot dan tidak dipakai lagi.") },
            confirmButton = {
                Button(onClick = { vm.deleteKey(slot.slot); deleting = null }) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun KeyEditDialog(vm: PanelViewModel, slot: KeySlotDto, onDismiss: () -> Unit) {
    val busy by vm.keyBusy.collectAsStateWithLifecycle()
    val error by vm.keyError.collectAsStateWithLifecycle()

    var key by remember { mutableStateOf("") }
    var model by remember { mutableStateOf(slot.model ?: "") }
    var force by remember { mutableStateOf(false) }

    val hasModel = slot.slot != "voice"
    val keyOut = key.trim().ifBlank { null }
    val modelOut = if (hasModel && model.trim().isNotBlank() && model.trim() != slot.model) model.trim() else null
    val canSave = !busy && (if (slot.configured) (keyOut != null || modelOut != null) else keyOut != null)

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(slot.label) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it },
                    label = { Text("Key baru (gsk_…)") },
                    supportingText = {
                        Text(if (slot.configured) "Kosongkan jika hanya mengubah model" else "Wajib diisi")
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                if (hasModel) {
                    OutlinedTextField(
                        value = model,
                        onValueChange = { model = it },
                        label = { Text("Model") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(
                    Modifier.fillMaxWidth().clickable { force = !force },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = force, onCheckedChange = { force = it })
                    Text("Simpan tanpa verifikasi ke Groq", style = MaterialTheme.typography.bodySmall)
                }
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    "Key dikirim sebagai teks. Server hanya menerimanya lewat HTTPS atau localhost " +
                        "(kecuali API_KEY_EDIT_INSECURE=true).",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            Button(
                enabled = canSave,
                onClick = { vm.saveKey(slot.slot, keyOut, modelOut, force, onDismiss) }
            ) { Text(if (busy) "Menyimpan…" else "Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text("Batal") }
        }
    )
}
