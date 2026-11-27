package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.MediaKind
import com.example.ui.ReportKitViewModel
import com.example.ui.components.OfflineSandboxWarningModal
import com.example.ui.components.ReportKitSplashScreen
import com.example.ui.components.SandboxFullDialog
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.ReportScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ReportKitTheme
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.serialization.Serializable

@Serializable
data object VaultRoute

@Serializable
data object EditorRoute

@Serializable
data object ReportRoute

@Serializable
data object SettingsRoute

private data class NavTabItem<T : Any>(
    val route: T,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NAV_TABS = listOf(
    NavTabItem(VaultRoute, "Vault", Icons.Rounded.Folder, Icons.Outlined.Folder, "nav_vault"),
    NavTabItem(EditorRoute, "Editor", Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_editor"),
    NavTabItem(ReportRoute, "Report", Icons.Rounded.Description, Icons.Outlined.Description, "nav_report"),
    NavTabItem(SettingsRoute, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.BLACK),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.BLACK)
        )
        setContent {
            ReportKitTheme {
                ReportKitApp()
            }
        }
    }
}

@Composable
fun ReportKitApp(viewModel: ReportKitViewModel = viewModel()) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val editorState by viewModel.editorState.collectAsStateWithLifecycle()
    val reportDraft by viewModel.reportDraft.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // Purge expired items on app resume
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onAppResumed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Surface snackbar messages
    LaunchedEffect(uiState.statusMessage) {
        uiState.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    // Zero-permission Android System Photo Picker launchers
    val videoPickerLauncher = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        uri?.let { viewModel.importMediaFromPicker(it, MediaKind.VIDEO) }
    }
    val screenshotPickerLauncher = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        uri?.let { viewModel.importMediaFromPicker(it, MediaKind.IMAGE) }
    }
    val watermarkPickerLauncher = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        uri?.let { viewModel.updateWatermarkImage(it) }
    }

    val navigateToTab: (Any) -> Unit = { destination ->
        navController.navigate(destination) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = AmoledBlack,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    ReportKitTopBar(
                        hasWarning = uiState.isNearStorageLimit || uiState.expiringSoonCount > 0,
                        onWarningClick = { viewModel.openWarningModal(firstLaunch = false) }
                    )
                },
                bottomBar = {
                    if (!isWideScreen) {
                        NavigationBar(
                            containerColor = SurfaceCard,
                            contentColor = TextPrimary,
                            tonalElevation = 0.dp
                        ) {
                            NAV_TABS.forEach { tab ->
                                val selected = navBackStackEntry?.destination?.hasRoute(tab.route::class) == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = CyanAccent,
                                        selectedTextColor = CyanAccent,
                                        indicatorColor = CyanContainer,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isWideScreen) {
                        NavigationRail(
                            containerColor = SurfaceCard,
                            contentColor = TextPrimary,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            NAV_TABS.forEach { tab ->
                                val selected = navBackStackEntry?.destination?.hasRoute(tab.route::class) == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = CyanAccent,
                                        selectedTextColor = CyanAccent,
                                        indicatorColor = CyanContainer,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = VaultRoute,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        composable<VaultRoute> {
                            VaultScreen(
                                uiState = uiState,
                                isWideLayout = isWideScreen,
                                onPickVideo = {
                                    videoPickerLauncher.launch(
                                        PickVisualMediaRequest(PickVisualMedia.VideoOnly)
                                    )
                                },
                                onPickScreenshot = {
                                    screenshotPickerLauncher.launch(
                                        PickVisualMediaRequest(PickVisualMedia.ImageOnly)
                                    )
                                },
                                onCreateDemoClip = { kind -> viewModel.importDemoMedia(kind) },
                                onPurgeOldest = { viewModel.purgeOldestItem() },
                                onOpenInEditor = { item ->
                                    viewModel.selectMediaForEditor(item)
                                    navigateToTab(EditorRoute)
                                },
                                onAttachToReport = { item ->
                                    viewModel.attachSingleMediaToReport(item.id)
                                    navigateToTab(ReportRoute)
                                },
                                onShareItem = { item -> viewModel.shareSingleMediaItem(context, item) },
                                onDeleteItem = { item -> viewModel.deleteMediaItem(item.id) }
                            )
                        }

                        composable<EditorRoute> {
                            EditorScreen(
                                uiState = uiState,
                                editorState = editorState,
                                onSelectItem = { item -> viewModel.selectMediaForEditor(item) },
                                onPickVideo = {
                                    videoPickerLauncher.launch(
                                        PickVisualMediaRequest(PickVisualMedia.VideoOnly)
                                    )
                                },
                                onPickScreenshot = {
                                    screenshotPickerLauncher.launch(
                                        PickVisualMediaRequest(PickVisualMedia.ImageOnly)
                                    )
                                },
                                onTrimChange = { s, e -> viewModel.updateTrimRange(s, e) },
                                onSpeedSelect = { spd -> viewModel.updatePlaybackSpeed(spd) },
                                onToggleMute = { muted -> viewModel.toggleMute(muted) },
                                onCropSelect = { crop -> viewModel.updateCropMode(crop) },
                                onWatermarkToggle = { enabled -> viewModel.updateWatermarkEnabled(enabled) },
                                onPickWatermarkImage = {
                                    watermarkPickerLauncher.launch(
                                        PickVisualMediaRequest(PickVisualMedia.ImageOnly)
                                    )
                                },
                                onClearWatermarkImage = { viewModel.updateWatermarkImage(null) },
                                onWatermarkTextChange = { text -> viewModel.updateWatermarkText(text) },
                                onWatermarkCornerSelect = { corner -> viewModel.updateWatermarkCorner(corner) },
                                onWatermarkSizeChange = { scale -> viewModel.updateWatermarkSize(scale) },
                                onWatermarkOpacityChange = { alpha -> viewModel.updateWatermarkOpacity(alpha) },
                                onPresetSelect = { preset -> viewModel.updateCompressionPreset(preset) },
                                onResolutionSelect = { res -> viewModel.updateResolution(res) },
                                onQualityTierSelect = { tier -> viewModel.updateQualityTier(tier) },
                                onCustomMbChange = { mb -> viewModel.updateCustomTargetMb(mb) },
                                onImageQualityChange = { q -> viewModel.updateImageQuality(q) },
                                onTimerHoursSelect = { h -> viewModel.updateEditorTimerHours(h) },
                                onSaveEditedProof = { viewModel.saveEditedProof() },
                                onSaveAndSendToReport = {
                                    viewModel.saveEditedProof { savedItem ->
                                        viewModel.attachSingleMediaToReport(savedItem.id)
                                        navigateToTab(ReportRoute)
                                    }
                                }
                            )
                        }

                        composable<ReportRoute> {
                            val attached = uiState.mediaItems.filter { it.id in reportDraft.attachedMediaIds }
                            val previewText = viewModel.buildFormattedReportText(attached)
                            ReportScreen(
                                uiState = uiState,
                                draft = reportDraft,
                                previewText = previewText,
                                onReporterChange = { viewModel.updateReporterName(it) },
                                onOffenderChange = { viewModel.updateOffenderName(it) },
                                onMatchInfoChange = { viewModel.updateMatchInfo(it) },
                                onToggleReason = { viewModel.toggleReportReason(it) },
                                onCustomReasonChange = { viewModel.updateCustomReason(it) },
                                onNotesChange = { viewModel.updateReportNotes(it) },
                                onToggleAttachMedia = { viewModel.toggleMediaAttachment(it) },
                                onShareBundle = { viewModel.shareBundle(context) },
                                onCopyConfirmed = { /* handled with snackbar if needed */ }
                            )
                        }

                        composable<SettingsRoute> {
                            SettingsScreen(
                                uiState = uiState,
                                onToggleSplashAnimation = { viewModel.setSplashAnimationEnabled(it) },
                                onSelectStaticSplashStyle = { viewModel.setStaticSplashStyle(it) },
                                onPreviewSplash = { viewModel.replaySplash() },
                                onDefaultReporterChange = { viewModel.setDefaultReporterId(it) },
                                onDefaultTimerHoursChange = { viewModel.setDefaultTimerHours(it) },
                                onToggleDeleteSourceAfterExport = { viewModel.setDeleteSourceAfterExport(it) },
                                onReopenWarning = { viewModel.openWarningModal(firstLaunch = false) },
                                onWipeAllMedia = { viewModel.wipeAllSandboxMedia() }
                            )
                        }
                    }
                }
            }
        }

        // First-launch / Manual Offline Warning Modal
        if (!uiState.showSplash && uiState.showWarningModal) {
            OfflineSandboxWarningModal(
                timerHours = uiState.settings.defaultTimerHours,
                isFirstLaunch = uiState.isFirstLaunchWarning,
                onDismiss = { viewModel.dismissWarningModal() }
            )
        }

        // Strict 1.00 GB Sandbox Full Dialog
        uiState.sandboxFullAlert?.let { alert ->
            SandboxFullDialog(
                usedBytes = alert.usedBytes,
                incomingBytes = alert.incomingBytes,
                onPurgeOldest = { viewModel.purgeOldestItem() },
                onDismiss = { viewModel.dismissSandboxFullAlert() }
            )
        }

        // Splash Screen Overlay (Animated or Static Monkey Logo / Made by Monkey)
        if (uiState.showSplash) {
            ReportKitSplashScreen(
                animationEnabled = uiState.settings.splashAnimationEnabled,
                staticStyle = uiState.settings.staticSplashStyle,
                onSplashFinished = { viewModel.onSplashFinished() }
            )
        }
    }
}

@Composable
private fun ReportKitTopBar(
    hasWarning: Boolean,
    onWarningClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(AmoledBlack)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.monkey_logo),
                    contentDescription = "Monkey Group Logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(34.dp)
                )
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "ReportKit",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = SurfaceElevated,
                            border = BorderStroke(1.dp, BorderSubtle)
                        ) {
                            Text(
                                text = "OFFLINE",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanAccent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "by Monkey Group",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            IconButton(
                onClick = onWarningClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("top_warning_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = "Offline & Auto-Delete Notice",
                    tint = if (hasWarning) AmberWarn else TextSecondary
                )
            }
        }
        HorizontalDivider(color = BorderSubtle, thickness = 0.8.dp)
    }
}
