package com.smartledger.activator

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartledger.activator.core.BackupEnvelopeCrypto
import com.smartledger.activator.core.WesternDigits
import com.smartledger.activator.ui.components.DeliveryUtils
import com.smartledger.activator.ui.components.PassphraseDialog
import com.smartledger.activator.ui.screens.HistoryScreen
import com.smartledger.activator.ui.screens.IssueScreen
import com.smartledger.activator.ui.screens.KeysScreen
import com.smartledger.activator.ui.screens.LockScreen
import com.smartledger.activator.ui.screens.VerifyScreen
import com.smartledger.activator.ui.theme.ActivatorTheme
import com.smartledger.activator.ui.viewmodel.ActivatorViewModel
import com.smartledger.activator.ui.viewmodel.PendingBackupExport

class MainActivity : FragmentActivity() {
    private val viewModel: ActivatorViewModel by viewModels()

    // Activity-level launchers survive LockScreen transitions and never get disposed on onStop().
    private val openKeyBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            readAndStageKeyBackupUris(uris)
        }
    }

    private val openRegistryBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            readAndStageBackupUri(
                uri = uri,
                maxBytes = 10 * 1024 * 1024,
                expectedFormat = BackupEnvelopeCrypto.FORMAT_REGISTRY_BACKUP
            )
        }
    }

    private val openPemLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        when (val result = DeliveryUtils.readUriTextDetailed(this, uri, maxBytes = 64 * 1024)) {
            is DeliveryUtils.ReadFileResult.Success -> viewModel.stagePemImport(result.text)
            is DeliveryUtils.ReadFileResult.Empty -> viewModel.emitStatus(getString(R.string.toast_backup_file_empty), true)
            is DeliveryUtils.ReadFileResult.TooLarge -> viewModel.emitStatus(getString(R.string.toast_backup_file_too_large), true)
            is DeliveryUtils.ReadFileResult.Error -> viewModel.emitStatus(result.message ?: getString(R.string.toast_file_error), true)
        }
    }

    private val openSlicVerifyLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        when (val result = DeliveryUtils.readUriTextDetailed(this, uri, maxBytes = 64 * 1024)) {
            is DeliveryUtils.ReadFileResult.Success -> viewModel.stageSlicVerifyToken(result.text)
            is DeliveryUtils.ReadFileResult.Empty -> viewModel.emitStatus(getString(R.string.toast_backup_file_empty), true)
            is DeliveryUtils.ReadFileResult.TooLarge -> viewModel.emitStatus(getString(R.string.toast_backup_file_too_large), true)
            is DeliveryUtils.ReadFileResult.Error -> viewModel.emitStatus(result.message ?: getString(R.string.toast_file_error), true)
        }
    }

    private val saveBackupDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val export = viewModel.pendingBackupExport.value ?: return@registerForActivityResult
        if (uri == null) return@registerForActivityResult
        val bytesWritten = DeliveryUtils.writeUriText(this, uri, export.envelopeJson)
        if (bytesWritten != null && bytesWritten > 0) {
            viewModel.dismissPendingBackupExport()
            viewModel.emitStatus(
                getString(R.string.toast_backup_saved_bytes, WesternDigits.normalize(bytesWritten.toString())),
                isError = false
            )
        } else {
            viewModel.emitStatus(getString(R.string.toast_file_error), isError = true)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Strict protection against screenshots, screen recording, and recents thumbnail leakage.
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        handleIncomingIntent(intent)
        setContent {
            ActivatorTheme {
                ActivatorRoot(
                    viewModel = viewModel,
                    onRequestImportEncryptedKeyFile = ::launchOpenKeyBackup,
                    onRequestImportRegistryFile = ::launchOpenRegistryBackup,
                    onRequestImportPemFile = ::launchOpenPem,
                    onRequestImportSlicFile = ::launchOpenSlicVerify,
                    onRequestSavePendingBackup = ::launchSavePendingBackup
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.onActivityResumed()
    }

    override fun onStop() {
        super.onStop()
        // Re-lock on backgrounding, skipping transient config changes and bounded in-app pickers.
        viewModel.onActivityStopped(isChangingConfigurations)
    }

    private fun launchOpenKeyBackup() {
        viewModel.allowNextInAppExternalFlow()
        openKeyBackupLauncher.launch(arrayOf("*/*", "application/json", "application/octet-stream"))
    }

    private fun launchOpenRegistryBackup() {
        viewModel.allowNextInAppExternalFlow()
        openRegistryBackupLauncher.launch(arrayOf("*/*", "application/json", "application/octet-stream"))
    }

    private fun launchOpenPem() {
        viewModel.allowNextInAppExternalFlow()
        openPemLauncher.launch(arrayOf("*/*", "text/plain", "application/x-pem-file"))
    }

    private fun launchOpenSlicVerify() {
        viewModel.allowNextInAppExternalFlow()
        openSlicVerifyLauncher.launch(arrayOf("*/*", "text/plain", "application/octet-stream"))
    }

    private fun launchSavePendingBackup() {
        val export = viewModel.pendingBackupExport.value ?: return
        viewModel.allowNextInAppExternalFlow()
        saveBackupDocumentLauncher.launch(export.fileName)
    }

    private fun readAndStageKeyBackupUris(uris: List<Uri>) {
        if (uris.size == 1) {
            readAndStageBackupUri(
                uri = uris.first(),
                maxBytes = 512 * 1024,
                expectedFormat = BackupEnvelopeCrypto.FORMAT_KEY_BACKUP
            )
            return
        }
        val items = mutableListOf<Pair<String, String?>>()
        var firstError: String? = null
        for (uri in uris) {
            when (val result = DeliveryUtils.readUriTextDetailed(this, uri, maxBytes = 512 * 1024)) {
                is DeliveryUtils.ReadFileResult.Success -> items.add(result.text to result.fileName)
                is DeliveryUtils.ReadFileResult.Empty -> {
                    if (firstError == null) firstError = getString(R.string.toast_backup_file_empty)
                }
                is DeliveryUtils.ReadFileResult.TooLarge -> {
                    if (firstError == null) firstError = getString(R.string.toast_backup_file_too_large)
                }
                is DeliveryUtils.ReadFileResult.Error -> {
                    if (firstError == null) firstError = result.message ?: getString(R.string.toast_file_error)
                }
            }
        }
        if (items.isEmpty()) {
            viewModel.emitStatus(firstError ?: getString(R.string.toast_file_error), isError = true)
        } else {
            viewModel.stageIncomingBackupBatch(
                items = items,
                expectedFormat = BackupEnvelopeCrypto.FORMAT_KEY_BACKUP
            )
        }
    }

    private fun readAndStageBackupUri(
        uri: Uri,
        maxBytes: Int,
        expectedFormat: String?
    ) {
        when (val result = DeliveryUtils.readUriTextDetailed(this, uri, maxBytes = maxBytes)) {
            is DeliveryUtils.ReadFileResult.Success -> {
                val trimmed = result.text.trim()
                if (expectedFormat == null &&
                    (trimmed.contains("BEGIN PRIVATE KEY") || trimmed.contains("BEGIN EC PRIVATE KEY"))
                ) {
                    viewModel.stagePemImport(result.text)
                } else if (expectedFormat == null && trimmed.startsWith("SLK1.")) {
                    viewModel.stageSlicVerifyToken(trimmed)
                } else {
                    viewModel.stageIncomingBackupText(
                        rawText = result.text,
                        fileName = result.fileName,
                        expectedFormat = expectedFormat
                    )
                }
            }
            is DeliveryUtils.ReadFileResult.Empty -> {
                viewModel.emitStatus(getString(R.string.toast_backup_file_empty), isError = true)
            }
            is DeliveryUtils.ReadFileResult.TooLarge -> {
                viewModel.emitStatus(getString(R.string.toast_backup_file_too_large), isError = true)
            }
            is DeliveryUtils.ReadFileResult.Error -> {
                viewModel.emitStatus(result.message ?: getString(R.string.toast_file_error), isError = true)
            }
        }
    }

    private fun handleIncomingIntent(incoming: Intent?) {
        val intent = incoming ?: return
        if (intent.getBooleanExtra(EXTRA_INTENT_HANDLED, false)) return
        val action = intent.action ?: return
        if (action != Intent.ACTION_VIEW && action != Intent.ACTION_SEND) return
        intent.putExtra(EXTRA_INTENT_HANDLED, true)

        val uri: Uri? = when (action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
            else -> null
        }

        if (uri != null) {
            readAndStageBackupUri(
                uri = uri,
                maxBytes = 10 * 1024 * 1024,
                expectedFormat = null
            )
            return
        }

        if (action == Intent.ACTION_SEND) {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
            if (sharedText.isNotEmpty()) {
                if (sharedText.startsWith("SLK1.")) {
                    viewModel.stageSlicVerifyToken(sharedText)
                } else if (sharedText.contains("BEGIN PRIVATE KEY") || sharedText.contains("BEGIN EC PRIVATE KEY")) {
                    viewModel.stagePemImport(sharedText)
                } else {
                    viewModel.stageIncomingBackupText(
                        rawText = sharedText,
                        fileName = null,
                        expectedFormat = null
                    )
                }
            }
        }
    }

    companion object {
        private const val EXTRA_INTENT_HANDLED = "com.smartledger.activator.EXTRA_INTENT_HANDLED"
    }
}

private data class NavTab(val labelRes: Int, val icon: ImageVector)

@Composable
private fun ActivatorRoot(
    viewModel: ActivatorViewModel,
    onRequestImportEncryptedKeyFile: () -> Unit,
    onRequestImportRegistryFile: () -> Unit,
    onRequestImportPemFile: () -> Unit,
    onRequestImportSlicFile: () -> Unit,
    onRequestSavePendingBackup: () -> Unit
) {
    val context = LocalContext.current
    val isPinConfigured by viewModel.isPinConfigured.collectAsStateWithLifecycle()
    val isLocked by viewModel.isLocked.collectAsStateWithLifecycle()
    val biometricEnabled by viewModel.biometricEnabled.collectAsStateWithLifecycle()
    val keys by viewModel.keys.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val lastIssued by viewModel.lastIssued.collectAsStateWithLifecycle()
    val verifyResult by viewModel.verifyResult.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val pendingBackupImport by viewModel.pendingBackupImport.collectAsStateWithLifecycle()
    val pendingBackupExport by viewModel.pendingBackupExport.collectAsStateWithLifecycle()
    val pendingPemImport by viewModel.pendingPemImport.collectAsStateWithLifecycle()
    val pendingSlicVerifyToken by viewModel.pendingSlicVerifyToken.collectAsStateWithLifecycle()
    val pendingNavigationTab by viewModel.pendingNavigationTab.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var changingPin by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage, isLocked) {
        if (isLocked) return@LaunchedEffect
        val msg = statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = msg.first,
            duration = SnackbarDuration.Long
        )
        viewModel.clearStatus()
    }

    LaunchedEffect(pendingNavigationTab, isLocked) {
        if (isLocked) return@LaunchedEffect
        val target = pendingNavigationTab ?: return@LaunchedEffect
        selectedTab = target
        viewModel.consumePendingNavigationTab()
    }

    if (!isPinConfigured || isLocked || changingPin) {
        val lockNotice = when {
            pendingBackupImport != null -> {
                val fileName = pendingBackupImport?.fileName
                if (!fileName.isNullOrBlank()) {
                    stringResource(R.string.lock_pending_backup_notice, fileName)
                } else {
                    stringResource(R.string.lock_pending_backup_notice_generic)
                }
            }
            statusMessage?.second == true -> statusMessage?.first
            else -> null
        }
        LockScreen(
            isPinConfigured = isPinConfigured,
            biometricEnabled = biometricEnabled,
            onSetupPin = { pin ->
                if (changingPin) {
                    viewModel.changePin(pin).also { if (it.isSuccess) changingPin = false }
                } else {
                    viewModel.setupPin(pin)
                }
            },
            onVerifyPin = viewModel::verifyPin,
            onBiometricSuccess = viewModel::unlockWithBiometric,
            remainingLockoutSeconds = viewModel::remainingLockoutSeconds,
            isChangePinMode = changingPin,
            onCancelChangePin = { changingPin = false },
            pendingNotice = lockNotice
        )
        return
    }

    val tabs = listOf(
        NavTab(R.string.nav_issue, Icons.Default.VpnKey),
        NavTab(R.string.nav_history, Icons.Default.History),
        NavTab(R.string.nav_verify, Icons.Default.VerifiedUser),
        NavTab(R.string.nav_keys, Icons.Default.Key)
    )
    val activeKey = keys.firstOrNull { it.isActive } ?: keys.firstOrNull { !it.isArchived }

    Scaffold(
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                val isErr = statusMessage?.second == true
                Snackbar(
                    snackbarData = data,
                    containerColor = if (isErr) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    contentColor = if (isErr) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary
                )
            }
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(stringResource(tab.labelRes)) }
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (selectedTab) {
                0 -> IssueScreen(
                    activeKey = activeKey,
                    lastIssued = lastIssued,
                    isBusy = isBusy,
                    onGoToKeys = { selectedTab = 3 },
                    onIssue = { dev, name, phone, ref, notes ->
                        viewModel.issueFullLicense(dev, name, phone, ref, notes)
                    },
                    onClearLastIssued = viewModel::clearLastIssued,
                    onBeforeExternalActivity = viewModel::allowNextInAppExternalFlow
                )
                1 -> HistoryScreen(
                    records = history,
                    searchQuery = searchQuery,
                    onSearchChange = viewModel::updateSearchQuery,
                    onDelete = viewModel::deleteLicenseRecord,
                    onPrepareExportRegistry = viewModel::prepareEncryptedRegistryExport,
                    onRequestImportRegistryFile = onRequestImportRegistryFile,
                    onBeforeExternalActivity = viewModel::allowNextInAppExternalFlow
                )
                2 -> VerifyScreen(
                    result = verifyResult,
                    isBusy = isBusy,
                    pendingSlicToken = pendingSlicVerifyToken,
                    onConsumePendingSlicToken = viewModel::consumePendingSlicVerifyToken,
                    onRequestImportSlicFile = onRequestImportSlicFile,
                    onVerify = viewModel::verifyToken
                )
                3 -> KeysScreen(
                    keys = keys,
                    biometricEnabled = biometricEnabled,
                    isBusy = isBusy,
                    pendingPemImport = pendingPemImport,
                    onConsumePendingPemImport = viewModel::clearPendingPemImport,
                    onGenerateKey = viewModel::generateKey,
                    onImportPem = viewModel::importPrivateKeyPem,
                    onSetActiveKey = viewModel::setActiveKey,
                    onArchiveKey = viewModel::archiveKey,
                    onExportKeyring = viewModel::exportPublicKeyringPem,
                    onPrepareEncryptedKeyExport = viewModel::prepareEncryptedKeyExport,
                    onRequestImportPemFile = onRequestImportPemFile,
                    onRequestImportEncryptedKeyFile = onRequestImportEncryptedKeyFile,
                    onBiometricToggle = viewModel::setBiometricEnabled,
                    onChangePinClick = { changingPin = true },
                    onLockNowClick = viewModel::lockApp,
                    onBeforeExternalActivity = viewModel::allowNextInAppExternalFlow
                )
            }
        }
    }

    pendingBackupImport?.let { pending ->
        val dialogTitle = if (pending.format == BackupEnvelopeCrypto.FORMAT_KEY_BACKUP) {
            stringResource(R.string.keys_passphrase_import_title)
        } else {
            stringResource(R.string.history_passphrase_import_title)
        }
        val fileLabel = pending.fileName?.takeIf { it.isNotBlank() }
        val subtitle = when {
            pending.queueTotal > 1 -> WesternDigits.normalize(
                stringResource(
                    R.string.backup_file_queue_subtitle,
                    pending.queueIndex,
                    pending.queueTotal,
                    fileLabel ?: ""
                )
            )
            fileLabel != null -> stringResource(R.string.backup_file_subtitle, fileLabel)
            else -> null
        }
        key(pending.envelopeJson, pending.queueIndex, pending.queueTotal) {
            PassphraseDialog(
                title = dialogTitle,
                subtitle = subtitle,
                requireConfirmation = false,
                externalError = pending.errorMessage,
                isBusy = isBusy,
                onDismiss = { if (!isBusy) viewModel.dismissPendingBackupImport() },
                onConfirm = { pass -> viewModel.submitPendingBackupPassphrase(pass) }
            )
        }
    }

    pendingBackupExport?.let { export ->
        BackupExportReadyDialog(
            export = export,
            onSaveToDevice = onRequestSavePendingBackup,
            onShareFile = {
                viewModel.allowNextInAppExternalFlow()
                DeliveryUtils.shareExportFile(
                    context = context,
                    fileName = export.fileName,
                    content = export.envelopeJson,
                    mimeType = "application/octet-stream"
                )
            },
            onDismiss = viewModel::dismissPendingBackupExport
        )
    }
}

@Composable
private fun BackupExportReadyDialog(
    export: PendingBackupExport,
    onSaveToDevice: () -> Unit,
    onShareFile: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.backup_export_ready_title), style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = WesternDigits.normalize(export.summary),
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = WesternDigits.normalize(
                        stringResource(
                            R.string.backup_export_ready_size,
                            export.fileName,
                            WesternDigits.normalize(export.byteCount.toString())
                        )
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.backup_export_ready_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = onSaveToDevice,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Save, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.backup_export_save_device))
                }
                OutlinedButton(
                    onClick = onShareFile,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Share, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.backup_export_share_file))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text(stringResource(R.string.btn_close))
            }
        }
    )
}
