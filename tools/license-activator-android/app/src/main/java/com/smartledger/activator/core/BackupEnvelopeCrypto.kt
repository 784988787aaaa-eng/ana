package com.smartledger.activator.core

import org.json.JSONObject
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Password-protected portable backup envelope (PBKDF2WithHmacSHA256 + AES-256-GCM)
 * used for both encrypted signing key backups (`.slkey`) and encrypted customer registries (`.slreg`).
 */
object BackupEnvelopeCrypto {
    const val FORMAT_KEY_BACKUP = "SMARTLEDGER_KEY_BACKUP"
    const val FORMAT_REGISTRY_BACKUP = "SMARTLEDGER_REGISTRY_BACKUP"
    private const val KDF_ALGO = "PBKDF2WithHmacSHA256"
    private const val DEFAULT_ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_LENGTH_BITS = 128
    private val secureRandom = SecureRandom()

    fun encrypt(
        format: String,
        plaintext: String,
        passphrase: String,
        iterations: Int = DEFAULT_ITERATIONS
    ): String {
        require(passphrase.length >= 8) { "كلمة المرور يجب أن تكون 8 أحرف على الأقل" }
        require(iterations >= 10_000) { "عدد تكرارات التشفير غير كافٍ" }

        val salt = ByteArray(SALT_BYTES).also(secureRandom::nextBytes)
        val iv = ByteArray(IV_BYTES).also(secureRandom::nextBytes)
        val key = deriveAesKey(passphrase, salt, iterations)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_LENGTH_BITS, iv))
        cipher.updateAAD(format.toByteArray(Charsets.UTF_8))
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))

        val b64 = Base64.getEncoder()
        return JSONObject()
            .put("format", format)
            .put("v", 1)
            .put("kdf", KDF_ALGO)
            .put("iterations", iterations)
            .put("salt", b64.encodeToString(salt))
            .put("iv", b64.encodeToString(iv))
            .put("ciphertext", b64.encodeToString(ciphertext))
            .toString(2)
    }

    data class EnvelopeInspection(
        val format: String,
        val version: Int,
        val iterations: Int,
        val normalizedJson: String
    )

    private val INVISIBLE_CHARS_REGEX =
        Regex("[\\u200B-\\u200F\\u202A-\\u202E\\u2060\\u2066-\\u2069\\uFEFF]")

    fun normalizeEnvelopeText(rawText: String): String {
        val stripped = rawText.replace(INVISIBLE_CHARS_REGEX, "").trim()
        val start = stripped.indexOf('{')
        val end = stripped.lastIndexOf('}')
        return if (start >= 0 && end > start) {
            stripped.substring(start, end + 1).trim()
        } else {
            stripped
        }
    }

    fun inspectEnvelope(rawText: String): EnvelopeInspection {
        val normalized = normalizeEnvelopeText(rawText)
        require(normalized.isNotEmpty()) {
            "الملف المختار فارغ (0 بايت)؛ يرجى إنشاء نسخة مشفّرة جديدة والتأكد من حفظها بنجاح."
        }
        val obj = runCatching { JSONObject(normalized) }
            .getOrElse { throw IllegalArgumentException("ملف النسخة الاحتياطية غير صالح أو تالف") }

        val format = obj.optString("format").trim()
        require(format == FORMAT_KEY_BACKUP || format == FORMAT_REGISTRY_BACKUP) {
            "الملف المختار ليس نسخة احتياطية مشفّرة صالحة لمُفعِّل الدفتر الذكي"
        }
        val version = obj.optInt("v", 0)
        require(version == 1) {
            "إصدار ملف النسخة الاحتياطية غير مدعوم"
        }
        val kdf = obj.optString("kdf").trim()
        require(kdf == KDF_ALGO) { "خوارزمية التشفير غير مدعومة" }
        val iterations = obj.optInt("iterations", 0)
        require(iterations in 10_000..1_000_000) { "إعدادات التشفير في الملف غير صالحة" }

        val b64 = Base64.getDecoder()
        val salt = runCatching { b64.decode(obj.getString("salt")) }
            .getOrElse { throw IllegalArgumentException("بيانات التشفير ناقصة أو تالفة") }
        val iv = runCatching { b64.decode(obj.getString("iv")) }
            .getOrElse { throw IllegalArgumentException("بيانات التشفير ناقصة أو تالفة") }
        val ciphertext = runCatching { b64.decode(obj.getString("ciphertext")) }
            .getOrElse { throw IllegalArgumentException("محتوى النسخة الاحتياطية تالف") }

        require(salt.size == SALT_BYTES && iv.size == IV_BYTES && ciphertext.size > 16) {
            "بنية النسخة الاحتياطية ناقصة أو تالفة"
        }

        return EnvelopeInspection(
            format = format,
            version = version,
            iterations = iterations,
            normalizedJson = normalized
        )
    }

    fun decrypt(expectedFormat: String, envelopeJson: String, passphrase: String): String {
        require(passphrase.isNotEmpty()) { "يرجى إدخال كلمة المرور" }
        val inspected = inspectEnvelope(envelopeJson)
        require(inspected.format == expectedFormat) {
            when (inspected.format) {
                FORMAT_KEY_BACKUP -> "هذا الملف نسخة مفتاح مشفّر (.slkey) وليس نسخة سجل تراخيص (.slreg)"
                FORMAT_REGISTRY_BACKUP -> "هذا الملف نسخة سجل تراخيص (.slreg) وليس نسخة مفتاح مشفّر (.slkey)"
                else -> "نوع ملف النسخة الاحتياطية غير متطابق"
            }
        }
        val obj = JSONObject(inspected.normalizedJson)
        val b64 = Base64.getDecoder()
        val salt = b64.decode(obj.getString("salt"))
        val iv = b64.decode(obj.getString("iv"))
        val ciphertext = b64.decode(obj.getString("ciphertext"))

        val key = deriveAesKey(passphrase, salt, inspected.iterations)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_LENGTH_BITS, iv))
        cipher.updateAAD(expectedFormat.toByteArray(Charsets.UTF_8))

        val plainBytes = try {
            cipher.doFinal(ciphertext)
        } catch (_: AEADBadTagException) {
            throw IllegalArgumentException("كلمة المرور غير صحيحة أو تم تعديل الملف")
        }
        return String(plainBytes, Charsets.UTF_8)
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val chars = passphrase.toCharArray()
        val spec = PBEKeySpec(chars, salt, iterations, KEY_LENGTH_BITS)
        return try {
            val encoded = SecretKeyFactory.getInstance(KDF_ALGO).generateSecret(spec).encoded
            SecretKeySpec(encoded, "AES")
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }
}
