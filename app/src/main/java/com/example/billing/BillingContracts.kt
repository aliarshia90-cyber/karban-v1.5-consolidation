package com.example.billing

import android.app.Activity
import com.example.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class BillingStore(val storeNameFa: String) {
    GOOGLE_PLAY("گوگل‌پلی"),
    CAFE_BAZAAR("کافه‌بازار"),
    MYKET("مایکت");

    companion object {
        fun fromConfig(raw: String = BuildConfig.KARBAN_BILLING_STORE): BillingStore {
            return when (raw.trim().lowercase()) {
                "play", "google_play", "googleplay" -> GOOGLE_PLAY
                "myket" -> MYKET
                else -> CAFE_BAZAAR
            }
        }
    }
}

data class BillingUiState(
    val store: BillingStore = BillingStore.fromConfig(),
    val isConfigured: Boolean = false,
    val productId: String = "",
    val formattedPrice: String? = null,
    val productTitle: String? = null,
    val isConnected: Boolean = false,
    val isProductAvailable: Boolean = false,
    val isBusy: Boolean = false,
    val isPending: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

typealias PlayBillingUiState = BillingUiState

interface BillingProvider {
    val store: BillingStore
    val isConfigured: Boolean
    val uiState: StateFlow<BillingUiState>

    fun startAndRefresh()
    fun launchPurchase(activity: Activity)
    fun restorePurchases()
    fun clearFeedback()
    fun release()
}

internal class UnconfiguredStoreBillingProvider(
    override val store: BillingStore,
    productId: String = "",
) : BillingProvider {
    override val isConfigured: Boolean = false
    private val _uiState = MutableStateFlow(
        BillingUiState(
            store = store,
            isConfigured = false,
            productId = productId,
        ),
    )
    override val uiState: StateFlow<BillingUiState> = _uiState.asStateFlow()

    override fun startAndRefresh() = Unit

    override fun launchPurchase(activity: Activity) {
        _uiState.update {
            it.copy(
                isBusy = false,
                errorMessage = "درگاه پرداخت ${store.storeNameFa} در این نسخه بیلد فعال نیست.",
                statusMessage = null,
            )
        }
    }

    override fun restorePurchases() {
        _uiState.update {
            it.copy(
                isBusy = false,
                errorMessage = "بازیابی خرید ${store.storeNameFa} در این نسخه بیلد فعال نیست.",
                statusMessage = null,
            )
        }
    }

    override fun clearFeedback() {
        _uiState.update { it.copy(errorMessage = null, statusMessage = null, isBusy = false) }
    }

    override fun release() = Unit
}
