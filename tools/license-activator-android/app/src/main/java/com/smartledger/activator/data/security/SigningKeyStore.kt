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
    val isArchived: Boolean
) {
    val keyringSnippet: String
        get() = LicenseProtocol.formatKeyringEntry(kid, publicKeyPem)
}

class SigningKeyStore private constructor(
    private val prefsProvider: () -> SharedPreferences
) {
    constructor(context: Context) : this({ openPrefs(context.applicationContext) })

    internal constructor(prefs: SharedPreferences) : this({ prefs })

    private val prefs: SharedPreferences by lazy { prefsProvider() }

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
        prefs.edit().putString(KEY_RECORDS_JSON, array.toString()).commit()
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
                    isArchived = obj.optBoolean("isArchived", false)
                )
            }
            .sortedWith(kidNaturalComparator)

    fun saveKeyPair(pair: LicenseProtocol.GeneratedKeyPair): SigningKeyMeta {
        val validKid = LicenseProtocol.validateKid(pair.kid)
        val records = readRawRecords()
        require(records.none { it.optString("kid") == validKid }) {
            "المفتاح $validKid موجود مسبقاً؛ اختر معرّفاً جديداً (مثل LOCAL3)"
        }
        return saveOrReplaceKeyPair(pair).meta
    }

    fun saveOrReplaceKeyPair(pair: LicenseProtocol.GeneratedKeyPair): KeyImportResult {
        val validKid = LicenseProtocol.validateKid(pair.kid)
        val records = readRawRecords()
        val encodedPrivate = Base64.getEncoder().encodeToString(pair.privateKeyPkcs8)
        val existingIndex = records.indexOfFirst { it.optString("kid") == validKid }

        if (existingIndex >= 0) {
            val existing = records[existingIndex]
            val sameKeyMaterial = existing.optString("privateKeyPkcs8") == encodedPrivate ||
                existing.optString("fingerprint") == pair.fingerprint

            records.forEach { rec -> rec.put("isActive", false) }

            val updatedEntry = JSONObject()
                .put("kid", validKid)
                .put("publicKeyPem", pair.publicKeyPem)
                .put("privateKeyPkcs8", encodedPrivate)
                .put("fingerprint", pair.fingerprint)
                .put(
                    "createdAt",
                    if (sameKeyMaterial) existing.optLong("createdAt", pair.createdAt) else pair.createdAt
                )
                .put("isActive", true)
                .put("isArchived", false)

            records[existingIndex] = updatedEntry
            writeRawRecords(records)

            return KeyImportResult(
                meta = SigningKeyMeta(
                    kid = validKid,
                    publicKeyPem = pair.publicKeyPem,
                    fingerprint = pair.fingerprint,
                    createdAt = updatedEntry.optLong("createdAt", pair.createdAt),
                    isActive = true,
                    isArchived = false
                ),
                alreadyExisted = sameKeyMaterial,
                replacedExisting = !sameKeyMaterial
            )
        }

        // Deactivate previous active keys so the newly added/restored key becomes active cleanly
        // while keeping all previously stored keys intact.
        records.forEach { it.put("isActive", false) }
        val entry = JSONObject()
            .put("kid", validKid)
            .put("publicKeyPem", pair.publicKeyPem)
            .put("privateKeyPkcs8", encodedPrivate)
            .put("fingerprint", pair.fingerprint)
            .put("createdAt", pair.createdAt)
            .put("isActive", true)
            .put("isArchived", false)
        records.add(entry)
        writeRawRecords(records)
        return KeyImportResult(
            meta = SigningKeyMeta(
                kid = validKid,
                publicKeyPem = pair.publicKeyPem,
                fingerprint = pair.fingerprint,
                createdAt = pair.createdAt,
                isActive = true,
                isArchived = false
            ),
            alreadyExisted = false,
            replacedExisting = false
        )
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

    data class KeyImportResult(
        val meta: SigningKeyMeta,
        val alreadyExisted: Boolean,
        val replacedExisting: Boolean = false
    )

    fun exportEncryptedKeyBackup(kid: String, passphrase: String): String {
        val validKid = LicenseProtocol.validateKid(kid)
        val entry = readRawRecords().firstOrNull { it.optString("kid") == validKid }
            ?: throw IllegalArgumentException("المفتاح $validKid غير موجود")
        val pkcs8 = Base64.getDecoder().decode(entry.getString("privateKeyPkcs8"))
        val privateKeyPem = LicenseProtocol.encodePem("PRIVATE KEY", pkcs8)
        val expectedPublicKeyPem = entry.getString("publicKeyPem")
        val payload = JSONObject()
            .put("kid", validKid)
            .put("privateKeyPem", privateKeyPem)
            .put("publicKeyPem", expectedPublicKeyPem)
            .put("createdAt", entry.optLong("createdAt", System.currentTimeMillis()))
            .toString()
        val envelope = BackupEnvelopeCrypto.encrypt(
            format = BackupEnvelopeCrypto.FORMAT_KEY_BACKUP,
            plaintext = payload,
            passphrase = passphrase
        )
        // Mandatory self-verification before delivering the backup to the owner.
        val verifiedPlain = BackupEnvelopeCrypto.decrypt(
            expectedFormat = BackupEnvelopeCrypto.FORMAT_KEY_BACKUP,
            envelopeJson = envelope,
            passphrase = passphrase
        )
        val verifiedObj = JSONObject(verifiedPlain)
        check(
            verifiedObj.optString("kid") == validKid &&
                verifiedObj.optString("privateKeyPem") == privateKeyPem
        ) {
            "فشل التحقق الذاتي من النسخة المشفّرة للمفتاح $validKid"
        }
        return envelope
    }

    fun importEncryptedKeyBackup(envelopeJson: String, passphrase: String): KeyImportResult {
        val plain = BackupEnvelopeCrypto.decrypt(
            expectedFormat = BackupEnvelopeCrypto.FORMAT_KEY_BACKUP,
            envelopeJson = envelopeJson,
            passphrase = passphrase
        )
        val obj = runCatching { JSONObject(plain) }
            .getOrElse { throw IllegalArgumentException("بيانات المفتاح داخل النسخة الاحتياطية تالفة") }
        val kid = obj.optString("kid").trim().ifBlank { LicenseProtocol.DEFAULT_KID }
        val pem = obj.optString("privateKeyPem").trim()
        require(pem.isNotBlank()) {
            "بيانات المفتاح الخاص ناقصة داخل النسخة الاحتياطية"
        }
        val createdAt = obj.optLong("createdAt", System.currentTimeMillis())
        // Always derive the public key directly from the decrypted private key and restore
        // unconditionally without fingerprint rejection or replacement blocking.
        val pair = LicenseProtocol.importPrivateKeyPem(kid, pem, createdAt)
        return saveOrReplaceKeyPair(pair)
    }

    companion object {
        private const val PREFS_NAME = "activator_signing_keys_prefs"
        private const val KEY_RECORDS_JSON = "signing_keys_json"
        private val LOCAL_NUM_REGEX = Regex("^LOCAL(\\d+)$")

        private fun openPrefs(appContext: Context): SharedPreferences =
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

        internal val kidNaturalComparator: Comparator<SigningKeyMeta> = Comparator { a, b ->
            val numA = LOCAL_NUM_REGEX.find(a.kid)?.groupValues?.get(1)?.toIntOrNull()
            val numB = LOCAL_NUM_REGEX.find(b.kid)?.groupValues?.get(1)?.toIntOrNull()
            when {
                numA != null && numB != null && numA != numB -> numA.compareTo(numB)
                numA != null && numB == null -> -1
                numA == null && numB != null -> 1
                else -> a.kid.compareTo(b.kid)
            }
        }
    }
}
