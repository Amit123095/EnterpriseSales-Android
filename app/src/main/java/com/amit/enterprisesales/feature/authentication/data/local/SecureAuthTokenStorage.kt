package com.amit.enterprisesales.feature.authentication.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

private val Context.authTokenDataStore by preferencesDataStore(
    name = "secure_auth_tokens"
)

class SecureAuthTokenStorage @Inject constructor(
    @ApplicationContext context: Context
) : AuthTokenStorage {

    private val dataStore = context.applicationContext.authTokenDataStore

    override suspend fun saveToken(
        token: String,
        expiresAtEpochMillis: Long,
        refreshToken: String,
        refreshExpiresAtEpochMillis: Long,
        sessionId: String
    ) {
        require(token.isNotBlank()) { "Access token must not be blank" }
        require(refreshToken.isNotBlank()) { "Refresh token must not be blank" }
        require(sessionId.isNotBlank()) { "Session ID must not be blank" }
        require(expiresAtEpochMillis > 0) { "Invalid access token expiry" }
        require(refreshExpiresAtEpochMillis > 0) {
            "Invalid refresh token expiry"
        }

        val encryptedAccessToken = encrypt(token)
        val encryptedRefreshToken = encrypt(refreshToken)

        dataStore.edit { preferences ->
            preferences[ENCRYPTED_TOKEN_KEY] = encryptedAccessToken
            preferences[TOKEN_EXPIRY_KEY] = expiresAtEpochMillis
            preferences[ENCRYPTED_REFRESH_TOKEN_KEY] = encryptedRefreshToken
            preferences[REFRESH_TOKEN_EXPIRY_KEY] = refreshExpiresAtEpochMillis
            preferences[SESSION_ID_KEY] = sessionId
        }
    }

    override suspend fun getToken(): StoredAuthToken? {
        val preferences = dataStore.data.first()

        val encryptedAccessToken = preferences[ENCRYPTED_TOKEN_KEY]
            ?: return null

        val accessExpiry = preferences[TOKEN_EXPIRY_KEY]
        val encryptedRefreshToken = preferences[ENCRYPTED_REFRESH_TOKEN_KEY]
        val refreshExpiry = preferences[REFRESH_TOKEN_EXPIRY_KEY]
        val sessionId = preferences[SESSION_ID_KEY]

        if (
            accessExpiry == null ||
            encryptedRefreshToken == null ||
            refreshExpiry == null ||
            sessionId.isNullOrBlank()
        ) {
            clearToken()
            return null
        }

        return try {
            StoredAuthToken(
                token = decrypt(encryptedAccessToken),
                expiresAtEpochMillis = accessExpiry,
                refreshToken = decrypt(encryptedRefreshToken),
                refreshExpiresAtEpochMillis = refreshExpiry,
                sessionId = sessionId
            )
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            clearToken()
            null
        }
    }

    override suspend fun clearToken() {
        dataStore.edit { preferences ->
            preferences.remove(ENCRYPTED_TOKEN_KEY)
            preferences.remove(TOKEN_EXPIRY_KEY)
            preferences.remove(ENCRYPTED_REFRESH_TOKEN_KEY)
            preferences.remove(REFRESH_TOKEN_EXPIRY_KEY)
            preferences.remove(SESSION_ID_KEY)
        }
    }

    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())

        val encryptedBytes = cipher.doFinal(
            value.toByteArray(Charsets.UTF_8)
        )

        val combined = cipher.iv + encryptedBytes

        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(encryptedValue: String): String {
        val combined = Base64.decode(encryptedValue, Base64.NO_WRAP)

        require(combined.size > GCM_IV_LENGTH) {
            "Invalid encrypted value"
        }

        val iv = combined.copyOfRange(0, GCM_IV_LENGTH)
        val encryptedBytes = combined.copyOfRange(
            GCM_IV_LENGTH,
            combined.size
        )

        val cipher = Cipher.getInstance(TRANSFORMATION)

        cipher.init(
            Cipher.DECRYPT_MODE,
            getOrCreateSecretKey(),
            GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
        )

        return String(
            cipher.doFinal(encryptedBytes),
            Charsets.UTF_8
        )
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE)
        keyStore.load(null)

        val existingKey = keyStore.getKey(KEY_ALIAS, null) as? SecretKey

        if (existingKey != null) {
            return existingKey
        }

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEY_STORE
        )

        keyGenerator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or
                        KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(
                    KeyProperties.ENCRYPTION_PADDING_NONE
                )
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
        )

        return keyGenerator.generateKey()
    }

    private companion object {
        const val KEY_ALIAS = "enterprise_sales_auth_key"
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_IV_LENGTH = 12
        const val GCM_TAG_LENGTH_BITS = 128

        val ENCRYPTED_TOKEN_KEY =
            stringPreferencesKey("encrypted_access_token")

        val TOKEN_EXPIRY_KEY =
            longPreferencesKey("access_token_expiry")

        val ENCRYPTED_REFRESH_TOKEN_KEY =
            stringPreferencesKey("encrypted_refresh_token")

        val REFRESH_TOKEN_EXPIRY_KEY =
            longPreferencesKey("refresh_token_expiry")

        val SESSION_ID_KEY =
            stringPreferencesKey("session_id")
    }
}
