package com.example.billing

import androidx.activity.ComponentActivity
import kotlinx.coroutines.flow.StateFlow

enum class StoreChannel(val id: String, val titleFa: String) {
    BAZAAR("bazaar", "کافه‌بازار"),
    MYKET("myket", "مایکت");

    companion object {
        fun fromId(raw: String?): StoreChannel = when (raw?.lowercase()) {
            "bazaar" -> BAZAAR
            else -> MYKET
        }
    }
}

sealed interface BillingConnectionState {
    data object NotConfigured : BillingConnectionState
    data object Connecting : BillingConnectionState
    data object Connected : BillingConnectionState
    data class Unavailable(val messageFa: String) : BillingConnectionState
}

sealed interface PurchaseFlowState {
    data object Idle : PurchaseFlowState
    data object InProgress : PurchaseFlowState
    data class Succeeded(
        val productId: String,
        val orderId: String,
        val purchaseToken: String
    ) : PurchaseFlowState
    data object Canceled : PurchaseFlowState
    data class Failed(val messageFa: String) : PurchaseFlowState
}

data class ProEntitlement(
    val isPro: Boolean = false,
    val storeChannel: StoreChannel = StoreChannel.MYKET,
    val productId: String = "",
    val orderId: String = "",
    val verifiedAtMillis: Long = 0L
)

interface StoreBillingGateway {
    val storeChannel: StoreChannel
    val isConfigured: Boolean
    val missingConfigurationFieldsFa: List<String>
    val connectionState: StateFlow<BillingConnectionState>
    val purchaseState: StateFlow<PurchaseFlowState>
    val entitlement: StateFlow<ProEntitlement>

    fun initialize(onEntitlementVerified: (ProEntitlement) -> Unit)
    fun refreshPurchases(onEntitlementVerified: (ProEntitlement) -> Unit)
    fun launchProPurchase(
        activity: ComponentActivity,
        onEntitlementVerified: (ProEntitlement) -> Unit
    )
    fun clearPurchaseFeedback()
    fun dispose()
}
