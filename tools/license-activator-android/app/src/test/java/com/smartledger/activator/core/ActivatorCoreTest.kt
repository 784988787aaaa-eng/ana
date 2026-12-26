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
        } catch (_: IllegalArgumentException) {
            // Expected
        }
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
    }

    @Test
    fun multiPairExportAndRestoreRoundTripPreservesBothKeysAndMetadata() {
        val k2 = LicenseProtocol.generateKeyPair("LOCAL2", nowMs = 1_700_000_000_000L)
        val k3 = LicenseProtocol.generateKeyPair("LOCAL3", nowMs = 1_710_000_000_000L)
        val k4 = LicenseProtocol.generateKeyPair("LOCAL4", nowMs = 1_720_000_000_000L)

        val records = listOf(
            com.smartledger.activator.data.security.KeyPairRegistryCodec.validateAndBuildRecord(
                kid = k2.kid, privateKeyPem = k2.privateKeyPem, publicKeyPem = k2.publicKeyPem,
                createdAt = k2.createdAt, isActive = true, isArchived = false,
                source = com.smartledger.activator.data.security.SigningKeyStore.KEY_SOURCE_GITHUB_BUILD
            ),
            com.smartledger.activator.data.security.KeyPairRegistryCodec.validateAndBuildRecord(
                kid = k3.kid, privateKeyPem = k3.privateKeyPem, publicKeyPem = k3.publicKeyPem,
                createdAt = k3.createdAt, isActive = false, isArchived = true,
                source = com.smartledger.activator.data.security.SigningKeyStore.KEY_SOURCE_GENERATED
            ),
            com.smartledger.activator.data.security.KeyPairRegistryCodec.validateAndBuildRecord(
                kid = k4.kid, privateKeyPem = k4.privateKeyPem, publicKeyPem = k4.publicKeyPem,
                createdAt = k4.createdAt, isActive = false, isArchived = false,
                source = com.smartledger.activator.data.security.SigningKeyStore.KEY_SOURCE_IMPORTED
            )
        )

        val payload = com.smartledger.activator.data.security.KeyPairRegistryCodec.exportAllPairsPayloadJson(records)
        val envelope = BackupEnvelopeCrypto.encrypt(
            format = BackupEnvelopeCrypto.FORMAT_KEYRING_PAIR_BACKUP,
            plaintext = payload,
            passphrase = "OwnerMasterBackup#2026"
        )
        assertEquals(BackupEnvelopeCrypto.FORMAT_KEYRING_PAIR_BACKUP, BackupEnvelopeCrypto.peekFormat(envelope))

        val plain = BackupEnvelopeCrypto.decrypt(
            expectedFormat = BackupEnvelopeCrypto.FORMAT_KEYRING_PAIR_BACKUP,
            envelopeJson = envelope,
            passphrase = "OwnerMasterBackup#2026"
        )
        val incoming = com.smartledger.activator.data.security.KeyPairRegistryCodec.parseIncomingPairsArray(
            plain, BackupEnvelopeCrypto.FORMAT_KEYRING_PAIR_BACKUP
        )
        val (restored, report) = com.smartledger.activator.data.security.KeyPairRegistryCodec.mergePairsIntoRecords(
            existing = emptyList(),
            incomingArray = incoming
        )

        assertEquals(3, report.addedCount)
        assertEquals(0, report.skippedCount)
        assertTrue(report.conflictKids.isEmpty())
        assertEquals("LOCAL2", report.restoredActiveKid)
        assertEquals(3, restored.size)

        val r2 = restored.first { it.getString("kid") == "LOCAL2" }
        assertTrue(r2.getBoolean("isActive"))
        assertEquals(com.smartledger.activator.data.security.SigningKeyStore.KEY_SOURCE_GITHUB_BUILD, r2.getString("source"))
        assertEquals(k2.fingerprint, r2.getString("fingerprint"))

        val r3 = restored.first { it.getString("kid") == "LOCAL3" }
        assertTrue(r3.getBoolean("isArchived"))
        assertFalse(r3.getBoolean("isActive"))

        // Verify restored private key signs tokens that validate against original public key
        val restoredPriv = LicenseProtocol.parsePrivateKeyPkcs8(java.util.Base64.getDecoder().decode(r2.getString("privateKeyPkcs8")))
        val origPub = LicenseProtocol.parsePublicKeyPem(k2.publicKeyPem)
        val dev = makeDeviceCode("reinstall-customer")
        val issued = LicenseProtocol.issueFullVersionToken(restoredPriv, origPub, "LOCAL2", dev)
        assertTrue(LicenseProtocol.verifyToken(issued.token, mapOf("LOCAL2" to origPub), dev).valid)
    }

    @Test
    fun mergeImportSkipsDuplicatesPreservesActiveAndFlagsConflicts() {
        val k2 = LicenseProtocol.generateKeyPair("LOCAL2")
        val k3 = LicenseProtocol.generateKeyPair("LOCAL3")
        val k5Orig = LicenseProtocol.generateKeyPair("LOCAL5")
        val k5Different = LicenseProtocol.generateKeyPair("LOCAL5")

        val existing = listOf(
            com.smartledger.activator.data.security.KeyPairRegistryCodec.validateAndBuildRecord(
                k2.kid, k2.privateKeyPem, k2.publicKeyPem, k2.createdAt, true, false,
                com.smartledger.activator.data.security.SigningKeyStore.KEY_SOURCE_GENERATED
            ),
            com.smartledger.activator.data.security.KeyPairRegistryCodec.validateAndBuildRecord(
                k5Orig.kid, k5Orig.privateKeyPem, k5Orig.publicKeyPem, k5Orig.createdAt, false, false,
                com.smartledger.activator.data.security.SigningKeyStore.KEY_SOURCE_GENERATED
            )
        )
        val incomingPayload = com.smartledger.activator.data.security.KeyPairRegistryCodec.exportAllPairsPayloadJson(
            listOf(
                com.smartledger.activator.data.security.KeyPairRegistryCodec.validateAndBuildRecord(
                    k2.kid, k2.privateKeyPem, k2.publicKeyPem, k2.createdAt, false, false,
                    com.smartledger.activator.data.security.SigningKeyStore.KEY_SOURCE_RESTORED
                ),
                com.smartledger.activator.data.security.KeyPairRegistryCodec.validateAndBuildRecord(
                    k3.kid, k3.privateKeyPem, k3.publicKeyPem, k3.createdAt, true, false,
                    com.smartledger.activator.data.security.SigningKeyStore.KEY_SOURCE_RESTORED
                ),
                com.smartledger.activator.data.security.KeyPairRegistryCodec.validateAndBuildRecord(
                    k5Different.kid, k5Different.privateKeyPem, k5Different.publicKeyPem, k5Different.createdAt, false, false,
                    com.smartledger.activator.data.security.SigningKeyStore.KEY_SOURCE_RESTORED
                )
            )
        )
        val incoming = com.smartledger.activator.data.security.KeyPairRegistryCodec.parseIncomingPairsArray(
            incomingPayload, BackupEnvelopeCrypto.FORMAT_KEYRING_PAIR_BACKUP
        )
        val (merged, report) = com.smartledger.activator.data.security.KeyPairRegistryCodec.mergePairsIntoRecords(
            existing, incoming
        )

        assertEquals(1, report.addedCount)
        assertEquals(1, report.skippedCount)
        assertEquals(listOf("LOCAL5"), report.conflictKids)
        assertEquals(3, merged.size)
        // Existing active key must stay active
        assertTrue(merged.first { it.getString("kid") == "LOCAL2" }.getBoolean("isActive"))
        assertFalse(merged.first { it.getString("kid") == "LOCAL3" }.getBoolean("isActive"))
        // Conflicting key must NOT be overwritten
        assertEquals(k5Orig.fingerprint, merged.first { it.getString("kid") == "LOCAL5" }.getString("fingerprint"))
    }

    @Test
    fun importRejectsMismatchedPublicAndPrivateKeyPair() {
        val k2 = LicenseProtocol.generateKeyPair("LOCAL2")
        val k3 = LicenseProtocol.generateKeyPair("LOCAL3")
        try {
            com.smartledger.activator.data.security.KeyPairRegistryCodec.validateAndBuildRecord(
                kid = "LOCAL2",
                privateKeyPem = k2.privateKeyPem,
                publicKeyPem = k3.publicKeyPem,
                createdAt = k2.createdAt,
                isActive = true,
                isArchived = false,
                source = com.smartledger.activator.data.security.SigningKeyStore.KEY_SOURCE_RESTORED
            )
            fail("Expected mismatched public/private key pair to fail validation")
        } catch (ex: IllegalArgumentException) {
            assertTrue(ex.message.orEmpty().contains("لا يطابق"))
        }
    }

    @Test
    fun legacySingleKeyAndUnifiedFullBackupFormatsParseCleanly() {
        val k2 = LicenseProtocol.generateKeyPair("LOCAL2")
        val singleRec = com.smartledger.activator.data.security.KeyPairRegistryCodec.validateAndBuildRecord(
            k2.kid, k2.privateKeyPem, k2.publicKeyPem, k2.createdAt, true, false,
            com.smartledger.activator.data.security.SigningKeyStore.KEY_SOURCE_GENERATED
        )
        val singlePlain = com.smartledger.activator.data.security.KeyPairRegistryCodec.exportSinglePairPayloadJson(singleRec)
        val singleArr = com.smartledger.activator.data.security.KeyPairRegistryCodec.parseIncomingPairsArray(
            singlePlain, BackupEnvelopeCrypto.FORMAT_KEY_BACKUP
        )
        assertEquals(1, singleArr.length())

        val fullPlain = org.json.JSONObject()
            .put("schemaVersion", 2)
            .put("keys", org.json.JSONArray().put(org.json.JSONObject(singlePlain)))
            .put("licenses", org.json.JSONArray().put(org.json.JSONObject().put("licenseId", "LIC-1")))
            .toString()
        val fullEnv = BackupEnvelopeCrypto.encrypt(
            format = BackupEnvelopeCrypto.FORMAT_FULL_BACKUP,
            plaintext = fullPlain,
            passphrase = "UnifiedBackupPassword!2026"
        )
        assertEquals(BackupEnvelopeCrypto.FORMAT_FULL_BACKUP, BackupEnvelopeCrypto.peekFormat(fullEnv))
        val dec = BackupEnvelopeCrypto.decrypt(BackupEnvelopeCrypto.FORMAT_FULL_BACKUP, fullEnv, "UnifiedBackupPassword!2026")
        val parsedFull = com.smartledger.activator.data.security.KeyPairRegistryCodec.parseIncomingPairsArray(
            dec, BackupEnvelopeCrypto.FORMAT_FULL_BACKUP
        )
        assertEquals(1, parsedFull.length())
    }

    @Test
    fun buildSeedUpsertIsIdempotentAndDoesNotStealActiveKey() {
        val kBuild = LicenseProtocol.generateKeyPair("LOCAL2")
        val privB64 = java.util.Base64.getEncoder().encodeToString(kBuild.privateKeyPem.toByteArray(Charsets.UTF_8))
        val pubB64 = java.util.Base64.getEncoder().encodeToString(kBuild.publicKeyPem.toByteArray(Charsets.UTF_8))

        // Fresh install: seeds and becomes active automatically
        val (afterFirst, insertedFirst) = com.smartledger.activator.data.security.KeyPairRegistryCodec.upsertBuildSeedRecord(
            emptyList(), "LOCAL2", privB64, pubB64
        )
        assertTrue(insertedFirst)
        assertEquals(1, afterFirst.size)
        assertTrue(afterFirst[0].getBoolean("isActive"))
        assertEquals(com.smartledger.activator.data.security.SigningKeyStore.KEY_SOURCE_GITHUB_BUILD, afterFirst[0].getString("source"))

        // Second launch: idempotent no-op
        val (afterSecond, insertedSecond) = com.smartledger.activator.data.security.KeyPairRegistryCodec.upsertBuildSeedRecord(
            afterFirst, "LOCAL2", privB64, pubB64
        )
        assertFalse(insertedSecond)
        assertEquals(1, afterSecond.size)

        // Existing user key LOCAL3 active: seeding LOCAL2 inserts it without stealing active status
        val kUser = LicenseProtocol.generateKeyPair("LOCAL3")
        val userStore = listOf(
            com.smartledger.activator.data.security.KeyPairRegistryCodec.validateAndBuildRecord(
                kUser.kid, kUser.privateKeyPem, kUser.publicKeyPem, kUser.createdAt, true, false,
                com.smartledger.activator.data.security.SigningKeyStore.KEY_SOURCE_GENERATED
            )
        )
        val (afterUserSeed, insertedUserSeed) = com.smartledger.activator.data.security.KeyPairRegistryCodec.upsertBuildSeedRecord(
            userStore, "LOCAL2", privB64, pubB64
        )
        assertTrue(insertedUserSeed)
        assertEquals(2, afterUserSeed.size)
        assertTrue(afterUserSeed.first { it.getString("kid") == "LOCAL3" }.getBoolean("isActive"))
        assertFalse(afterUserSeed.first { it.getString("kid") == "LOCAL2" }.getBoolean("isActive"))
    }
}
