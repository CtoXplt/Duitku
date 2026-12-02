package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.TransactionEntity
import com.example.ui.components.NeoBrutalCircleButton
import com.example.ui.theme.DuitkuTheme
import com.example.ui.theme.InkBlack
import com.example.ui.viewmodel.DuitkuTab
import com.example.ui.viewmodel.DuitkuViewModel
import com.example.ui.viewmodel.SnackbarMessage
import com.example.ui.viewmodel.TxFilterMode
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DuitkuApp(
    viewModel: DuitkuViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = DuitkuTheme.colors

    val isInitializing by viewModel.isInitializing.collectAsStateWithLifecycle()
    val isUnlocked by viewModel.isUnlocked.collectAsStateWithLifecycle()
    val pinError by viewModel.pinError.collectAsStateWithLifecycle()
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val categoryMap by viewModel.categoryMap.collectAsStateWithLifecycle()
    val berandaState by viewModel.berandaUiState.collectAsStateWithLifecycle()
    val transaksiState by viewModel.transaksiUiState.collectAsStateWithLifecycle()
    val statistikState by viewModel.statistikUiState.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(DuitkuTab.BERANDA) }
    var previousTab by rememberSaveable { mutableStateOf(DuitkuTab.BERANDA) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var openBudgetOnSettings by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    var pendingCsvContent by remember { mutableStateOf<String?>(null) }
    var pendingJsonContent by remember { mutableStateOf<String?>(null) }

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val content = pendingCsvContent
        pendingCsvContent = null
        if (uri != null && content != null) {
            scope.launch {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(content.toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess {
                    viewModel.showMessage("Laporan CSV berhasil disimpan")
                }.onFailure {
                    viewModel.showMessage("Gagal menyimpan file CSV")
                }
            }
        }
    }

    val createJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val content = pendingJsonContent
        pendingJsonContent = null
        if (uri != null && content != null) {
            scope.launch {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(content.toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess {
                    viewModel.showMessage("Backup JSON berhasil disimpan")
                }.onFailure {
                    viewModel.showMessage("Gagal menyimpan backup JSON")
                }
            }
        }
    }

    val openJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.onSuccess { raw ->
                    if (raw != null) {
                        viewModel.importBackupJson(raw)
                    } else {
                        viewModel.showMessage("File kosong atau tidak dapat dibaca")
                    }
                }.onFailure {
                    viewModel.showMessage("Gagal membaca file backup")
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { event ->
            when (event) {
                is SnackbarMessage.Info -> {
                    snackbarHostState.showSnackbar(event.text, duration = SnackbarDuration.Short)
                }
                is SnackbarMessage.UndoDelete -> {
                    val result = snackbarHostState.showSnackbar(
                        message = event.text,
                        actionLabel = "Urungkan",
                        duration = SnackbarDuration.Long
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoDelete(event.deletedTx)
                    }
                }
            }
        }
    }

    if (isInitializing) {
        Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {}
        return
    }

    if (!isUnlocked && settings.pinHash != null) {
        PinLockScreen(
            errorText = pinError,
            onVerifyPin = viewModel::verifyPin,
            onClearError = viewModel::clearPinError
        )
        return
    }

    fun navigateToTab(tab: DuitkuTab) {
        if (tab == DuitkuTab.PENGATURAN && currentTab != DuitkuTab.PENGATURAN) {
            previousTab = currentTab
        }
        when (tab) {
            DuitkuTab.TRANSAKSI -> viewModel.setTxFilterMode(TxFilterMode.HARIAN)
            DuitkuTab.KALENDER -> viewModel.setTxFilterMode(TxFilterMode.BULANAN)
            else -> Unit
        }
        currentTab = tab
    }

    BackHandler(enabled = currentTab != DuitkuTab.BERANDA) {
        currentTab = if (currentTab == DuitkuTab.PENGATURAN) previousTab else DuitkuTab.BERANDA
    }

    fun openAddSheet() {
        editingTransaction = null
        showEditorSheet = true
    }

    fun openEditSheet(tx: TransactionEntity) {
        editingTransaction = tx
        showEditorSheet = true
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = colors.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = if (useRail) 16.dp else 102.dp)
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = colors.surface,
                            modifier = Modifier.fillMaxHeight(),
                            header = {
                                Spacer(modifier = Modifier.height(12.dp))
                                NeoBrutalCircleButton(
                                    icon = Icons.Rounded.Add,
                                    contentDescription = "Tambah Transaksi",
                                    containerColor = colors.cardLavender,
                                    size = 54.dp,
                                    onClick = ::openAddSheet,
                                    modifier = Modifier.testTag("fab_add_transaction")
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        ) {
                            DuitkuTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab) },
                                    icon = {
                                        Icon(tabIcon(tab, selected), contentDescription = tab.label)
                                    },
                                    label = { Text(tab.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = colors.onPastel,
                                        selectedTextColor = colors.text,
                                        indicatorColor = colors.cardMint
                                    )
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        Crossfade(
                            targetState = currentTab,
                            animationSpec = tween(200),
                            label = "tab_crossfade"
                        ) { tab ->
                            when (tab) {
                                DuitkuTab.BERANDA -> BerandaScreen(
                                    uiState = berandaState,
                                    categoryMap = categoryMap,
                                    onShiftMonth = viewModel::shiftHomeMonth,
                                    onToggleCumulativeBalance = viewModel::toggleCumulativeBalance,
                                    onNavigateToTransactions = { navigateToTab(DuitkuTab.TRANSAKSI) },
                                    onOpenBudgetSettings = {
                                        openBudgetOnSettings = true
                                        navigateToTab(DuitkuTab.PENGATURAN)
                                    },
                                    onOpenSettings = { navigateToTab(DuitkuTab.PENGATURAN) },
                                    onAddTransaction = ::openAddSheet,
                                    onEditTransaction = ::openEditSheet
                                )

                                DuitkuTab.TRANSAKSI, DuitkuTab.KALENDER -> TransaksiScreen(
                                    uiState = transaksiState,
                                    categories = categories,
                                    categoryMap = categoryMap,
                                    onSetMode = viewModel::setTxFilterMode,
                                    onSelectDay = viewModel::selectTxDay,
                                    onShiftMonth = viewModel::shiftTxMonth,
                                    onSearchChange = viewModel::updateSearchQuery,
                                    onSetTypeFilter = viewModel::setTypeFilter,
                                    onSetCategoryFilter = viewModel::setCategoryFilter,
                                    onSetDateRangeFilter = viewModel::setDateRangeFilter,
                                    onClearFilters = viewModel::clearTxFilters,
                                    onEditTransaction = ::openEditSheet,
                                    onDeleteTransaction = viewModel::deleteTransactionWithUndo,
                                    onAddTransaction = ::openAddSheet
                                )

                                DuitkuTab.STATISTIK -> StatistikScreen(
                                    uiState = statistikState,
                                    onSelectPeriod = viewModel::setStatsPeriod,
                                    onSelectCustomRange = viewModel::setStatsCustomRange,
                                    onExportPeriodCsv = { txs ->
                                        scope.launch {
                                            pendingCsvContent = viewModel.generateCsvForPeriod(txs)
                                            createCsvLauncher.launch("duitku_laporan_statistik.csv")
                                        }
                                    },
                                    onAddTransaction = ::openAddSheet
                                )

                                DuitkuTab.PENGATURAN -> PengaturanScreen(
                                    settings = settings,
                                    categories = categories,
                                    onSetThemeMode = viewModel::setThemeMode,
                                    onSetMonthlyBudget = viewModel::setMonthlyBudget,
                                    onSetBudgetAlert80 = viewModel::setBudgetAlert80Enabled,
                                    onSaveCategory = viewModel::saveCategory,
                                    onDeleteCategory = viewModel::deleteCategory,
                                    onExportJsonBackup = {
                                        scope.launch {
                                            pendingJsonContent = viewModel.generateBackupJson()
                                            createJsonLauncher.launch("duitku_backup.json")
                                        }
                                    },
                                    onImportJsonBackup = {
                                        openJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    },
                                    onExportCsvAll = {
                                        scope.launch {
                                            pendingCsvContent = viewModel.generateCsvForAll()
                                            createCsvLauncher.launch("duitku_semua_transaksi.csv")
                                        }
                                    },
                                    onLoadSampleData = viewModel::loadSampleData,
                                    onSetPin = viewModel::setPin,
                                    onDisablePin = viewModel::disablePin,
                                    onClearAllData = viewModel::clearAllData,
                                    onBack = { currentTab = previousTab },
                                    openBudgetDialogImmediately = openBudgetOnSettings,
                                    onBudgetDialogConsumed = { openBudgetOnSettings = false }
                                )
                            }
                        }
                    }
                }

                // Floating Wave-Crested Bottom Bar with Center "+" Button (matching reference image)
                if (!useRail && currentTab != DuitkuTab.PENGATURAN) {
                    WaveCurvedBottomBar(
                        currentTab = currentTab,
                        onSelectTab = ::navigateToTab,
                        onFabClick = ::openAddSheet,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }

    if (showEditorSheet) {
        TransactionEditorSheet(
            existingTransaction = editingTransaction,
            categories = categories,
            onDismiss = { showEditorSheet = false },
            onSave = viewModel::saveTransaction,
            onDelete = { tx -> viewModel.deleteTransactionWithUndo(tx) }
        )
    }
}

/**
 * Custom wave-crested pill navigation bar whose raised crest ("tonjolan") smoothly glides
 * horizontally to cradle whichever tab is currently active, while keeping "+" centered.
 */
@Composable
private fun WaveCurvedBottomBar(
    currentTab: DuitkuTab,
    onSelectTab: (DuitkuTab) -> Unit,
    onFabClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DuitkuTheme.colors
    val purpleAccent = Color(0xFF6E4BFF)
    val purpleGlow = Color(0xFF9377FF)
    val barBg = if (colors.isDark) Color(0xFF1F2026) else Color.White
    val activeIconTint = if (colors.isDark) Color.White else InkBlack
    val inactiveIconTint = if (colors.isDark) Color(0xFF9CA3AF) else Color(0xFF52525C)

    val activeSlotIndex = when (currentTab) {
        DuitkuTab.BERANDA -> 0
        DuitkuTab.TRANSAKSI -> 1
        DuitkuTab.KALENDER -> 3
        DuitkuTab.STATISTIK -> 4
        DuitkuTab.PENGATURAN -> 0
    }
    val animatedSlot by androidx.compose.animation.core.animateFloatAsState(
        targetValue = activeSlotIndex.toFloat(),
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.72f,
            stiffness = 380f
        ),
        label = "nav_crest_slide"
    )

    val leftTabs = listOf(DuitkuTab.BERANDA, DuitkuTab.TRANSAKSI)
    val rightTabs = listOf(DuitkuTab.KALENDER, DuitkuTab.STATISTIK)
    val innerHorizontalPad = 18.dp

    Box(
        modifier = modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .height(80.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Sliding wave-bumped capsule background with crisp Neobrutal border & offset shadow
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(end = 3.dp, bottom = 3.dp)
        ) {
            val w = size.width
            val h = size.height
            val bumpH = 15.dp.toPx()
            val barTop = bumpH
            val barH = h - bumpH
            val cornerR = 18.dp.toPx().coerceAtMost(barH / 2f)

            val padPx = innerHorizontalPad.toPx()
            val slotW = ((w - padPx * 2f) / 5f).coerceAtLeast(1f)
            val rawCrestX = padPx + slotW * (animatedSlot + 0.5f)
            val bumpHalfW = (slotW * 0.45f).coerceIn(20.dp.toPx(), 34.dp.toPx())
            val crestX = rawCrestX.coerceIn(cornerR + bumpHalfW * 0.5f, w - cornerR - bumpHalfW * 0.5f)
            val bumpStart = (crestX - bumpHalfW).coerceAtLeast(cornerR)
            val bumpEnd = (crestX + bumpHalfW).coerceAtMost(w - cornerR)

            val path = Path().apply {
                moveTo(cornerR, barTop)
                if (bumpStart > cornerR) {
                    lineTo(bumpStart, barTop)
                }
                cubicTo(
                    bumpStart + (crestX - bumpStart) * 0.55f, barTop,
                    crestX - (crestX - bumpStart) * 0.36f, 0f,
                    crestX, 0f
                )
                cubicTo(
                    crestX + (bumpEnd - crestX) * 0.36f, 0f,
                    bumpEnd - (bumpEnd - crestX) * 0.55f, barTop,
                    bumpEnd, barTop
                )
                if (bumpEnd < w - cornerR) {
                    lineTo(w - cornerR, barTop)
                }
                // Top-right corner
                arcTo(
                    rect = Rect(w - cornerR * 2f, barTop, w, barTop + cornerR * 2f),
                    startAngleDegrees = -90f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )
                lineTo(w, h - cornerR)
                // Bottom-right corner
                arcTo(
                    rect = Rect(w - cornerR * 2f, h - cornerR * 2f, w, h),
                    startAngleDegrees = 0f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )
                lineTo(cornerR, h)
                // Bottom-left corner
                arcTo(
                    rect = Rect(0f, h - cornerR * 2f, cornerR * 2f, h),
                    startAngleDegrees = 90f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )
                lineTo(0f, barTop + cornerR)
                // Top-left corner
                arcTo(
                    rect = Rect(0f, barTop, cornerR * 2f, barTop + cornerR * 2f),
                    startAngleDegrees = 180f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )
                close()
            }

            val shadowShift = 3.dp.toPx()
            translate(left = shadowShift, top = shadowShift) {
                drawPath(path = path, color = colors.inkShadow)
            }
            drawPath(path = path, color = barBg)
            drawPath(
                path = path,
                color = colors.inkBorder,
                style = Stroke(width = 2.dp.toPx())
            )
        }

        // 5 symmetric slots inside innerHorizontalPad matching Canvas crestX calculations
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(65.dp)
                .padding(horizontal = innerHorizontalPad)
                .padding(end = 3.dp, bottom = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            leftTabs.forEach { tab ->
                WaveNavTabItem(
                    tab = tab,
                    selected = currentTab == tab,
                    activeTint = activeIconTint,
                    inactiveTint = inactiveIconTint,
                    dotColor = purpleAccent,
                    onClick = { onSelectTab(tab) },
                    modifier = Modifier.weight(1f)
                )
            }

            // Centered "+" Action Slot with dotted circular halo
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier.size(52.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val dotCount = 14
                        val ringRadius = size.minDimension / 2f - 1.5.dp.toPx()
                        val dotRadius = 1.4.dp.toPx()
                        for (i in 0 until dotCount) {
                            val angle = (2.0 * PI * i) / dotCount
                            val dx = center.x + (ringRadius * cos(angle)).toFloat()
                            val dy = center.y + (ringRadius * sin(angle)).toFloat()
                            drawCircle(
                                color = purpleGlow.copy(alpha = if (colors.isDark) 0.55f else 0.78f),
                                radius = dotRadius,
                                center = Offset(dx, dy)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .then(
                                if (colors.isDark) {
                                    Modifier
                                        .background(Color(0xFF28263A))
                                        .border(2.dp, purpleAccent, CircleShape)
                                } else {
                                    Modifier
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(purpleGlow, purpleAccent)
                                            )
                                        )
                                        .border(2.dp, colors.inkBorder, CircleShape)
                                }
                            )
                            .clickable(onClick = onFabClick)
                            .testTag("fab_add_transaction"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Tambah Transaksi",
                            tint = if (colors.isDark) purpleGlow else Color.White,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }
            }

            rightTabs.forEach { tab ->
                WaveNavTabItem(
                    tab = tab,
                    selected = currentTab == tab,
                    activeTint = activeIconTint,
                    inactiveTint = inactiveIconTint,
                    dotColor = purpleAccent,
                    onClick = { onSelectTab(tab) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun WaveNavTabItem(
    tab: DuitkuTab,
    selected: Boolean,
    activeTint: Color,
    inactiveTint: Color,
    dotColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconLift by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (selected) (-8).dp else 0.dp,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.68f,
            stiffness = 380f
        ),
        label = "nav_icon_lift"
    )

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .offset(y = iconLift)
            .testTag("nav_${tab.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = tabIcon(tab, selected),
            contentDescription = tab.label,
            tint = if (selected) activeTint else inactiveTint,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(if (selected) dotColor else Color.Transparent)
        )
    }
}

private fun tabIcon(tab: DuitkuTab, selected: Boolean) = when (tab) {
    DuitkuTab.BERANDA -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
    DuitkuTab.TRANSAKSI -> if (selected) Icons.Rounded.ReceiptLong else Icons.Outlined.ReceiptLong
    DuitkuTab.KALENDER -> if (selected) Icons.Rounded.CalendarMonth else Icons.Outlined.CalendarMonth
    DuitkuTab.STATISTIK -> if (selected) Icons.Rounded.BarChart else Icons.Outlined.BarChart
    DuitkuTab.PENGATURAN -> Icons.Rounded.Settings
}
