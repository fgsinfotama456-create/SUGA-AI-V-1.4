package com.suga.panel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.suga.panel.data.ChatDto
import com.suga.panel.data.ConfigDto
import com.suga.panel.data.EnabledBody
import com.suga.panel.data.HistoryDto
import com.suga.panel.data.KeyBody
import com.suga.panel.data.KeysDto
import com.suga.panel.data.LogLine
import com.suga.panel.data.PanelApi
import com.suga.panel.data.PanelClient
import com.suga.panel.data.ProviderBody
import com.suga.panel.data.ProviderDto
import com.suga.panel.data.SettingsStore
import com.suga.panel.data.SettingsBody
import com.suga.panel.data.SettingsDto
import com.suga.panel.data.StatusDto
import com.suga.panel.data.friendlyError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException

class PanelViewModel(app: Application) : AndroidViewModel(app) {

    private val store = SettingsStore(app)
    private var api: PanelApi? = null
    private var lastLogId = 0L

    val loggedIn = MutableStateFlow(false)
    val busy = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)
    val message = MutableStateFlow<String?>(null)

    val status = MutableStateFlow<StatusDto?>(null)
    val qr = MutableStateFlow<String?>(null)
    val chats = MutableStateFlow<List<ChatDto>>(emptyList())
    val history = MutableStateFlow<HistoryDto?>(null)
    val providers = MutableStateFlow<ProviderDto?>(null)
    val logs = MutableStateFlow<List<LogLine>>(emptyList())
    val keys = MutableStateFlow<KeysDto?>(null)
    val keyBusy = MutableStateFlow(false)
    val settings = MutableStateFlow<SettingsDto?>(null)
    val settingsBusy = MutableStateFlow(false)
    val keyError = MutableStateFlow<String?>(null)

    val savedUrl: String get() = store.baseUrl
    val savedToken: String get() = if (store.remember) store.token else ""
    val savedRemember: Boolean get() = store.remember

    init {
        if (store.autoLogin && store.baseUrl.isNotBlank() && store.token.isNotBlank()) {
            runCatching { PanelClient.create(store.baseUrl, store.token) }
                .onSuccess {
                    api = it
                    loggedIn.value = true
                }
        }
    }

    fun clearError() { error.value = null }
    fun clearMessage() { message.value = null }
    fun clearKeyError() { keyError.value = null }

    /** Menjalankan panggilan API dan menangani error dengan seragam. */
    private fun call(block: suspend (PanelApi) -> Unit) {
        val client = api ?: return
        viewModelScope.launch {
            try {
                block(client)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error.value = friendlyError(e)
                if (e is HttpException && e.code() == 401) logout()
            }
        }
    }

    fun connect(url: String, token: String, remember: Boolean = true) {
        viewModelScope.launch {
            busy.value = true
            error.value = null
            try {
                val client = PanelClient.create(url, token)
                client.status() // uji koneksi + token
                store.baseUrl = url.trim()
                store.remember = remember
                store.token = if (remember) token.trim() else ""
                store.autoLogin = remember
                api = client
                loggedIn.value = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error.value = friendlyError(e)
            } finally {
                busy.value = false
            }
        }
    }

    fun logout() {
        // URL + token tetap tersimpan (jika "Simpan" aktif), hanya masuk otomatis dimatikan.
        store.autoLogin = false
        api = null
        loggedIn.value = false
        status.value = null
        qr.value = null
        chats.value = emptyList()
        history.value = null
        providers.value = null
        logs.value = emptyList()
        keys.value = null
        settings.value = null
        lastLogId = 0L
    }

    fun refreshStatus() = call { a ->
        val s = a.status()
        status.value = s
        qr.value = if (s.whatsapp.hasQr) a.qr().qr else null
    }

    fun refreshChats() = call { a -> chats.value = a.chats().chats }

    fun toggleChat(jid: String, enabled: Boolean) {
        // Perbarui tampilan lebih dulu, lalu sinkronkan ke server.
        chats.value = chats.value.map { if (it.jid == jid) it.copy(enabled = enabled) else it }
        call { a ->
            try {
                a.setEnabled(jid, EnabledBody(enabled))
            } catch (e: Exception) {
                chats.value = a.chats().chats
                throw e
            }
        }
    }

    fun openHistory(jid: String) = call { a -> history.value = a.history(jid) }
    fun closeHistory() { history.value = null }

    fun resetChat(jid: String) = call { a ->
        a.reset(jid)
        history.value = null
        chats.value = a.chats().chats
        message.value = "Riwayat direset"
    }

    fun loadProviders() = call { a -> providers.value = a.provider() }

    fun setProvider(value: String) = call { a ->
        val r = a.setProvider(ProviderBody(value))
        message.value = r.message.lineSequence().firstOrNull() ?: "Provider diganti"
        providers.value = a.provider()
        status.value = a.status()
    }

    fun saveDebounce(ms: Int) = call { a ->
        val r = a.setConfig(ConfigDto(ms))
        message.value = "Jeda disimpan: ${r.contactDebounceMs} ms (sampai bot restart)"
        status.value = a.status()
    }

    fun loadLogs() = call { a ->
        val r = a.logs(lastLogId)
        if (r.lastId < lastLogId) {
            // Bot direstart: nomor log mulai dari awal lagi.
            logs.value = emptyList()
            lastLogId = 0L
            return@call
        }
        if (r.logs.isNotEmpty()) logs.value = (logs.value + r.logs).takeLast(500)
        lastLogId = r.lastId
    }

    // ---- Kunci API Groq ----
    fun loadKeys() = call { a -> keys.value = a.keys() }

    /** Dialog tetap terbuka saat gagal; pesan error ditampilkan di dalam dialog. */
    fun saveKey(slot: String, key: String?, model: String?, force: Boolean, onSuccess: () -> Unit) {
        val client = api ?: return
        viewModelScope.launch {
            keyBusy.value = true
            keyError.value = null
            try {
                val r = client.setKey(slot, KeyBody(key = key, model = model, force = if (force) true else null))
                message.value = if (r.saved) "${r.label} diperbarui"
                else "${r.label} aktif, tapi GAGAL disimpan ke file server"
                keys.value = client.keys()
                status.value = client.status()
                providers.value = client.provider()
                onSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                keyError.value = friendlyError(e)
                if (e is HttpException && e.code() == 401) logout()
            } finally {
                keyBusy.value = false
            }
        }
    }

    fun deleteKey(slot: String) = call { a ->
        val r = a.deleteKey(slot)
        message.value = if (r.saved) "Key dihapus" else "Key dihapus, tapi GAGAL disimpan ke file server"
        keys.value = a.keys()
        status.value = a.status()
        providers.value = a.provider()
    }

    // ---- Setelan .env ----
    fun loadSettings() = call { a -> settings.value = a.settings() }

    fun saveSettings(values: Map<String, String>, onSuccess: () -> Unit) {
        val client = api ?: return
        viewModelScope.launch {
            settingsBusy.value = true
            try {
                val r = client.saveSettings(SettingsBody(values))
                settings.value = r
                val pending = r.settings.count { it.pendingRestart }
                message.value = when {
                    r.saved == false -> "Berlaku sekarang, tapi GAGAL disimpan ke file server"
                    pending > 0 -> "Disimpan. $pending setelan baru berlaku setelah bot restart"
                    else -> "Setelan disimpan dan langsung berlaku"
                }
                runCatching {
                    // Provider bisa bertambah/berkurang (key Gemini/OpenRouter) dan batas berubah.
                    status.value = client.status()
                    providers.value = client.provider()
                }
                onSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error.value = friendlyError(e)
                if (e is HttpException && e.code() == 401) logout()
            } finally {
                settingsBusy.value = false
            }
        }
    }
}
