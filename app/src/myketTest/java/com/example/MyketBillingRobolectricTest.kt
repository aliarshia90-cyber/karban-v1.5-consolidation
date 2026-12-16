package com.example

import android.app.Activity
import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.billing.BillingManager
import com.example.billing.BillingStore
import com.example.billing.MyketBillingProvider
import com.example.billing.MyketProductInfo
import com.example.billing.MyketPurchaseEvaluator
import com.example.billing.MyketPurchaseRecord
import com.example.billing.MyketPurchaseStatus
import com.example.billing.MyketSdkClient
import com.example.billing.StoreRsaSignatureVerifier
import com.example.data.local.KarbanDatabase
import com.example.data.local.KarbanPreferencesStore
import com.example.data.repository.AttendanceRepository
import com.example.domain.model.ProAccessSource
import com.example.domain.model.ProEntitlement
import com.example.domain.pro.ProEntitlementVerifier
import ir.myket.billingclient.IabHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.Signature
import java.util.Base64

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MyketBillingRobolectricTest {

    private lateinit var testScope: CoroutineScope
    private lateinit var publicKeyBase64: String
    private lateinit var privateKey: PrivateKey

    private fun app(): Application = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() = runBlocking(Dispatchers.IO) {
        KarbanPreferencesStore(app()).clearAllForTest()
        KarbanDatabase.getInstance(app()).clearAllTables()
        testScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

        val keyPair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        publicKeyBase64 = Base64.getEncoder().encodeToString(keyPair.public.encoded)
        privateKey = keyPair.private
    }

    @After
    fun tearDown() {
        testScope.cancel()
    }

    private fun signJson(json: String): String {
        val sig = Signature.getInstance("SHA1withRSA")
        sig.initSign(privateKey)
        sig.update(json.toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(sig.sign())
    }

    private fun createSignedRecord(
        productId: String = MyketPurchaseEvaluator.DEFAULT_PRO_PRODUCT_ID,
        orderId: String = "MK-ORDER-888",
        token: String = "mk-token-888",
        state: MyketPurchaseStatus = MyketPurchaseStatus.PURCHASED,
        tamperSignature: Boolean = false,
    ): MyketPurchaseRecord {
        val json = """{"orderId":"$orderId","productId":"$productId","purchaseToken":"$token"}"""
        val sig = if (tamperSignature) {
            Base64.getEncoder().encodeToString("invalid-sig".toByteArray(Charsets.UTF_8))
        } else {
            signJson(json)
        }
        return MyketPurchaseRecord(
            productId = productId,
            orderId = orderId,
            purchaseToken = token,
            purchaseTimeMillis = 1_750_500_000_000L,
            purchaseState = state,
            originalJson = json,
            dataSignature = sig,
        )
    }

    private class FakeMyketSdkClient : MyketSdkClient {
        override var isConnected: Boolean = false
        var skuInfo: MyketProductInfo? = MyketProductInfo(
            sku = MyketPurchaseEvaluator.DEFAULT_PRO_PRODUCT_ID,
            title = "کاربان حرفه‌ای دائمی",
            price = "۱۹۹,۰۰۰ تومان",
        )
        var purchasesResponse: List<MyketPurchaseRecord> = emptyList()
        var purchaseOutcome: ((
            onPurchaseSucceed: (MyketPurchaseRecord) -> Unit,
            onPurchaseCanceled: () -> Unit,
            onPurchaseAlreadyOwned: () -> Unit,
            onPurchaseFailed: (Int, String?) -> Unit,
        ) -> Unit)? = null
        var launchCount: Int = 0
        var queryCount: Int = 0

        override fun connect(
            onConnected: () -> Unit,
            onConnectionFailed: (Int, String?) -> Unit,
        ) {
            isConnected = true
            onConnected()
        }

        override fun queryInventory(
            productId: String,
            onSuccess: (MyketProductInfo?, List<MyketPurchaseRecord>) -> Unit,
            onFailed: (Int, String?) -> Unit,
        ) {
            queryCount++
            onSuccess(skuInfo, purchasesResponse)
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
            launchCount++
            purchaseOutcome?.invoke(
                onPurchaseSucceed,
                onPurchaseCanceled,
                onPurchaseAlreadyOwned,
                onPurchaseFailed,
            )
        }

        override fun disconnect() {
            isConnected = false
        }
    }

    private fun createProviderAndRepo(fakeClient: FakeMyketSdkClient): Pair<MyketBillingProvider, AttendanceRepository> {
        val repo = AttendanceRepository(app())
        val provider = MyketBillingProvider(
            context = app(),
            scope = testScope,
            onVerifiedEntitlement = { verified ->
                runBlocking { repo.saveProEntitlement(verified) }
            },
            getCurrentEntitlement = {
                runBlocking { repo.getProEntitlement() }
            },
            onMyketEntitlementRevoked = {
                runBlocking { repo.clearProEntitlement() }
            },
            configuredProductId = MyketPurchaseEvaluator.DEFAULT_PRO_PRODUCT_ID,
            rsaPublicKey = publicKeyBase64,
            sdkClientFactory = { fakeClient },
        )
        return provider to repo
    }

    @Test
    fun buildMetadataUsesMyketStoreConfigurationAndApplicationIdRemainsIntact() {
        assertEquals("com.aistudio.karban.hrxmpq", BuildConfig.APPLICATION_ID)
        assertEquals(9, BuildConfig.VERSION_CODE)
        assertEquals("1.5.0", BuildConfig.VERSION_NAME)
        assertEquals("myket", BuildConfig.KARBAN_BILLING_STORE)
        assertEquals("karban_pro_lifetime", BuildConfig.KARBAN_MYKET_PRO_PRODUCT_ID)
        assertEquals(BillingStore.MYKET, BillingStore.fromConfig())
    }

    @Test
    fun successfulMyketPurchaseUnlocksAndPersistsEntitlement() = runBlocking {
        val fakeClient = FakeMyketSdkClient().apply {
            purchaseOutcome = { succeed, _, _, _ ->
                succeed(createSignedRecord())
            }
        }
        val (provider, repo) = createProviderAndRepo(fakeClient)
        val manager = BillingManager(
            context = app(),
            scope = testScope,
            onVerifiedEntitlement = {},
            getCurrentEntitlement = { ProEntitlement() },
            onEntitlementRevoked = {},
            activeStore = BillingStore.MYKET,
            overrideProvider = provider,
        )
        val activity = Robolectric.buildActivity(Activity::class.java).create().get()

        manager.startAndRefresh()
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        assertEquals(BillingStore.MYKET, manager.store)
        assertTrue(manager.isConfigured)
        assertTrue(manager.uiState.value.isProductAvailable)
        assertEquals("۱۹۹,۰۰۰ تومان", manager.uiState.value.formattedPrice)

        manager.launchPurchase(activity)
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        val saved = repo.getProEntitlement()
        assertTrue(ProEntitlementVerifier.isEntitlementValid(saved))
        assertEquals(MyketPurchaseEvaluator.SOURCE_MYKET, saved.source)
        assertEquals("MK-ORDER-888", saved.orderId)
        assertNull(manager.uiState.value.errorMessage)
        assertFalse(manager.uiState.value.isBusy)
        assertEquals(1, fakeClient.launchCount)
    }

    @Test
    fun canceledOrTamperedOrFailedMyketPurchaseDoesNotUnlockPro() = runBlocking {
        val canceledClient = FakeMyketSdkClient().apply {
            purchaseOutcome = { _, canceled, _, _ -> canceled() }
        }
        val (p1, r1) = createProviderAndRepo(canceledClient)
        val activity = Robolectric.buildActivity(Activity::class.java).create().get()
        p1.startAndRefresh()
        p1.launchPurchase(activity)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertFalse(ProEntitlementVerifier.isEntitlementValid(r1.getProEntitlement()))
        assertNull(p1.uiState.value.errorMessage)

        val tamperedClient = FakeMyketSdkClient().apply {
            purchaseOutcome = { succeed, _, _, _ ->
                succeed(createSignedRecord(tamperSignature = true))
            }
        }
        val (p2, r2) = createProviderAndRepo(tamperedClient)
        p2.startAndRefresh()
        p2.launchPurchase(activity)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertFalse(ProEntitlementVerifier.isEntitlementValid(r2.getProEntitlement()))
        assertNotNull(p2.uiState.value.errorMessage)

        val failedClient = FakeMyketSdkClient().apply {
            purchaseOutcome = { _, _, _, failed ->
                failed(IabHelper.BILLING_RESPONSE_RESULT_BILLING_UNAVAILABLE, "Unavailable")
            }
        }
        val (p3, r3) = createProviderAndRepo(failedClient)
        p3.startAndRefresh()
        p3.launchPurchase(activity)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertFalse(ProEntitlementVerifier.isEntitlementValid(r3.getProEntitlement()))
        assertTrue(p3.uiState.value.errorMessage?.contains("مایکت") == true)
    }

    @Test
    fun restoreMyketInventoryAndRevocationWorkCorrectly() = runBlocking {
        val fakeClient = FakeMyketSdkClient().apply {
            purchasesResponse = listOf(
                createSignedRecord(orderId = "MK-RESTORE-1", token = "mk-restore-tok-1"),
            )
        }
        val (provider, repo) = createProviderAndRepo(fakeClient)

        provider.restorePurchases()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        val saved = repo.getProEntitlement()
        assertTrue(ProEntitlementVerifier.isEntitlementValid(saved))
        assertEquals(MyketPurchaseEvaluator.SOURCE_MYKET, saved.source)
        assertEquals("MK-RESTORE-1", saved.orderId)

        fakeClient.purchasesResponse = emptyList()
        provider.restorePurchases()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertFalse(ProEntitlementVerifier.isEntitlementValid(repo.getProEntitlement()))
    }

    @Test
    fun myketEntitlementPersistsAcrossRestartWithMyketSource() = runBlocking {
        val repo = AttendanceRepository(app())
        repo.consumeFirstLaunchProPreviewIfEligible()
        repo.saveProEntitlement(
            ProEntitlementVerifier.createVerifiedEntitlement(
                productId = "karban_pro_lifetime",
                orderId = "MK-PERSIST-42",
                purchaseToken = "mk-tok-persist-42",
                purchasedAtMillis = 1_750_500_000_000L,
                source = MyketPurchaseEvaluator.SOURCE_MYKET,
            ),
        )

        val vm = com.example.ui.state.KarbanViewModel(app())
        withTimeout(5_000) {
            while (!vm.isInitialized.value) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                delay(15)
            }
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        val status = vm.proAccessStatus.value
        assertTrue(status.hasPurchasedPro)
        assertTrue(status.isProAccessible)
        assertEquals(ProAccessSource.MYKET_BILLING_PURCHASE, status.accessSource)
        assertEquals("MK-PERSIST-42", status.entitlement.orderId)
        assertTrue(StoreRsaSignatureVerifier.isPublicKeyValidFormat(publicKeyBase64))
    }
}
