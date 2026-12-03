package com.suga.panel.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.suga.panel.PanelViewModel

@Composable
fun SettingsScreen(vm: PanelViewModel, onOpenEnv: () -> Unit) {
    val status by vm.status.collectAsStateWithLifecycle()
    val providers by vm.providers.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        vm.loadProviders()
        vm.loadKeys()
        if (vm.status.value == null) vm.refreshStatus()
    }

    var debounceText by remember(status?.config?.contactDebounceMs) {
        mutableStateOf(status?.config?.contactDebounceMs?.toString() ?: "")
    }
    var debounceError by remember { mutableStateOf<String?>(null) }
    var strict by remember { mutableStateOf(false) }

    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Jeda balasan kontak", style = MaterialTheme.typography.titleMedium)
        Text(
            "Bot menunggu sejauh ini setelah pesan terakhir sebelum membalas, " +
                "sehingga beberapa pesan beruntun dijawab sekaligus. 0 = nonaktif. " +
                "Berlaku sampai bot restart.",
            style = MaterialTheme.typography.bodySmall
        )
        OutlinedTextField(
            value = debounceText,
            onValueChange = { debounceText = it.filter(Char::isDigit); debounceError = null },
            label = { Text("Milidetik (0 - 60000)") },
            singleLine = true,
            isError = debounceError != null,
            supportingText = debounceError?.let { { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        Button(onClick = {
            val value = debounceText.toIntOrNull()
            if (value == null || value !in 0..60000) {
                debounceError = "Isi angka 0 sampai 60000"
            } else {
                vm.saveDebounce(value)
            }
        }) { Text("Simpan jeda") }

        HorizontalDivider(Modifier.padding(vertical = 12.dp))

        Text("Provider AI", style = MaterialTheme.typography.titleMedium)
        Text("Aktif: ${providers?.active ?: status?.activeProvider ?: "-"}",
            style = MaterialTheme.typography.bodySmall)

        Row(
            Modifier.fillMaxWidth().clickable { strict = !strict },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = strict, onCheckedChange = { strict = it })
            Text("Hanya provider yang dipilih (tanpa cadangan)")
        }

        OutlinedButton(
            onClick = { vm.setProvider("auto") },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Otomatis") }

        providers?.providers?.forEach { p ->
            OutlinedButton(
                onClick = { vm.setProvider(if (strict) "${p.id} only" else p.id) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("${p.label} (${p.model})") }
        }

        HorizontalDivider(Modifier.padding(vertical = 12.dp))

        KeysSection(vm)

        HorizontalDivider(Modifier.padding(vertical = 12.dp))

        Text("Setelan bot (.env)", style = MaterialTheme.typography.titleMedium)
        Text(
            "Atur batas, grup, foto, voice note, dan lainnya langsung dari sini, " +
                "tanpa edit file .env di server.",
            style = MaterialTheme.typography.bodySmall
        )
        Button(
            onClick = onOpenEnv,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Buka semua setelan") }

        HorizontalDivider(Modifier.padding(vertical = 12.dp))

        Text("Akun", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        OutlinedButton(
            onClick = { vm.logout() },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Keluar dari server ini") }
    }
}
