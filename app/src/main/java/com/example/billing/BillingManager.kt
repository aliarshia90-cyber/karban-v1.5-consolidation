package com.example.billing

import android.app.Activity
import android.content.Context
import com.example.BuildConfig
import com.example.domain.model.ProEntitlement
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

class BillingManager(
    context: Context,
    scope: CoroutineScope,
    onVerifiedEntitlement: suspend (ProEntitlement) -> Unit,
    getCurrentEntitlement: () -> ProEntitlement,
    onEntitlementRevoked: suspend () -> Unit,
    activeStore: BillingStore = BillingStore.fromConfig(),
    overrideProvider: BillingProvider? = null,
) {
    private val compiledStore = BillingStore.fromConfig()

    private val provider: BillingProvider = overrideProvider ?: if (activeStore == compiledStore) {
        StoreBillingProviderFactory.create(
            context = context,
            scope = scope,
            onVerifiedEntitlement = onVerifiedEntitlement,
            getCurrentEntitlement = getCurrentEntitlement,
            onEntitlementRevoked = onEntitlementRevoked,
        )
    } else {
        val defaultProductId = when (activeStore) {
            BillingStore.GOOGLE_PLAY -> BuildConfig.KARBAN_PLAY_PRO_PRODUCT_ID.trim()
            BillingStore.CAFE_BAZAAR -> BuildConfig.KARBAN_BAZAAR_PRO_PRODUCT_ID
                .trim()
                .ifEmpty { BazaarPurchaseEvaluator.DEFAULT_PRO_PRODUCT_ID }
            BillingStore.MYKET -> BuildConfig.KARBAN_MYKET_PRO_PRODUCT_ID
                .trim()
                .ifEmpty { MyketPurchaseEvaluator.DEFAULT_PRO_PRODUCT_ID }
        }
        UnconfiguredStoreBillingProvider(store = activeStore, productId = defaultProductId)
    }

    val store: BillingStore get() = provider.store
    val isConfigured: Boolean get() = provider.isConfigured
    val uiState: StateFlow<BillingUiState> get() = provider.uiState

    fun startAndRefresh() = provider.startAndRefresh()
    fun launchPurchase(activity: Activity) = provider.launchPurchase(activity)
    fun restorePurchases() = provider.restorePurchases()
    fun clearFeedback() = provider.clearFeedback()
    fun release() = provider.release()
}
