package com.example.ui.screens

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CategoryEntity
import com.example.data.model.TransactionEntity
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MiniSevenDayBarChart
import com.example.ui.components.NeoBrutalCard
import com.example.ui.components.NeoBrutalCircleButton
import com.example.ui.components.NeoBrutalPill
import com.example.ui.components.SparkleDoodle
import com.example.ui.components.TransactionItemCard
import com.example.ui.theme.DuitkuTheme
import com.example.ui.theme.InkBlack
import com.example.ui.theme.tabularNumbers
import com.example.ui.viewmodel.BerandaUiState
import com.example.util.Formatters
import java.util.Calendar
import kotlin.math.roundToInt

@Composable
fun BerandaScreen(
    uiState: BerandaUiState,
    categoryMap: Map<String, CategoryEntity>,
    onShiftMonth: (Int) -> Unit,
    onToggleCumulativeBalance: () -> Unit,
    onNavigateToTransactions: () -> Unit,
    onOpenBudgetSettings: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddTransaction: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DuitkuTheme.colors
    val targetBalance = if (uiState.showCumulativeBalance) uiState.cumulativeBalance else uiState.monthlyBalance
    val animatedBalance by animateIntAsState(
        targetValue = targetBalance.coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt(),
        animationSpec = tween(durationMillis = 350),
        label = "saldo_count_up"
    )
    val displayBalance = if (targetBalance in Int.MIN_VALUE..Int.MAX_VALUE) {
        animatedBalance.toLong()
    } else {
        targetBalance
    }

    var dragAccumulated by remember { mutableFloatStateOf(0f) }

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
            // Top Header (Playful Syne title + Avatar Badge + Month Switcher)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = greetingByHour(),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textMuted
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Dompet Duitku",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = colors.text,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                SparkleDoodle(
                                    fillColor = colors.cardYellow,
                                    size = 18.dp
                                )
                            }
                        }

                        NeoBrutalCircleButton(
                            icon = Icons.Rounded.Settings,
                            contentDescription = "Pengaturan",
                            onClick = onOpenSettings,
                            containerColor = colors.cardLavender,
                            size = 46.dp,
                            shadowOffset = 3.dp,
                            modifier = Modifier.testTag("home_settings_btn")
                        )
                    }

                    // Month Switcher Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NeoBrutalCircleButton(
                            icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Bulan sebelumnya",
                            onClick = { onShiftMonth(-1) },
                            containerColor = colors.cardCoral,
                            size = 42.dp,
                            modifier = Modifier.testTag("home_prev_month")
                        )

                        NeoBrutalCard(
                            containerColor = colors.surface,
                            cornerRadius = 50.dp,
                            shadowOffset = 3.dp,
                            fillWidth = false,
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = uiState.monthLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.text,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        NeoBrutalCircleButton(
                            icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Bulan berikutnya",
                            onClick = { onShiftMonth(1) },
                            containerColor = colors.cardPink,
                            size = 42.dp,
                            modifier = Modifier.testTag("home_next_month")
                        )
                    }
                }
            }

            // Hero Balance Card (Lavender Neobrutal Card like Screen 2)
            item {
                NeoBrutalCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(uiState.selectedYear, uiState.selectedMonth) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (dragAccumulated > 75f) onShiftMonth(-1)
                                    else if (dragAccumulated < -75f) onShiftMonth(1)
                                    dragAccumulated = 0f
                                },
                                onHorizontalDrag = { _, dragAmount ->
                                    dragAccumulated += dragAmount
                                }
                            )
                        },
                    containerColor = colors.cardLavender,
                    cornerRadius = 26.dp,
                    shadowOffset = 5.dp,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (uiState.showCumulativeBalance) "Total Saldo Kumulatif" else "Saldo Bulan Ini",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onPastel,
                                fontWeight = FontWeight.Bold
                            )
                            NeoBrutalPill(
                                text = if (uiState.showCumulativeBalance) "Bulan Ini" else "Kumulatif",
                                selected = false,
                                unselectedColor = colors.surface,
                                leadingIcon = Icons.Rounded.SwapHoriz,
                                onClick = onToggleCumulativeBalance,
                                modifier = Modifier.testTag("toggle_balance_mode")
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = Formatters.formatRupiah(displayBalance),
                            style = MaterialTheme.typography.displaySmall.tabularNumbers(),
                            color = colors.onPastel,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.testTag("home_total_balance")
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Mini 7-day pill-track chart embedded inside hero lavender card!
                        MiniSevenDayBarChart(days = uiState.last7Days)
                    }
                }
            }

            // Two Pastel Summary Cards Side-by-Side (Mint Income + Coral Expense)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PastelSummaryCard(
                        label = "Pemasukan",
                        amount = uiState.monthlyIncome,
                        cardColor = colors.cardMint,
                        isIncome = true,
                        modifier = Modifier.weight(1f)
                    )
                    PastelSummaryCard(
                        label = "Pengeluaran",
                        amount = uiState.monthlyExpense,
                        cardColor = colors.cardCoral,
                        isIncome = false,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Today's Summary Card (Warm Butter Yellow)
            item {
                NeoBrutalCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = colors.cardYellow,
                    cornerRadius = 22.dp,
                    shadowOffset = 4.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Ringkasan Hari Ini",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onPastel,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Masuk", style = MaterialTheme.typography.labelSmall, color = colors.onPastel.copy(alpha = 0.75f))
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = Formatters.formatRupiah(uiState.todayIncome),
                                    style = MaterialTheme.typography.titleSmall.tabularNumbers(),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.onPastel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Keluar", style = MaterialTheme.typography.labelSmall, color = colors.onPastel.copy(alpha = 0.75f))
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = Formatters.formatRupiah(uiState.todayExpense),
                                    style = MaterialTheme.typography.titleSmall.tabularNumbers(),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.onPastel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text("Selisih", style = MaterialTheme.typography.labelSmall, color = colors.onPastel.copy(alpha = 0.75f))
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = Formatters.formatRupiah(uiState.todayNet),
                                    style = MaterialTheme.typography.titleSmall.tabularNumbers(),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.onPastel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Monthly Budget Card (Crisp White or Pink highlight)
            item {
                NeoBrutalCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = colors.surface,
                    cornerRadius = 22.dp,
                    shadowOffset = 4.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Budget Bulanan",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.text,
                                fontWeight = FontWeight.ExtraBold
                            )
                            NeoBrutalPill(
                                text = if (uiState.monthlyBudget > 0L) "Ubah" else "Atur Budget",
                                selected = true,
                                selectedColor = colors.cardPink,
                                onClick = onOpenBudgetSettings,
                                modifier = Modifier.testTag("home_setup_budget_btn")
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (uiState.monthlyBudget <= 0L) {
                            Text(
                                text = "Belum ada batas pengeluaran bulanan. Atur budget agar pengeluaran lebih terkontrol.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted
                            )
                        } else {
                            val ratio = (uiState.monthlyExpense.toFloat() / uiState.monthlyBudget.toFloat()).coerceAtLeast(0f)
                            val percent = (ratio * 100f).roundToInt()
                            val barColor = when {
                                percent >= 100 -> colors.cardCoral
                                percent >= 70 -> colors.cardYellow
                                else -> colors.cardMint
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${Formatters.formatRupiah(uiState.monthlyExpense)} terpakai",
                                    style = MaterialTheme.typography.bodyMedium.tabularNumbers(),
                                    color = colors.text,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$percent% dari ${Formatters.formatRupiah(uiState.monthlyBudget)}",
                                    style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                                    color = colors.textMuted
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))

                            // Chunky Neobrutal Pill Progress Bar
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(18.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceElevated)
                                    .border(2.dp, colors.inkBorder, CircleShape)
                            ) {
                                val fraction = ratio.coerceIn(0.04f, 1f)
                                if (uiState.monthlyExpense > 0L) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(fraction)
                                            .height(18.dp)
                                            .clip(CircleShape)
                                            .background(barColor)
                                            .border(2.dp, colors.inkBorder, CircleShape)
                                    )
                                }
                            }

                            val remaining = uiState.monthlyBudget - uiState.monthlyExpense
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (remaining >= 0) {
                                    "Sisa budget bulan ini: ${Formatters.formatRupiah(remaining)}"
                                } else {
                                    "Melebihi budget sebesar ${Formatters.formatRupiah(-remaining)}"
                                },
                                style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                                color = if (remaining >= 0) colors.textMuted else colors.expense,
                                fontWeight = FontWeight.SemiBold
                            )

                            if (uiState.budgetAlert80Enabled && percent >= 80) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (percent >= 100) colors.cardCoral else colors.cardYellow)
                                        .border(2.dp, colors.inkBorder, RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.WarningAmber,
                                            contentDescription = "Peringatan budget",
                                            tint = colors.onPastel,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = if (percent >= 100) {
                                                "Pengeluaran melewati batas budget!"
                                            } else {
                                                "Pengeluaran sudah mencapai $percent% dari budget."
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.onPastel,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recent Transactions Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Transaksi Terbaru",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.text,
                        fontWeight = FontWeight.ExtraBold
                    )
                    NeoBrutalPill(
                        text = "Lihat semua",
                        selected = false,
                        unselectedColor = colors.surface,
                        onClick = onNavigateToTransactions,
                        modifier = Modifier.testTag("home_see_all_tx")
                    )
                }
            }

            if (uiState.recentTransactions.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "Belum ada transaksi bulan ini",
                        subtitle = "Catat pemasukan atau pengeluaran pertamamu dengan tombol + di bawah.",
                        ctaText = "Tambah Transaksi",
                        onCtaClick = onAddTransaction
                    )
                }
            } else {
                items(uiState.recentTransactions, key = { it.id }) { tx ->
                    TransactionItemCard(
                        transaction = tx,
                        category = categoryMap[tx.categoryId],
                        onClick = { onEditTransaction(tx) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PastelSummaryCard(
    label: String,
    amount: Long,
    cardColor: Color,
    isIncome: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = DuitkuTheme.colors
    val icon = if (isIncome) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward

    NeoBrutalCard(
        modifier = modifier,
        containerColor = cardColor,
        cornerRadius = 22.dp,
        shadowOffset = 4.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onPastel,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(2.dp, colors.inkBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = InkBlack,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = Formatters.formatRupiah(amount),
                style = MaterialTheme.typography.titleMedium.tabularNumbers(),
                fontWeight = FontWeight.ExtraBold,
                color = colors.onPastel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun greetingByHour(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 4..10 -> "Selamat pagi,"
        in 11..14 -> "Selamat siang,"
        in 15..17 -> "Selamat sore,"
        else -> "Selamat malam,"
    }
}
