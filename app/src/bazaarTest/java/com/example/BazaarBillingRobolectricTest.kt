package com.example

import android.app.Activity
import android.app.Application
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.billing.BazaarBillingProvider
import com.example.billing.BazaarProductInfo
import com.example.billing.BazaarPurchaseEvaluator
import com.example.billing.BazaarPurchaseRecord
import com.example.billing.BazaarPurchaseStatus
import com.example.billing.BazaarRsaSignatureVerifier
import com.example.billing.BazaarSdkClient
import com.example.billing.BillingManager
import com.example.billing.BillingStore
import com.example.billing.BillingUiState
import com.example.data.local.KarbanDatabase
import com.example.data.local.KarbanPreferencesStore
import com.example.data.repository.AttendanceRepository
import com.example.domain.model.AppThemeOption
import com.example.domain.model.AppearanceCornerStyle
import com.example.domain.model.ProAccessSource
import com.example.domain.model.ProAccessStatus
import com.example.domain.model.ProEntitlement
import com.example.domain.model.ThemeMode
import com.example.domain.pro.ProEntitlementVerifier
import com.example.ui.screens.ProUpgradeScreen
import com.example.ui.theme.KarbanTheme
import ir.cafebazaar.poolakey.exception.BazaarNotFoundException
import ir.cafebazaar.poolakey.exception.PurchaseHijackedException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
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
@Config(sdk = [34], qualifiers = "w411dp-h915dp-xxhdpi")
class BazaarBillingRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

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
        productId: String = BazaarPurchaseEvaluator.DEFAULT_PRO_PRODUCT_ID,
        orderId: String = "BZ-ORDER-777",
        token: String = "bz-token-777",
        state: BazaarPurchaseStatus = BazaarPurchaseStatus.PURCHASED,
        tamperSignature: Boolean = false,
    ): BazaarPurchaseRecord {
        val json = """{"orderId":"$orderId","productId":"$productId","purchaseToken":"$token"}"""
        val sig = if (tamperSignature) {
            Base64.getEncoder().encodeToString("invalid-signature".toByteArray(Charsets.UTF_8))
        } else {
            signJson(json)
        }
        return BazaarPurchaseRecord(
            productId = productId,
            orderId = orderId,
            purchaseToken = token,
            purchaseTimeMillis = 1_750_100_000_000L,
            purchaseState = state,
            originalJson = json,
            dataSignature = sig,
        )
    }

    private class FakeBazaarSdkClient : BazaarSdkClient {
        override var isConnected: Boolean = false
        var skuDetailsResponse: List<BazaarProductInfo> = listOf(
            BazaarProductInfo(
                sku = BazaarPurchaseEvaluator.DEFAULT_PRO_PRODUCT_ID,
                title = "کاربان حرفه‌ای دائمی",
                price = "۱۹۹,۰۰۰ تومان",
            ),
        )
        var purchasedProductsResponse: List<BazaarPurchaseRecord> = emptyList()
        var purchaseOutcome: ((
            onFlowBegan: () -> Unit,
            onFailedToBeginFlow: (Throwable) -> Unit,
            onPurchaseSucceed: (BazaarPurchaseRecord) -> Unit,
            onPurchaseCanceled: () -> Unit,
            onPurchaseFailed: (Throwable) -> Unit,
        ) -> Unit)? = null
        var launchCount: Int = 0
        var queryPurchasedCount: Int = 0

        override fun connect(
            onConnected: () -> Unit,
            onConnectionFailed: (Throwable) -> Unit,
            onDisconnected: () -> Unit,
        ) {
            isConnected = true
            onConnected()
        }

        override fun queryProductDetails(
            productId: String,
            onSuccess: (List<BazaarProductInfo>) -> Unit,
            onFailed: (Throwable) -> Unit,
        ) {
            onSuccess(skuDetailsResponse)
        }

        override fun queryPurchasedProducts(
            onSuccess: (List<BazaarPurchaseRecord>) -> Unit,
            onFailed: (Throwable) -> Unit,
        ) {
            queryPurchasedCount++
            onSuccess(purchasedProductsResponse)
        }

        override fun launchPurchase(
            activity: Activity,
            productId: String,
            payload: String,
            onFlowBegan: () -> Unit,
            onFailedToBeginFlow: (Throwable) -> Unit,
            onPurchaseSucceed: (BazaarPurchaseRecord) -> Unit,
            onPurchaseCanceled: () -> Unit,
            onPurchaseFailed: (Throwable) -> Unit,
        ) {
            launchCount++
            purchaseOutcome?.invoke(
                onFlowBegan,
                onFailedToBeginFlow,
                onPurchaseSucceed,
                onPurchaseCanceled,
                onPurchaseFailed,
            )
        }

        override fun disconnect() {
            isConnected = false
        }
    }

    private fun createProviderAndRepo(fakeClient: FakeBazaarSdkClient): Pair<BazaarBillingProvider, AttendanceRepository> {
        val repo = AttendanceRepository(app())
        val provider = BazaarBillingProvider(
            context = app(),
            scope = testScope,
            onVerifiedEntitlement = { verified ->
                runBlocking { repo.saveProEntitlement(verified) }
            },
            getCurrentEntitlement = {
                runBlocking { repo.getProEntitlement() }
            },
            onBazaarEntitlementRevoked = {
                runBlocking { repo.clearProEntitlement() }
            },
            configuredProductId = BazaarPurchaseEvaluator.DEFAULT_PRO_PRODUCT_ID,
            rsaPublicKey = publicKeyBase64,
            sdkClientFactory = { fakeClient },
        )
        return provider to repo
    }

    @Test
    fun successfulVerifiedPurchaseUnlocksAndPersistsProWithoutConsuming() = runBlocking {
        val fakeClient = FakeBazaarSdkClient().apply {
            purchaseOutcome = { flowBegan, _, succeed, _, _ ->
                flowBegan()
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
            activeStore = BillingStore.CAFE_BAZAAR,
            overrideProvider = provider,
        )
        val activity = Robolectric.buildActivity(Activity::class.java).create().get()

        manager.startAndRefresh()
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        assertEquals(BillingStore.CAFE_BAZAAR, manager.store)
        assertTrue(manager.isConfigured)
        assertEquals("۱۹۹,۰۰۰ تومان", manager.uiState.value.formattedPrice)
        assertTrue(manager.uiState.value.isProductAvailable)

        manager.launchPurchase(activity)
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        val saved = repo.getProEntitlement()
        assertTrue(ProEntitlementVerifier.isEntitlementValid(saved))
        assertEquals("karban_pro_lifetime", saved.productId)
        assertEquals("BZ-ORDER-777", saved.orderId)
        assertEquals("bz-token-777", saved.purchaseToken)
        assertEquals(BazaarPurchaseEvaluator.SOURCE_CAFE_BAZAAR, saved.source)
        assertFalse(manager.uiState.value.isBusy)
        assertFalse(manager.uiState.value.isPending)
        assertNull(manager.uiState.value.errorMessage)
        assertEquals(1, fakeClient.launchCount)
    }

    @Test
    fun pendingPurchaseDoesNotUnlockPro() = runBlocking {
        val fakeClient = FakeBazaarSdkClient().apply {
            purchaseOutcome = { flowBegan, _, succeed, _, _ ->
                flowBegan()
                succeed(createSignedRecord(state = BazaarPurchaseStatus.PENDING))
            }
        }
        val (provider, repo) = createProviderAndRepo(fakeClient)
        val activity = Robolectric.buildActivity(Activity::class.java).create().get()

        provider.startAndRefresh()
        provider.launchPurchase(activity)
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        assertFalse(ProEntitlementVerifier.isEntitlementValid(repo.getProEntitlement()))
        assertTrue(provider.uiState.value.isPending)
        assertFalse(provider.uiState.value.isBusy)
    }

    @Test
    fun cancelledPurchaseDoesNotUnlockPro() = runBlocking {
        val fakeClient = FakeBazaarSdkClient().apply {
            purchaseOutcome = { flowBegan, _, _, canceled, _ ->
                flowBegan()
                canceled()
            }
        }
        val (provider, repo) = createProviderAndRepo(fakeClient)
        val activity = Robolectric.buildActivity(Activity::class.java).create().get()

        provider.startAndRefresh()
        provider.launchPurchase(activity)
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        assertFalse(ProEntitlementVerifier.isEntitlementValid(repo.getProEntitlement()))
        assertFalse(provider.uiState.value.isBusy)
        assertFalse(provider.uiState.value.isPending)
        assertNull(provider.uiState.value.errorMessage)
        assertNotNull(provider.uiState.value.statusMessage)
    }

    @Test
    fun wrongProductIdPurchaseDoesNotUnlockPro() = runBlocking {
        val fakeClient = FakeBazaarSdkClient().apply {
            purchaseOutcome = { flowBegan, _, succeed, _, _ ->
                flowBegan()
                succeed(createSignedRecord(productId = "some_other_sku"))
            }
        }
        val (provider, repo) = createProviderAndRepo(fakeClient)
        val activity = Robolectric.buildActivity(Activity::class.java).create().get()

        provider.startAndRefresh()
        provider.launchPurchase(activity)
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        assertFalse(ProEntitlementVerifier.isEntitlementValid(repo.getProEntitlement()))
        assertFalse(provider.uiState.value.isBusy)
    }

    @Test
    fun failedVerificationAndSdkFailureDoNotUnlockPro() = runBlocking {
        val tamperedClient = FakeBazaarSdkClient().apply {
            purchaseOutcome = { flowBegan, _, succeed, _, _ ->
                flowBegan()
                succeed(createSignedRecord(tamperSignature = true))
            }
        }
        val (provider1, repo1) = createProviderAndRepo(tamperedClient)
        val activity = Robolectric.buildActivity(Activity::class.java).create().get()

        provider1.startAndRefresh()
        provider1.launchPurchase(activity)
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        assertFalse(ProEntitlementVerifier.isEntitlementValid(repo1.getProEntitlement()))
        assertNotNull(provider1.uiState.value.errorMessage)

        val hijackedClient = FakeBazaarSdkClient().apply {
            purchaseOutcome = { flowBegan, _, _, _, failed ->
                flowBegan()
                failed(PurchaseHijackedException())
            }
        }
        val (provider2, repo2) = createProviderAndRepo(hijackedClient)
        provider2.startAndRefresh()
        provider2.launchPurchase(activity)
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        assertFalse(ProEntitlementVerifier.isEntitlementValid(repo2.getProEntitlement()))
        assertNotNull(provider2.uiState.value.errorMessage)
    }

    @Test
    fun restoreQueriesPreviouslyPurchasedLifetimeProductAndUnlocksPro() = runBlocking {
        val fakeClient = FakeBazaarSdkClient().apply {
            purchasedProductsResponse = listOf(
                createSignedRecord(orderId = "BZ-RESTORE-1", token = "bz-restore-tok-1"),
            )
        }
        val (provider, repo) = createProviderAndRepo(fakeClient)

        provider.restorePurchases()
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        val saved = repo.getProEntitlement()
        assertTrue(ProEntitlementVerifier.isEntitlementValid(saved))
        assertEquals("BZ-RESTORE-1", saved.orderId)
        assertEquals(BazaarPurchaseEvaluator.SOURCE_CAFE_BAZAAR, saved.source)
        assertEquals(1, fakeClient.queryPurchasedCount)

        fakeClient.purchasedProductsResponse = emptyList()
        provider.restorePurchases()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertFalse(ProEntitlementVerifier.isEntitlementValid(repo.getProEntitlement()))
        assertEquals(2, fakeClient.queryPurchasedCount)
    }

    @Test
    fun blankRsaKeyDisablesBazaarBillingAndNeverUnlocksPro() = runBlocking {
        val repo = AttendanceRepository(app())
        val provider = BazaarBillingProvider(
            context = app(),
            scope = testScope,
            onVerifiedEntitlement = { repo.saveProEntitlement(it) },
            getCurrentEntitlement = { runBlocking { repo.getProEntitlement() } },
            onBazaarEntitlementRevoked = { repo.clearProEntitlement() },
            configuredProductId = BazaarPurchaseEvaluator.DEFAULT_PRO_PRODUCT_ID,
            rsaPublicKey = "",
        )
        val activity = Robolectric.buildActivity(Activity::class.java).create().get()

        assertFalse(provider.isConfigured)
        provider.startAndRefresh()
        provider.launchPurchase(activity)
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        assertFalse(ProEntitlementVerifier.isEntitlementValid(repo.getProEntitlement()))
        assertNotNull(provider.uiState.value.errorMessage)
    }

    @Test
    fun proUpgradeScreenRendersStoreSpecificCopyForBazaarMyketAndPlay() {
        var storeMode by mutableIntStateOf(0)
        composeRule.setContent {
            KarbanTheme(
                themeMode = ThemeMode.LIGHT,
                appThemeOption = AppThemeOption.CLASSIC_NAVY_TURQUOISE,
                cornerStyle = AppearanceCornerStyle.ROUNDED,
                compactCards = false,
                isProUnlocked = false,
            ) {
                when (storeMode) {
                    0 -> ProUpgradeScreen(
                        proStatus = ProAccessStatus(),
                        billingState = BillingUiState(
                            store = BillingStore.CAFE_BAZAAR,
                            isConfigured = true,
                            productId = "karban_pro_lifetime",
                            formattedPrice = "۱۹۹,۰۰۰ تومان",
                        ),
                        onPurchaseClick = {},
                        onRestoreClick = {},
                        onBack = {},
                    )
                    1 -> ProUpgradeScreen(
                        proStatus = ProAccessStatus(),
                        billingState = BillingUiState(
                            store = BillingStore.MYKET,
                            isConfigured = true,
                            productId = "karban_pro_lifetime",
                            formattedPrice = "۱۹۹,۰۰۰ تومان",
                        ),
                        onPurchaseClick = {},
                        onRestoreClick = {},
                        onBack = {},
                    )
                    else -> ProUpgradeScreen(
                        proStatus = ProAccessStatus(),
                        billingState = BillingUiState(
                            store = BillingStore.GOOGLE_PLAY,
                            isConfigured = true,
                            productId = "karban_pro",
                            formattedPrice = "$4.99",
                        ),
                        onPurchaseClick = {},
                        onRestoreClick = {},
                        onBack = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("خرید دائمی از کافه‌بازار (۱۹۹,۰۰۰ تومان)").assertIsDisplayed()
        composeRule.onNodeWithText("بررسی و بازیابی خرید کافه‌بازار").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("بررسی و بازیابی خرید گوگل‌پلی").fetchSemanticsNodes().size)

        storeMode = 1
        composeRule.waitForIdle()
        composeRule.onNodeWithText("خرید دائمی از مایکت (۱۹۹,۰۰۰ تومان)").assertIsDisplayed()
        composeRule.onNodeWithText("بررسی و بازیابی خرید مایکت").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("بررسی و بازیابی خرید کافه‌بازار").fetchSemanticsNodes().size)

        storeMode = 2
        composeRule.waitForIdle()
        composeRule.onNodeWithText("خرید دائمی از Google Play ($4.99)").assertIsDisplayed()
        composeRule.onNodeWithText("بررسی و بازیابی خرید گوگل‌پلی").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("بررسی و بازیابی خرید مایکت").fetchSemanticsNodes().size)
    }

    @Test
    fun playAndBazaarBillingManagersRemainStrictlySeparatedByStore() {
        val bazaarManager = BillingManager(
            context = app(),
            scope = testScope,
            onVerifiedEntitlement = {},
            getCurrentEntitlement = { ProEntitlement() },
            onEntitlementRevoked = {},
            activeStore = BillingStore.CAFE_BAZAAR,
        )
        assertEquals(BillingStore.CAFE_BAZAAR, bazaarManager.store)
        assertEquals(BillingStore.CAFE_BAZAAR, bazaarManager.uiState.value.store)
        assertEquals("karban_pro_lifetime", bazaarManager.uiState.value.productId)

        val playManager = BillingManager(
            context = app(),
            scope = testScope,
            onVerifiedEntitlement = {},
            getCurrentEntitlement = { ProEntitlement() },
            onEntitlementRevoked = {},
            activeStore = BillingStore.GOOGLE_PLAY,
        )
        assertEquals(BillingStore.GOOGLE_PLAY, playManager.store)
        assertEquals(BillingStore.GOOGLE_PLAY, playManager.uiState.value.store)
        assertFalse(playManager.uiState.value.productId == "karban_pro_lifetime")
    }

    @Test
    fun bazaarEntitlementPersistsAcrossAppRestartWithBazaarSource() = runBlocking {
        val repo = AttendanceRepository(app())
        repo.consumeFirstLaunchProPreviewIfEligible()

        val entitlement = ProEntitlementVerifier.createVerifiedEntitlement(
            productId = "karban_pro_lifetime",
            orderId = "BZ-PERSIST-99",
            purchaseToken = "bz-tok-persist-99",
            purchasedAtMillis = 1_750_200_000_000L,
            source = BazaarPurchaseEvaluator.SOURCE_CAFE_BAZAAR,
        )
        repo.saveProEntitlement(entitlement)

        val vm = com.example.ui.state.KarbanViewModel(app())
        val deadline = System.currentTimeMillis() + 5_000
        while (!vm.isInitialized.value && System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            kotlinx.coroutines.delay(15)
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        val status = vm.proAccessStatus.value
        assertTrue(status.hasPurchasedPro)
        assertTrue(status.isProAccessible)
        assertEquals(ProAccessSource.BAZAAR_BILLING_PURCHASE, status.accessSource)
        assertEquals("BZ-PERSIST-99", status.entitlement.orderId)
    }

    @Test
    fun buildMetadataMatchesReleaseVersionAndBazaarProductConfiguration() {
        assertEquals("com.aistudio.karban.hrxmpq", BuildConfig.APPLICATION_ID)
        assertEquals(9, BuildConfig.VERSION_CODE)
        assertEquals("1.5.0", BuildConfig.VERSION_NAME)
        assertEquals("karban_pro_lifetime", BuildConfig.KARBAN_BAZAAR_PRO_PRODUCT_ID)
        assertEquals("bazaar", BuildConfig.KARBAN_BILLING_STORE)
    }

    @Test
    fun pemFormattedRsaKeyNormalizesCleanlyAndConnectionFailureShowsErrorWithoutUnlocking() = runBlocking {
        val pemWrappedKey = "-----BEGIN PUBLIC KEY-----\n${publicKeyBase64.chunked(32).joinToString("\n")}\n-----END PUBLIC KEY-----"
        var capturedKey: String? = null
        val failingClient = object : BazaarSdkClient {
            override val isConnected: Boolean = false
            override fun connect(
                onConnected: () -> Unit,
                onConnectionFailed: (Throwable) -> Unit,
                onDisconnected: () -> Unit,
            ) {
                onConnectionFailed(BazaarNotFoundException())
            }
            override fun queryProductDetails(productId: String, onSuccess: (List<BazaarProductInfo>) -> Unit, onFailed: (Throwable) -> Unit) = Unit
            override fun queryPurchasedProducts(onSuccess: (List<BazaarPurchaseRecord>) -> Unit, onFailed: (Throwable) -> Unit) = Unit
            override fun launchPurchase(
                activity: Activity,
                productId: String,
                payload: String,
                onFlowBegan: () -> Unit,
                onFailedToBeginFlow: (Throwable) -> Unit,
                onPurchaseSucceed: (BazaarPurchaseRecord) -> Unit,
                onPurchaseCanceled: () -> Unit,
                onPurchaseFailed: (Throwable) -> Unit,
            ) = Unit
            override fun disconnect() = Unit
        }
        val repo = AttendanceRepository(app())
        val provider = BazaarBillingProvider(
            context = app(),
            scope = testScope,
            onVerifiedEntitlement = { repo.saveProEntitlement(it) },
            getCurrentEntitlement = { runBlocking { repo.getProEntitlement() } },
            onBazaarEntitlementRevoked = { repo.clearProEntitlement() },
            configuredProductId = BazaarPurchaseEvaluator.DEFAULT_PRO_PRODUCT_ID,
            rsaPublicKey = pemWrappedKey,
            sdkClientFactory = { key ->
                capturedKey = key
                failingClient
            },
        )
        assertTrue(provider.isConfigured)
        assertEquals(BazaarRsaSignatureVerifier.normalizePublicKey(pemWrappedKey), capturedKey)
        assertEquals(publicKeyBase64, capturedKey)

        val activity = Robolectric.buildActivity(Activity::class.java).create().get()
        provider.launchPurchase(activity)
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        assertFalse(provider.uiState.value.isConnected)
        assertFalse(provider.uiState.value.isBusy)
        assertFalse(ProEntitlementVerifier.isEntitlementValid(repo.getProEntitlement()))
        assertTrue(provider.uiState.value.errorMessage?.contains("کافه‌بازار") == true)
    }
}
