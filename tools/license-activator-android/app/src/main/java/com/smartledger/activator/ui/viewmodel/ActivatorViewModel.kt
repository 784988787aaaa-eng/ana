package com.smartledger.activator.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartledger.activator.ActivatorApp
import com.smartledger.activator.core.AppLockPolicy
import com.smartledger.activator.core.BackupEnvelopeCrypto
import com.smartledger.activator.core.LicenseProtocol
import com.smartledger.activator.core.WesternDigits
import com.smartledger.activator.data.local.IssuedLicenseEntity
import com.smartledger.activator.data.security.SigningKeyMeta
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PendingBackupImport(
    val format: String,
    val envelopeJson: String,
    val fileName: String?,
    val errorMessage: String? = null,
    val queueIndex: Int = 1,
    val queueTotal: Int = 1
)

data class PendingBackupExport(
    val format: String,
    val fileName: String,
    val envelopeJson: String,
    val byteCount: Int,
    val summary: String
)

@OptIn(ExperimentalCoroutinesApi::class)
class ActivatorViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ActivatorApp
    private val authStore = app.authStore
    private val repository = app.repository
    private val lockPolicy = AppLockPolicy()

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

    private val _pendingBackupImport = MutableStateFlow<PendingBackupImport?>(null)
    val pendingBackupImport: StateFlow<PendingBackupImport?> = _pendingBackupImport.asStateFlow()

    private val _pendingBackupExport = MutableStateFlow<PendingBackupExport?>(null)
    val pendingBackupExport: StateFlow<PendingBackupExport?> = _pendingBackupExport.asStateFlow()

    private val _pendingPemImport = MutableStateFlow<String?>(null)
    val pendingPemImport: StateFlow<String?> = _pendingPemImport.asStateFlow()

    private val _pendingSlicVerifyToken = MutableStateFlow<String?>(null)
    val pendingSlicVerifyToken: StateFlow<String?> = _pendingSlicVerifyToken.asStateFlow()

    private val _pendingNavigationTab = MutableStateFlow<Int?>(null)
    val pendingNavigationTab: StateFlow<Int?> = _pendingNavigationTab.asStateFlow()

    init {
        if (!_isPinConfigured.value) {
            _isLocked.value = true
        }
        refreshKeys()
    }

    fun allowNextInAppExternalFlow() {
        lockPolicy.allowNextInAppExternalFlow()
    }

    fun onActivityStopped(isChangingConfigurations: Boolean) {
        if (!isChangingConfigurations && lockPolicy.shouldLockOnStop()) {
            lockApp()
        }
    }

    fun onActivityResumed() {
        if (lockPolicy.shouldLockOnResume()) {
            lockApp()
        }
    }

    fun lockApp() {
        lockPolicy.reset()
        _isLocked.value = true
    }

    fun unlockWithBiometric() {
        if (_isPinConfigured.value) {
            lockPolicy.reset()
            _isLocked.value = false
        }
    }

    fun setupPin(pin: String): Result<Unit> = runCatching {
        authStore.setPin(pin)
        lockPolicy.reset()
        _isPinConfigured.value = true
        _isLocked.value = false
    }

    fun changePin(pin: String): Result<Unit> = runCatching {
        authStore.setPin(pin)
        emitStatus("تم تحديث رمز PIN بنجاح", false)
    }

    fun verifyPin(pin: String): Boolean {
        val ok = authStore.verifyPin(pin)
        if (ok) {
            lockPolicy.reset()
            _isLocked.value = false
        }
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
        _statusMessage.value = WesternDigits.normalize(message) to isError
    }

    fun consumePendingNavigationTab() {
        _pendingNavigationTab.value = null
    }

    fun stagePemImport(pemText: String) {
        _pendingPemImport.value = pemText
        _pendingNavigationTab.value = 3
    }

    fun clearPendingPemImport() {
        _pendingPemImport.value = null
    }

    fun stageSlicVerifyToken(tokenText: String) {
        _pendingSlicVerifyToken.value = tokenText.trim()
        _pendingNavigationTab.value = 2
    }

    fun consumePendingSlicVerifyToken() {
        _pendingSlicVerifyToken.value = null
    }

    private val pendingImportQueue = ArrayDeque<PendingBackupImport>()

    fun dismissPendingBackupImport() {
        pendingImportQueue.clear()
        _pendingBackupImport.value = null
    }

    fun dismissPendingBackupExport() {
        _pendingBackupExport.value = null
    }

    fun stageIncomingBackupText(
        rawText: String,
        fileName: String?,
        expectedFormat: String? = null
    ): Boolean = stageIncomingBackupBatch(
        items = listOf(rawText to fileName),
        expectedFormat = expectedFormat
    ) > 0

    fun stageIncomingBackupBatch(
        items: List<Pair<String, String?>>,
        expectedFormat: String? = null
    ): Int {
        if (items.isEmpty()) return 0
        val staged = mutableListOf<PendingBackupImport>()
        var firstError: String? = null

        for ((rawText, fileName) in items) {
            val inspected = runCatching { BackupEnvelopeCrypto.inspectEnvelope(rawText) }
                .getOrElse { err ->
                    if (firstError == null) {
                        firstError = err.message ?: "ملف النسخة الاحتياطية غير صالح أو فارغ"
                    }
                    continue
                }

            if (expectedFormat != null && inspected.format != expectedFormat) {
                if (firstError == null) {
                    firstError = when (inspected.format) {
                        BackupEnvelopeCrypto.FORMAT_KEY_BACKUP ->
                            "هذا الملف نسخة مفتاح مشفّر (.slkey) وليس نسخة سجل تراخيص (.slreg)"
                        BackupEnvelopeCrypto.FORMAT_REGISTRY_BACKUP ->
                            "هذا الملف نسخة سجل تراخيص (.slreg) وليس نسخة مفتاح مشفّر (.slkey)"
                        else -> "نوع ملف النسخة الاحتياطية غير متطابق"
                    }
                }
                continue
            }

            staged.add(
                PendingBackupImport(
                    format = inspected.format,
                    envelopeJson = inspected.normalizedJson,
                    fileName = fileName,
                    errorMessage = null
                )
            )
        }

        if (staged.isEmpty()) {
            emitStatus(firstError ?: "ملف النسخة الاحتياطية غير صالح أو فارغ", true)
            return 0
        }

        val total = staged.size
        val indexed = staged.mapIndexed { idx, item ->
            item.copy(queueIndex = idx + 1, queueTotal = total)
        }
        pendingImportQueue.clear()
        for (i in 1 until indexed.size) {
            pendingImportQueue.addLast(indexed[i])
        }
        val first = indexed.first()
        _pendingBackupImport.value = first
        _pendingNavigationTab.value = when (first.format) {
            BackupEnvelopeCrypto.FORMAT_KEY_BACKUP -> 3
            BackupEnvelopeCrypto.FORMAT_REGISTRY_BACKUP -> 1
            else -> null
        }
        return staged.size
    }

    fun submitPendingBackupPassphrase(passphrase: String) {
        val pending = _pendingBackupImport.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            _pendingBackupImport.value = pending.copy(errorMessage = null)
            try {
                when (pending.format) {
                    BackupEnvelopeCrypto.FORMAT_KEY_BACKUP -> {
                        val result = repository.importEncryptedKeyBackup(pending.envelopeJson, passphrase)
                        refreshKeys()
                        val next = pendingImportQueue.removeFirstOrNull()
                        _pendingBackupImport.value = next
                        val message = when {
                            result.replacedExisting ->
                                "تمت استعادة المفتاح ${result.meta.kid} واستبدال النسخة السابقة وتفعيله بنجاح"
                            result.alreadyExisted ->
                                "تمت استعادة وتفعيل المفتاح ${result.meta.kid} بنجاح"
                            else ->
                                "تمت استعادة المفتاح ${result.meta.kid} وحفظه وتفعيله بنجاح"
                        }
                        emitStatus(message, false)
                    }
                    BackupEnvelopeCrypto.FORMAT_REGISTRY_BACKUP -> {
                        val count = repository.importEncryptedRegistryBackup(pending.envelopeJson, passphrase)
                        val next = pendingImportQueue.removeFirstOrNull()
                        _pendingBackupImport.value = next
                        emitStatus("تمت استعادة $count ترخيص إلى السجل بنجاح", false)
                    }
                    else -> {
                        _pendingBackupImport.value = pending.copy(errorMessage = "نوع ملف النسخة الاحتياطية غير مدعوم")
                    }
                }
            } catch (e: Exception) {
                val errMsg = e.message ?: "تعذر فك تشفير النسخة الاحتياطية"
                _pendingBackupImport.value = pending.copy(errorMessage = WesternDigits.normalize(errMsg))
            } finally {
                _isBusy.value = false
            }
        }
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

    fun prepareEncryptedKeyExport(kid: String, passphrase: String) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val envelope = repository.exportEncryptedKeyBackup(kid, passphrase)
                val byteCount = envelope.toByteArray(Charsets.UTF_8).size
                _pendingBackupExport.value = PendingBackupExport(
                    format = BackupEnvelopeCrypto.FORMAT_KEY_BACKUP,
                    fileName = "${kid}_backup.slkey",
                    envelopeJson = envelope,
                    byteCount = byteCount,
                    summary = "المفتاح $kid — تم التشفير والتحقق الذاتي بنجاح"
                )
            } catch (e: Exception) {
                emitStatus(e.message ?: "تعذر تشفير المفتاح", true)
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun prepareEncryptedRegistryExport(passphrase: String) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val backup: Pair<Int, String> = repository.exportEncryptedRegistryBackup(passphrase)
                val count = backup.first
                val envelope = backup.second
                val byteCount = envelope.toByteArray(Charsets.UTF_8).size
                _pendingBackupExport.value = PendingBackupExport(
                    format = BackupEnvelopeCrypto.FORMAT_REGISTRY_BACKUP,
                    fileName = "smartledger_registry_${System.currentTimeMillis() / 1000}.slreg",
                    envelopeJson = envelope,
                    byteCount = byteCount,
                    summary = "سجل التراخيص ($count ترخيص) — تم التشفير بنجاح"
                )
            } catch (e: Exception) {
                emitStatus(e.message ?: "تعذر تصدير السجل المشفّر", true)
            } finally {
                _isBusy.value = false
            }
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
}
