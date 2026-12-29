package com.example.haggler

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Cryptographic helper for HAG-02 signed single-use redemption vouchers.
 *
 * SECURITY:
 * - Zero hardcoded secrets: uses a per-install/runtime cryptographically random 256-bit key.
 * - Payload contains zero personal data (only voucher ID, offer version, merchant ID, expiry, and HMAC tag).
 * - Uses constant-time equality check to prevent timing attacks during signature verification.
 */
class VoucherCryptoEngine(
    secretKeyBytes: ByteArray? = null,
) {
    private val keyBytes: ByteArray = secretKeyBytes ?: ByteArray(32).also { SecureRandom().nextBytes(it) }

    fun signPayload(
        voucherId: String,
        acceptedOfferVersion: Int,
        merchantId: String,
        expiresAt: Long,
    ): Pair<String, String> {
        val canonical = "HGL1|$voucherId|v$acceptedOfferVersion|$merchantId|$expiresAt"
        val macHex = computeHmacSha256Hex(canonical)
        val shortTag = macHex.take(16).uppercase(Locale.US)
        val qrPayload = "$canonical|$shortTag"
        return macHex to qrPayload
    }

    fun verifyPayload(
        voucher: RedemptionVoucher,
        rawPayload: String,
    ): Boolean {
        val parts = rawPayload.trim().split("|")
        if (parts.size != 6 || parts[0] != "HGL1") return false
        val id = parts[1]
        val versionPart = parts[2]
        val merchantId = parts[3]
        val expiresAt = parts[4].toLongOrNull() ?: return false
        val providedTag = parts[5].uppercase(Locale.US)

        if (id != voucher.voucherId) return false
        if (versionPart != "v${voucher.acceptedOfferVersion}") return false
        if (merchantId != voucher.merchantId) return false
        if (expiresAt != voucher.expiresAt) return false

        val canonical = "HGL1|$id|$versionPart|$merchantId|$expiresAt"
        val expectedTag = computeHmacSha256Hex(canonical).take(16).uppercase(Locale.US)
        return MessageDigest.isEqual(
            expectedTag.toByteArray(Charsets.UTF_8),
            providedTag.toByteArray(Charsets.UTF_8),
        )
    }

    fun generateDisplayCode(voucherId: String): String {
        val hash = computeHmacSha256Hex("DISPLAY|$voucherId").uppercase(Locale.US)
        return "HGL-${hash.take(4)}-${hash.substring(4, 8)}"
    }

    private fun computeHmacSha256Hex(data: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(keyBytes, "HmacSHA256"))
        val digest = mac.doFinal(data.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(Locale.US, it) }
    }
}
