package com.example.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.example.BuildConfig
import com.example.domain.model.ProEntitlement
import com.example.domain.pro.ProEntitlementVerifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal object StoreBillingProviderFactory {
    fun create(
        context: Context,
        scope: CoroutineScope,
        onVerifiedEntitlement: suspend (ProEntitlement) -> Unit,
        getCurrentEntitlement: () -> ProEntitlement,
        onEntitlementRevoked: suspend () -> Unit,
    ): BillingProvider = PlayBillingProvider(
        context = context,
        scope = scope,
        onVerifiedEntitlement = onVerifiedEntitlement,
        getCurrentEntitlement = getCurrentEntitlement,
        onPlayEntitlementRevoked = onEntitlementRevoked,
    )
}

class PlayBillingProvider(
    context: Context,
    private val scope: CoroutineScope,
    private val onVerifiedEntitlement: suspend (ProEntitlement) -> Unit,
    private val getCurrentEntitlement: () -> ProEntitlement,
    private val onPlayEntitlementRevoked: suspend () -> Unit,
    private val configuredProductId: String = BuildConfig.KARBAN_PLAY_PRO_PRODUCT_ID.trim(),
) : BillingProvider, PurchasesUpdatedListener {

    private val appContext = context.applicationContext
    override val store: BillingStore = BillingStore.GOOGLE_PLAY
    override val isConfigured: Boolean = configuredProductId.isNotEmpty()

    private val _uiState = MutableStateFlow(
        BillingUiState(
            store = BillingStore.GOOGLE_PLAY,
            isConfigured = isConfigured,
            productId = configuredProductId,
        ),
    )
    override val uiState: StateFlow<BillingUiState> = _uiState.asStateFlow()

    @Volatile
    private var cachedProductDetails: ProductDetails? = null

    @Volatile
    private var launchActivityAfterReady: Activity? = null

    private val billingClient: BillingClient? = if (isConfigured) {
        BillingClient.newBuilder(appContext)
            .setListener(this)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder()
                    .enableOneTimeProducts()
                    .build(),
            )
            .enableAutoServiceReconnection()
            .build()
    } else {
        null
    }

    override fun startAndRefresh() {
        val client = billingClient ?: run {
            _uiState.update {
                it.copy(
                    isConfigured = false,
                    isConnected = false,
                    isBusy = false,
                )
            }
            return
        }
        if (client.isReady) {
            _uiState.update { it.copy(isConnected = true) }
            queryProductDetailsInternal(client)
            queryPurchasesInternal(client, userInitiatedRestore = false)
            return
        }
        connectInternal(client, userInitiatedRestore = false)
    }

    override fun launchPurchase(activity: Activity) {
        if (!isConfigured || billingClient == null) {
            _uiState.update {
                it.copy(
                    isBusy = false,
                    errorMessage = "شناسه محصول در Google Play Console (KARBAN_PLAY_PRO_PRODUCT_ID) هنوز در پیکربندی بیلد تنظیم نشده است.",
                    statusMessage = null,
                )
            }
            return
        }
        val details = cachedProductDetails
        if (billingClient.isReady && details != null) {
            launchBillingFlowWithDetails(billingClient, activity, details)
            return
        }
        launchActivityAfterReady = activity
        _uiState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = "در حال اتصال به Google Play...") }
        if (billingClient.isReady) {
            queryProductDetailsInternal(billingClient)
        } else {
            connectInternal(billingClient, userInitiatedRestore = false)
        }
    }

    override fun restorePurchases() {
        if (!isConfigured || billingClient == null) {
            _uiState.update {
                it.copy(
                    isBusy = false,
                    errorMessage = "بازیابی خرید نیازمند پیکربندی شناسه محصول Google Play (KARBAN_PLAY_PRO_PRODUCT_ID) است.",
                    statusMessage = null,
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                isBusy = true,
                errorMessage = null,
                statusMessage = "در حال بررسی سوابق خرید در Google Play...",
            )
        }
        if (billingClient.isReady) {
            queryPurchasesInternal(billingClient, userInitiatedRestore = true)
        } else {
            connectInternal(billingClient, userInitiatedRestore = true)
        }
    }

    override fun clearFeedback() {
        _uiState.update {
            it.copy(
                isBusy = false,
                errorMessage = null,
                statusMessage = if (it.isPending) it.statusMessage else null,
            )
        }
    }

    override fun release() {
        launchActivityAfterReady = null
        runCatching { billingClient?.endConnection() }
    }

    private fun connectInternal(
        client: BillingClient,
        userInitiatedRestore: Boolean,
    ) {
        _uiState.update { it.copy(isBusy = true, errorMessage = null) }
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    _uiState.update { it.copy(isConnected = true) }
                    queryProductDetailsInternal(client)
                    queryPurchasesInternal(client, userInitiatedRestore = userInitiatedRestore)
                } else {
                    launchActivityAfterReady = null
                    _uiState.update {
                        it.copy(
                            isConnected = false,
                            isBusy = false,
                            errorMessage = mapBillingErrorFa(billingResult.responseCode),
                            statusMessage = null,
                        )
                    }
                }
            }

            override fun onBillingServiceDisconnected() {
                _uiState.update { it.copy(isConnected = false, isBusy = false) }
            }
        })
    }

    private fun queryProductDetailsInternal(client: BillingClient) {
        val productList = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(configuredProductId)
                .setProductType(BillingClient.ProductType.INAPP)
                .build(),
        )
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        client.queryProductDetailsAsync(params) { billingResult, result ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val details = result.productDetailsList.firstOrNull { it.productId == configuredProductId }
                cachedProductDetails = details
                if (details != null) {
                    val offer = details.oneTimePurchaseOfferDetails
                        ?: details.oneTimePurchaseOfferDetailsList?.firstOrNull()
                    _uiState.update {
                        it.copy(
                            isProductAvailable = true,
                            formattedPrice = offer?.formattedPrice,
                            productTitle = details.title,
                            isBusy = false,
                        )
                    }
                    val pendingAct = launchActivityAfterReady
                    launchActivityAfterReady = null
                    if (pendingAct != null && !pendingAct.isFinishing && !pendingAct.isDestroyed) {
                        launchBillingFlowWithDetails(client, pendingAct, details)
                    }
                } else {
                    launchActivityAfterReady = null
                    _uiState.update {
                        it.copy(
                            isProductAvailable = false,
                            isBusy = false,
                            errorMessage = "محصول «$configuredProductId» در Google Play در دسترس نیست.",
                        )
                    }
                }
            } else {
                launchActivityAfterReady = null
                _uiState.update {
                    it.copy(
                        isProductAvailable = false,
                        isBusy = false,
                        errorMessage = mapBillingErrorFa(billingResult.responseCode),
                    )
                }
            }
        }
    }

    private fun launchBillingFlowWithDetails(
        client: BillingClient,
        activity: Activity,
        details: ProductDetails,
    ) {
        val offerToken = details.oneTimePurchaseOfferDetails?.offerToken
            ?: details.oneTimePurchaseOfferDetailsList?.firstOrNull()?.offerToken

        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
        if (!offerToken.isNullOrBlank()) {
            productParamsBuilder.setOfferToken(offerToken)
        }
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
            .build()

        val result = client.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _uiState.update {
                it.copy(
                    isBusy = false,
                    errorMessage = mapBillingErrorFa(result.responseCode),
                    statusMessage = null,
                )
            }
        } else {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
        }
    }

    override fun onPurchasesUpdated(
        billingResult: BillingResult,
        purchases: MutableList<Purchase>?,
    ) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val list = purchases.orEmpty()
                if (list.isEmpty()) {
                    _uiState.update { it.copy(isBusy = false) }
                } else {
                    processPurchases(list, userInitiatedRestore = false)
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = "فرآیند خرید توسط شما لغو شد.",
                        errorMessage = null,
                    )
                }
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                billingClient?.let { queryPurchasesInternal(it, userInitiatedRestore = true) }
            }
            else -> {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = mapBillingErrorFa(billingResult.responseCode),
                        statusMessage = null,
                    )
                }
            }
        }
    }

    private fun queryPurchasesInternal(
        client: BillingClient,
        userInitiatedRestore: Boolean,
    ) {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        client.queryPurchasesAsync(params) { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val hasActiveMatch = purchases.any { p ->
                    configuredProductId in p.products &&
                        p.purchaseState == Purchase.PurchaseState.PURCHASED
                }
                if (purchases.isNotEmpty()) {
                    processPurchases(purchases, userInitiatedRestore = userInitiatedRestore)
                } else {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            isPending = false,
                            statusMessage = if (userInitiatedRestore) {
                                "خرید فعالی برای این حساب گوگل یافت نشد."
                            } else {
                                it.statusMessage
                            },
                            errorMessage = null,
                        )
                    }
                }

                if (PlayPurchaseEvaluator.shouldRevokePlayEntitlement(
                        responseCode = billingResult.responseCode,
                        isConfigured = isConfigured,
                        currentEntitlement = getCurrentEntitlement(),
                        hasActivePlayMatch = hasActiveMatch,
                    )
                ) {
                    scope.launch { onPlayEntitlementRevoked() }
                }
            } else {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = if (userInitiatedRestore) {
                            mapBillingErrorFa(billingResult.responseCode)
                        } else {
                            it.errorMessage
                        },
                    )
                }
            }
        }
    }

    private fun processPurchases(
        purchases: List<Purchase>,
        userInitiatedRestore: Boolean,
    ) {
        var foundRelevant = false
        for (purchase in purchases) {
            val eval = PlayPurchaseEvaluator.evaluatePurchase(
                expectedProductId = configuredProductId,
                products = purchase.products,
                purchaseState = purchase.purchaseState,
                isAcknowledged = purchase.isAcknowledged,
                orderId = purchase.orderId,
                purchaseToken = purchase.purchaseToken,
                purchaseTimeMillis = purchase.purchaseTime,
            )
            when (eval) {
                is PlayPurchaseEvaluation.Pending -> {
                    foundRelevant = true
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            isPending = true,
                            statusMessage = "خرید شما در وضعیت در حال بررسی (Pending) گوگل‌پلی است و پس از تایید نهایی فعال خواهد شد.",
                            errorMessage = null,
                        )
                    }
                }
                is PlayPurchaseEvaluation.VerifiedNeedsAck -> {
                    foundRelevant = true
                    acknowledgeAndGrant(eval)
                }
                is PlayPurchaseEvaluation.VerifiedAcknowledged -> {
                    foundRelevant = true
                    scope.launch {
                        onVerifiedEntitlement(eval.entitlement)
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                isPending = false,
                                statusMessage = if (userInitiatedRestore) {
                                    "خرید قبلی شما بازیابی و نسخه حرفه‌ای فعال شد."
                                } else {
                                    "نسخه حرفه‌ای با موفقیت فعال شد."
                                },
                                errorMessage = null,
                            )
                        }
                    }
                }
                is PlayPurchaseEvaluation.Ignored -> Unit
            }
        }

        if (!foundRelevant && userInitiatedRestore) {
            _uiState.update {
                it.copy(
                    isBusy = false,
                    statusMessage = "خرید فعالی برای این محصول در حساب گوگل‌پلی ثبت نشده است.",
                    errorMessage = null,
                )
            }
        }
    }

    private fun acknowledgeAndGrant(verified: PlayPurchaseEvaluation.VerifiedNeedsAck) {
        val client = billingClient ?: return
        val ackParams = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(verified.purchaseToken)
            .build()

        client.acknowledgePurchase(ackParams) { ackResult ->
            if (ackResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val entitlement = ProEntitlementVerifier.createVerifiedEntitlement(
                    productId = verified.productId,
                    orderId = verified.orderId,
                    purchaseToken = verified.purchaseToken,
                    purchasedAtMillis = verified.purchasedAtMillis,
                    source = PlayPurchaseEvaluator.SOURCE_GOOGLE_PLAY,
                )
                scope.launch {
                    onVerifiedEntitlement(entitlement)
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            isPending = false,
                            statusMessage = "خرید تایید و نسخه حرفه‌ای به‌صورت دائمی فعال شد.",
                            errorMessage = null,
                        )
                    }
                }
            } else {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = "تایید نهایی (Acknowledge) خرید انجام نشد (${mapBillingErrorFa(ackResult.responseCode)}). لطفاً با اتصال اینترنت دوباره بازیابی کنید.",
                    )
                }
            }
        }
    }

    private fun mapBillingErrorFa(responseCode: Int): String = when (responseCode) {
        BillingClient.BillingResponseCode.BILLING_UNAVAILABLE ->
            "سرویس پرداخت گوگل‌پلی روی این دستگاه یا حساب کاربری در دسترس نیست."
        BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
        BillingClient.BillingResponseCode.NETWORK_ERROR,
        BillingClient.BillingResponseCode.SERVICE_DISCONNECTED ->
            "خطای شبکه یا عدم دسترسی موقت به سرویس Google Play. لطفاً اتصال اینترنت را بررسی کنید."
        BillingClient.BillingResponseCode.ITEM_UNAVAILABLE ->
            "محصول نسخه حرفه‌ای در حال حاضر در فروشگاه قابل خرید نیست."
        BillingClient.BillingResponseCode.DEVELOPER_ERROR ->
            "پیکربندی محصول پرداخت در Google Play Console نامعتبر است."
        BillingClient.BillingResponseCode.FEATURE_NOT_SUPPORTED ->
            "نسخه سرویس Google Play این دستگاه از پرداخت درون‌برنامه‌ای پشتیبانی نمی‌کند."
        else ->
            "خطا در برقراری ارتباط با Google Play Billing (کد $responseCode)."
    }
}
