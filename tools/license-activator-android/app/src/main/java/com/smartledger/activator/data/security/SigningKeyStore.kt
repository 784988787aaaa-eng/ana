package com.smartledger.activator.data.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.smartledger.activator.core.BackupEnvelopeCrypto
import com.smartledger.activator.core.LicenseProtocol
import org.json.JSONArray
import org.json.JSONObject
import java.security.PrivateKey
import java.security.PublicKey
import java.util.Base64

data class SigningKeyMeta(
    val kid: String,
    val publicKeyPem: String,
    val fingerprint: String,
    val createdAt: Long,
    val isActive: Boolean,
    val isArchived: Boolean,
    val source: String = SigningKeyStore.KEY_SOURCE_GENERATED,
    val hasPrivateKey: Boolean = true
) {
    val keyringSnippet: String
        get() = LicenseProtocol.formatKeyringEntry(kid, publicKeyPem)
}

data class KeyImportReport(
    val addedCount: Int,
    val skippedCount: Int,
    val conflictKids: List<String>,
    val restoredActiveKid: String?,
    val totalCount: Int,
    val licensesRestored: Int = 0
)

/**
 * Pure JVM codec & merge engine for exporting, validating, merging, and build-seeding
 * complete ECDSA P-256 keypairs (BOTH private + public keys) without deleting history.
 */
object KeyPairRegistryCodec {
    private val ALLOWED_SOURCES = setOf(
        SigningKeyStore.KEY_SOURCE_GITHUB_BUILD,
        SigningKeyStore.KEY_SOURCE_GENERATED,
        SigningKeyStore.KEY_SOURCE_IMPORTED,
        SigningKeyStore.KEY_SOURCE_RESTORED
    )

    fun recordToExportObject(record: JSONObject): JSONObject {
        val validKid = LicenseProtocol.validateKid(record.getString("kid"))
        val pkcs8 = Base64.getDecoder().decode(record.getString("privateKeyPkcs8"))
        val privateKeyPem = LicenseProtocol.encodePem("PRIVATE KEY", pkcs8)
        val publicKeyPem = record.getString("publicKeyPem")
        val fingerprint = record.optString("fingerprint").ifBlank {
            LicenseProtocol.computeFingerprint(LicenseProtocol.parsePublicKeyPem(publicKeyPem).encoded)
        }
        val source = record.optString("source").takeIf { it in ALLOWED_SOURCES }
            ?: SigningKeyStore.KEY_SOURCE_GENERATED
        return JSONObject()
            .put("kid", validKid)
            .put("publicKeyPem", publicKeyPem)
            .put("privateKeyPem", privateKeyPem)
            .put("fingerprint", fingerprint)
            .put("createdAt", record.optLong("createdAt", 0L))
            .put("isActive", record.optBoolean("isActive", false))
            .put("isArchived", record.optBoolean("isArchived", false))
            .put("source", source)
    }

    fun exportAllPairsPayloadJson(records: List<JSONObject>, exportedAt: Long = System.currentTimeMillis()): String {
        val keysArray = JSONArray()
        records.forEach { keysArray.put(recordToExportObject(it)) }
        return JSONObject()
            .put("schemaVersion", 2)
            .put("exportedAt", exportedAt)
            .put("count", keysArray.length())
            .put("keys", keysArray)
            .toString()
    }

    fun exportSinglePairPayloadJson(record: JSONObject): String =
        recordToExportObject(record).toString()

    fun parseIncomingPairsArray(plainJson: String, format: String): JSONArray {
        val root = runCatching { JSONObject(plainJson) }
            .getOrElse { throw IllegalArgumentException("محتوى ملف المفاتيح غير صالح أو تالف") }
        return when (format) {
            BackupEnvelopeCrypto.FORMAT_KEY_BACKUP -> JSONArray().put(root)
            BackupEnvelopeCrypto.FORMAT_KEYRING_PAIR_BACKUP -> {
                root.optJSONArray("keys")
                    ?: throw IllegalArgumentException("لا توجد قائمة مفاتيح صالحة داخل النسخة الاحتياطية")
            }
            BackupEnvelopeCrypto.FORMAT_FULL_BACKUP -> {
                root.optJSONArray("keys") ?: JSONArray()
            }
            else -> throw IllegalArgumentException("نوع ملف النسخة الاحتياطية غير مدعوم")
        }
    }

    /**
     * Parses BOTH private and public PEMs, derives the canonical P-256 public key from the private key,
     * and rejects the pair if an included public key does not mathematically match the private key.
     */
    fun validateAndBuildRecord(
        kid: String,
        privateKeyPem: String,
        publicKeyPem: String?,
        createdAt: Long,
        isActive: Boolean,
        isArchived: Boolean,
        source: String
    ): JSONObject {
        val validKid = LicenseProtocol.validateKid(kid)
        val derived = LicenseProtocol.importPrivateKeyPem(validKid, privateKeyPem, createdAt)
        val trimmedPub = publicKeyPem?.trim().orEmpty()
        if (trimmedPub.isNotEmpty()) {
            val parsedPub = LicenseProtocol.parsePublicKeyPem(trimmedPub)
            val providedFp = LicenseProtocol.computeFingerprint(parsedPub.encoded)
            require(providedFp == derived.fingerprint) {
                "المفتاح العام للمعرّف $validKid لا يطابق المفتاح الخاص المرفق"
            }
        }
        val normalizedSource = source.takeIf { it in ALLOWED_SOURCES } ?: SigningKeyStore.KEY_SOURCE_RESTORED
        return JSONObject()
            .put("kid", validKid)
            .put("publicKeyPem", derived.publicKeyPem)
            .put("privateKeyPkcs8", Base64.getEncoder().encodeToString(derived.privateKeyPkcs8))
            .put("fingerprint", derived.fingerprint)
            .put("createdAt", createdAt.takeIf { it > 0L } ?: System.currentTimeMillis())
            .put("isActive", isActive && !isArchived)
            .put("isArchived", isArchived)
            .put("source", normalizedSource)
    }

    /**
     * Non-destructive merge: never removes existing keypairs and never overwrites a conflicting KID.
     * Preserves the existing active key if present; otherwise restores the backup's active key.
     */
    fun mergePairsIntoRecords(
        existing: List<JSONObject>,
        incomingArray: JSONArray,
        licensesRestored: Int = 0
    ): Pair<MutableList<JSONObject>, KeyImportReport> {
        val result = existing.map { JSONObject(it.toString()) }.toMutableList()
        val hasExistingActive = result.any { it.optBoolean("isActive", false) && !it.optBoolean("isArchived", false) }

        var addedCount = 0
        var skippedCount = 0
        val conflicts = mutableListOf<String>()
        var candidateActiveKid: String? = null
        var firstAddedNonArchivedKid: String? = null

        for (i in 0 until incomingArray.length()) {
            val obj = incomingArray.optJSONObject(i) ?: continue
            val rawKid = obj.optString("kid").trim()
            val privPem = obj.optString("privateKeyPem").trim()
            if (rawKid.isBlank() || privPem.isBlank()) continue
            val pubPem = obj.optString("publicKeyPem").takeIf { it.isNotBlank() }
            val createdAt = obj.optLong("createdAt", System.currentTimeMillis())
            val wantActive = obj.optBoolean("isActive", false)
            val isArchived = obj.optBoolean("isArchived", false)
            val source = obj.optString("source").takeIf { it in ALLOWED_SOURCES }
                ?: SigningKeyStore.KEY_SOURCE_RESTORED

            val normalized = validateAndBuildRecord(
                kid = rawKid,
                privateKeyPem = privPem,
                publicKeyPem = pubPem,
                createdAt = createdAt,
                isActive = false,
                isArchived = isArchived,
                source = source
            )
            val kid = normalized.getString("kid")
            val fp = normalized.getString("fingerprint")

            val match = result.firstOrNull { it.optString("kid") == kid }
            if (match != null) {
                val existingFp = match.optString("fingerprint")
                if (existingFp == fp) {
                    skippedCount++
                } else {
                    conflicts.add(kid)
                }
                continue
            }

            result.add(normalized)
            addedCount++
            if (wantActive && !isArchived && candidateActiveKid == null) {
                candidateActiveKid = kid
            }
            if (!isArchived && firstAddedNonArchivedKid == null) {
                firstAddedNonArchivedKid = kid
            }
        }

        var restoredActiveKid: String? = null
        if (!hasExistingActive) {
            val targetActiveKid = candidateActiveKid ?: firstAddedNonArchivedKid
                ?: result.firstOrNull { !it.optBoolean("isArchived", false) }?.optString("kid")
            if (targetActiveKid != null) {
                result.forEach { it.put("isActive", it.optString("kid") == targetActiveKid) }
                restoredActiveKid = targetActiveKid
            }
        }

        val report = KeyImportReport(
            addedCount = addedCount,
            skippedCount = skippedCount,
            conflictKids = conflicts,
            restoredActiveKid = restoredActiveKid,
            totalCount = result.size,
            licensesRestored = licensesRestored
        )
        return result to report
    }

    /**
     * Upserts the build-time keypair provisioned from GitHub Secrets without overwriting existing
     * keys or stealing active status from a user-selected key.
     */
    fun upsertBuildSeedRecord(
        existing: List<JSONObject>,
        kid: String,
        privateKeyB64: String,
        publicKeyB64: String?
    ): Pair<MutableList<JSONObject>, Boolean> {
        val cleanPrivB64 = privateKeyB64.replace(Regex("\\s+"), "")
        if (cleanPrivB64.isEmpty()) return existing.map { JSONObject(it.toString()) }.toMutableList() to false

        val privPem = String(Base64.getDecoder().decode(cleanPrivB64), Charsets.UTF_8)
        val cleanPubB64 = publicKeyB64?.replace(Regex("\\s+"), "").orEmpty()
        val pubPem = if (cleanPubB64.isNotEmpty()) {
            String(Base64.getDecoder().decode(cleanPubB64), Charsets.UTF_8)
        } else {
            null
        }

        val targetKid = LicenseProtocol.validateKid(kid.ifBlank { LicenseProtocol.DEFAULT_KID })
        val result = existing.map { JSONObject(it.toString()) }.toMutableList()
        if (result.any { it.optString("kid") == targetKid }) {
            return result to false
        }

        val hasActive = result.any { it.optBoolean("isActive", false) && !it.optBoolean("isArchived", false) }
        val seeded = validateAndBuildRecord(
            kid = targetKid,
            privateKeyPem = privPem,
            publicKeyPem = pubPem,
            createdAt = System.currentTimeMillis(),
            isActive = !hasActive,
            isArchived = false,
            source = SigningKeyStore.KEY_SOURCE_GITHUB_BUILD
        )
        result.add(seeded)
        return result to true
    }
}

class SigningKeyStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences by lazy {
        runCatching {
            val masterKey = MasterKey.Builder(appContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                appContext,
                PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        }.getOrElse {
            appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    private fun readRawRecords(): MutableList<JSONObject> {
        val raw = prefs.getString(KEY_RECORDS_JSON, null) ?: return mutableListOf()
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return mutableListOf()
        val out = mutableListOf<JSONObject>()
        for (i in 0 until array.length()) {
            array.optJSONObject(i)?.let(out::add)
        }
        return out
    }

    private fun writeRawRecords(records: List<JSONObject>) {
        val array = JSONArray()
        records.forEach(array::put)
        prefs.edit().putString(KEY_RECORDS_JSON, array.toString()).apply()
    }

    fun listKeys(): List<SigningKeyMeta> =
        readRawRecords()
            .map { obj ->
                SigningKeyMeta(
                    kid = obj.getString("kid"),
                    publicKeyPem = obj.getString("publicKeyPem"),
                    fingerprint = obj.getString("fingerprint"),
                    createdAt = obj.optLong("createdAt", 0L),
                    isActive = obj.optBoolean("isActive", false),
                    isArchived = obj.optBoolean("isArchived", false),
                    source = obj.optString("source").ifBlank { KEY_SOURCE_GENERATED },
                    hasPrivateKey = obj.optString("privateKeyPkcs8").isNotBlank()
                )
            }
            .sortedWith(
                compareByDescending<SigningKeyMeta> { it.isActive }
                    .thenBy { it.isArchived }
                    .thenByDescending { it.createdAt }
            )

    fun saveKeyPair(
        pair: LicenseProtocol.GeneratedKeyPair,
        source: String = KEY_SOURCE_GENERATED
    ): SigningKeyMeta {
        val validKid = LicenseProtocol.validateKid(pair.kid)
        val records = readRawRecords()
        require(records.none { it.optString("kid") == validKid }) {
            "المفتاح $validKid موجود مسبقاً؛ اختر معرّفاً جديداً (مثل LOCAL3)"
        }
        // Deactivate previous active keys so the newly added key becomes active cleanly.
        records.forEach { it.put("isActive", false) }
        val entry = JSONObject()
            .put("kid", validKid)
            .put("publicKeyPem", pair.publicKeyPem)
            .put("privateKeyPkcs8", Base64.getEncoder().encodeToString(pair.privateKeyPkcs8))
            .put("fingerprint", pair.fingerprint)
            .put("createdAt", pair.createdAt)
            .put("isActive", true)
            .put("isArchived", false)
            .put("source", source)
        records.add(entry)
        writeRawRecords(records)
        return SigningKeyMeta(
            kid = validKid,
            publicKeyPem = pair.publicKeyPem,
            fingerprint = pair.fingerprint,
            createdAt = pair.createdAt,
            isActive = true,
            isArchived = false,
            source = source,
            hasPrivateKey = true
        )
    }

    fun seedBuildKeyIfConfigured(kid: String, privateKeyB64: String, publicKeyB64: String?): Boolean {
        val current = readRawRecords()
        val (updated, inserted) = KeyPairRegistryCodec.upsertBuildSeedRecord(
            existing = current,
            kid = kid,
            privateKeyB64 = privateKeyB64,
            publicKeyB64 = publicKeyB64
        )
        if (inserted) {
            writeRawRecords(updated)
        }
        return inserted
    }

    fun getActiveKeyOrNull(): SigningKeyMeta? =
        listKeys().firstOrNull { it.isActive } ?: listKeys().firstOrNull { !it.isArchived }

    fun getPrivateKey(kid: String): PrivateKey {
        val validKid = LicenseProtocol.validateKid(kid)
        val entry = readRawRecords().firstOrNull { it.optString("kid") == validKid }
            ?: throw IllegalStateException("المفتاح $validKid غير موجود")
        val pkcs8 = Base64.getDecoder().decode(entry.getString("privateKeyPkcs8"))
        return LicenseProtocol.parsePrivateKeyPkcs8(pkcs8)
    }

    fun getPublicKey(kid: String): PublicKey {
        val validKid = LicenseProtocol.validateKid(kid)
        val entry = readRawRecords().firstOrNull { it.optString("kid") == validKid }
            ?: throw IllegalStateException("المفتاح $validKid غير موجود")
        return LicenseProtocol.parsePublicKeyPem(entry.getString("publicKeyPem"))
    }

    fun getPublicKeyringMap(): Map<String, PublicKey> =
        listKeys().associate { it.kid to LicenseProtocol.parsePublicKeyPem(it.publicKeyPem) }

    fun setActiveKey(kid: String) {
        val validKid = LicenseProtocol.validateKid(kid)
        val records = readRawRecords()
        require(records.any { it.optString("kid") == validKid }) { "المفتاح $validKid غير موجود" }
        records.forEach {
            val isTarget = it.optString("kid") == validKid
            it.put("isActive", isTarget)
            if (isTarget) it.put("isArchived", false)
        }
        writeRawRecords(records)
    }

    fun archiveKey(kid: String) {
        val validKid = LicenseProtocol.validateKid(kid)
        val records = readRawRecords()
        val target = records.firstOrNull { it.optString("kid") == validKid }
            ?: throw IllegalArgumentException("المفتاح $validKid غير موجود")
        target.put("isArchived", true)
        target.put("isActive", false)
        writeRawRecords(records)
    }

    fun exportPublicKeyringPem(): String {
        val entries = listKeys().map { it.kid to it.publicKeyPem }
        require(entries.isNotEmpty()) { "لا توجد مفاتيح عامة محفوظة" }
        return LicenseProtocol.formatCombinedKeyring(entries)
    }

    fun exportAllKeysExportArray(): JSONArray {
        val array = JSONArray()
        readRawRecords().forEach { array.put(KeyPairRegistryCodec.recordToExportObject(it)) }
        return array
    }

    fun exportAllKeysBackup(passphrase: String): Pair<Int, String> {
        val records = readRawRecords()
        require(records.isNotEmpty()) { "لا توجد أزواج مفاتيح لتصديرها" }
        val payload = KeyPairRegistryCodec.exportAllPairsPayloadJson(records)
        val envelope = BackupEnvelopeCrypto.encrypt(
            format = BackupEnvelopeCrypto.FORMAT_KEYRING_PAIR_BACKUP,
            plaintext = payload,
            passphrase = passphrase
        )
        return records.size to envelope
    }

    fun exportEncryptedKeyBackup(kid: String, passphrase: String): String {
        val validKid = LicenseProtocol.validateKid(kid)
        val entry = readRawRecords().firstOrNull { it.optString("kid") == validKid }
            ?: throw IllegalArgumentException("المفتاح $validKid غير موجود")
        val payload = KeyPairRegistryCodec.exportSinglePairPayloadJson(entry)
        return BackupEnvelopeCrypto.encrypt(
            format = BackupEnvelopeCrypto.FORMAT_KEY_BACKUP,
            plaintext = payload,
            passphrase = passphrase
        )
    }

    fun importKeyPairsFromPlainJson(
        plainJson: String,
        format: String,
        licensesRestored: Int = 0
    ): KeyImportReport {
        val incoming = KeyPairRegistryCodec.parseIncomingPairsArray(plainJson, format)
        val (merged, report) = KeyPairRegistryCodec.mergePairsIntoRecords(
            existing = readRawRecords(),
            incomingArray = incoming,
            licensesRestored = licensesRestored
        )
        writeRawRecords(merged)
        return report
    }

    fun importEncryptedKeyBackup(envelopeJson: String, passphrase: String): KeyImportReport {
        val format = BackupEnvelopeCrypto.peekFormat(envelopeJson)
            ?: throw IllegalArgumentException("ملف النسخة الاحتياطية غير صالح أو تالف")
        require(
            format == BackupEnvelopeCrypto.FORMAT_KEYRING_PAIR_BACKUP ||
                format == BackupEnvelopeCrypto.FORMAT_KEY_BACKUP
        ) { "نوع ملف النسخة الاحتياطية غير متطابق" }
        val plain = BackupEnvelopeCrypto.decrypt(
            expectedFormat = format,
            envelopeJson = envelopeJson,
            passphrase = passphrase
        )
        return importKeyPairsFromPlainJson(plain, format)
    }

    companion object {
        private const val PREFS_NAME = "activator_signing_keys_prefs"
        private const val KEY_RECORDS_JSON = "signing_keys_json"

        const val KEY_SOURCE_GITHUB_BUILD = "GITHUB_BUILD"
        const val KEY_SOURCE_GENERATED = "GENERATED"
        const val KEY_SOURCE_IMPORTED = "IMPORTED"
        const val KEY_SOURCE_RESTORED = "RESTORED"
    }
}
