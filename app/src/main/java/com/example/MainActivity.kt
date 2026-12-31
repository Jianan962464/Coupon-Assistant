package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.TextButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BrandBlue
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppDatabase
import com.example.data.CouponRepository
import com.example.data.ReminderPreferences
import com.example.data.WebDavClient
import com.example.data.WebDavStore
import com.example.model.CouponDraft
import com.example.reminder.ReminderScheduler
import com.example.ui.screens.CouponDetailScreen
import com.example.ui.screens.CouponEditorScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.state.CouponViewModel
import com.example.ui.state.UiState
import com.example.ui.theme.VoucherWalletTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

enum class MainDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    WALLET(
        label = "卡券夹",
        selectedIcon = Icons.Rounded.ConfirmationNumber,
        unselectedIcon = Icons.Outlined.ConfirmationNumber,
        testTag = "nav_wallet"
    ),
    STATS(
        label = "统计",
        selectedIcon = Icons.Rounded.BarChart,
        unselectedIcon = Icons.Outlined.BarChart,
        testTag = "nav_stats"
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderScheduler.ensureNotificationChannel(this)
        setContent {
            VoucherWalletTheme {
                VoucherWalletApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VoucherWalletApp() {
    val scope = rememberCoroutineScope()

    val viewModel: CouponViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = AppDatabase.getInstance(app)
                CouponViewModel(
                    repository = CouponRepository(db.couponDao()),
                    reminderPreferences = ReminderPreferences(app),
                    appContext = app.applicationContext
                )
            }
        }
    )

    val couponsState by viewModel.couponsState.collectAsStateWithLifecycle()
    val filteredCoupons by viewModel.filteredCoupons.collectAsStateWithLifecycle()
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val reminderSettings by viewModel.reminderSettings.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    var currentDestination by remember { mutableStateOf(MainDestination.WALLET) }
    var selectedCouponId by remember { mutableStateOf<String?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var openWebDav by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var editorDraft by remember { mutableStateOf<CouponDraft?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    // Stable lambda identity so screens/cards can skip recomposition
    // when unrelated state changes.
    val toggleWithUndo: (com.example.model.Coupon) -> Unit = remember(viewModel, scope, snackbarHostState) { { coupon ->
        val wasActive = coupon.parsedStatus == com.example.model.CouponStatus.ACTIVE
        viewModel.toggleCouponStatus(coupon)
        scope.launch {
            val result = snackbarHostState.showBriefSnackbar(
                message = if (wasActive) "已标记使用" else "已恢复为可用",
                actionLabel = "撤销"
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.toggleCouponStatus(coupon.copy(
                    status = if (wasActive) com.example.model.CouponStatus.USED.name
                    else com.example.model.CouponStatus.ACTIVE.name
                ))
            }
        }
    } }


    // WebDAV auto backup (v3.2.9): upload a few seconds after data
    // changes settle; first load is not a change.
    val appContext = androidx.compose.ui.platform.LocalContext.current
    var autoBackupPrimed by remember { mutableStateOf(false) }
    LaunchedEffect(couponsState) {
        if (!autoBackupPrimed) { autoBackupPrimed = true; return@LaunchedEffect }
        val (config, password) = WebDavStore.load(appContext)
        if (!config.autoBackup || config.account.isBlank() || password.isBlank()) return@LaunchedEffect
        delay(3000)
        try {
            WebDavClient.upload(config.server, config.account, password, viewModel.exportCouponsJson())
            WebDavStore.markBackedUp(appContext, System.currentTimeMillis())
        } catch (_: Exception) { /* silent; manual backup reports errors */ }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { msg ->
            snackbarHostState.showBriefSnackbar(msg)
        }
    }

    // Active editor screen overlay
    val activeDraft = editorDraft
    if (activeDraft != null) {
        CouponEditorScreen(
            initialDraft = activeDraft,
            isSaving = isSaving,
            onSave = { updated ->
                viewModel.saveCoupon(updated) { ok ->
                    if (ok) editorDraft = null
                }
            },
            onDismiss = { editorDraft = null }
        )
        return
    }

    // Settings overlay (v3.2.5): reminder settings + data/about,
    // reached from the gear; the old reminders tab is gone.
    if (showSettings) {
        BackHandler { showSettings = false }
        SettingsScreen(
            settings = reminderSettings,
            totalCount = summary.totalCount,
            onUpdateSettings = viewModel::updateReminderSettings,
            onSendTestNotification = { viewModel.sendTestNotification() },
            onExportJson = viewModel::exportCouponsJson,
            onParseImport = viewModel::parseImportJson,
            onImportCoupons = viewModel::importCoupons,
            onShowMessage = { msg ->
                scope.launch { snackbarHostState.showBriefSnackbar(msg) }
            },
            openWebDavInitially = openWebDav,
            onBack = { showSettings = false; openWebDav = false }
        )
        return
    }

    // Active detail screen overlay
    val detailId = selectedCouponId
    if (detailId != null) {
        val currentCoupon = (couponsState as? UiState.Success)?.data
            ?.firstOrNull { it.id == detailId }
        if (currentCoupon != null) {
            CouponDetailScreen(
                coupon = currentCoupon,
                onBack = { selectedCouponId = null },
                onEdit = {
                    editorDraft = CouponDraft(
                        existingId = currentCoupon.id,
                        merchant = currentCoupon.merchant,
                        title = currentCoupon.title,
                        valueText = currentCoupon.valueText,
                        estimatedValueText = if (currentCoupon.estimatedValue > 0.0) {
                            currentCoupon.estimatedValue.toString().removeSuffix(".0")
                        } else {
                            ""
                        },
                        minSpendText = currentCoupon.minSpendText,
                        voucherType = currentCoupon.parsedType,
                        source = currentCoupon.source,
                        code = currentCoupon.code,
                        notes = currentCoupon.notes,
                        status = currentCoupon.parsedStatus,
                        expiryEpochDay = currentCoupon.expiryEpochDay,
                        reminderEnabled = currentCoupon.reminderEnabled,
                        reminderLeadDays = currentCoupon.reminderLeadDays.toInt()
                    )
                },
                onToggleStatus = { toggleWithUndo(currentCoupon) },
                onUpdateReminder = { enabled, leadDays ->
                    viewModel.updateCouponReminder(currentCoupon, enabled, leadDays)
                },
                onDelete = {
                    viewModel.deleteCoupon(currentCoupon) {
                        selectedCouponId = null
                    }
                },
                onShowMessage = { msg ->
                    scope.launch { snackbarHostState.showBriefSnackbar(msg) }
                }
            )
            return
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("清空全部卡券？") },
            text = { Text("将删除全部 ${summary.totalCount} 张卡券，删除后不可恢复。") },
            confirmButton = {
                TextButton(onClick = { showClearConfirm = false; viewModel.clearAllCoupons() }) {
                    Text("清空", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("取消") }
            }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        // Add button: fixed circular "+" at bottom right.
        val openAddCoupon: () -> Unit = remember(reminderSettings.defaultLeadDays) {
            {
                editorDraft = CouponDraft(
                    reminderLeadDays = reminderSettings.defaultLeadDays
                )
            }
        }

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    // v3.2.7: extra 12dp breathing room below status bar.
                    modifier = Modifier.padding(top = 12.dp),
                    // 44dp instead of the default 64dp: the title is
                    // the only element, and the extra 20dp was dead
                    // space pushing the summary/filters down.
                    expandedHeight = 44.dp,
                    title = {
                        Text(
                            text = when (currentDestination) {
                                MainDestination.WALLET -> stringResource(R.string.app_name)
                                MainDestination.STATS -> "统计"
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            // TopAppBar title inset is 16dp; page content
                            // uses 20dp. +4dp aligns the title's left edge
                            // with summary/search/tracks/cards below.
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    },
                    actions = {
                        // Settings gear in its own white capsule
                        // (single-icon pill, Muse top-bar style):
                        // whisper shadow, no border.
                        var menuOpen by remember { mutableStateOf(false) }
                        Box(modifier = Modifier.padding(end = 12.dp)) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface,
                                shadowElevation = 0.dp
                            ) {
                                IconButton(
                                    onClick = { menuOpen = true },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("more_menu")
                                ) {
                                    Icon(
                                        Icons.Rounded.MoreVert,
                                        contentDescription = "更多",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(text = { Text("设置") }, onClick = { menuOpen = false; openWebDav = false; showSettings = true })
                                DropdownMenuItem(text = { Text("云备份") }, onClick = { menuOpen = false; openWebDav = true; showSettings = true })
                                DropdownMenuItem(
                                    text = { Text("清空全部卡券", color = MaterialTheme.colorScheme.error) },
                                    onClick = { menuOpen = false; showClearConfirm = true }
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    // Floating capsule tab bar, strictly Xiaomi
                    // file-manager style (v3.3.6): the capsule and
                    // the circular add button form ONE group,
                    // centred together with a small gap between
                    // them; the add button does not pin to the
                    // right edge. Selected tab light grey, add
                    // button white circle black plus, same height
                    // as the capsule, no blue block.
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 12.dp)
                            // Fixed height so the capsule sits at
                            // the same height on the stats tab,
                            // where there is no add button.
                            .height(68.dp)
                    ) {
                        // On narrow screens the centred capsule
                        // would reach the add button; tighten the
                        // item padding there so they never overlap.
                        // maxWidth here is inside the 20dp side
                        // padding, so 340dp means a 380dp screen.
                        val itemHorizontalPadding =
                            if (maxWidth < 340.dp) 18.dp else 22.dp
                        Row(
                            modifier = Modifier.align(Alignment.Center),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                MainDestination.entries.forEach { dest ->
                                    val selected = currentDestination == dest
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (selected) {
                                            // Light grey selected pill,
                                            // not a blue block.
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        } else {
                                            Color.Transparent
                                        },
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable { currentDestination = dest }
                                            .testTag(dest.testTag)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(
                                                horizontal = itemHorizontalPadding,
                                                vertical = 6.dp
                                            ),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (selected) {
                                                    dest.selectedIcon
                                                } else {
                                                    dest.unselectedIcon
                                                },
                                                contentDescription = dest.label,
                                                tint = if (selected) {
                                                    MaterialTheme.colorScheme.onSurface
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Text(
                                                text = dest.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) {
                                                    androidx.compose.ui.text.font.FontWeight.Bold
                                                } else null,
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.onSurface
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (currentDestination == MainDestination.WALLET) {
                            FloatingActionButton(
                                onClick = openAddCoupon,
                                shape = CircleShape,
                                containerColor = BrandBlue,
                                contentColor = Color.White,
                                elevation = FloatingActionButtonDefaults.elevation(
                                    defaultElevation = 0.dp,
                                    pressedElevation = 0.dp
                                ),
                                modifier = Modifier
                                    // 60dp = capsule height (icon
                                    // over label, Xiaomi style),
                                    // so both sit level.
                                    .size(60.dp)
                                    .testTag("add_coupon_fab")
                            ) {
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = "添加卡券"
                                )
                            }
                        }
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
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        header = {
                            FloatingActionButton(
                                onClick = openAddCoupon,
                                containerColor = BrandBlue,
                                contentColor = Color.White,
                                modifier = Modifier.padding(top = 8.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "添加卡券")
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        },
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        MainDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                icon = {
                                    Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                },
                                label = { Text(dest.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    // Theme-filled capsule, white icon
                                    // (v3.2.4); label sits outside the
                                    // capsule on the white bar, so it
                                    // takes the theme colour, not white.
                                    selectedIconColor = MaterialTheme.colorScheme.onSecondary,
                                    selectedTextColor = MaterialTheme.colorScheme.secondary,
                                    indicatorColor = MaterialTheme.colorScheme.secondary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                // Keep-alive tabs: both destinations stay composed
                // (scroll position and local state survive switching),
                // cross-fading 200ms via graphicsLayer alpha only.
                // Previously when() destroyed and rebuilt the whole
                // screen on every tab tap.
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier.widthIn(max = 720.dp)
                    MainDestination.entries.forEach { dest ->
                        val selected = currentDestination == dest
                        val paneAlpha by animateFloatAsState(
                            targetValue = if (selected) 1f else 0f,
                            animationSpec = tween(durationMillis = 200),
                            label = "tabPaneAlpha"
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(if (selected) 1f else 0f)
                                .graphicsLayer { alpha = paneAlpha }
                                .then(
                                    if (!selected) Modifier.pointerInput(Unit) {
                                        // Hidden panes must not receive
                                        // touches that fall through empty
                                        // areas of the visible pane. Consume
                                        // in the Initial pass, on the hidden
                                        // pane only. (This used to sit on the
                                        // SELECTED pane consuming every
                                        // change, which ate its own scroll
                                        // gestures: the list could be dragged
                                        // down but not back up.)
                                        awaitPointerEventScope {
                                            while (true) {
                                                awaitPointerEvent(
                                                    androidx.compose.ui.input.pointer.PointerEventPass.Initial
                                                ).changes.forEach { it.consume() }
                                            }
                                        }
                                    } else Modifier
                                ),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            when (dest) {
                                MainDestination.WALLET -> WalletScreen(
                                    couponsState = couponsState,
                                    filteredCoupons = filteredCoupons,
                                    summary = summary,
                                    filterState = filterState,
                                    onSearchChange = viewModel::onSearchQueryChange,
                                    onTabSelected = viewModel::onTabSelected,
                                    onSortSelected = viewModel::onSortSelected,
                                    onCouponClick = { selectedCouponId = it.id },
                                    onToggleUsed = toggleWithUndo,
                                    onAddClick = openAddCoupon,
                                    modifier = contentModifier
                                )
                                MainDestination.STATS -> StatsScreen(
                                    summary = summary,
                                    modifier = contentModifier
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * All in-app snackbars auto-dismiss after ~2s (Material's Short is 4s,
 * which the user found too long, including the undo one).
 */
private suspend fun SnackbarHostState.showBriefSnackbar(
    message: String,
    actionLabel: String? = null
): SnackbarResult? {
    val result = withTimeoutOrNull(1_000L) {
        showSnackbar(
            message = message,
            actionLabel = actionLabel,
            duration = androidx.compose.material3.SnackbarDuration.Indefinite
        )
    }
    if (result == null && currentSnackbarData?.visuals?.message == message) {
        currentSnackbarData?.dismiss()
    }
    return result
}
