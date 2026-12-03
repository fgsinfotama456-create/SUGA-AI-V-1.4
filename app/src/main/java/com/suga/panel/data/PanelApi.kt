package com.suga.panel.data

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import org.json.JSONObject
import java.util.concurrent.TimeUnit

interface PanelApi {
    @GET("api/status") suspend fun status(): StatusDto
    @GET("api/qr") suspend fun qr(): QrDto
    @GET("api/chats") suspend fun chats(): ChatsDto

    @GET("api/chats/{jid}/history")
    suspend fun history(@Path("jid") jid: String, @Query("limit") limit: Int = 50): HistoryDto

    @POST("api/chats/{jid}/enabled")
    suspend fun setEnabled(@Path("jid") jid: String, @Body body: EnabledBody): EnabledDto

    @POST("api/chats/{jid}/reset")
    suspend fun reset(@Path("jid") jid: String): ResetDto

    @GET("api/provider") suspend fun provider(): ProviderDto
    @POST("api/provider") suspend fun setProvider(@Body body: ProviderBody): ProviderSetDto

    @GET("api/config") suspend fun config(): ConfigDto
    @PUT("api/config") suspend fun setConfig(@Body body: ConfigDto): ConfigDto

    @GET("api/logs") suspend fun logs(@Query("since") since: Long): LogsDto

    @GET("api/settings") suspend fun settings(): SettingsDto

    @PUT("api/settings")
    suspend fun saveSettings(@Body body: SettingsBody): SettingsDto

    @GET("api/keys") suspend fun keys(): KeysDto

    @PUT("api/keys/{slot}")
    suspend fun setKey(@Path("slot") slot: String, @Body body: KeyBody): KeySavedDto

    @DELETE("api/keys/{slot}")
    suspend fun deleteKey(@Path("slot") slot: String): KeyRemovedDto
}

object PanelClient {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

    fun normalizeUrl(raw: String): String {
        var url = raw.trim()
        if (!url.startsWith("http://") && !url.startsWith("https://")) url = "http://$url"
        url = url.trimEnd('/').removeSuffix("/api").trimEnd('/')
        return "$url/"
    }

    fun create(baseUrl: String, token: String): PanelApi {
        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                chain.proceed(
                    chain.request().newBuilder()
                        .header("Authorization", "Bearer ${token.trim()}")
                        .build()
                )
            }
            .build()

        return Retrofit.Builder()
            .baseUrl(normalizeUrl(baseUrl))
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(PanelApi::class.java)
    }
}

/** Mengambil pesan "error" dari body JSON server (mis. 403/400/502 pada /api/keys). */
private fun serverMessage(e: HttpException): String? = try {
    val raw = e.response()?.errorBody()?.string()
    if (raw.isNullOrBlank()) null
    else JSONObject(raw).optString("error").takeIf { it.isNotBlank() }
} catch (e: Exception) {
    null
}

fun friendlyError(e: Throwable): String = when (e) {
    is HttpException -> when (e.code()) {
        401 -> "Token salah atau tidak berlaku"
        429 -> "Terlalu banyak percobaan, tunggu sebentar"
        else -> serverMessage(e) ?: "Server menolak permintaan (${e.code()})"
    }
    is javax.net.ssl.SSLException ->
        "Masalah HTTPS/SSL. Cek sertifikat server atau pakai http://"
    is java.net.UnknownHostException,
    is java.net.ConnectException,
    is java.net.SocketTimeoutException ->
        "Tidak bisa terhubung ke server. Cek URL, port, dan koneksi"
    else -> e.message ?: "Terjadi kesalahan"
}
