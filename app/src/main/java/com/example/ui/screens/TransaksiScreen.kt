package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.CategoryEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TxType
import com.example.ui.components.EmptyStateView
import com.example.ui.components.NeoBrutalCard
import com.example.ui.components.NeoBrutalCircleButton
import com.example.ui.components.NeoBrutalPill
import com.example.ui.components.SwipeableTransactionCard
import com.example.ui.theme.DuitkuTheme
import com.example.ui.theme.tabularNumbers
import com.example.ui.viewmodel.TransaksiUiState
import com.example.ui.viewmodel.TxFilterMode
import com.example.util.Formatters
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransaksiScreen(
    uiState: TransaksiUiState,
    categories: List<CategoryEntity>,
    categoryMap: Map<String, CategoryEntity>,
    onSetMode: (TxFilterMode) -> Unit,
    onSelectDay: (Long) -> Unit,
    onShiftMonth: (Int) -> Unit,
    onSearchChange: (String) -> Unit,
    onSetTypeFilter: (TxType?) -> Unit,
    onSetCategoryFilter: (String?) -> Unit,
    onSetDateRangeFilter: (Long?, Long?) -> Unit,
    onClearFilters: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onAddTransaction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DuitkuTheme.colors
    var showFilters by remember { mutableStateOf(false) }
    var showDateRangeDialog by remember { mutableStateOf(false) }
    var pendingDeleteTx by remember { mutableStateOf<TransactionEntity?>(null) }

    val filter = uiState.filter
    val hasActiveExtraFilter = filter.typeFilter != null ||
        filter.categoryFilterId != null ||
        filter.rangeStartMillis != null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 124.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Title + Filter Toggle
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Transaksi",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.text,
                        fontWeight = FontWeight.ExtraBold
                    )
                    NeoBrutalPill(
                        text = "Filter",
                        selected = showFilters || hasActiveExtraFilter,
                        selectedColor = colors.cardYellow,
                        unselectedColor = colors.surface,
                        leadingIcon = Icons.Rounded.FilterList,
                        onClick = { showFilters = !showFilters },
                        modifier = Modifier.testTag("tx_filter_toggle")
                    )
                }
            }

            // Pill Tabs: Harian | Bulanan | Semua
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TxFilterMode.entries.forEach { mode ->
                        val selected = filter.mode == mode
                        NeoBrutalPill(
                            text = mode.label,
                            selected = selected,
                            selectedColor = colors.cardMint,
                            unselectedColor = colors.surface,
                            fillWidth = true,
                            onClick = { onSetMode(mode) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tx_mode_${mode.name.lowercase()}")
                        )
                    }
                }
            }

            // Search Input inside Neobrutal frame
            item {
                NeoBrutalCard(
                    containerColor = colors.surface,
                    cornerRadius = 18.dp,
                    shadowOffset = 3.dp
                ) {
                    OutlinedTextField(
                        value = filter.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Cari judul, catatan, atau kategori...") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = "Cari", tint = colors.text)
                        },
                        trailingIcon = {
                            if (filter.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian", tint = colors.text)
                                }
                            }
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tx_search_input")
                    )
                }
            }

            // Expandable Filters
            item {
                AnimatedVisibility(visible = showFilters) {
                    NeoBrutalCard(
                        containerColor = colors.cardLavender,
                        cornerRadius = 20.dp,
                        shadowOffset = 4.dp,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Jenis Transaksi",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.onPastel,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                if (hasActiveExtraFilter) {
                                    NeoBrutalPill(
                                        text = "Reset",
                                        selected = true,
                                        selectedColor = colors.cardCoral,
                                        onClick = onClearFilters
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                NeoBrutalPill(
                                    text = "Semua",
                                    selected = filter.typeFilter == null,
                                    selectedColor = colors.cardYellow,
                                    unselectedColor = colors.surface,
                                    fillWidth = true,
                                    onClick = { onSetTypeFilter(null) },
                                    modifier = Modifier.weight(1f)
                                )
                                NeoBrutalPill(
                                    text = "Masuk",
                                    selected = filter.typeFilter == TxType.INCOME,
                                    selectedColor = colors.cardMint,
                                    unselectedColor = colors.surface,
                                    fillWidth = true,
                                    onClick = { onSetTypeFilter(TxType.INCOME) },
                                    modifier = Modifier.weight(1f)
                                )
                                NeoBrutalPill(
                                    text = "Keluar",
                                    selected = filter.typeFilter == TxType.EXPENSE,
                                    selectedColor = colors.cardCoral,
                                    unselectedColor = colors.surface,
                                    fillWidth = true,
                                    onClick = { onSetTypeFilter(TxType.EXPENSE) },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Text(
                                text = "Kategori",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onPastel,
                                fontWeight = FontWeight.ExtraBold
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    NeoBrutalPill(
                                        text = "Semua",
                                        selected = filter.categoryFilterId == null,
                                        selectedColor = colors.cardYellow,
                                        unselectedColor = colors.surface,
                                        onClick = { onSetCategoryFilter(null) }
                                    )
                                }
                                items(categories, key = { it.id }) { cat ->
                                    NeoBrutalPill(
                                        text = cat.name,
                                        selected = filter.categoryFilterId == cat.id,
                                        selectedColor = colors.cardMint,
                                        unselectedColor = colors.surface,
                                        onClick = {
                                            onSetCategoryFilter(if (filter.categoryFilterId == cat.id) null else cat.id)
                                        }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NeoBrutalPill(
                                    text = if (filter.rangeStartMillis != null && filter.rangeEndMillis != null) {
                                        "${Formatters.formatMediumDate(filter.rangeStartMillis)} - ${Formatters.formatMediumDate(filter.rangeEndMillis)}"
                                    } else {
                                        "Rentang Tanggal"
                                    },
                                    selected = filter.rangeStartMillis != null,
                                    selectedColor = colors.cardYellow,
                                    unselectedColor = colors.surface,
                                    leadingIcon = Icons.Rounded.DateRange,
                                    onClick = { showDateRangeDialog = true }
                                )
                                if (filter.rangeStartMillis != null) {
                                    NeoBrutalCircleButton(
                                        icon = Icons.Rounded.Close,
                                        contentDescription = "Hapus rentang tanggal",
                                        onClick = { onSetDateRangeFilter(null, null) },
                                        containerColor = colors.cardCoral,
                                        size = 38.dp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Mode-specific Calendar Strip / Monthly Calendar
            if (filter.mode == TxFilterMode.HARIAN) {
                item {
                    HorizontalDayStrip(
                        selectedDayMillis = filter.selectedDayMillis,
                        onSelectDay = onSelectDay
                    )
                }
            } else if (filter.mode == TxFilterMode.BULANAN) {
                item {
                    MonthlyCalendarCard(
                        year = filter.selectedYear,
                        monthZeroBased = filter.selectedMonth,
                        monthLabel = uiState.monthLabel,
                        dayIndicators = uiState.dayIndicators,
                        onShiftMonth = onShiftMonth,
                        onPickDay = { dayNum ->
                            val cal = Calendar.getInstance().apply {
                                set(Calendar.YEAR, filter.selectedYear)
                                set(Calendar.MONTH, filter.selectedMonth)
                                set(Calendar.DAY_OF_MONTH, dayNum)
                            }
                            onSelectDay(cal.timeInMillis)
                            onSetMode(TxFilterMode.HARIAN)
                        }
                    )
                }
            }

            // Summary Strip
            item {
                NeoBrutalCard(
                    containerColor = colors.cardYellow,
                    cornerRadius = 18.dp,
                    shadowOffset = 3.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                "Total Masuk (${uiState.totalCount} item)",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onPastel.copy(alpha = 0.78f)
                            )
                            Text(
                                text = Formatters.formatRupiah(uiState.daySummaryIncome),
                                style = MaterialTheme.typography.titleSmall.tabularNumbers(),
                                color = colors.onPastel,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "Total Keluar",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onPastel.copy(alpha = 0.78f)
                            )
                            Text(
                                text = Formatters.formatRupiah(uiState.daySummaryExpense),
                                style = MaterialTheme.typography.titleSmall.tabularNumbers(),
                                color = colors.onPastel,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            // Transaction Groups
            if (uiState.groupedTransactions.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "Tidak ada transaksi ditemukan",
                        subtitle = if (filter.searchQuery.isNotBlank() || hasActiveExtraFilter) {
                            "Coba ubah kata kunci pencarian atau reset filter aktif."
                        } else {
                            "Belum ada catatan pemasukan maupun pengeluaran pada periode ini."
                        },
                        ctaText = if (filter.searchQuery.isBlank() && !hasActiveExtraFilter) "Catat Transaksi" else null,
                        onCtaClick = if (filter.searchQuery.isBlank() && !hasActiveExtraFilter) onAddTransaction else null
                    )
                }
            } else {
                uiState.groupedTransactions.forEach { group ->
                    item(key = "header_${group.dayMillis}") {
                        val net = group.totalIncome - group.totalExpense
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = group.headerLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.text,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (net >= 0) colors.cardMint else colors.cardCoral)
                                    .border(1.5.dp, colors.inkBorder, CircleShape)
                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = Formatters.formatRupiah(net),
                                    style = MaterialTheme.typography.labelSmall.tabularNumbers(),
                                    color = colors.onPastel,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                    items(group.transactions, key = { it.id }) { tx ->
                        SwipeableTransactionCard(
                            transaction = tx,
                            category = categoryMap[tx.categoryId],
                            isPendingDelete = pendingDeleteTx?.id == tx.id,
                            onClick = { onEditTransaction(tx) },
                            onDelete = { pendingDeleteTx = tx }
                        )
                    }
                }
            }
        }
    }

    pendingDeleteTx?.let { tx ->
        AlertDialog(
            onDismissRequest = { pendingDeleteTx = null },
            title = { Text("Hapus Transaksi?") },
            text = {
                Text("Transaksi \"${tx.title}\" (${Formatters.formatRupiah(tx.amount)}) akan dihapus. Anda tetap bisa membatalkannya lewat Undo.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTransaction(tx)
                        pendingDeleteTx = null
                    }
                ) {
                    Text("Hapus", color = colors.expense, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTx = null }) {
                    Text("Batal")
                }
            }
        )
    }

    if (showDateRangeDialog) {
        val rangeState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = filter.rangeStartMillis,
            initialSelectedEndDateMillis = filter.rangeEndMillis
        )
        DatePickerDialog(
            onDismissRequest = { showDateRangeDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSetDateRangeFilter(
                            rangeState.selectedStartDateMillis,
                            rangeState.selectedEndDateMillis ?: rangeState.selectedStartDateMillis
                        )
                        showDateRangeDialog = false
                    }
                ) { Text("Terapkan") }
            },
            dismissButton = {
                TextButton(onClick = { showDateRangeDialog = false }) { Text("Batal") }
            }
        ) {
            DateRangePicker(state = rangeState, modifier = Modifier.height(420.dp))
        }
    }
}

@Composable
private fun HorizontalDayStrip(
    selectedDayMillis: Long,
    onSelectDay: (Long) -> Unit
) {
    val colors = DuitkuTheme.colors
    val days = remember(selectedDayMillis) {
        (-7..7).map { offset -> Formatters.shiftDays(selectedDayMillis, offset) }
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = 5)
    LaunchedEffect(selectedDayMillis) {
        listState.scrollToItem(5)
    }

    NeoBrutalCard(
        containerColor = colors.surface,
        cornerRadius = 20.dp,
        shadowOffset = 4.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column {
            Text(
                text = Formatters.formatFullDate(selectedDayMillis),
                style = MaterialTheme.typography.titleSmall,
                color = colors.text,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                state = listState,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(days, key = { it }) { dayMs ->
                    val isSelected = Formatters.startOfDay(dayMs) == Formatters.startOfDay(selectedDayMillis)
                    Column(
                        modifier = Modifier
                            .width(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) colors.cardMint else colors.surfaceElevated)
                            .border(2.dp, colors.inkBorder, RoundedCornerShape(14.dp))
                            .clickable { onSelectDay(dayMs) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = Formatters.formatShortDayName(dayMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) colors.onPastel else colors.textMuted
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = Formatters.formatDayNumber(dayMs),
                            style = MaterialTheme.typography.titleSmall.tabularNumbers(),
                            color = if (isSelected) colors.onPastel else colors.text,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyCalendarCard(
    year: Int,
    monthZeroBased: Int,
    monthLabel: String,
    dayIndicators: Map<Int, Pair<Boolean, Boolean>>,
    onShiftMonth: (Int) -> Unit,
    onPickDay: (Int) -> Unit
) {
    val colors = DuitkuTheme.colors
    val daysInMonth = Formatters.daysInMonth(year, monthZeroBased)
    val startOffset = Formatters.firstDayOfWeekOffsetMondayStart(year, monthZeroBased)
    val dayHeaders = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")

    val todayCal = Calendar.getInstance()
    val isCurrentMonth = todayCal.get(Calendar.YEAR) == year && todayCal.get(Calendar.MONTH) == monthZeroBased
    val todayDate = todayCal.get(Calendar.DAY_OF_MONTH)

    NeoBrutalCard(
        containerColor = colors.surface,
        cornerRadius = 22.dp,
        shadowOffset = 4.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NeoBrutalCircleButton(
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Bulan sebelumnya",
                    onClick = { onShiftMonth(-1) },
                    containerColor = colors.cardYellow,
                    size = 38.dp
                )
                Text(
                    text = monthLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text,
                    fontWeight = FontWeight.ExtraBold
                )
                NeoBrutalCircleButton(
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Bulan berikutnya",
                    onClick = { onShiftMonth(1) },
                    containerColor = colors.cardPink,
                    size = 38.dp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                dayHeaders.forEach { d ->
                    Text(
                        text = d,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))

            val totalCells = startOffset + daysInMonth
            val rows = (totalCells + 6) / 7
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (r in 0 until rows) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (c in 0 until 7) {
                            val cellIndex = r * 7 + c
                            val dayNum = cellIndex - startOffset + 1
                            if (dayNum in 1..daysInMonth) {
                                val (hasInc, hasExp) = dayIndicators[dayNum] ?: (false to false)
                                val isToday = isCurrentMonth && dayNum == todayDate
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .then(
                                            if (isToday) {
                                                Modifier
                                                    .background(colors.cardYellow)
                                                    .border(2.dp, colors.inkBorder, RoundedCornerShape(10.dp))
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable { onPickDay(dayNum) },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = dayNum.toString(),
                                        style = MaterialTheme.typography.labelMedium.tabularNumbers(),
                                        color = if (isToday) colors.onPastel else colors.text,
                                        fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.SemiBold
                                    )
                                    if (hasInc || hasExp) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            if (hasInc) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(colors.income)
                                                )
                                            }
                                            if (hasExp) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(colors.expense)
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}
