package com.example.billing

import android.app.Activity
import android.content.Context
import com.example.BuildConfig
import com.example.domain.model.ProEntitlement
import ir.myket.billingclient.IabHelper
import ir.myket.billingclient.util.Purchase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

internal object StoreBillingProviderFactory {
    fun create(
        context: Context,
        scope: CoroutineScope,
        onVerifiedEntitlement: suspend (ProEntitlement) -> Unit,
        getCurrentEntitlement: () -> ProEntitlement,
        onEntitlementRevoked: suspend () -> Unit,
    ): BillingProvider = MyketBillingProvider(
        context = context,
        scope = scope,
        onVerifiedEntitlement = onVerifiedEntitlement,
        getCurrentEntitlement = getCurrentEntitlement,
        onMyketEntitlementRevoked = onEntitlementRevoked,
    )
}

interface MyketSdkClient {
    val isConnected: Boolean

    fun connect(
        onConnected: () -> Unit,
        onConnectionFailed: (Int, String?) -> Unit,
    )

    fun queryInventory(
        productId: String,
        onSuccess: (MyketProductInfo?, List<MyketPurchaseRecord>) -> Unit,
        onFailed: (Int, String?) -> Unit,
    )

    fun launchPurchase(
        activity: Activity,
        productId: String,
        payload: String,
        onPurchaseSucceed: (MyketPurchaseRecord) -> Unit,
        onPurchaseCanceled: () -> Unit,
        onPurchaseAlreadyOwned: () -> Unit,
        onPurchaseFailed: (Int, String?) -> Unit,
    )

    fun disconnect()
}

private class IabHelperMyketSdkClient(
    context: Context,
    rsaPublicKey: String,
) : MyketSdkClient {
    private val appContext = context.applicationContext
    private var iabHelper: IabHelper? = IabHelper(appContext, rsaPublicKey).apply {
        enableDebugLogging(BuildConfig.DEBUG)
    }

    @Volatile
    private var setupComplete: Boolean = false

    override val isConnected: Boolean
        get() = setupComplete && iabHelper != null

    override fun connect(
        onConnected: () -> Unit,
        onConnectionFailed: (Int, String?) -> Unit,
    ) {
        if (isConnected) {
            onConnected()
            return
        }
        val helper = iabHelper ?: run {
            onConnectionFailed(IabHelper.BILLING_RESPONSE_RESULT_ERROR, "IabHelper unavailable")
            return
        }
        runCatching {
            helper.startSetup { result ->
                if (result == null) {
                    setupComplete = false
                    onConnectionFailed(IabHelper.BILLING_RESPONSE_RESULT_ERROR, "Null setup result")
                    return@startSetup
                }
                if (result.isSuccess) {
                    setupComplete = true
                    onConnected()
                } else {
                    setupComplete = false
                    onConnectionFailed(result.response, result.message)
                }
            }
        }.onFailure { throwable ->
            setupComplete = false
            onConnectionFailed(IabHelper.BILLING_RESPONSE_RESULT_ERROR, throwable.message)
        }
    }

    override fun queryInventory(
        productId: String,
        onSuccess: (MyketProductInfo?, List<MyketPurchaseRecord>) -> Unit,
        onFailed: (Int, String?) -> Unit,
    ) {
        val helper = iabHelper
        if (!setupComplete || helper == null) {
            onFailed(IabHelper.BILLING_RESPONSE_RESULT_BILLING_UNAVAILABLE, "Myket not connected")
            return
        }
        runCatching {
            helper.queryInventoryAsync(true, listOf(productId)) { result, inventory ->
                if (result == null || !result.isSuccess || inventory == null) {
                    onFailed(
                        result?.response ?: IabHelper.BILLING_RESPONSE_RESULT_ERROR,
                        result?.message,
                    )
                    return@queryInventoryAsync
                }
                val skuDetails = inventory.getSkuDetails(productId)?.let { item ->
                    MyketProductInfo(
                        sku = item.sku.orEmpty(),
                        title = item.title.orEmpty(),
                        price = item.price.orEmpty(),
                        description = item.description.orEmpty(),
                    )
                }
                val purchases = inventory.allPurchases.orEmpty().map { it.toRecord() }
                onSuccess(skuDetails, purchases)
            }
        }.onFailure { throwable ->
            onFailed(IabHelper.BILLING_RESPONSE_RESULT_ERROR, throwable.message)
        }
    }

    override fun launchPurchase(
        activity: Activity,
        productId: String,
        payload: String,
        onPurchaseSucceed: (MyketPurchaseRecord) -> Unit,
        onPurchaseCanceled: () -> Unit,
        onPurchaseAlreadyOwned: () -> Unit,
        onPurchaseFailed: (Int, String?) -> Unit,
    ) {
        val helper = iabHelper
        if (!setupComplete || helper == null) {
            onPurchaseFailed(IabHelper.BILLING_RESPONSE_RESULT_BILLING_UNAVAILABLE, "Myket not connected")
            return
        }
        runCatching {
            helper.launchPurchaseFlow(
                activity,
                productId,
                { result, purchase ->
                    if (result == null) {
                        onPurchaseFailed(IabHelper.BILLING_RESPONSE_RESULT_ERROR, "Null purchase result")
                        return@launchPurchaseFlow
                    }
                    when {
                        result.response == IabHelper.BILLING_RESPONSE_RESULT_USER_CANCELED ||
                            result.response == IabHelper.IABHELPER_USER_CANCELLED -> {
                            onPurchaseCanceled()
                        }
                        result.response == IabHelper.BILLING_RESPONSE_RESULT_ITEM_ALREADY_OWNED -> {
                            onPurchaseAlreadyOwned()
                        }
                        result.isFailure -> {
                            onPurchaseFailed(result.response, result.message)
                        }
                        purchase != null -> {
                            onPurchaseSucceed(purchase.toRecord())
                        }
                        else -> {
                            onPurchaseFailed(IabHelper.IABHELPER_UNKNOWN_PURCHASE_RESPONSE, result.message)
                        }
                    }
                },
                payload,
            )
        }.onFailure { throwable ->
            onPurchaseFailed(IabHelper.BILLING_RESPONSE_RESULT_ERROR, throwable.message)
        }
    }

    override fun disconnect() {
        setupComplete = false
        runCatching { iabHelper?.dispose() }
        iabHelper = null
    }

    private fun Purchase.toRecord(): MyketPurchaseRecord {
        val mappedState = when (purchaseState) {
            0 -> MyketPurchaseStatus.PURCHASED
            1 -> MyketPurchaseStatus.CANCELED
            2 -> MyketPurchaseStatus.REFUNDED
            else -> MyketPurchaseStatus.FAILED
        }
        return MyketPurchaseRecord(
            productId = sku.orEmpty(),
            orderId = orderId.orEmpty(),
            purchaseToken = token.orEmpty(),
            purchaseTimeMillis = purchaseTime,
            purchaseState = mappedState,
            payload = developerPayload.orEmpty(),
            originalJson = originalJson.orEmpty(),
            dataSignature = signature.orEmpty(),
        )
    }
}

class MyketBillingProvider(
    context: Context,
    private val scope: CoroutineScope,
    private val onVerifiedEntitlement: suspend (ProEntitlement) -> Unit,
    private val getCurrentEntitlement: () -> ProEntitlement,
    private val onMyketEntitlementRevoked: suspend () -> Unit,
    private val configuredProductId: String = BuildConfig.KARBAN_MYKET_PRO_PRODUCT_ID
        .trim()
        .ifEmpty { MyketPurchaseEvaluator.DEFAULT_PRO_PRODUCT_ID },
    private val rsaPublicKey: String = BuildConfig.KARBAN_MYKET_RSA_PUBLIC_KEY.trim(),
    sdkClientFactory: ((String) -> MyketSdkClient)? = null,
) : BillingProvider {

    private val appContext = context.applicationContext
    private val normalizedRsaPublicKey: String = StoreRsaSignatureVerifier.normalizePublicKey(rsaPublicKey)
    override val store: BillingStore = BillingStore.MYKET
    override val isConfigured: Boolean =
        configuredProductId.isNotEmpty() && StoreRsaSignatureVerifier.isPublicKeyValidFormat(normalizedRsaPublicKey)

    private val _uiState = MutableStateFlow(
        BillingUiState(
            store = BillingStore.MYKET,
            isConfigured = isConfigured,
            productId = configuredProductId,
        ),
    )
    override val uiState: StateFlow<BillingUiState> = _uiState.asStateFlow()

    @Volatile
    private var launchActivityAfterReady: Activity? = null

    @Volatile
    private var isConnecting: Boolean = false

    @Volatile
    private var pendingRestoreAfterConnect: Boolean = false

    @Volatile
    private var isPurchaseFlowActive: Boolean = false

    private val sdkClient: MyketSdkClient? = if (isConfigured) {
        sdkClientFactory?.invoke(normalizedRsaPublicKey) ?: IabHelperMyketSdkClient(appContext, normalizedRsaPublicKey)
    } else {
        null
    }

    override fun startAndRefresh() {
        val client = sdkClient ?: run {
            _uiState.update {
                it.copy(
                    isConfigured = false,
                    isConnected = false,
                    isBusy = false,
                )
            }
            return
        }
        if (client.isConnected) {
            _uiState.update { it.copy(isConnected = true) }
            queryInventoryInternal(client, userInitiatedRestore = false)
            return
        }
        connectInternal(client, userInitiatedRestore = false)
    }

    override fun launchPurchase(activity: Activity) {
        if (!isConfigured || sdkClient == null) {
            _uiState.update {
                it.copy(
                    isBusy = false,
                    errorMessage = "کلید عمومی RSA مایکت (KARBAN_MYKET_RSA_PUBLIC_KEY) هنوز در پیکربندی بیلد تنظیم نشده یا معتبر نیست.",
                    statusMessage = null,
                )
            }
            return
        }
        if (sdkClient.isConnected) {
            launchPurchaseFlowInternal(sdkClient, activity)
            return
        }
        launchActivityAfterReady = activity
        _uiState.update {
            it.copy(
                isBusy = true,
                errorMessage = null,
                statusMessage = "در حال اتصال به مایکت...",
            )
        }
        connectInternal(sdkClient, userInitiatedRestore = false)
    }

    override fun restorePurchases() {
        if (!isConfigured || sdkClient == null) {
            _uiState.update {
                it.copy(
                    isBusy = false,
                    errorMessage = "بازیابی خرید نیازمند پیکربندی کلید عمومی RSA مایکت (KARBAN_MYKET_RSA_PUBLIC_KEY) است.",
                    statusMessage = null,
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                isBusy = true,
                errorMessage = null,
                statusMessage = "در حال بررسی سوابق خرید در مایکت...",
            )
        }
        if (sdkClient.isConnected) {
            queryInventoryInternal(sdkClient, userInitiatedRestore = true)
        } else {
            connectInternal(sdkClient, userInitiatedRestore = true)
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
        isConnecting = false
        isPurchaseFlowActive = false
        pendingRestoreAfterConnect = false
        launchActivityAfterReady = null
        sdkClient?.disconnect()
    }

    private fun connectInternal(
        client: MyketSdkClient,
        userInitiatedRestore: Boolean,
    ) {
        if (userInitiatedRestore) {
            pendingRestoreAfterConnect = true
        }
        if (isConnecting) {
            return
        }
        isConnecting = true
        _uiState.update { it.copy(isBusy = true, errorMessage = null) }
        client.connect(
            onConnected = {
                isConnecting = false
                val shouldNotifyRestore = pendingRestoreAfterConnect || userInitiatedRestore
                pendingRestoreAfterConnect = false
                _uiState.update { it.copy(isConnected = true) }

                val pendingAct = launchActivityAfterReady
                launchActivityAfterReady = null
                val readyActivity = pendingAct?.takeIf { !it.isFinishing && !it.isDestroyed }
                if (readyActivity != null) {
                    isPurchaseFlowActive = true
                }

                queryInventoryInternal(client, userInitiatedRestore = shouldNotifyRestore)
                if (readyActivity != null) {
                    launchPurchaseFlowInternal(client, readyActivity)
                }
            },
            onConnectionFailed = { code, msg ->
                isConnecting = false
                isPurchaseFlowActive = false
                pendingRestoreAfterConnect = false
                launchActivityAfterReady = null
                _uiState.update {
                    it.copy(
                        isConnected = false,
                        isBusy = false,
                        errorMessage = mapMyketErrorFa(code, msg),
                        statusMessage = null,
                    )
                }
            },
        )
    }

    private fun queryInventoryInternal(
        client: MyketSdkClient,
        userInitiatedRestore: Boolean,
    ) {
        client.queryInventory(
            productId = configuredProductId,
            onSuccess = { skuDetails, purchases ->
                val keepBusy = isPurchaseFlowActive || launchActivityAfterReady != null
                _uiState.update {
                    it.copy(
                        isProductAvailable = skuDetails != null && skuDetails.sku == configuredProductId,
                        formattedPrice = skuDetails?.price?.takeIf { p -> p.isNotBlank() } ?: it.formattedPrice,
                        productTitle = skuDetails?.title?.takeIf { t -> t.isNotBlank() } ?: it.productTitle,
                        isBusy = if (keepBusy) it.isBusy else false,
                    )
                }

                val evaluations = purchases.map { record ->
                    record to MyketPurchaseEvaluator.evaluatePurchase(
                        expectedProductId = configuredProductId,
                        rsaPublicKey = normalizedRsaPublicKey,
                        record = record,
                    )
                }
                val hasActiveVerifiedMatch = evaluations.any { (_, eval) ->
                    eval is MyketPurchaseEvaluation.Verified
                }

                if (purchases.isNotEmpty()) {
                    processPurchases(purchases, userInitiatedRestore = userInitiatedRestore)
                } else {
                    _uiState.update {
                        it.copy(
                            isBusy = if (keepBusy) it.isBusy else false,
                            isPending = false,
                            statusMessage = if (userInitiatedRestore) {
                                "خرید فعالی برای این حساب مایکت یافت نشد."
                            } else {
                                it.statusMessage
                            },
                            errorMessage = null,
                        )
                    }
                }

                if (MyketPurchaseEvaluator.shouldRevokeMyketEntitlement(
                        querySucceeded = true,
                        isConfigured = isConfigured,
                        currentEntitlement = getCurrentEntitlement(),
                        hasActiveMyketMatch = hasActiveVerifiedMatch,
                    )
                ) {
                    scope.launch { onMyketEntitlementRevoked() }
                }
            },
            onFailed = { code, msg ->
                val keepBusy = isPurchaseFlowActive || launchActivityAfterReady != null
                _uiState.update {
                    it.copy(
                        isBusy = if (keepBusy) it.isBusy else false,
                        errorMessage = if (userInitiatedRestore) {
                            mapMyketErrorFa(code, msg)
                        } else {
                            it.errorMessage
                        },
                    )
                }
            },
        )
    }

    private fun launchPurchaseFlowInternal(
        client: MyketSdkClient,
        activity: Activity,
    ) {
        val developerPayload = "karban_${UUID.randomUUID()}"
        isPurchaseFlowActive = true
        _uiState.update { it.copy(isBusy = true, errorMessage = null) }
        client.launchPurchase(
            activity = activity,
            productId = configuredProductId,
            payload = developerPayload,
            onPurchaseSucceed = { record ->
                isPurchaseFlowActive = false
                processPurchases(listOf(record), userInitiatedRestore = false)
            },
            onPurchaseCanceled = {
                isPurchaseFlowActive = false
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        isPending = false,
                        statusMessage = "فرآیند خرید توسط شما لغو شد.",
                        errorMessage = null,
                    )
                }
            },
            onPurchaseAlreadyOwned = {
                isPurchaseFlowActive = false
                queryInventoryInternal(client, userInitiatedRestore = true)
            },
            onPurchaseFailed = { code, msg ->
                isPurchaseFlowActive = false
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = mapMyketErrorFa(code, msg),
                        statusMessage = null,
                    )
                }
            },
        )
    }

    private fun processPurchases(
        purchases: List<MyketPurchaseRecord>,
        userInitiatedRestore: Boolean,
    ) {
        var foundVerifiedOrCanceled = false
        var sawFailedVerification = false

        for (record in purchases) {
            when (
                val eval = MyketPurchaseEvaluator.evaluatePurchase(
                    expectedProductId = configuredProductId,
                    rsaPublicKey = normalizedRsaPublicKey,
                    record = record,
                )
            ) {
                is MyketPurchaseEvaluation.Verified -> {
                    foundVerifiedOrCanceled = true
                    scope.launch {
                        onVerifiedEntitlement(eval.entitlement)
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                isPending = false,
                                statusMessage = if (userInitiatedRestore) {
                                    "خرید قبلی شما در مایکت بازیابی و نسخه حرفه‌ای فعال شد."
                                } else {
                                    "خرید تایید و نسخه حرفه‌ای به‌صورت دائمی فعال شد."
                                },
                                errorMessage = null,
                            )
                        }
                    }
                    return
                }
                is MyketPurchaseEvaluation.Canceled -> {
                    foundVerifiedOrCanceled = true
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            isPending = false,
                            statusMessage = "فرآیند خرید توسط شما لغو شد.",
                            errorMessage = null,
                        )
                    }
                }
                is MyketPurchaseEvaluation.FailedVerification -> {
                    sawFailedVerification = true
                }
                is MyketPurchaseEvaluation.WrongProductOrIgnored -> Unit
            }
        }

        if (!foundVerifiedOrCanceled) {
            if (sawFailedVerification) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        isPending = false,
                        errorMessage = "اعتبارسنجی امضای خرید مایکت ناموفق بود. نسخه حرفه‌ای فعال نشد.",
                        statusMessage = null,
                    )
                }
            } else if (userInitiatedRestore) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = "خرید فعالی برای این محصول در حساب مایکت ثبت نشده است.",
                        errorMessage = null,
                    )
                }
            } else {
                _uiState.update { it.copy(isBusy = false) }
            }
        }
    }

    private fun mapMyketErrorFa(responseCode: Int, message: String?): String = when (responseCode) {
        IabHelper.BILLING_RESPONSE_RESULT_BILLING_UNAVAILABLE ->
            "سرویس پرداخت مایکت روی این دستگاه در دسترس نیست یا برنامه مایکت نصب نشده است."
        IabHelper.BILLING_RESPONSE_RESULT_ITEM_UNAVAILABLE ->
            "محصول نسخه حرفه‌ای در حال حاضر در فروشگاه مایکت قابل خرید نیست."
        IabHelper.BILLING_RESPONSE_RESULT_DEVELOPER_ERROR ->
            "پیکربندی محصول پرداخت در پنل توسعه‌دهندگان مایکت نامعتبر است."
        IabHelper.IABHELPER_VERIFICATION_FAILED ->
            "اعتبارسنجی امضای تراکنش مایکت ناموفق بود."
        IabHelper.IABHELPER_REMOTE_EXCEPTION,
        IabHelper.IABHELPER_SEND_INTENT_FAILED,
        IabHelper.IABHELPER_BAD_RESPONSE,
        -> "خطا در ارتباط با برنامه مایکت. لطفاً از نصب و به‌روز بودن مایکت مطمئن شوید."
        else -> {
            val detail = message?.takeIf { it.isNotBlank() } ?: "کد $responseCode"
            "خطا در برقراری ارتباط با پرداخت مایکت ($detail)."
        }
    }
}
