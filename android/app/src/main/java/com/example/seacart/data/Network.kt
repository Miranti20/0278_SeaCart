package com.example.seacart.data

import android.content.Context
import com.example.seacart.BuildConfig
import com.google.gson.Gson
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class SessionManager(context: Context) {
    private val preferences = context.getSharedPreferences("sesi_privat", Context.MODE_PRIVATE)
    private val gson = Gson()
    private val mutable = MutableStateFlow(runCatching {
        gson.fromJson(preferences.getString("session", null), Session::class.java)
    }.getOrNull())
    val current = mutable.asStateFlow()

    @Synchronized
    fun save(session: Session?) {
        mutable.value = session
        preferences.edit().putString("session", session?.let { gson.toJson(it) }).apply()
    }

    @Synchronized
    fun replaceIfCurrent(previous: Session, replacement: Session?) {
        if (mutable.value == previous) save(replacement)
    }
}

private class SessionIdentity(val value: String)

private fun Request.authorized(session: Session) = newBuilder()
    .tag(SessionIdentity::class.java, SessionIdentity(session.refreshToken))
    .header("Authorization", "Bearer ${session.accessToken}").build()

class AuthInterceptor(private val sessions: SessionManager) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val token = sessions.current.value
        return chain.proceed(if (token != null && request.url.toString().startsWith(BuildConfig.API_URL))
            request.authorized(token) else request)
    }
}

class TokenAuthenticator(private val sessions: SessionManager, private val auth: AuthApi) : Authenticator {
    @Synchronized
    override fun authenticate(route: Route?, response: Response): Request? {
        if (response.priorResponse != null) return null
        val original = response.request
        if (!original.url.toString().startsWith(BuildConfig.API_URL)) return null
        val previous = sessions.current.value ?: return null
        if (original.tag(SessionIdentity::class.java)?.value != previous.refreshToken) return null
        if (original.header("Authorization") != "Bearer ${previous.accessToken}") {
            return original.authorized(previous)
        }
        val result = auth.refresh(mapOf("refreshToken" to previous.refreshToken)).execute()
        val updated = result.body()
        if (updated == null) {
            result.errorBody()?.close()
            if (result.code() == 401 || result.code() == 403) sessions.replaceIfCurrent(previous, null)
            else throw IOException("Pembaruan sesi gagal")
            return null
        }
        sessions.replaceIfCurrent(previous, updated)
        return if (sessions.current.value == updated) original.authorized(updated) else null
    }
}

object ApiErrorParser {
    fun message(error: Throwable): String = when (error) {
        is HttpException -> runCatching {
            Gson().fromJson(error.response()?.errorBody()?.string(), ResultMessage::class.java)?.message
        }.getOrNull() ?: when (error.code()) {
            401 -> "Sesi berakhir. Masuk kembali."
            403 -> "Akses ditolak."
            409 -> "Data berubah. Periksa kembali."
            422 -> "Periksa isian formulir."
            else -> "Layanan sedang bermasalah."
        }
        is IOException -> "Koneksi terputus. Periksa jaringan dan coba lagi."
        is IllegalArgumentException -> error.message ?: "Periksa isian."
        else -> "Gagal memuat data. Coba lagi."
    }
}

class Network(sessions: SessionManager) {
    private fun retrofit(client: OkHttpClient) = Retrofit.Builder()
        .baseUrl(BuildConfig.API_URL).client(client)
        .addConverterFactory(GsonConverterFactory.create()).build()

    private val plain = OkHttpClient.Builder().callTimeout(35, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false).apply {
            if (BuildConfig.DEBUG) addInterceptor(HttpLoggingInterceptor { line ->
                android.util.Log.d("SeaCart", line.substringBefore("http"))
            }.apply {
                level = HttpLoggingInterceptor.Level.BASIC
            })
        }.build()
    val auth: AuthApi = retrofit(plain).create(AuthApi::class.java)
    val client = plain.newBuilder().addInterceptor(AuthInterceptor(sessions))
        .authenticator(TokenAuthenticator(sessions, auth)).build()
    val api: SeaApi = retrofit(client).create(SeaApi::class.java)
}
