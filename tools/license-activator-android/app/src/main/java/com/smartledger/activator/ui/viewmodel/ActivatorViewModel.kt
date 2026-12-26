package com.smartledger.activator.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartledger.activator.ActivatorApp
import com.smartledger.activator.core.LicenseProtocol
import com.smartledger.activator.data.local.IssuedLicenseEntity
import com.smartledger.activator.data.security.KeyImportReport
import com.smartledger.activator.data.security.SigningKeyMeta
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ActivatorViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ActivatorApp
    private val authStore = app.authStore
    private val repository = app.repository

    private val _isPinConfigured = MutableStateFlow(authStore.isPinConfigured())
    val isPinConfigured: StateFlow<Boolean> = _isPinConfigured.asStateFlow()

    private val _isLocked = MutableStateFlow(true)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _biometricEnabled = MutableStateFlow(authStore.biometricEnabled)
    val biometricEnabled: StateFlow<Boolean> = _biometricEnabled.asStateFlow()

    private val _keys = MutableStateFlow<List<SigningKeyMeta>>(emptyList())
    val keys: StateFlow<List<SigningKeyMeta>> = _keys.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val history: StateFlow<List<IssuedLicenseEntity>> = _searchQuery
        .flatMapLatest { q -> repository.observeLicenses(q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _lastIssued = MutableStateFlow<IssuedLicenseEntity?>(null)
    val lastIssued: StateFlow<IssuedLicenseEntity?> = _lastIssued.asStateFlow()

    private val _verifyResult = MutableStateFlow<LicenseProtocol.VerificationResult?>(null)
    val verifyResult: StateFlow<LicenseProtocol.VerificationResult?> = _verifyResult.asStateFlow()

    private val _statusMessage = MutableStateFlow<Pair<String, Boolean>?>(null) // message to isError
    val statusMessage: StateFlow<Pair<String, Boolean>?> = _statusMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        if (!_isPinConfigured.value) {
            _isLocked.value = true
        }
        viewModelScope.launch {
            repository.seedBuildKeyIfConfigured()
            refreshKeys()
        }
    }

    fun lockApp() {
        _isLocked.value = true
    }

    fun unlockWithBiometric() {
        if (_isPinConfigured.value) {
            _isLocked.value = false
        }
    }

    fun setupPin(pin: String): Result<Unit> = runCatching {
        authStore.setPin(pin)
        _isPinConfigured.value = true
        _isLocked.value = false
    }

    fun changePin(pin: String): Result<Unit> = runCatching {
        authStore.setPin(pin)
        emitStatus("تم تحديث رمز PIN بنجاح", false)
    }

    fun verifyPin(pin: String): Boolean {
        val ok = authStore.verifyPin(pin)
        if (ok) _isLocked.value = false
        return ok
    }

    fun remainingLockoutSeconds(): Long = authStore.remainingLockoutSeconds()

    fun setBiometricEnabled(enabled: Boolean) {
        authStore.biometricEnabled = enabled
        _biometricEnabled.value = enabled
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearStatus() {
        _statusMessage.value = null
    }

    fun clearLastIssued() {
        _lastIssued.value = null
    }

    fun emitStatus(message: String, isError: Boolean = false) {
        _statusMessage.value = message to isError
    }

    fun refreshKeys() {
        viewModelScope.launch {
            runCatching { repository.listKeys() }
                .onSuccess { _keys.value = it }
                .onFailure { emitStatus(it.message ?: "تعذر قراءة المفاتيح", true) }
        }
    }

    fun generateKey(kid: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val created = repository.generateAndSaveKey(kid)
                refreshKeys()
                emitStatus("تم توليد وتفعيل المفتاح ${created.kid} بنجاح (البصمة: ${created.fingerprint})")
                onDone(true)
            } catch (e: Exception) {
                emitStatus(e.message ?: "تعذر توليد المفتاح", true)
                onDone(false)
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun importPrivateKeyPem(kid: String, pem: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val imported = repository.importPrivateKeyPem(kid, pem)
                refreshKeys()
                emitStatus("تم استيراد المفتاح ${imported.kid} وحفظه مشفّراً بنجاح")
                onDone(true)
            } catch (e: Exception) {
                emitStatus(e.message ?: "تعذر استيراد المفتاح الخاص", true)
                onDone(false)
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun setActiveKey(kid: String) {
        viewModelScope.launch {
            runCatching { repository.setActiveKey(kid) }
                .onSuccess {
                    refreshKeys()
                    emitStatus("أصبح المفتاح $kid هو المفتاح النشط للإصدار")
                }
                .onFailure { emitStatus(it.message ?: "تعذر تغيير المفتاح النشط", true) }
        }
    }

    fun archiveKey(kid: String) {
        viewModelScope.launch {
            runCatching { repository.archiveKey(kid) }
                .onSuccess {
                    refreshKeys()
                    emitStatus("تمت أرشفة المفتاح $kid مع الاحتفاظ به لفحص التراخيص القديمة")
                }
                .onFailure { emitStatus(it.message ?: "تعذر أرشفة المفتاح", true) }
        }
    }

    fun exportPublicKeyringPem(onReady: (String) -> Unit) {
        viewModelScope.launch {
            runCatching { repository.exportPublicKeyringPem() }
                .onSuccess(onReady)
                .onFailure { emitStatus(it.message ?: "لا توجد مفاتيح عامة", true) }
        }
    }

    fun exportAllKeysBackup(passphrase: String, onReady: (Int, String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val (count, envelope) = repository.exportAllKeysBackup(passphrase)
                onReady(count, envelope)
                emitStatus("تم تشفير كل أزواج المفاتيح (خاص + عام): $count زوج")
            } catch (e: Exception) {
                emitStatus(e.message ?: "تعذر تصدير أزواج المفاتيح", true)
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun exportFullUnifiedBackup(passphrase: String, onReady: (Int, Int, String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val (keyCount, licCount, envelope) = repository.exportFullUnifiedBackup(passphrase)
                onReady(keyCount, licCount, envelope)
                emitStatus("تم تشفير النسخة الشاملة ($keyCount زوج مفاتيح + $licCount ترخيص)")
            } catch (e: Exception) {
                emitStatus(e.message ?: "تعذر تصدير النسخة الشاملة", true)
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun exportEncryptedKeyBackup(kid: String, passphrase: String, onReady: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val envelope = repository.exportEncryptedKeyBackup(kid, passphrase)
                onReady(envelope)
                emitStatus("تم تشفير النسخة الاحتياطية لزوج المفتاح $kid (خاص + عام)")
            } catch (e: Exception) {
                emitStatus(e.message ?: "تعذر تشفير المفتاح", true)
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun importEncryptedKeyBackup(envelopeJson: String, passphrase: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val report = repository.importEncryptedKeyBackup(envelopeJson, passphrase)
                refreshKeys()
                emitStatus(formatKeyImportSummary(report), isError = report.conflictKids.isNotEmpty() && report.addedCount == 0 && report.skippedCount == 0)
                onDone(true)
            } catch (e: Exception) {
                emitStatus(e.message ?: "تعذر استعادة المفاتيح المشفّرة", true)
                onDone(false)
            } finally {
                _isBusy.value = false
            }
        }
    }

    private fun formatKeyImportSummary(report: KeyImportReport): String {
        val parts = mutableListOf<String>()
        if (report.addedCount > 0) parts.add("تمت إضافة ${report.addedCount} زوج جديد")
        if (report.skippedCount > 0) parts.add("${report.skippedCount} موجود مسبقاً")
        if (report.licensesRestored > 0) parts.add("واستُعيد ${report.licensesRestored} ترخيص")
        if (report.conflictKids.isNotEmpty()) {
            parts.add("تعارض بصمة في: ${report.conflictKids.joinToString(", ")}")
        }
        return if (parts.isEmpty()) {
            "لا توجد مفاتيح جديدة للاستعادة (الإجمالي: ${report.totalCount})"
        } else {
            parts.joinToString(" • ") + " (الإجمالي: ${report.totalCount})"
        }
    }

    fun issueFullLicense(
        deviceCode: String,
        customerName: String,
        phone: String,
        receiptRef: String,
        notes: String,
        onIssued: (IssuedLicenseEntity) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val entity = repository.issueAndSaveFullLicense(
                    deviceCode = deviceCode,
                    customerName = customerName,
                    phone = phone,
                    receiptRef = receiptRef,
                    notes = notes
                )
                _lastIssued.value = entity
                emitStatus("تم إصدار رمز تفعيل النسخة الكاملة والتحقق منه ذاتياً بنجاح ✓")
                onIssued(entity)
            } catch (e: Exception) {
                emitStatus(e.message ?: "تعذر إصدار رمز التفعيل", true)
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun deleteLicenseRecord(licenseId: String) {
        viewModelScope.launch {
            runCatching { repository.deleteRecord(licenseId) }
                .onSuccess { emitStatus("تم حذف السجل من هذا الجهاز") }
                .onFailure { emitStatus(it.message ?: "تعذر حذف السجل", true) }
        }
    }

    fun verifyToken(rawToken: String, expectedDeviceCode: String, externalPublicKeyPem: String) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                _verifyResult.value = repository.verifyToken(rawToken, expectedDeviceCode, externalPublicKeyPem)
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun clearVerifyResult() {
        _verifyResult.value = null
    }

    fun exportEncryptedRegistry(passphrase: String, onReady: (Int, String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val backup: Pair<Int, String> = repository.exportEncryptedRegistryBackup(passphrase)
                val count = backup.first
                val envelope = backup.second
                onReady(count, envelope)
                emitStatus("تم تشفير نسخة السجل ($count ترخيص)")
            } catch (e: Exception) {
                emitStatus(e.message ?: "تعذر تصدير السجل المشفّر", true)
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun importEncryptedRegistry(envelopeJson: String, passphrase: String) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val report = repository.importEncryptedRegistryBackup(envelopeJson, passphrase)
                if (report.keyReport != null) {
                    refreshKeys()
                    emitStatus(formatKeyImportSummary(report.keyReport))
                } else {
                    emitStatus("تمت استعادة ${report.licensesRestored} ترخيص إلى السجل بنجاح")
                }
            } catch (e: Exception) {
                emitStatus(e.message ?: "تعذر استعادة النسخة المشفّرة", true)
            } finally {
                _isBusy.value = false
            }
        }
    }
}
