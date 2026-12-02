package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.TransactionEntity
import com.example.ui.components.BalanceTrendLineChart
import com.example.ui.components.CategoryBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.IncomeExpenseBarChart
import com.example.ui.components.InteractiveDonutChart
import com.example.ui.components.NeoBrutalCard
import com.example.ui.components.NeoBrutalPill
import com.example.ui.theme.DuitkuTheme
import com.example.ui.theme.tabularNumbers
import com.example.ui.viewmodel.StatsPeriod
import com.example.ui.viewmodel.StatistikUiState
import com.example.util.Formatters
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatistikScreen(
    uiState: StatistikUiState,
    onSelectPeriod: (StatsPeriod) -> Unit,
    onSelectCustomRange: (Long, Long) -> Unit,
    onExportPeriodCsv: (List<TransactionEntity>) -> Unit,
    onAddTransaction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DuitkuTheme.colors
    var selectedSliceIndex by remember(uiState.donutSlices) { mutableStateOf<Int?>(null) }
    var showCustomRangeDialog by remember { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header + CSV Export Pill
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Statistik",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.text,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = uiState.periodLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    NeoBrutalPill(
                        text = "Ekspor CSV",
                        selected = uiState.periodTransactions.isNotEmpty(),
                        selectedColor = colors.cardYellow,
                        unselectedColor = colors.surface,
                        leadingIcon = Icons.Rounded.FileDownload,
                        onClick = {
                            if (uiState.periodTransactions.isNotEmpty()) {
                                onExportPeriodCsv(uiState.periodTransactions)
                            }
                        },
                        modifier = Modifier.testTag("stats_export_csv")
                    )
                }
            }

            // Period Selector Pills filling full row width evenly
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatsPeriod.entries.forEach { period ->
                        val selected = uiState.period == period
                        NeoBrutalPill(
                            text = period.label,
                            selected = selected,
                            selectedColor = colors.cardMint,
                            unselectedColor = colors.surface,
                            fillWidth = true,
                            onClick = {
                                if (period == StatsPeriod.KUSTOM) {
                                    showCustomRangeDialog = true
                                } else {
                                    onSelectPeriod(period)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stats_period_${period.name.lowercase()}")
                        )
                    }
                }
            }

            // Totals Row (Mint & Coral Pastel Cards)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatsSummaryTile(
                        label = "Pemasukan",
                        amount = uiState.totalIncome,
                        cardColor = colors.cardMint,
                        modifier = Modifier.weight(1f)
                    )
                    StatsSummaryTile(
                        label = "Pengeluaran",
                        amount = uiState.totalExpense,
                        cardColor = colors.cardCoral,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (!uiState.insights.hasTransactions) {
                item {
                    EmptyStateView(
                        title = "Belum ada data untuk dianalisis",
                        subtitle = "Tambahkan transaksi atau muat data contoh di Pengaturan untuk melihat grafik dan insight.",
                        ctaText = "Tambah Transaksi",
                        onCtaClick = onAddTransaction
                    )
                }
            } else {
                // Insight Card (Warm Butter Yellow)
                item {
                    NeoBrutalCard(
                        containerColor = colors.cardYellow,
                        cornerRadius = 22.dp,
                        shadowOffset = 4.dp,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Ringkasan & Insight",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onPastel,
                                fontWeight = FontWeight.ExtraBold
                            )

                            uiState.insights.topCategoryName?.let { topCat ->
                                InsightBullet(
                                    label = "Pengeluaran terbesar",
                                    value = "$topCat (${uiState.insights.topCategoryPercent}%)"
                                )
                            }
                            InsightBullet(
                                label = "Rata-rata harian",
                                value = Formatters.formatRupiah(uiState.insights.dailyAverageExpense)
                            )
                            uiState.insights.highestSpendDayLabel?.let { dayLabel ->
                                InsightBullet(
                                    label = "Hari paling boros",
                                    value = "$dayLabel (${Formatters.formatRupiah(uiState.insights.highestSpendDayAmount)})"
                                )
                            }
                            uiState.insights.momChangePercent?.let { delta ->
                                val direction = if (delta > 0) "naik ${delta}%" else if (delta < 0) "turun ${abs(delta)}%" else "sama (0%)"
                                InsightBullet(
                                    label = "Dibanding bulan lalu",
                                    value = direction
                                )
                            }
                        }
                    }
                }

                // Donut Chart Card
                item {
                    NeoBrutalCard(
                        containerColor = colors.surface,
                        cornerRadius = 24.dp,
                        shadowOffset = 4.dp,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Pengeluaran per Kategori",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.text,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(colors.cardPink)
                                        .border(1.5.dp, colors.inkBorder, CircleShape)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "Ketuk irisan",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onPastel
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            if (uiState.donutSlices.isEmpty()) {
                                Text(
                                    text = "Belum ada pengeluaran pada periode ini.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textMuted,
                                    modifier = Modifier.padding(vertical = 24.dp)
                                )
                            } else {
                                InteractiveDonutChart(
                                    slices = uiState.donutSlices,
                                    totalExpense = uiState.totalExpense,
                                    selectedIndex = selectedSliceIndex,
                                    onSelectSlice = { selectedSliceIndex = it }
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    uiState.donutSlices.forEachIndexed { idx, slice ->
                                        val isSelected = selectedSliceIndex == idx
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(
                                                    if (isSelected) colors.cardYellow else colors.surfaceElevated
                                                )
                                                .border(1.5.dp, colors.inkBorder, RoundedCornerShape(14.dp))
                                                .clickable {
                                                    selectedSliceIndex = if (isSelected) null else idx
                                                }
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            CategoryBadge(
                                                category = slice.category,
                                                size = 34.dp,
                                                iconSize = 18.dp
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = slice.category.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (isSelected) colors.onPastel else colors.text,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${slice.percentage.roundToInt()}%",
                                                style = MaterialTheme.typography.labelMedium.tabularNumbers(),
                                                color = if (isSelected) colors.onPastel else colors.textMuted,
                                                modifier = Modifier.padding(end = 10.dp)
                                            )
                                            Text(
                                                text = Formatters.formatRupiah(slice.amount),
                                                style = MaterialTheme.typography.labelLarge.tabularNumbers(),
                                                color = if (isSelected) colors.onPastel else colors.expense,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Income vs Expense Bar Chart Card
                item {
                    NeoBrutalCard(
                        containerColor = colors.surface,
                        cornerRadius = 24.dp,
                        shadowOffset = 4.dp,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Masuk vs Keluar",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.text,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SmallDotLegend("Masuk", colors.cardMint)
                                    SmallDotLegend("Keluar", colors.cardCoral)
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            IncomeExpenseBarChart(points = uiState.barPoints)
                        }
                    }
                }

                // Balance Trend Line Chart Card (Lavender Card)
                item {
                    NeoBrutalCard(
                        containerColor = colors.cardLavender,
                        cornerRadius = 24.dp,
                        shadowOffset = 4.dp,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Tren Saldo Periode",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.onPastel,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .border(1.5.dp, colors.inkBorder, CircleShape)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = Formatters.formatRupiah(uiState.netBalance),
                                        style = MaterialTheme.typography.labelMedium.tabularNumbers(),
                                        color = colors.onPastel,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            BalanceTrendLineChart(points = uiState.linePoints)
                        }
                    }
                }
            }
        }
    }

    if (showCustomRangeDialog) {
        val rangeState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = uiState.customStartMillis,
            initialSelectedEndDateMillis = uiState.customEndMillis
        )
        DatePickerDialog(
            onDismissRequest = { showCustomRangeDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val s = rangeState.selectedStartDateMillis
                        val e = rangeState.selectedEndDateMillis ?: s
                        if (s != null && e != null) {
                            onSelectCustomRange(s, e)
                        }
                        showCustomRangeDialog = false
                    }
                ) { Text("Terapkan") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomRangeDialog = false }) { Text("Batal") }
            }
        ) {
            DateRangePicker(state = rangeState, modifier = Modifier.height(420.dp))
        }
    }
}

@Composable
private fun StatsSummaryTile(
    label: String,
    amount: Long,
    cardColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = DuitkuTheme.colors
    NeoBrutalCard(
        modifier = modifier,
        containerColor = cardColor,
        cornerRadius = 20.dp,
        shadowOffset = 4.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onPastel.copy(alpha = 0.8f),
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = Formatters.formatRupiah(amount),
                style = MaterialTheme.typography.titleMedium.tabularNumbers(),
                color = colors.onPastel,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun InsightBullet(
    label: String,
    value: String
) {
    val colors = DuitkuTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onPastel.copy(alpha = 0.8f),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.tabularNumbers(),
            color = colors.onPastel,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun SmallDotLegend(label: String, color: Color) {
    val colors = DuitkuTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
                .border(1.5.dp, colors.inkBorder, CircleShape)
        )
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = colors.text)
    }
}
