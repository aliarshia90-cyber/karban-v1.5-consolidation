package com.example.billing

import android.content.Context
import androidx.activity.ComponentActivity
import com.example.BuildConfig
import ir.myket.billingclient.IabHelper
import ir.myket.billingclient.util.IabResult
import ir.myket.billingclient.util.Inventory
import ir.myket.billingclient.util.Purchase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

object StoreBillingGatewayFactory {
    fun create(context: Context, initialEntitlement: ProEntitlement): StoreBillingGateway {
        return MyketBillingGateway(context.applicationContext, initialEntitlement)
    }
}

private class MyketBillingGateway(
    private val appContext: Context,
    initialEntitlement: ProEntitlement
) : StoreBillingGateway {

    override val storeChannel: StoreChannel = StoreChannel.MYKET

    private val proProductId: String = BuildConfig.KARBAN_MYKET_PRO_PRODUCT_ID
        .trim()
        .takeUnless { it.startsWith("UNCONFIGURED_") }
        .orEmpty()
    private val rsaPublicKey: String = BuildConfig.KARBAN_MYKET_RSA_PUBLIC_KEY
        .trim()
        .takeUnless { it.startsWith("UNCONFIGURED_") }
        .orEmpty()

    override val missingConfigurationFieldsFa: List<String> = buildList {
        if (proProductId.isBlank()) add("شناسه محصول نسخه حرفه‌ای (KARBAN_MYKET_PRO_PRODUCT_ID)")
        if (rsaPublicKey.isBlank()) add("کلید عمومی RSA مایکت (KARBAN_MYKET_RSA_PUBLIC_KEY)")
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
        initialEntitlement.copy(storeChannel = StoreChannel.MYKET)
    )
    override val entitlement: StateFlow<ProEntitlement> = _entitlement.asStateFlow()

    private var iabHelper: IabHelper? = null
    private var setupCompleted = false

    override fun initialize(onEntitlementVerified: (ProEntitlement) -> Unit) {
        if (!isConfigured) {
            _connectionState.value = BillingConnectionState.NotConfigured
            return
        }
        if (iabHelper != null) {
            if (setupCompleted) {
                refreshPurchases(onEntitlementVerified)
            }
            return
        }

        _connectionState.value = BillingConnectionState.Connecting
        runCatching {
            val helper = IabHelper(appContext, rsaPublicKey)
            helper.enableDebugLogging(BuildConfig.DEBUG, "KarbanMyketBilling")
            iabHelper = helper
            helper.startSetup { result: IabResult ->
                if (!result.isSuccess) {
                    setupCompleted = false
                    _connectionState.value = BillingConnectionState.Unavailable(
                        "اتصال به سرویس پرداخت مایکت برقرار نشد. از نصب و به‌روز بودن برنامه مایکت مطمئن شوید."
                    )
                    return@startSetup
                }
                setupCompleted = true
                _connectionState.value = BillingConnectionState.Connected
                queryMyketInventory(helper, onEntitlementVerified)
            }
        }.onFailure {
            setupCompleted = false
            _connectionState.value = BillingConnectionState.Unavailable(
                "خطا در راه‌اندازی سرویس پرداخت مایکت: ${it.localizedMessage ?: "نامشخص"}"
            )
        }
    }

    override fun refreshPurchases(onEntitlementVerified: (ProEntitlement) -> Unit) {
        if (!isConfigured) {
            _connectionState.value = BillingConnectionState.NotConfigured
            return
        }
        val helper = iabHelper
        if (helper == null || !setupCompleted) {
            initialize(onEntitlementVerified)
            return
        }
        queryMyketInventory(helper, onEntitlementVerified)
    }

    private fun queryMyketInventory(
        helper: IabHelper,
        onEntitlementVerified: (ProEntitlement) -> Unit
    ) {
        runCatching {
            helper.queryInventoryAsync(
                false,
                listOf(proProductId),
                IabHelper.QueryInventoryFinishedListener { result: IabResult, inventory: Inventory? ->
                    if (result.isSuccess && inventory != null) {
                        val purchase: Purchase? = inventory.getPurchase(proProductId)
                        if (purchase != null && purchase.sku == proProductId && purchase.purchaseState == 0) {
                            val verified = ProEntitlement(
                                isPro = true,
                                storeChannel = StoreChannel.MYKET,
                                productId = purchase.sku,
                                orderId = purchase.orderId.orEmpty(),
                                verifiedAtMillis = System.currentTimeMillis()
                            )
                            _entitlement.value = verified
                            onEntitlementVerified(verified)
                        }
                    }
                }
            )
        }
    }

    override fun launchProPurchase(
        activity: ComponentActivity,
        onEntitlementVerified: (ProEntitlement) -> Unit
    ) {
        if (!isConfigured) {
            _purchaseState.value = PurchaseFlowState.Failed(
                "اطلاعات فروشگاهی مایکت (شناسه محصول و کلید RSA) هنوز پیکربندی نشده است."
            )
            return
        }
        val helper = iabHelper
        if (helper == null || !setupCompleted) {
            _purchaseState.value = PurchaseFlowState.Failed(
                "ارتباط با سرویس مایکت هنوز برقرار نشده است. لطفاً پس از نصب مایکت دوباره تلاش کنید."
            )
            initialize(onEntitlementVerified)
            return
        }

        _purchaseState.value = PurchaseFlowState.InProgress
        val developerPayload = "karban_${UUID.randomUUID()}"

        runCatching {
            helper.launchPurchaseFlow(
                activity,
                proProductId,
                IabHelper.OnIabPurchaseFinishedListener { result: IabResult, purchase: Purchase? ->
                    if (result.isFailure) {
                        val response = result.response
                        if (response == IabHelper.IABHELPER_USER_CANCELLED) {
                            _purchaseState.value = PurchaseFlowState.Canceled
                        } else {
                            _purchaseState.value = PurchaseFlowState.Failed(
                                "خرید در مایکت تکمیل نشد (${result.message})."
                            )
                        }
                        return@OnIabPurchaseFinishedListener
                    }

                    if (purchase != null && purchase.sku == proProductId && purchase.purchaseState == 0) {
                        val verified = ProEntitlement(
                            isPro = true,
                            storeChannel = StoreChannel.MYKET,
                            productId = purchase.sku,
                            orderId = purchase.orderId.orEmpty(),
                            verifiedAtMillis = System.currentTimeMillis()
                        )
                        _entitlement.value = verified
                        onEntitlementVerified(verified)
                        _purchaseState.value = PurchaseFlowState.Succeeded(
                            productId = purchase.sku,
                            orderId = purchase.orderId.orEmpty(),
                            purchaseToken = purchase.token.orEmpty()
                        )
                    } else {
                        _purchaseState.value = PurchaseFlowState.Failed(
                            "تایید امضای خرید از سمت مایکت ناموفق بود."
                        )
                    }
                },
                developerPayload
            )
        }.onFailure { err ->
            _purchaseState.value = PurchaseFlowState.Failed(
                "خطا در باز کردن درگاه پرداخت مایکت: ${err.localizedMessage ?: "نامشخص"}"
            )
        }
    }

    override fun clearPurchaseFeedback() {
        _purchaseState.value = PurchaseFlowState.Idle
    }

    override fun dispose() {
        runCatching { iabHelper?.dispose() }
        iabHelper = null
        setupCompleted = false
    }
}
