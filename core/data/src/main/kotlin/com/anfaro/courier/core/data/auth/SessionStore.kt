package com.anfaro.courier.core.data.auth

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.anfaro.courier.core.network.model.UserDto
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class Session(
    val token: String,
    val baseUrl: String,
    val user: UserDto,
    val expiresAt: String? = null,
)

@Singleton
class SessionStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "courier_session",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    private val _session = MutableStateFlow(readSession())
    val session: StateFlow<Session?> = _session.asStateFlow()

    fun save(session: Session) {
        prefs.edit()
            .putString(KEY_TOKEN, session.token)
            .putString(KEY_BASE_URL, session.baseUrl)
            .putString(KEY_USER_ID, session.user.id)
            .putString(KEY_USER_NAME, session.user.name)
            .putString(KEY_USER_EMAIL, session.user.email)
            .putString(KEY_USER_ROLE, session.user.role)
            .putInt(KEY_USER_RATE, session.user.rate ?: 1500)
            .putBoolean(KEY_USER_TARGET_SYSTEM, session.user.targetSystem ?: true)
            .putBoolean(KEY_USER_GEOCODE, session.user.getGeocode ?: true)
            .putString(KEY_EXPIRES_AT, session.expiresAt)
            .apply()
        _session.value = session
    }

    fun clear() {
        prefs.edit().clear().apply()
        _session.value = null
    }

    fun updateUserProfile(
        name: String? = null,
        rate: Int? = null,
        targetSystem: Boolean? = null,
        getGeocode: Boolean? = null,
    ) {
        val current = _session.value ?: return
        val user = current.user.copy(
            name = name?.takeIf { it.isNotBlank() } ?: current.user.name,
            rate = rate ?: current.user.rate,
            targetSystem = targetSystem ?: current.user.targetSystem,
            getGeocode = getGeocode ?: current.user.getGeocode,
        )
        if (user == current.user) return
        save(current.copy(user = user))
    }

    private fun readSession(): Session? {
        val token = runCatching { prefs.getString(KEY_TOKEN, null) }.getOrNull() ?: return null
        val baseUrl = prefs.getString(KEY_BASE_URL, null) ?: return null
        val userId = prefs.getString(KEY_USER_ID, null) ?: return null
        return Session(
            token = token,
            baseUrl = baseUrl,
            user = UserDto(
                id = userId,
                name = prefs.getString(KEY_USER_NAME, "") ?: "",
                email = prefs.getString(KEY_USER_EMAIL, "") ?: "",
                role = prefs.getString(KEY_USER_ROLE, "courier") ?: "courier",
                rate = prefs.getInt(KEY_USER_RATE, 1500),
                targetSystem = prefs.getBoolean(KEY_USER_TARGET_SYSTEM, true),
                getGeocode = prefs.getBoolean(KEY_USER_GEOCODE, true),
            ),
            expiresAt = prefs.getString(KEY_EXPIRES_AT, null),
        )
    }

    private companion object {
        const val KEY_TOKEN = "token"
        const val KEY_BASE_URL = "base_url"
        const val KEY_USER_ID = "user_id"
        const val KEY_USER_NAME = "user_name"
        const val KEY_USER_EMAIL = "user_email"
        const val KEY_USER_ROLE = "user_role"
        const val KEY_USER_RATE = "user_rate"
        const val KEY_USER_TARGET_SYSTEM = "user_target_system"
        const val KEY_USER_GEOCODE = "user_geocode"
        const val KEY_EXPIRES_AT = "expires_at"
    }
}
