package com.example

import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.Purchase
import com.example.billing.BillingStore
import com.example.billing.PlayPurchaseEvaluator
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayBillingUnitTest {

    @Test
    fun playStoreBuildConfigurationAndSdkConstantsMatchEvaluator() {
        assertEquals("com.aistudio.karban.hrxmpq", BuildConfig.APPLICATION_ID)
        assertEquals(9, BuildConfig.VERSION_CODE)
        assertEquals("1.5.0", BuildConfig.VERSION_NAME)
        assertEquals("play", BuildConfig.KARBAN_BILLING_STORE)
        assertEquals(BillingStore.GOOGLE_PLAY, BillingStore.fromConfig())

        assertEquals(Purchase.PurchaseState.PURCHASED, PlayPurchaseEvaluator.PURCHASE_STATE_PURCHASED)
        assertEquals(Purchase.PurchaseState.PENDING, PlayPurchaseEvaluator.PURCHASE_STATE_PENDING)
        assertEquals(BillingClient.BillingResponseCode.OK, PlayPurchaseEvaluator.BILLING_RESPONSE_OK)
    }
}
