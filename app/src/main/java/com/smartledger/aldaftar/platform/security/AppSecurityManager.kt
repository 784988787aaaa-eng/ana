package com.smartledger.aldaftar.platform.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
<<<<<<< HEAD
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
=======
import androidx.security.crypto.MasterKeys
import com.smartledger.aldaftar.domain.HashUtils
import kotlinx.coroutines.Dispatchers
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
import kotlinx.coroutines.withContext

class AppSecurityManager private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val securePrefs: SharedPreferences by lazy { initEncryptedPreferences() }

<<<<<<< HEAD
    private val _lockoutUntilMs = MutableStateFlow(0L)
    val lockoutUntilMs: StateFlow<Long> = _lockoutUntilMs.asStateFlow()

    @Volatile
    private var cachedFailedAttempts: Int = 0

    @Volatile
    private var failedAttemptsMutatedInMemory: Boolean = false

    @Volatile
    private var lockoutUntilMutatedInMemory: Boolean = false

    @Volatile
    private var storageWarmedUp: Boolean = false

    private fun initEncryptedPreferences(): SharedPreferences {
        return runCatching {
            val masterKey = MasterKey.Builder(appContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                appContext,
                ENCRYPTED_PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        }.getOrElse { err ->
            android.util.Log.w("AppSecurityManager", "Falling back to private SharedPreferences", err)
=======
    private fun initEncryptedPreferences(): SharedPreferences {
        return runCatching {
            val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
            EncryptedSharedPreferences.create(
                ENCRYPTED_PREFS_NAME,
                masterKeyAlias,
                appContext,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        }.getOrElse {
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
            appContext.getSharedPreferences(ENCRYPTED_PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    /**
     * Pre-warms EncryptedSharedPreferences off the main thread to eliminate UI thread lag.
     */
    suspend fun warmupStorage() {
        withContext(Dispatchers.IO) {
<<<<<<< HEAD
            // Touch securePrefs to trigger lazy initialization on IO dispatcher and hydrate memory cache
            val diskFailedAttempts = securePrefs.getInt(PREF_FAILED_PIN_ATTEMPTS, 0)
            val diskLockoutUntil = securePrefs.getLong(PREF_LOCKOUT_UNTIL_TIMESTAMP, 0L)
            if (!failedAttemptsMutatedInMemory) {
                cachedFailedAttempts = diskFailedAttempts
            }
            if (!lockoutUntilMutatedInMemory) {
                _lockoutUntilMs.value = diskLockoutUntil
            }
            storageWarmedUp = true
=======
            // Touch securePrefs to trigger lazy initialization on IO dispatcher
            securePrefs.contains("warmup_check")
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
        }
    }

    fun isBiometricEnabled(): Boolean = securePrefs.getBoolean(PREF_BIOMETRIC_ENABLED, false)
    
    fun setBiometricEnabled(enabled: Boolean) {
        securePrefs.edit().putBoolean(PREF_BIOMETRIC_ENABLED, enabled).apply()
    }

    fun isFastPasscodeEnabled(): Boolean = securePrefs.getBoolean(PREF_FAST_PASSCODE_ENABLED, false)

    fun setFastPasscodeEnabled(enabled: Boolean) {
        securePrefs.edit().putBoolean(PREF_FAST_PASSCODE_ENABLED, enabled).apply()
    }

<<<<<<< HEAD
    fun getFailedAttempts(): Int = if (storageWarmedUp || failedAttemptsMutatedInMemory) cachedFailedAttempts else {
        securePrefs.getInt(PREF_FAILED_PIN_ATTEMPTS, 0).also { cachedFailedAttempts = it }
    }

    fun incrementFailedAttemptsInMemory(): Int {
        val next = cachedFailedAttempts + 1
        cachedFailedAttempts = next
        failedAttemptsMutatedInMemory = true
        return next
    }

    fun persistFailedAttempts(attempts: Int) {
        securePrefs.edit().putInt(PREF_FAILED_PIN_ATTEMPTS, attempts).apply()
    }

    fun incrementFailedAttempts() {
        val next = getFailedAttempts() + 1
        cachedFailedAttempts = next
        failedAttemptsMutatedInMemory = true
        persistFailedAttempts(next)
    }

    fun clearLockoutStateInMemory(): Boolean {
        val needsWrite = cachedFailedAttempts != 0 || _lockoutUntilMs.value != 0L || !storageWarmedUp
        cachedFailedAttempts = 0
        _lockoutUntilMs.value = 0L
        failedAttemptsMutatedInMemory = true
        lockoutUntilMutatedInMemory = true
        return needsWrite
    }

    fun persistClearedLockoutState() {
        securePrefs.edit().remove(PREF_FAILED_PIN_ATTEMPTS).remove(PREF_LOCKOUT_UNTIL_TIMESTAMP).apply()
    }

    fun resetFailedAttempts() {
        if (clearLockoutStateInMemory()) {
            persistClearedLockoutState()
        }
    }

    fun getLockoutUntil(): Long = if (storageWarmedUp || lockoutUntilMutatedInMemory) _lockoutUntilMs.value else {
        securePrefs.getLong(PREF_LOCKOUT_UNTIL_TIMESTAMP, 0L).also { _lockoutUntilMs.value = it }
    }

    fun setLockoutUntilInMemory(timestamp: Long) {
        _lockoutUntilMs.value = timestamp
        lockoutUntilMutatedInMemory = true
    }

    fun persistLockoutUntil(timestamp: Long) {
        securePrefs.edit().putLong(PREF_LOCKOUT_UNTIL_TIMESTAMP, timestamp).apply()
    }

    fun setLockoutUntil(timestamp: Long) {
        _lockoutUntilMs.value = timestamp
        lockoutUntilMutatedInMemory = true
        persistLockoutUntil(timestamp)
=======
    fun getFailedAttempts(): Int = securePrefs.getInt(PREF_FAILED_PIN_ATTEMPTS, 0)

    fun incrementFailedAttempts() {
        val next = getFailedAttempts() + 1
        securePrefs.edit().putInt(PREF_FAILED_PIN_ATTEMPTS, next).apply()
    }

    fun resetFailedAttempts() {
        securePrefs.edit().remove(PREF_FAILED_PIN_ATTEMPTS).remove(PREF_LOCKOUT_UNTIL_TIMESTAMP).apply()
    }

    fun getLockoutUntil(): Long = securePrefs.getLong(PREF_LOCKOUT_UNTIL_TIMESTAMP, 0L)

    fun setLockoutUntil(timestamp: Long) {
        securePrefs.edit().putLong(PREF_LOCKOUT_UNTIL_TIMESTAMP, timestamp).apply()
    }

    fun hasAdminPin(): Boolean = !securePrefs.getString(PREF_ADMIN_PIN_HASH, null).isNullOrBlank()

    fun validateAdminPin(enteredPin: String): Boolean {
        val stored = securePrefs.getString(PREF_ADMIN_PIN_HASH, null) ?: return false
        return HashUtils.verifyPin(enteredPin, stored)
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
    }

    fun registerListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) =
        securePrefs.registerOnSharedPreferenceChangeListener(listener)

    fun unregisterListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) =
        securePrefs.unregisterOnSharedPreferenceChangeListener(listener)

    companion object {
        private const val ENCRYPTED_PREFS_NAME = "mizan_encrypted_sec_prefs"
        const val PREF_FAST_PASSCODE_ENABLED = "fast_passcode_enabled"
        const val PREF_BIOMETRIC_ENABLED = "biometric_enabled"
<<<<<<< HEAD
=======
        const val PREF_ADMIN_PIN_HASH = "admin_pin_hash"
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
        const val PREF_FAILED_PIN_ATTEMPTS = "failed_pin_attempts"
        const val PREF_LOCKOUT_UNTIL_TIMESTAMP = "lockout_until_timestamp"

        @Volatile private var INSTANCE: AppSecurityManager? = null

        fun getInstance(context: Context): AppSecurityManager = INSTANCE ?: synchronized(this) {
            INSTANCE ?: AppSecurityManager(context).also { INSTANCE = it }
        }
    }
}
