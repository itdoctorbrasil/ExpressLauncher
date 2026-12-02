package com.example

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.SafeTextToolbarProvider
import com.example.ui.launcher.ActivationLockModal
import com.example.ui.launcher.AllAppsGridModal
import com.example.ui.launcher.ApkInstallDialog
import com.example.ui.launcher.FavoritesModal
import com.example.ui.launcher.LauncherScreen
import com.example.ui.launcher.NotificationsModal
import com.example.ui.launcher.ThemePickerModal
import com.example.ui.panel.SaasLoginScreen
import com.example.ui.panel.SaasPanelScreen
import com.example.ui.theme.ExpressLauncherTheme
import com.example.viewmodel.AppMode
import com.example.viewmodel.ExpressViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        enableEdgeToEdge()
        setContent {
            ExpressLauncherTheme {
                SafeTextToolbarProvider {
                    ExpressLauncherApp()
                }
            }
        }
    }
}

@Composable
fun ExpressLauncherApp(
    viewModel: ExpressViewModel = viewModel()
) {
    val appMode by viewModel.appMode.collectAsStateWithLifecycle()
    val launcherState by viewModel.launcherState.collectAsStateWithLifecycle()
    val panelState by viewModel.saasPanelState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val loginError by viewModel.loginError.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val textToolbar = LocalTextToolbar.current

    LaunchedEffect(appMode) {
        textToolbar.hide()
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    Scaffold(
        containerColor = Color.Black,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            )
        }
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            when (appMode) {
                AppMode.LAUNCHER -> {
                    LauncherScreen(
                        state = launcherState,
                        onThemeClicked = viewModel::onThemeIconClicked,
                        onWifiClicked = viewModel::onWifiIconClicked,
                        onNotificationsClicked = viewModel::onNotificationsIconClicked,
                        onFavoritesClicked = viewModel::onFavoritesArrowClicked,
                        onSlotClicked = viewModel::onAppSlotClicked,
                        onCustomizeFreeSlotClicked = viewModel::onCustomizeFreeSlotClicked
                    )

                    // Modals on top of Launcher
                    if (launcherState.showActivationModal) {
                        ActivationLockModal(
                            state = launcherState,
                            onConfigureWifi = viewModel::onWifiIconClicked,
                            onCheckNow = viewModel::triggerActivationCheckNow,
                            onCopyId = viewModel::copyActivationId,
                            onDismiss = viewModel::dismissActivationModal
                        )
                    }

                    if (launcherState.showThemeModal) {
                        ThemePickerModal(
                            state = launcherState,
                            onSelectTheme = viewModel::selectLauncherTheme,
                            onDismiss = viewModel::dismissThemeModal
                        )
                    }

                    if (launcherState.showNotificationsModal) {
                        NotificationsModal(
                            notifications = launcherState.notifications,
                            onMarkRead = viewModel::markNotificationRead,
                            onMarkAllRead = viewModel::markAllNotificationsRead,
                            onDismiss = viewModel::dismissNotificationsModal
                        )
                    }

                    if (launcherState.showFavoritesModal) {
                        FavoritesModal(
                            favorites = launcherState.favorites,
                            installedApps = launcherState.installedApps,
                            onLaunchApp = { name, pkg -> viewModel.launchAppPackage(name, pkg) },
                            onToggleFavorite = viewModel::toggleFavoriteApp,
                            onRemoveFavorite = viewModel::removeFavoriteByPackage,
                            onDismiss = viewModel::dismissFavoritesModal
                        )
                    }

                    if (launcherState.showAllAppsModal) {
                        AllAppsGridModal(
                            installedApps = launcherState.installedApps,
                            editingUserSlotIndex = launcherState.editingUserSlotIndex,
                            onAppSelected = { app ->
                                val editSlot = launcherState.editingUserSlotIndex
                                if (editSlot != null) {
                                    viewModel.assignAppToFreeSlot(editSlot, app)
                                } else {
                                    viewModel.dismissAllAppsModal()
                                    viewModel.launchAppPackage(app.appName, app.packageName)
                                }
                            },
                            onDismiss = viewModel::dismissAllAppsModal
                        )
                    }

                    launcherState.apkInstallPrompt?.let { prompt ->
                        ApkInstallDialog(
                            prompt = prompt,
                            onDownloadAndInstall = viewModel::confirmDownloadAndInstallApk,
                            onOpenInBrowser = {
                                viewModel.openDownloadInBrowser(prompt.apkSource)
                                viewModel.dismissApkInstallPrompt()
                            },
                            onDismiss = viewModel::dismissApkInstallPrompt
                        )
                    }
                }

                AppMode.SAAS_LOGIN -> {
                    SaasLoginScreen(
                        errorMessage = loginError,
                        onLogin = viewModel::loginReseller,
                        onRegister = viewModel::registerReseller,
                        onBackToLauncher = viewModel::returnToLauncher
                    )
                }

                AppMode.SAAS_PANEL -> {
                    SaasPanelScreen(
                        panelState = panelState,
                        hardwareInfo = viewModel.hardwareInfo,
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}
