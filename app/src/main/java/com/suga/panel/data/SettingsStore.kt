package com.suga.panel.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/** Menyimpan URL server dan token secara terenkripsi di perangkat. */
class SettingsStore(private val context: Context) {

    private val prefs: SharedPreferences = open()

    private fun open(): SharedPreferences =
        try {
            create()
        } catch (e: Exception) {
            // Keystore rusak/berubah (mis. setelah restore): reset lalu buat ulang.
            context.deleteSharedPreferences(NAME)
            create()
        }

    private fun create(): SharedPreferences = EncryptedSharedPreferences.create(
        context,
        NAME,
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    var baseUrl: String
        get() = prefs.getString("url", "") ?: ""
        set(value) = prefs.edit().putString("url", value).apply()

    var token: String
        get() = prefs.getString("token", "") ?: ""
        set(value) = prefs.edit().putString("token", value).apply()

    /** Pengguna memilih menyimpan URL + token. */
    var remember: Boolean
        get() = prefs.getBoolean("remember", true)
        set(value) = prefs.edit().putBoolean("remember", value).apply()

    /** Masuk otomatis saat aplikasi dibuka (false setelah pengguna menekan Keluar). */
    var autoLogin: Boolean
        get() = prefs.getBoolean("auto", true)
        set(value) = prefs.edit().putBoolean("auto", value).apply()

    private companion object {
        const val NAME = "panel_prefs"
    }
}
