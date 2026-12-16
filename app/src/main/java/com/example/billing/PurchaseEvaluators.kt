package com.example.billing

import com.example.domain.model.ProEntitlement
import com.example.domain.pro.ProEntitlementVerifier
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64

object StoreRsaSignatureVerifier {
    private const val KEY_ALGORITHM = "RSA"
    private const val SIGNATURE_ALGORITHM = "SHA1withRSA"

    fun isPublicKeyValidFormat(base64PublicKey: String): Boolean {
        val cleaned = normalizePublicKey(base64PublicKey)
        if (cleaned.isEmpty()) return false
        return runCatching {
            val encoded = Base64.getDecoder().decode(cleaned)
            val keySpec = X509EncodedKeySpec(encoded)
            KeyFactory.getInstance(KEY_ALGORITHM).generatePublic(keySpec)
            true
        }.getOrDefault(false)
    }

    fun verify(
        base64PublicKey: String,
        signedData: String,
        signatureBase64: String,
    ): Boolean {
        val cleanedKey = normalizePublicKey(base64PublicKey)
        val cleanedSignature = signatureBase64.trim().replace("\n", "").replace("\r", "")
        if (cleanedKey.isEmpty() || signedData.isBlank() || cleanedSignature.isEmpty()) {
            return false
        }
        return runCatching {
            val keyBytes = Base64.getDecoder().decode(cleanedKey)
            val publicKey = KeyFactory.getInstance(KEY_ALGORITHM)
                .generatePublic(X509EncodedKeySpec(keyBytes))
            val sigBytes = Base64.getDecoder().decode(cleanedSignature)
            val sig = Signature.getInstance(SIGNATURE_ALGORITHM)
            sig.initVerify(publicKey)
            sig.update(signedData.toByteArray(Charsets.UTF_8))
            sig.verify(sigBytes)
        }.getOrDefault(false)
    }

    fun normalizePublicKey(raw: String): String = raw
        .replace("-----BEGIN PUBLIC KEY-----", "")
        .replace("-----END PUBLIC KEY-----", "")
        .replace("\\n", "")
        .replace("\n", "")
        .replace("\r", "")
        .replace(" ", "")
        .trim()
}

typealias BazaarRsaSignatureVerifier = StoreRsaSignatureVerifier

enum class BazaarPurchaseStatus {
    PURCHASED,
    PENDING,
    REFUNDED,
    CANCELED,
    FAILED,
}

data class BazaarProductInfo(
    val sku: String,
    val title: String,
    val price: String,
    val description: String = "",
)

data class BazaarPurchaseRecord(
    val productId: String,
    val orderId: String,
    val purchaseToken: String,
    val purchaseTimeMillis: Long,
    val purchaseState: BazaarPurchaseStatus,
    val payload: String = "",
    val originalJson: String = "",
    val dataSignature: String = "",
)

sealed interface BazaarPurchaseEvaluation {
    data class Verified(
        val entitlement: ProEntitlement,
    ) : BazaarPurchaseEvaluation

    data object Pending : BazaarPurchaseEvaluation
    data object Canceled : BazaarPurchaseEvaluation
    data object FailedVerification : BazaarPurchaseEvaluation
    data object WrongProductOrIgnored : BazaarPurchaseEvaluation
}

object BazaarPurchaseEvaluator {
    const val DEFAULT_PRO_PRODUCT_ID = "karban_pro_lifetime"
    const val SOURCE_CAFE_BAZAAR = ProEntitlementVerifier.SOURCE_CAFE_BAZAAR

    fun evaluatePurchase(
        expectedProductId: String,
        rsaPublicKey: String,
        record: BazaarPurchaseRecord,
    ): BazaarPurchaseEvaluation {
        val trimmedExpected = expectedProductId.trim()
        if (trimmedExpected.isEmpty() || record.productId.trim() != trimmedExpected) {
            return BazaarPurchaseEvaluation.WrongProductOrIgnored
        }
        if (rsaPublicKey.isBlank()) {
            return BazaarPurchaseEvaluation.FailedVerification
        }
        return when (record.purchaseState) {
            BazaarPurchaseStatus.PENDING -> BazaarPurchaseEvaluation.Pending
            BazaarPurchaseStatus.CANCELED -> BazaarPurchaseEvaluation.Canceled
            BazaarPurchaseStatus.REFUNDED,
            BazaarPurchaseStatus.FAILED,
            -> BazaarPurchaseEvaluation.FailedVerification
            BazaarPurchaseStatus.PURCHASED -> {
                if (record.purchaseToken.isBlank()) {
                    return BazaarPurchaseEvaluation.FailedVerification
                }
                if (!StoreRsaSignatureVerifier.verify(
                        base64PublicKey = rsaPublicKey,
                        signedData = record.originalJson,
                        signatureBase64 = record.dataSignature,
                    )
                ) {
                    return BazaarPurchaseEvaluation.FailedVerification
                }
                val safeOrderId = record.orderId.trim()
                val safeTime = if (record.purchaseTimeMillis > 0L) {
                    record.purchaseTimeMillis
                } else {
                    System.currentTimeMillis()
                }
                BazaarPurchaseEvaluation.Verified(
                    entitlement = ProEntitlementVerifier.createVerifiedEntitlement(
                        productId = trimmedExpected,
                        orderId = safeOrderId,
                        purchaseToken = record.purchaseToken.trim(),
                        purchasedAtMillis = safeTime,
                        source = SOURCE_CAFE_BAZAAR,
                    ),
                )
            }
        }
    }

    fun shouldRevokeBazaarEntitlement(
        querySucceeded: Boolean,
        isConfigured: Boolean,
        currentEntitlement: ProEntitlement,
        hasActiveBazaarMatch: Boolean,
    ): Boolean {
        if (!querySucceeded || !isConfigured || hasActiveBazaarMatch) return false
        return currentEntitlement.isProUnlocked && currentEntitlement.source == SOURCE_CAFE_BAZAAR
    }
}

enum class MyketPurchaseStatus {
    PURCHASED,
    CANCELED,
    REFUNDED,
    FAILED,
}

data class MyketProductInfo(
    val sku: String,
    val title: String,
    val price: String,
    val description: String = "",
)

data class MyketPurchaseRecord(
    val productId: String,
    val orderId: String,
    val purchaseToken: String,
    val purchaseTimeMillis: Long,
    val purchaseState: MyketPurchaseStatus,
    val payload: String = "",
    val originalJson: String = "",
    val dataSignature: String = "",
)

sealed interface MyketPurchaseEvaluation {
    data class Verified(
        val entitlement: ProEntitlement,
    ) : MyketPurchaseEvaluation

    data object Canceled : MyketPurchaseEvaluation
    data object FailedVerification : MyketPurchaseEvaluation
    data object WrongProductOrIgnored : MyketPurchaseEvaluation
}

object MyketPurchaseEvaluator {
    const val DEFAULT_PRO_PRODUCT_ID = "karban_pro_lifetime"
    const val SOURCE_MYKET = ProEntitlementVerifier.SOURCE_MYKET

    fun evaluatePurchase(
        expectedProductId: String,
        rsaPublicKey: String,
        record: MyketPurchaseRecord,
    ): MyketPurchaseEvaluation {
        val trimmedExpected = expectedProductId.trim()
        if (trimmedExpected.isEmpty() || record.productId.trim() != trimmedExpected) {
            return MyketPurchaseEvaluation.WrongProductOrIgnored
        }
        if (rsaPublicKey.isBlank()) {
            return MyketPurchaseEvaluation.FailedVerification
        }
        return when (record.purchaseState) {
            MyketPurchaseStatus.CANCELED -> MyketPurchaseEvaluation.Canceled
            MyketPurchaseStatus.REFUNDED,
            MyketPurchaseStatus.FAILED,
            -> MyketPurchaseEvaluation.FailedVerification
            MyketPurchaseStatus.PURCHASED -> {
                if (record.purchaseToken.isBlank()) {
                    return MyketPurchaseEvaluation.FailedVerification
                }
                if (!StoreRsaSignatureVerifier.verify(
                        base64PublicKey = rsaPublicKey,
                        signedData = record.originalJson,
                        signatureBase64 = record.dataSignature,
                    )
                ) {
                    return MyketPurchaseEvaluation.FailedVerification
                }
                val safeOrderId = record.orderId.trim()
                val safeTime = if (record.purchaseTimeMillis > 0L) {
                    record.purchaseTimeMillis
                } else {
                    System.currentTimeMillis()
                }
                MyketPurchaseEvaluation.Verified(
                    entitlement = ProEntitlementVerifier.createVerifiedEntitlement(
                        productId = trimmedExpected,
                        orderId = safeOrderId,
                        purchaseToken = record.purchaseToken.trim(),
                        purchasedAtMillis = safeTime,
                        source = SOURCE_MYKET,
                    ),
                )
            }
        }
    }

    fun shouldRevokeMyketEntitlement(
        querySucceeded: Boolean,
        isConfigured: Boolean,
        currentEntitlement: ProEntitlement,
        hasActiveMyketMatch: Boolean,
    ): Boolean {
        if (!querySucceeded || !isConfigured || hasActiveMyketMatch) return false
        return currentEntitlement.isProUnlocked && currentEntitlement.source == SOURCE_MYKET
    }
}

sealed interface PlayPurchaseEvaluation {
    data class VerifiedNeedsAck(
        val productId: String,
        val orderId: String,
        val purchaseToken: String,
        val purchasedAtMillis: Long,
    ) : PlayPurchaseEvaluation

    data class VerifiedAcknowledged(
        val entitlement: ProEntitlement,
    ) : PlayPurchaseEvaluation

    data object Pending : PlayPurchaseEvaluation
    data object Ignored : PlayPurchaseEvaluation
}

object PlayPurchaseEvaluator {
    const val SOURCE_GOOGLE_PLAY = ProEntitlementVerifier.SOURCE_GOOGLE_PLAY
    const val PURCHASE_STATE_PURCHASED = 1
    const val PURCHASE_STATE_PENDING = 2
    const val BILLING_RESPONSE_OK = 0

    fun evaluatePurchase(
        expectedProductId: String,
        products: List<String>,
        purchaseState: Int,
        isAcknowledged: Boolean,
        orderId: String?,
        purchaseToken: String,
        purchaseTimeMillis: Long,
    ): PlayPurchaseEvaluation {
        val trimmedExpected = expectedProductId.trim()
        if (trimmedExpected.isEmpty() || trimmedExpected !in products) {
            return PlayPurchaseEvaluation.Ignored
        }
        if (purchaseToken.isBlank()) {
            return PlayPurchaseEvaluation.Ignored
        }
        return when (purchaseState) {
            PURCHASE_STATE_PENDING -> PlayPurchaseEvaluation.Pending
            PURCHASE_STATE_PURCHASED -> {
                val safeOrderId = orderId?.takeIf { it.isNotBlank() } ?: ""
                val safeTime = if (purchaseTimeMillis > 0L) purchaseTimeMillis else System.currentTimeMillis()
                if (!isAcknowledged) {
                    PlayPurchaseEvaluation.VerifiedNeedsAck(
                        productId = trimmedExpected,
                        orderId = safeOrderId,
                        purchaseToken = purchaseToken,
                        purchasedAtMillis = safeTime,
                    )
                } else {
                    PlayPurchaseEvaluation.VerifiedAcknowledged(
                        entitlement = ProEntitlementVerifier.createVerifiedEntitlement(
                            productId = trimmedExpected,
                            orderId = safeOrderId,
                            purchaseToken = purchaseToken,
                            purchasedAtMillis = safeTime,
                            source = SOURCE_GOOGLE_PLAY,
                        ),
                    )
                }
            }
            else -> PlayPurchaseEvaluation.Ignored
        }
    }

    fun shouldRevokePlayEntitlement(
        responseCode: Int,
        isConfigured: Boolean,
        currentEntitlement: ProEntitlement,
        hasActivePlayMatch: Boolean,
    ): Boolean {
        if (!isConfigured || hasActivePlayMatch) return false
        if (responseCode != BILLING_RESPONSE_OK) return false
        return currentEntitlement.isProUnlocked && currentEntitlement.source == SOURCE_GOOGLE_PLAY
    }
}
