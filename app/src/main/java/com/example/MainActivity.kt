package com.example

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AuraLinkViewModel
import com.example.ui.MScreenTab
import com.example.ui.components.CrystalAuroraBackdrop
import com.example.ui.components.DynamicTopGlassPill
import com.example.ui.components.FloatingGlassBottomBar
import com.example.ui.screens.MyPulseScreen
import com.example.ui.screens.NearbyScreen
import com.example.ui.theme.MAppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle =
                SystemBarStyle.light(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.TRANSPARENT,
                ),
            navigationBarStyle =
                SystemBarStyle.light(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.TRANSPARENT,
                ),
        )
        setContent {
            val viewModel: AuraLinkViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState.isLightTheme) {
                if (uiState.isLightTheme) {
                    enableEdgeToEdge(
                        statusBarStyle =
                            SystemBarStyle.light(
                                android.graphics.Color.TRANSPARENT,
                                android.graphics.Color.TRANSPARENT,
                            ),
                        navigationBarStyle =
                            SystemBarStyle.light(
                                android.graphics.Color.TRANSPARENT,
                                android.graphics.Color.TRANSPARENT,
                            ),
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                    )
                }
            }

            MAppTheme(isLightTheme = uiState.isLightTheme) {
                MAppRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun MAppRoot(viewModel: AuraLinkViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val requiredPermissions = rememberRequiredAutonomousPermissions()

    val permissionLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestMultiplePermissions()
        ) {
            viewModel.refreshAndStartAutonomousSync()
        }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshAndStartAutonomousSync()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        if (!uiState.hasBlePermissions || !uiState.hasWifiDirectPermission) {
            permissionLauncher.launch(requiredPermissions)
        } else {
            viewModel.refreshAndStartAutonomousSync()
        }
    }

    BackHandler(enabled = uiState.activeTab != MScreenTab.NEARBY) {
        viewModel.selectTab(MScreenTab.NEARBY)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CrystalAuroraBackdrop(isLightTheme = uiState.isLightTheme)

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                DynamicTopGlassPill(
                    isBroadcasting = uiState.isAdvertising,
                    isSearching = uiState.isSearching,
                    bleName = uiState.currentBleName,
                    isLightTheme = uiState.isLightTheme,
                    onToggleTheme = { viewModel.setLightTheme(!uiState.isLightTheme) },
                )
            },
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize().fillMaxWidth()) {
                    Box(
                        modifier =
                            Modifier.fillMaxSize()
                                .padding(top = innerPadding.calculateTopPadding())
                    ) {
                        AnimatedContent(
                            targetState = uiState.activeTab,
                            transitionSpec = {
                                val direction = if (targetState == MScreenTab.MY_PULSE) 1 else -1
                                (fadeIn(tween(220)) +
                                    slideInHorizontally(tween(240)) { it / 6 * direction }) togetherWith
                                    (fadeOut(tween(180)) +
                                        slideOutHorizontally(tween(220)) { -it / 6 * direction })
                            },
                            label = "two_screen_switch",
                        ) { tab ->
                            when (tab) {
                                MScreenTab.NEARBY ->
                                    NearbyScreen(
                                        uiState = uiState,
                                        onRequestPermissions = {
                                            permissionLauncher.launch(requiredPermissions)
                                        },
                                        onOpenBluetoothSettings = {
                                            val enableIntent =
                                                Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            try {
                                                context.startActivity(enableIntent)
                                            } catch (_: Exception) {
                                            }
                                        },
                                        onSelectDevice = { viewModel.selectNearbyDevice(it) },
                                        onSendGreeting = { viewModel.sendGreetingPulse() },
                                    )

                                MScreenTab.MY_PULSE ->
                                    MyPulseScreen(
                                        uiState = uiState,
                                        onNameChange = { viewModel.updateDeviceName(it) },
                                        onToggleAutoShare = { viewModel.setAutoShareEnabled(it) },
                                        onToggleRenameBluetooth = {
                                            viewModel.setRenameBluetoothAdapter(it)
                                        },
                                        onToggleAutoWifiDirect = {
                                            viewModel.setAutoWifiDirectEnabled(it)
                                        },
                                        onToggleLightTheme = { viewModel.setLightTheme(it) },
                                        onToggleOnlyActive = { viewModel.setShowOnlyActiveDetails(it) },
                                        onToggleWiggles = { viewModel.setWigglesEnabled(it) },
                                        onSelectMood = { viewModel.selectMood(it) },
                                        onSendGreeting = { viewModel.sendGreetingPulse() },
                                        onOpenAccessibilitySettings = {
                                            viewModel.openAccessibilitySettings()
                                        },
                                        onOpenUsageAccess = { viewModel.openUsageAccessSettings() },
                                    )
                            }
                        }
                    }
                }

                FloatingGlassBottomBar(
                    activeTab = uiState.activeTab,
                    nearbyCount = uiState.nearbyDevices.size,
                    onSelectTab = { viewModel.selectTab(it) },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
}

private fun rememberRequiredAutonomousPermissions(): Array<String> {
    val perms = mutableListOf<String>()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        perms += Manifest.permission.BLUETOOTH_SCAN
        perms += Manifest.permission.BLUETOOTH_ADVERTISE
        perms += Manifest.permission.BLUETOOTH_CONNECT
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        perms += Manifest.permission.NEARBY_WIFI_DEVICES
        perms += Manifest.permission.POST_NOTIFICATIONS
    } else {
        perms += Manifest.permission.ACCESS_FINE_LOCATION
    }
    return perms.toTypedArray()
}
