package com.smartledger.activator.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.security.MessageDigest

class ActivatorCoreTest {

    private fun makeDeviceCode(seed: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray(Charsets.UTF_8))
        return DeviceCodeValidator.formatFromDigest(digest)
    }

    @Test
    fun deviceCodeValidationNormalizesWhatsappAndDetectsTypos() {
        val code = makeDeviceCode("merchant-phone-1")
        assertTrue(code.matches(Regex("^SLD-[A-HJ-NP-Z2-9]{4}-[A-HJ-NP-Z2-9]{4}-[A-HJ-NP-Z2-9]{4}$")))
        assertTrue(DeviceCodeValidator.isValid(code))
        assertTrue(DeviceCodeValidator.isValid("\u200F  ${code.lowercase()}  \u200E"))
        assertTrue(DeviceCodeValidator.isValid("رمز الجهاز: $code"))

        val mutated = code.dropLast(1) + if (code.endsWith('A')) 'B' else 'A'
        assertFalse(DeviceCodeValidator.isValid(mutated))
        assertFalse(DeviceCodeValidator.isValid("SLD-0000-0000-0000"))
    }

    @Test
    fun keygenImportDerivesIdenticalPublicKeyAndFingerprint() {
        val generated = LicenseProtocol.generateKeyPair("LOCAL2")
        val imported = LicenseProtocol.importPrivateKeyPem("LOCAL2", generated.privateKeyPem)

        assertArrayEquals(generated.publicKeySpki, imported.publicKeySpki)
        assertEquals(generated.publicKeyPem, imported.publicKeyPem)
        assertEquals(generated.fingerprint, imported.fingerprint)
        assertTrue(imported.keyringSnippet.startsWith("# kid: LOCAL2\n-----BEGIN PUBLIC KEY-----"))

        // Reject forbidden legacy kid
        try {
            LicenseProtocol.validateKid("LOCAL1")
            fail("Expected LOCAL1 to be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected
        }
    }

    @Test
    fun issuedFullVersionTokenPassesSelfVerifyAndRejectsTampering() {
        val pair = LicenseProtocol.generateKeyPair("LOCAL2")
        val otherPair = LicenseProtocol.generateKeyPair("LOCAL2")
        val pubKey = LicenseProtocol.parsePublicKeyPem(pair.publicKeyPem)
        val privKey = LicenseProtocol.parsePrivateKeyPkcs8(pair.privateKeyPkcs8)
        val devA = makeDeviceCode("device-A")
        val devB = makeDeviceCode("device-B")

        val issued = LicenseProtocol.issueFullVersionToken(
            privateKey = privKey,
            publicKey = pubKey,
            kid = "LOCAL2",
            deviceCode = devA,
            issuedAtMs = 1_750_000_000_000L
        )
        assertTrue(issued.token.startsWith("SLK1."))
        assertEquals("LIFETIME", issued.plan)
        assertTrue("Expected compact token (< 360 chars), got ${issued.token.length}", issued.token.length < 360)

        // WhatsApp wrapper + bidi marks + newlines are cleaned automatically
        val waMsg = LicenseProtocol.formatWhatsAppMessage(issued.token, devA, "بقالة الأمانة")
        assertTrue(waMsg.contains("النسخة الكاملة"))
        assertFalse(waMsg.contains("مؤقت"))
        val waVerified = LicenseProtocol.verifyToken(waMsg, mapOf("LOCAL2" to pubKey), devA)
        assertTrue(waVerified.valid)
        assertEquals("LIFETIME", waVerified.plan)
        assertEquals(issued.licenseId, waVerified.licenseId)

        // Rejection cases
        assertFalse(LicenseProtocol.verifyToken(issued.token, mapOf("LOCAL2" to pubKey), devB).valid)
        assertFalse(LicenseProtocol.verifyToken(issued.token, mapOf("LOCAL2" to LicenseProtocol.parsePublicKeyPem(otherPair.publicKeyPem)), devA).valid)
        assertFalse(LicenseProtocol.verifyToken("SLK1.broken", mapOf("LOCAL2" to pubKey), devA).valid)

        val parts = issued.token.split('.')
        val badPayload = parts[1].substring(0, 3) + (if (parts[1][3] == 'A') 'B' else 'A') + parts[1].substring(4)
        assertFalse(LicenseProtocol.verifyToken("${parts[0]}.$badPayload.${parts[2]}", mapOf("LOCAL2" to pubKey), devA).valid)

        val badSig = parts[2].substring(0, 6) + (if (parts[2][6] == 'A') 'B' else 'A') + parts[2].substring(7)
        assertFalse(LicenseProtocol.verifyToken("${parts[0]}.${parts[1]}.$badSig", mapOf("LOCAL2" to pubKey), devA).valid)
    }

    @Test
    fun backupEnvelopeEncryptsDecryptsAndRejectsWrongPasswordOrTamper() {
        val secret = """{"kid":"LOCAL2","privateKeyPem":"TEST-SECRET"}"""
        val envelope = BackupEnvelopeCrypto.encrypt(
            format = BackupEnvelopeCrypto.FORMAT_KEY_BACKUP,
            plaintext = secret,
            passphrase = "StrongOwnerPassword!2026"
        )
        assertFalse(envelope.contains("TEST-SECRET"))

        val decrypted = BackupEnvelopeCrypto.decrypt(
            expectedFormat = BackupEnvelopeCrypto.FORMAT_KEY_BACKUP,
            envelopeJson = envelope,
            passphrase = "StrongOwnerPassword!2026"
        )
        assertEquals(secret, decrypted)

        // Wrong passphrase must fail clearly
        try {
            BackupEnvelopeCrypto.decrypt(
                expectedFormat = BackupEnvelopeCrypto.FORMAT_KEY_BACKUP,
                envelopeJson = envelope,
                passphrase = "WrongPassword!2026"
            )
            fail("Expected wrong passphrase to fail")
        } catch (ex: IllegalArgumentException) {
            assertTrue(ex.message.orEmpty().contains("كلمة المرور"))
        }

        // Wrong format tag must fail clearly
        try {
            BackupEnvelopeCrypto.decrypt(
                expectedFormat = BackupEnvelopeCrypto.FORMAT_REGISTRY_BACKUP,
                envelopeJson = envelope,
                passphrase = "StrongOwnerPassword!2026"
            )
            fail("Expected format mismatch to fail")
        } catch (ex: IllegalArgumentException) {
            assertTrue(ex.message.orEmpty().contains(".slkey"))
        }

        // UTF-8 BOM + surrounding whitespace must still inspect and decrypt cleanly
        val withBom = "\uFEFF  \n$envelope\n  "
        val inspected = BackupEnvelopeCrypto.inspectEnvelope(withBom)
        assertEquals(BackupEnvelopeCrypto.FORMAT_KEY_BACKUP, inspected.format)
        assertEquals(1, inspected.version)
        assertEquals(
            secret,
            BackupEnvelopeCrypto.decrypt(
                expectedFormat = BackupEnvelopeCrypto.FORMAT_KEY_BACKUP,
                envelopeJson = withBom,
                passphrase = "StrongOwnerPassword!2026"
            )
        )

        // Empty 0-byte file must fail with clear 0-byte explanation
        try {
            BackupEnvelopeCrypto.inspectEnvelope("")
            fail("Expected empty envelope to fail")
        } catch (ex: IllegalArgumentException) {
            assertTrue(ex.message.orEmpty().contains("0 بايت"))
        }
    }

    @Test
    fun encryptedKeyBackupRoundTripPreservesKeyMaterialAndSignatures() {
        val original = LicenseProtocol.generateKeyPair("LOCAL2")
        val payload = org.json.JSONObject()
            .put("kid", original.kid)
            .put("privateKeyPem", original.privateKeyPem)
            .put("publicKeyPem", original.publicKeyPem)
            .put("createdAt", 1_750_000_000_000L)
            .toString()

        val envelope = BackupEnvelopeCrypto.encrypt(
            format = BackupEnvelopeCrypto.FORMAT_KEY_BACKUP,
            plaintext = payload,
            passphrase = "OwnerVaultKey#2026"
        )
        val restoredJson = org.json.JSONObject(
            BackupEnvelopeCrypto.decrypt(
                expectedFormat = BackupEnvelopeCrypto.FORMAT_KEY_BACKUP,
                envelopeJson = envelope,
                passphrase = "OwnerVaultKey#2026"
            )
        )
        val restored = LicenseProtocol.importPrivateKeyPem(
            kid = restoredJson.getString("kid"),
            pem = restoredJson.getString("privateKeyPem")
        )

        assertEquals(original.publicKeyPem, restored.publicKeyPem)
        assertEquals(original.fingerprint, restored.fingerprint)

        // Token signed by restored key must verify under original public key
        val dev = makeDeviceCode("restored-device-check")
        val token = LicenseProtocol.issueFullVersionToken(
            privateKey = LicenseProtocol.parsePrivateKeyPkcs8(restored.privateKeyPkcs8),
            publicKey = LicenseProtocol.parsePublicKeyPem(restored.publicKeyPem),
            kid = restored.kid,
            deviceCode = dev
        )
        val verified = LicenseProtocol.verifyToken(
            rawToken = token.token,
            keyring = mapOf(original.kid to LicenseProtocol.parsePublicKeyPem(original.publicKeyPem)),
            expectedDeviceCode = dev
        )
        assertTrue(verified.valid)
        assertEquals(original.kid, verified.kid)
    }

    @Test
    fun appLockPolicyLocksNormalBackgroundingButPreservesBoundedPickerFlow() {
        var nowMs = 10_000L
        val policy = AppLockPolicy(clockMs = { nowMs }, maxInAppFlowDurationMs = 60_000L)

        // Normal backgrounding locks immediately
        assertTrue(policy.shouldLockOnStop())

        // In-app SAF file picker / share flow suppresses auto-lock once
        policy.allowNextInAppExternalFlow()
        assertFalse(policy.shouldLockOnStop())
        nowMs += 5_000L
        assertFalse(policy.shouldLockOnResume())

        // One-shot guarantee: subsequent normal stop locks immediately
        assertTrue(policy.shouldLockOnStop())

        // Timeout exceeded while in external picker MUST lock on resume
        policy.allowNextInAppExternalFlow()
        assertFalse(policy.shouldLockOnStop())
        nowMs += 65_000L
        assertTrue(policy.shouldLockOnResume())
    }

    @Test
    fun pinHasherVerifiesAndRejectsInvalidPins() {
        val record = PinHasher.hash("482915")
        assertTrue(PinHasher.verify("482915", record.saltBase64, record.hashBase64))
        assertFalse(PinHasher.verify("482916", record.saltBase64, record.hashBase64))
        assertFalse(PinHasher.verify("", record.saltBase64, record.hashBase64))

        try {
            PinHasher.hash("12")
            fail("Expected short PIN to fail")
        } catch (_: IllegalArgumentException) {
            // Expected
        }
    }

    @Test
    fun activatorManifestHasZeroInternetPermissionAndNoBackup() {
        val manifestFile = listOf(
            File("src/main/AndroidManifest.xml"),
            File("app/src/main/AndroidManifest.xml")
        ).firstOrNull { it.exists() } ?: error("AndroidManifest.xml not found")
        val xml = manifestFile.readText()
        assertTrue("Manifest must explicitly remove INTERNET", xml.contains("android.permission.INTERNET\" tools:node=\"remove\""))
        assertTrue("Manifest must set allowBackup=false", xml.contains("android:allowBackup=\"false\""))
        assertTrue("Manifest must declare singleTop for incoming backup intents", xml.contains("android:launchMode=\"singleTop\""))
        assertTrue("Manifest must accept ACTION_VIEW for .slkey files", xml.contains("android.intent.action.VIEW") && xml.contains(".slkey"))
        assertTrue("Manifest must accept ACTION_SEND for shared backup files", xml.contains("android.intent.action.SEND"))
    }

    @Test
    fun encryptedKeyRestoreReplacesExistingDifferentKeyUnconditionallyAndPreservesMultiKeyOrder() {
        val prefs = InMemorySharedPreferences()
        val store = com.smartledger.activator.data.security.SigningKeyStore(prefs)

        // Simulate a newly installed activator that already generated a fresh LOCAL2 (different fingerprint)
        val freshLocal2 = LicenseProtocol.generateKeyPair("LOCAL2", nowMs = 1_750_000_000_000L)
        store.saveKeyPair(freshLocal2)

        // Prepare external encrypted backups for the REAL LOCAL2 (different keypair!), LOCAL3, LOCAL4, LOCAL10
        val realLocal2 = LicenseProtocol.generateKeyPair("LOCAL2", nowMs = 1_700_000_000_000L)
        val local3 = LicenseProtocol.generateKeyPair("LOCAL3", nowMs = 1_710_000_000_000L)
        val local4 = LicenseProtocol.generateKeyPair("LOCAL4", nowMs = 1_720_000_000_000L)
        val local10 = LicenseProtocol.generateKeyPair("LOCAL10", nowMs = 1_730_000_000_000L)

        fun makeBackup(pair: LicenseProtocol.GeneratedKeyPair, wrongEmbeddedPub: String? = null): String {
            val payload = org.json.JSONObject()
                .put("kid", pair.kid)
                .put("privateKeyPem", pair.privateKeyPem)
                .put("publicKeyPem", wrongEmbeddedPub ?: pair.publicKeyPem)
                .put("createdAt", pair.createdAt)
                .toString()
            return BackupEnvelopeCrypto.encrypt(
                format = BackupEnvelopeCrypto.FORMAT_KEY_BACKUP,
                plaintext = payload,
                passphrase = "OwnerPass#2026"
            )
        }

        // 1. Restoring the stuck REAL LOCAL2 over a different existing LOCAL2 MUST succeed unconditionally
        val replaced = store.importEncryptedKeyBackup(
            envelopeJson = "\u200F  Backup:\n${makeBackup(realLocal2, wrongEmbeddedPub = freshLocal2.publicKeyPem)}\n",
            passphrase = "OwnerPass#2026"
        )
        assertTrue(replaced.replacedExisting)
        assertFalse(replaced.alreadyExisted)
        assertEquals("LOCAL2", replaced.meta.kid)
        assertEquals(realLocal2.fingerprint, replaced.meta.fingerprint)
        assertTrue(replaced.meta.isActive)

        // 2. Restore LOCAL10, LOCAL3, LOCAL4 in non-sorted order -> all keys preserved & ordered naturally
        val r10 = store.importEncryptedKeyBackup(makeBackup(local10), "OwnerPass#2026")
        val r3 = store.importEncryptedKeyBackup(makeBackup(local3), "OwnerPass#2026")
        val r4 = store.importEncryptedKeyBackup(makeBackup(local4), "OwnerPass#2026")
        assertFalse(r10.replacedExisting)
        assertFalse(r3.replacedExisting)
        assertFalse(r4.replacedExisting)

        val keys = store.listKeys()
        assertEquals(listOf("LOCAL2", "LOCAL3", "LOCAL4", "LOCAL10"), keys.map { it.kid })
        assertEquals("LOCAL4", store.getActiveKeyOrNull()?.kid)

        // Verify exported keyring keeps exact natural order LOCAL2 -> LOCAL3 -> LOCAL4 -> LOCAL10
        val keyringPem = store.exportPublicKeyringPem()
        val idx2 = keyringPem.indexOf("# kid: LOCAL2")
        val idx3 = keyringPem.indexOf("# kid: LOCAL3")
        val idx4 = keyringPem.indexOf("# kid: LOCAL4")
        val idx10 = keyringPem.indexOf("# kid: LOCAL10")
        assertTrue(idx2 in 0 until idx3 && idx3 < idx4 && idx4 < idx10)

        // Verify restored REAL LOCAL2 can still sign & verify tokens with its original public key
        val dev = makeDeviceCode("customer-after-restore")
        val issued = LicenseProtocol.issueFullVersionToken(
            privateKey = store.getPrivateKey("LOCAL2"),
            publicKey = store.getPublicKey("LOCAL2"),
            kid = "LOCAL2",
            deviceCode = dev
        )
        val verified = LicenseProtocol.verifyToken(
            rawToken = issued.token,
            keyring = mapOf("LOCAL2" to LicenseProtocol.parsePublicKeyPem(realLocal2.publicKeyPem)),
            expectedDeviceCode = dev
        )
        assertTrue(verified.valid)
    }

    private class InMemorySharedPreferences : android.content.SharedPreferences {
        private val data = linkedMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = data.toMutableMap()
        override fun getString(key: String?, defValue: String?): String? = (data[key] as? String) ?: defValue
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            (data[key] as? MutableSet<String>) ?: defValues
        override fun getInt(key: String?, defValue: Int): Int = (data[key] as? Int) ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = (data[key] as? Long) ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = (data[key] as? Float) ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = (data[key] as? Boolean) ?: defValue
        override fun contains(key: String?): Boolean = data.containsKey(key)
        override fun registerOnSharedPreferenceChangeListener(listener: android.content.SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: android.content.SharedPreferences.OnSharedPreferenceChangeListener?) {}

        override fun edit(): android.content.SharedPreferences.Editor = object : android.content.SharedPreferences.Editor {
            private val pending = linkedMapOf<String, Any?>()
            private var clearAll = false

            override fun putString(key: String?, value: String?) = apply { if (key != null) pending[key] = value }
            override fun putStringSet(key: String?, values: MutableSet<String>?) = apply { if (key != null) pending[key] = values }
            override fun putInt(key: String?, value: Int) = apply { if (key != null) pending[key] = value }
            override fun putLong(key: String?, value: Long) = apply { if (key != null) pending[key] = value }
            override fun putFloat(key: String?, value: Float) = apply { if (key != null) pending[key] = value }
            override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) pending[key] = value }
            override fun remove(key: String?) = apply { if (key != null) pending[key] = null }
            override fun clear() = apply { clearAll = true }
            override fun commit(): Boolean {
                if (clearAll) data.clear()
                pending.forEach { (k, v) -> if (v == null) data.remove(k) else data[k] = v }
                return true
            }
            override fun apply() {
                commit()
            }
        }
    }
}
