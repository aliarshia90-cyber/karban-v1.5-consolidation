package com.example.billing

import android.content.Context
import androidx.activity.ComponentActivity
import com.example.BuildConfig
import ir.cafebazaar.poolakey.Connection
import ir.cafebazaar.poolakey.ConnectionState
import ir.cafebazaar.poolakey.Payment
import ir.cafebazaar.poolakey.config.PaymentConfiguration
import ir.cafebazaar.poolakey.config.SecurityCheck
import ir.cafebazaar.poolakey.entity.PurchaseState
import ir.cafebazaar.poolakey.request.PurchaseRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

object StoreBillingGatewayFactory {
    fun create(context: Context, initialEntitlement: ProEntitlement): StoreBillingGateway {
        return BazaarBillingGateway(context.applicationContext, initialEntitlement)
    }
}

private class BazaarBillingGateway(
    private val appContext: Context,
    initialEntitlement: ProEntitlement
) : StoreBillingGateway {

    override val storeChannel: StoreChannel = StoreChannel.BAZAAR

    private val proProductId: String = BuildConfig.KARBAN_BAZAAR_PRO_PRODUCT_ID
        .trim()
        .takeUnless { it.startsWith("UNCONFIGURED_") }
        .orEmpty()
    private val rsaPublicKey: String = BuildConfig.KARBAN_BAZAAR_RSA_PUBLIC_KEY
        .trim()
        .takeUnless { it.startsWith("UNCONFIGURED_") }
        .orEmpty()

    override val missingConfigurationFieldsFa: List<String> = buildList {
        if (proProductId.isBlank()) add("شناسه محصول نسخه حرفه‌ای (KARBAN_BAZAAR_PRO_PRODUCT_ID)")
        if (rsaPublicKey.isBlank()) add("کلید عمومی RSA کافه‌بازار (KARBAN_BAZAAR_RSA_PUBLIC_KEY)")
    }

    override val isConfigured: Boolean
        get() = missingConfigurationFieldsFa.isEmpty()

    private val _connectionState = MutableStateFlow<BillingConnectionState>(
        if (isConfigured) BillingConnectionState.Connecting else BillingConnectionState.NotConfigured
    )
    override val connectionState: StateFlow<BillingConnectionState> = _connectionState.asStateFlow()

    private val _purchaseState = MutableStateFlow<PurchaseFlowState>(PurchaseFlowState.Idle)
    override val purchaseState: StateFlow<PurchaseFlowState> = _purchaseState.asStateFlow()

    private val _entitlement = MutableStateFlow(
        initialEntitlement.copy(storeChannel = StoreChannel.BAZAAR)
    )
    override val entitlement: StateFlow<ProEntitlement> = _entitlement.asStateFlow()

    private var payment: Payment? = null
    private var connection: Connection? = null

    override fun initialize(onEntitlementVerified: (ProEntitlement) -> Unit) {
        if (!isConfigured) {
            _connectionState.value = BillingConnectionState.NotConfigured
            return
        }
        val activeState = connection?.getState()
        if (activeState == ConnectionState.Connected) {
            refreshPurchases(onEntitlementVerified)
            return
        }

        _connectionState.value = BillingConnectionState.Connecting
        runCatching {
            val config = PaymentConfiguration(
                localSecurityCheck = SecurityCheck.Enable(rsaPublicKey = rsaPublicKey)
            )
            val paymentClient = Payment(context = appContext, config = config)
            payment = paymentClient
            connection = paymentClient.connect {
                connectionSucceed {
                    _connectionState.value = BillingConnectionState.Connected
                    queryBazaarPurchases(paymentClient, onEntitlementVerified)
                }
                connectionFailed { throwable ->
                    _connectionState.value = BillingConnectionState.Unavailable(
                        "اتصال به سرویس پرداخت کافه‌بازار برقرار نشد: ${throwable.localizedMessage ?: "برنامه بازار نصب نیست"}"
                    )
                }
                disconnected {
                    _connectionState.value = BillingConnectionState.Unavailable(
                        "ارتباط با سرویس کافه‌بازار قطع شد."
                    )
                }
            }
        }.onFailure { err ->
            _connectionState.value = BillingConnectionState.Unavailable(
                "خطا در راه‌اندازی پرداخت کافه‌بازار: ${err.localizedMessage ?: "نامشخص"}"
            )
        }
    }

    override fun refreshPurchases(onEntitlementVerified: (ProEntitlement) -> Unit) {
        if (!isConfigured) {
            _connectionState.value = BillingConnectionState.NotConfigured
            return
        }
        val paymentClient = payment
        if (paymentClient == null || connection?.getState() != ConnectionState.Connected) {
            initialize(onEntitlementVerified)
            return
        }
        queryBazaarPurchases(paymentClient, onEntitlementVerified)
    }

    private fun queryBazaarPurchases(
        paymentClient: Payment,
        onEntitlementVerified: (ProEntitlement) -> Unit
    ) {
        paymentClient.getPurchasedProducts {
            querySucceed { purchases ->
                val match = purchases.firstOrNull {
                    it.productId == proProductId && it.purchaseState == PurchaseState.PURCHASED
                }
                if (match != null) {
                    val verified = ProEntitlement(
                        isPro = true,
                        storeChannel = StoreChannel.BAZAAR,
                        productId = match.productId,
                        orderId = match.orderId,
                        verifiedAtMillis = System.currentTimeMillis()
                    )
                    _entitlement.value = verified
                    onEntitlementVerified(verified)
                }
            }
            queryFailed {
                // Keep cached local verified entitlement when offline or query fails
            }
        }
    }

    override fun launchProPurchase(
        activity: ComponentActivity,
        onEntitlementVerified: (ProEntitlement) -> Unit
    ) {
        if (!isConfigured) {
            _purchaseState.value = PurchaseFlowState.Failed(
                "اطلاعات فروشگاهی کافه‌بازار (شناسه محصول و کلید RSA) هنوز پیکربندی نشده است."
            )
            return
        }
        val paymentClient = payment
        if (paymentClient == null || connection?.getState() != ConnectionState.Connected) {
            _purchaseState.value = PurchaseFlowState.Failed(
                "اتصال به سرویس کافه‌بازار برقرار نیست. از نصب برنامه کافه‌بازار اطمینان حاصل کنید."
            )
            initialize(onEntitlementVerified)
            return
        }

        _purchaseState.value = PurchaseFlowState.InProgress
        val request = PurchaseRequest(
            productId = proProductId,
            payload = "karban_${UUID.randomUUID()}"
        )

        paymentClient.purchaseProduct(
            registry = activity.activityResultRegistry,
            request = request
        ) {
            purchaseFlowBegan {
                _purchaseState.value = PurchaseFlowState.InProgress
            }
            failedToBeginFlow { throwable ->
                _purchaseState.value = PurchaseFlowState.Failed(
                    "امکان شروع پرداخت کافه‌بازار وجود ندارد: ${throwable.localizedMessage ?: "نامشخص"}"
                )
            }
            purchaseSucceed { purchase ->
                if (purchase.productId == proProductId && purchase.purchaseState == PurchaseState.PURCHASED) {
                    val verified = ProEntitlement(
                        isPro = true,
                        storeChannel = StoreChannel.BAZAAR,
                        productId = purchase.productId,
                        orderId = purchase.orderId,
                        verifiedAtMillis = System.currentTimeMillis()
                    )
                    _entitlement.value = verified
                    onEntitlementVerified(verified)
                    _purchaseState.value = PurchaseFlowState.Succeeded(
                        productId = purchase.productId,
                        orderId = purchase.orderId,
                        purchaseToken = purchase.purchaseToken
                    )
                } else {
                    _purchaseState.value = PurchaseFlowState.Failed("تایید خرید از کافه‌بازار ناموفق بود.")
                }
            }
            purchaseCanceled {
                _purchaseState.value = PurchaseFlowState.Canceled
            }
            purchaseFailed { throwable ->
                _purchaseState.value = PurchaseFlowState.Failed(
                    "پرداخت کافه‌بازار ناموفق بود: ${throwable.localizedMessage ?: "نامشخص"}"
                )
            }
        }
    }

    override fun clearPurchaseFeedback() {
        _purchaseState.value = PurchaseFlowState.Idle
    }

    override fun dispose() {
        runCatching { connection?.disconnect() }
        connection = null
        payment = null
    }
}
