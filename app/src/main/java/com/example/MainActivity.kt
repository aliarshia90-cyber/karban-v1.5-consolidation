package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.KarbanAudioManager
import com.example.billing.ProEntitlement
import com.example.billing.StoreBillingGateway
import com.example.billing.StoreBillingGatewayFactory
import com.example.billing.StoreChannel
import com.example.data.local.KarbanDatabase
import com.example.data.preferences.SettingsRepository
import com.example.data.repository.AttendanceRepository
import com.example.ui.KarbanApp
import com.example.ui.KarbanViewModel
import com.example.ui.theme.KarbanTheme

class MainActivity : ComponentActivity() {

    private lateinit var audioManager: KarbanAudioManager
    private lateinit var billingGateway: StoreBillingGateway

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        audioManager = KarbanAudioManager(applicationContext)
        val database = KarbanDatabase.getInstance(applicationContext)
        val settingsRepository = SettingsRepository(applicationContext)
        val repository = AttendanceRepository(
            dao = database.attendanceDao(),
            settingsRepository = settingsRepository
        )

        val currentStore = StoreChannel.fromId(BuildConfig.STORE_CHANNEL)
        billingGateway = StoreBillingGatewayFactory.create(
            context = applicationContext,
            initialEntitlement = ProEntitlement(storeChannel = currentStore)
        )

        setContent {
            val vm: KarbanViewModel = viewModel(
                factory = KarbanViewModel.Factory(repository)
            )
            val settings by vm.settings.collectAsStateWithLifecycle()
            val settingsLoaded by vm.settingsLoaded.collectAsStateWithLifecycle()

            LaunchedEffect(settingsLoaded) {
                if (settingsLoaded) {
                    billingGateway.initialize { verified ->
                        vm.saveVerifiedProEntitlement(verified)
                    }
                }
            }

            KarbanTheme(
                themeMode = settings.themeMode,
                visualTheme = settings.visualTheme,
                fontOption = settings.fontOption
            ) {
                KarbanApp(
                    viewModel = vm,
                    audioManager = audioManager,
                    billingGateway = billingGateway,
                    hostActivity = this
                )
            }
        }
    }

    override fun onDestroy() {
        if (::billingGateway.isInitialized) {
            billingGateway.dispose()
        }
        if (::audioManager.isInitialized) {
            audioManager.release()
        }
        super.onDestroy()
    }
}
