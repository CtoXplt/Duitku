package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.CategoryEntity
import com.example.data.model.RecurringType
import com.example.data.model.SettingsState
import com.example.data.model.ThemeMode
import com.example.data.model.TransactionEntity
import com.example.data.model.TxType
import com.example.data.repository.DuitkuRepository
import com.example.util.Formatters
import com.example.util.SecurityHelper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID
import kotlin.math.roundToInt

enum class DuitkuTab(val label: String) {
    BERANDA("Beranda"),
    TRANSAKSI("Transaksi"),
    KALENDER("Kalender"),
    STATISTIK("Statistik"),
    PENGATURAN("Pengaturan")
}

enum class TxFilterMode(val label: String) {
    HARIAN("Harian"),
    BULANAN("Bulanan"),
    SEMUA("Semua")
}

enum class StatsPeriod(val label: String) {
    MINGGU_INI("Minggu ini"),
    BULAN_INI("Bulan ini"),
    TAHUN_INI("Tahun ini"),
    KUSTOM("Kustom")
}

data class DayBarPoint(
    val label: String,
    val income: Long,
    val expense: Long,
    val dayMillis: Long
)

data class TransactionDayGroup(
    val dayMillis: Long,
    val headerLabel: String,
    val totalIncome: Long,
    val totalExpense: Long,
    val transactions: List<TransactionEntity>
)

data class DonutSlice(
    val category: CategoryEntity,
    val amount: Long,
    val percentage: Float
)

data class PeriodBarPoint(
    val label: String,
    val income: Long,
    val expense: Long
)

data class TrendLinePoint(
    val label: String,
    val balance: Long
)

data class StatsInsights(
    val topCategoryName: String?,
    val topCategoryPercent: Int,
    val dailyAverageExpense: Long,
    val highestSpendDayLabel: String?,
    val highestSpendDayAmount: Long,
    val momChangePercent: Int?,
    val hasTransactions: Boolean
)

data class BerandaUiState(
    val selectedYear: Int,
    val selectedMonth: Int,
    val monthLabel: String,
    val monthlyIncome: Long,
    val monthlyExpense: Long,
    val monthlyBalance: Long,
    val cumulativeBalance: Long,
    val showCumulativeBalance: Boolean,
    val todayIncome: Long,
    val todayExpense: Long,
    val todayNet: Long,
    val monthlyBudget: Long,
    val budgetAlert80Enabled: Boolean,
    val last7Days: List<DayBarPoint>,
    val recentTransactions: List<TransactionEntity>
)

data class TransaksiFilterState(
    val mode: TxFilterMode = TxFilterMode.BULANAN,
    val selectedDayMillis: Long = Formatters.startOfDay(System.currentTimeMillis()),
    val selectedYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val selectedMonth: Int = Calendar.getInstance().get(Calendar.MONTH),
    val searchQuery: String = "",
    val typeFilter: TxType? = null,
    val categoryFilterId: String? = null,
    val rangeStartMillis: Long? = null,
    val rangeEndMillis: Long? = null
)

data class TransaksiUiState(
    val filter: TransaksiFilterState,
    val monthLabel: String,
    val daySummaryIncome: Long,
    val daySummaryExpense: Long,
    val dayIndicators: Map<Int, Pair<Boolean, Boolean>>,
    val groupedTransactions: List<TransactionDayGroup>,
    val totalCount: Int
)

data class StatsFilterState(
    val period: StatsPeriod = StatsPeriod.BULAN_INI,
    val customStartMillis: Long = Formatters.startOfMonth(
        Calendar.getInstance().get(Calendar.YEAR),
        Calendar.getInstance().get(Calendar.MONTH)
    ),
    val customEndMillis: Long = Formatters.endOfDay(System.currentTimeMillis())
)

data class StatistikUiState(
    val period: StatsPeriod,
    val periodLabel: String,
    val customStartMillis: Long,
    val customEndMillis: Long,
    val totalIncome: Long,
    val totalExpense: Long,
    val netBalance: Long,
    val donutSlices: List<DonutSlice>,
    val barPoints: List<PeriodBarPoint>,
    val linePoints: List<TrendLinePoint>,
    val insights: StatsInsights,
    val periodTransactions: List<TransactionEntity>
)

sealed interface SnackbarMessage {
    data class Info(val text: String) : SnackbarMessage
    data class UndoDelete(val text: String, val deletedTx: TransactionEntity) : SnackbarMessage
}

class DuitkuViewModel(
    private val repository: DuitkuRepository
) : ViewModel() {

    private val nowCal = Calendar.getInstance()

    private val _selectedHomeYearMonth = MutableStateFlow(
        nowCal.get(Calendar.YEAR) to nowCal.get(Calendar.MONTH)
    )
    private val _transaksiFilter = MutableStateFlow(TransaksiFilterState())
    private val _statsFilter = MutableStateFlow(StatsFilterState())

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _isInitializing = MutableStateFlow(true)
    val isInitializing: StateFlow<Boolean> = _isInitializing.asStateFlow()

    private val _pinError = MutableStateFlow<String?>(null)
    val pinError: StateFlow<String?> = _pinError.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<SnackbarMessage>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<SnackbarMessage> = _snackbarEvents.asSharedFlow()

    val settingsState: StateFlow<SettingsState> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsState())

    val categories: StateFlow<List<CategoryEntity>> = repository.categoriesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val categoryMap: StateFlow<Map<String, CategoryEntity>> = combine(categories) { (list) ->
        list.associateBy { it.id }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val transactions: StateFlow<List<TransactionEntity>> = repository.transactionsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val berandaUiState: StateFlow<BerandaUiState> = combine(
        transactions,
        settingsState,
        _selectedHomeYearMonth
    ) { allTx, settings, (year, month) ->
        val monthStart = Formatters.startOfMonth(year, month)
        val monthEnd = Formatters.endOfMonth(year, month)

        val monthTx = allTx.filter { it.timestamp in monthStart..monthEnd }
        val monthlyIncome = monthTx.filter { it.txType() == TxType.INCOME }.sumOf { it.amount }
        val monthlyExpense = monthTx.filter { it.txType() == TxType.EXPENSE }.sumOf { it.amount }
        val monthlyBalance = monthlyIncome - monthlyExpense

        val totalInc = allTx.filter { it.txType() == TxType.INCOME }.sumOf { it.amount }
        val totalExp = allTx.filter { it.txType() == TxType.EXPENSE }.sumOf { it.amount }
        val cumulativeBalance = totalInc - totalExp

        val now = System.currentTimeMillis()
        val todayStart = Formatters.startOfDay(now)
        val todayEnd = Formatters.endOfDay(now)
        val todayTx = allTx.filter { it.timestamp in todayStart..todayEnd }
        val todayInc = todayTx.filter { it.txType() == TxType.INCOME }.sumOf { it.amount }
        val todayExp = todayTx.filter { it.txType() == TxType.EXPENSE }.sumOf { it.amount }

        val last7Days = (6 downTo 0).map { daysAgo ->
            val dStart = Formatters.shiftDays(todayStart, -daysAgo)
            val dEnd = Formatters.endOfDay(dStart)
            val dayItems = allTx.filter { it.timestamp in dStart..dEnd }
            DayBarPoint(
                label = Formatters.formatShortDayName(dStart),
                income = dayItems.filter { it.txType() == TxType.INCOME }.sumOf { it.amount },
                expense = dayItems.filter { it.txType() == TxType.EXPENSE }.sumOf { it.amount },
                dayMillis = dStart
            )
        }

        val recent = monthTx.sortedByDescending { it.timestamp }.take(5)

        BerandaUiState(
            selectedYear = year,
            selectedMonth = month,
            monthLabel = Formatters.formatMonthYear(year, month),
            monthlyIncome = monthlyIncome,
            monthlyExpense = monthlyExpense,
            monthlyBalance = monthlyBalance,
            cumulativeBalance = cumulativeBalance,
            showCumulativeBalance = settings.showCumulativeBalance,
            todayIncome = todayInc,
            todayExpense = todayExp,
            todayNet = todayInc - todayExp,
            monthlyBudget = settings.monthlyBudget,
            budgetAlert80Enabled = settings.budgetAlert80Enabled,
            last7Days = last7Days,
            recentTransactions = recent
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        BerandaUiState(
            selectedYear = nowCal.get(Calendar.YEAR),
            selectedMonth = nowCal.get(Calendar.MONTH),
            monthLabel = Formatters.formatMonthYear(nowCal.get(Calendar.YEAR), nowCal.get(Calendar.MONTH)),
            monthlyIncome = 0L,
            monthlyExpense = 0L,
            monthlyBalance = 0L,
            cumulativeBalance = 0L,
            showCumulativeBalance = false,
            todayIncome = 0L,
            todayExpense = 0L,
            todayNet = 0L,
            monthlyBudget = 0L,
            budgetAlert80Enabled = true,
            last7Days = emptyList(),
            recentTransactions = emptyList()
        )
    )

    val transaksiUiState: StateFlow<TransaksiUiState> = combine(
        transactions,
        _transaksiFilter,
        categoryMap
    ) { allTx, filter, catMap ->
        val monthStart = Formatters.startOfMonth(filter.selectedYear, filter.selectedMonth)
        val monthEnd = Formatters.endOfMonth(filter.selectedYear, filter.selectedMonth)

        // Calendar indicators for monthly view
        val monthTx = allTx.filter { it.timestamp in monthStart..monthEnd }
        val indicators = mutableMapOf<Int, Pair<Boolean, Boolean>>()
        val cal = Calendar.getInstance()
        monthTx.forEach { tx ->
            cal.timeInMillis = tx.timestamp
            val day = cal.get(Calendar.DAY_OF_MONTH)
            val prev = indicators[day] ?: (false to false)
            indicators[day] = if (tx.txType() == TxType.INCOME) {
                true to prev.second
            } else {
                prev.first to true
            }
        }

        // Apply base mode window
        val modeFiltered = when (filter.mode) {
            TxFilterMode.HARIAN -> {
                val dStart = Formatters.startOfDay(filter.selectedDayMillis)
                val dEnd = Formatters.endOfDay(filter.selectedDayMillis)
                allTx.filter { it.timestamp in dStart..dEnd }
            }
            TxFilterMode.BULANAN -> monthTx
            TxFilterMode.SEMUA -> allTx
        }

        // Apply search + advanced filters
        val q = filter.searchQuery.trim().lowercase()
        val fullyFiltered = modeFiltered.filter { tx ->
            val matchQuery = if (q.isEmpty()) true else {
                val catName = catMap[tx.categoryId]?.name?.lowercase().orEmpty()
                tx.title.lowercase().contains(q) ||
                    tx.note.orEmpty().lowercase().contains(q) ||
                    catName.contains(q)
            }
            val matchType = filter.typeFilter == null || tx.txType() == filter.typeFilter
            val matchCategory = filter.categoryFilterId == null || tx.categoryId == filter.categoryFilterId
            val matchRange = when {
                filter.rangeStartMillis != null && filter.rangeEndMillis != null ->
                    tx.timestamp in Formatters.startOfDay(filter.rangeStartMillis)..Formatters.endOfDay(filter.rangeEndMillis)
                filter.rangeStartMillis != null ->
                    tx.timestamp >= Formatters.startOfDay(filter.rangeStartMillis)
                filter.rangeEndMillis != null ->
                    tx.timestamp <= Formatters.endOfDay(filter.rangeEndMillis)
                else -> true
            }
            matchQuery && matchType && matchCategory && matchRange
        }

        val daySummaryIncome = fullyFiltered.filter { it.txType() == TxType.INCOME }.sumOf { it.amount }
        val daySummaryExpense = fullyFiltered.filter { it.txType() == TxType.EXPENSE }.sumOf { it.amount }

        val groups = fullyFiltered
            .groupBy { Formatters.startOfDay(it.timestamp) }
            .entries
            .sortedByDescending { it.key }
            .map { (dayStart, list) ->
                TransactionDayGroup(
                    dayMillis = dayStart,
                    headerLabel = Formatters.formatDayHeader(dayStart),
                    totalIncome = list.filter { it.txType() == TxType.INCOME }.sumOf { it.amount },
                    totalExpense = list.filter { it.txType() == TxType.EXPENSE }.sumOf { it.amount },
                    transactions = list.sortedByDescending { it.timestamp }
                )
            }

        TransaksiUiState(
            filter = filter,
            monthLabel = Formatters.formatMonthYear(filter.selectedYear, filter.selectedMonth),
            daySummaryIncome = daySummaryIncome,
            daySummaryExpense = daySummaryExpense,
            dayIndicators = indicators,
            groupedTransactions = groups,
            totalCount = fullyFiltered.size
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        TransaksiUiState(
            filter = TransaksiFilterState(),
            monthLabel = Formatters.formatMonthYear(nowCal.get(Calendar.YEAR), nowCal.get(Calendar.MONTH)),
            daySummaryIncome = 0L,
            daySummaryExpense = 0L,
            dayIndicators = emptyMap(),
            groupedTransactions = emptyList(),
            totalCount = 0
        )
    )

    val statistikUiState: StateFlow<StatistikUiState> = combine(
        transactions,
        categoryMap,
        _statsFilter
    ) { allTx, catMap, filter ->
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        val curYear = cal.get(Calendar.YEAR)
        val curMonth = cal.get(Calendar.MONTH)

        val (startMs, endMs, label) = when (filter.period) {
            StatsPeriod.MINGGU_INI -> {
                val start = Formatters.startOfCurrentWeekMonday(now)
                val end = Formatters.endOfDay(Formatters.shiftDays(start, 6))
                Triple(start, end, "Minggu Ini (${Formatters.formatMediumDate(start)} - ${Formatters.formatMediumDate(end)})")
            }
            StatsPeriod.BULAN_INI -> {
                val start = Formatters.startOfMonth(curYear, curMonth)
                val end = Formatters.endOfMonth(curYear, curMonth)
                Triple(start, end, Formatters.formatMonthYear(curYear, curMonth))
            }
            StatsPeriod.TAHUN_INI -> {
                val start = Formatters.startOfYear(curYear)
                val end = Formatters.endOfYear(curYear)
                Triple(start, end, "Tahun $curYear")
            }
            StatsPeriod.KUSTOM -> {
                val s = Formatters.startOfDay(minOf(filter.customStartMillis, filter.customEndMillis))
                val e = Formatters.endOfDay(maxOf(filter.customStartMillis, filter.customEndMillis))
                Triple(s, e, "${Formatters.formatMediumDate(s)} - ${Formatters.formatMediumDate(e)}")
            }
        }

        val periodTx = allTx.filter { it.timestamp in startMs..endMs }.sortedBy { it.timestamp }
        val totalIncome = periodTx.filter { it.txType() == TxType.INCOME }.sumOf { it.amount }
        val totalExpense = periodTx.filter { it.txType() == TxType.EXPENSE }.sumOf { it.amount }

        // Donut slices for expense categories
        val expenseTx = periodTx.filter { it.txType() == TxType.EXPENSE }
        val fallbackCat = catMap.values.firstOrNull { it.txType() == TxType.EXPENSE }
            ?: CategoryEntity("exp_other", "Lainnya", TxType.EXPENSE.name, "more", "#6B7A90", true)
        val donutSlices = if (totalExpense > 0L) {
            expenseTx.groupBy { it.categoryId }
                .map { (catId, list) ->
                    val sum = list.sumOf { it.amount }
                    val cat = catMap[catId] ?: fallbackCat
                    DonutSlice(
                        category = cat,
                        amount = sum,
                        percentage = (sum.toFloat() / totalExpense.toFloat()) * 100f
                    )
                }
                .sortedByDescending { it.amount }
        } else {
            emptyList()
        }

        // Bar chart points & Line chart points
        val barPoints: List<PeriodBarPoint>
        val linePoints: List<TrendLinePoint>

        when (filter.period) {
            StatsPeriod.TAHUN_INI -> {
                barPoints = (0..11).map { m ->
                    val mStart = Formatters.startOfMonth(curYear, m)
                    val mEnd = Formatters.endOfMonth(curYear, m)
                    val mTx = periodTx.filter { it.timestamp in mStart..mEnd }
                    PeriodBarPoint(
                        label = Formatters.formatShortMonth(m),
                        income = mTx.filter { it.txType() == TxType.INCOME }.sumOf { it.amount },
                        expense = mTx.filter { it.txType() == TxType.EXPENSE }.sumOf { it.amount }
                    )
                }
                var running = 0L
                linePoints = barPoints.map { pt ->
                    running += (pt.income - pt.expense)
                    TrendLinePoint(pt.label, running)
                }
            }
            StatsPeriod.MINGGU_INI -> {
                barPoints = (0..6).map { offset ->
                    val dStart = Formatters.shiftDays(startMs, offset)
                    val dEnd = Formatters.endOfDay(dStart)
                    val dTx = periodTx.filter { it.timestamp in dStart..dEnd }
                    PeriodBarPoint(
                        label = Formatters.formatShortDayName(dStart),
                        income = dTx.filter { it.txType() == TxType.INCOME }.sumOf { it.amount },
                        expense = dTx.filter { it.txType() == TxType.EXPENSE }.sumOf { it.amount }
                    )
                }
                var running = 0L
                linePoints = barPoints.map { pt ->
                    running += (pt.income - pt.expense)
                    TrendLinePoint(pt.label, running)
                }
            }
            StatsPeriod.BULAN_INI, StatsPeriod.KUSTOM -> {
                val daysCount = (((Formatters.startOfDay(endMs) - Formatters.startOfDay(startMs)) / 86_400_000L).toInt() + 1)
                    .coerceIn(1, 366)
                // Group into daily buckets (up to 31 days directly; if larger custom range, bucket into ~10 slices)
                if (daysCount <= 31) {
                    val daily = (0 until daysCount).map { offset ->
                        val dStart = Formatters.shiftDays(Formatters.startOfDay(startMs), offset)
                        val dEnd = Formatters.endOfDay(dStart)
                        val dTx = periodTx.filter { it.timestamp in dStart..dEnd }
                        PeriodBarPoint(
                            label = Formatters.formatDayNumber(dStart),
                            income = dTx.filter { it.txType() == TxType.INCOME }.sumOf { it.amount },
                            expense = dTx.filter { it.txType() == TxType.EXPENSE }.sumOf { it.amount }
                        )
                    }
                    barPoints = daily
                    var running = 0L
                    linePoints = daily.map { pt ->
                        running += (pt.income - pt.expense)
                        TrendLinePoint(pt.label, running)
                    }
                } else {
                    val step = (daysCount / 10).coerceAtLeast(1)
                    val buckets = mutableListOf<PeriodBarPoint>()
                    var cursor = Formatters.startOfDay(startMs)
                    while (cursor <= endMs) {
                        val bEnd = minOf(Formatters.endOfDay(Formatters.shiftDays(cursor, step - 1)), endMs)
                        val bTx = periodTx.filter { it.timestamp in cursor..bEnd }
                        buckets += PeriodBarPoint(
                            label = Formatters.formatDayNumber(cursor),
                            income = bTx.filter { it.txType() == TxType.INCOME }.sumOf { it.amount },
                            expense = bTx.filter { it.txType() == TxType.EXPENSE }.sumOf { it.amount }
                        )
                        cursor = Formatters.shiftDays(cursor, step)
                    }
                    barPoints = buckets
                    var running = 0L
                    linePoints = buckets.map { pt ->
                        running += (pt.income - pt.expense)
                        TrendLinePoint(pt.label, running)
                    }
                }
            }
        }

        // Automatic Insights
        val topSlice = donutSlices.firstOrNull()
        val effectiveDays = when (filter.period) {
            StatsPeriod.MINGGU_INI -> 7
            StatsPeriod.BULAN_INI -> cal.get(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
            StatsPeriod.TAHUN_INI -> cal.get(Calendar.DAY_OF_YEAR).coerceAtLeast(1)
            StatsPeriod.KUSTOM -> (((Formatters.startOfDay(endMs) - Formatters.startOfDay(startMs)) / 86_400_000L).toInt() + 1)
                .coerceAtLeast(1)
        }
        val dailyAvg = if (totalExpense > 0L) totalExpense / effectiveDays else 0L

        val highestDayEntry = expenseTx
            .groupBy { Formatters.startOfDay(it.timestamp) }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .maxByOrNull { it.value }

        // Month-over-Month comparison against previous month
        val (prevYear, prevMonth) = Formatters.shiftMonth(curYear, curMonth, -1)
        val prevStart = Formatters.startOfMonth(prevYear, prevMonth)
        val prevEnd = Formatters.endOfMonth(prevYear, prevMonth)
        val prevExpense = allTx.filter { it.timestamp in prevStart..prevEnd && it.txType() == TxType.EXPENSE }
            .sumOf { it.amount }
        val momPercent = if (filter.period == StatsPeriod.BULAN_INI && prevExpense > 0L) {
            (((totalExpense - prevExpense).toDouble() / prevExpense.toDouble()) * 100.0).roundToInt()
        } else {
            null
        }

        val insights = StatsInsights(
            topCategoryName = topSlice?.category?.name,
            topCategoryPercent = topSlice?.percentage?.roundToInt() ?: 0,
            dailyAverageExpense = dailyAvg,
            highestSpendDayLabel = highestDayEntry?.key?.let { Formatters.formatMediumDate(it) },
            highestSpendDayAmount = highestDayEntry?.value ?: 0L,
            momChangePercent = momPercent,
            hasTransactions = periodTx.isNotEmpty()
        )

        StatistikUiState(
            period = filter.period,
            periodLabel = label,
            customStartMillis = startMs,
            customEndMillis = endMs,
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            netBalance = totalIncome - totalExpense,
            donutSlices = donutSlices,
            barPoints = barPoints,
            linePoints = linePoints,
            insights = insights,
            periodTransactions = periodTx
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        StatistikUiState(
            period = StatsPeriod.BULAN_INI,
            periodLabel = Formatters.formatMonthYear(nowCal.get(Calendar.YEAR), nowCal.get(Calendar.MONTH)),
            customStartMillis = 0L,
            customEndMillis = 0L,
            totalIncome = 0L,
            totalExpense = 0L,
            netBalance = 0L,
            donutSlices = emptyList(),
            barPoints = emptyList(),
            linePoints = emptyList(),
            insights = StatsInsights(null, 0, 0L, null, 0L, null, false),
            periodTransactions = emptyList()
        )
    )

    init {
        viewModelScope.launch {
            repository.initializeDefaultsAndRecurring()
            val settings = repository.settingsFlow.first()
            _isUnlocked.value = settings.pinHash == null
            _isInitializing.value = false
        }
    }

    // --- PIN Lock Actions ---
    fun verifyPin(enteredPin: String) {
        val currentHash = settingsState.value.pinHash
        if (SecurityHelper.verifyPin(enteredPin, currentHash)) {
            _pinError.value = null
            _isUnlocked.value = true
        } else {
            _pinError.value = "PIN salah. Coba lagi."
        }
    }

    fun clearPinError() {
        _pinError.value = null
    }

    fun setPin(newPin: String) {
        viewModelScope.launch {
            repository.setPinHash(SecurityHelper.hashPin(newPin))
            _isUnlocked.value = true
            _snackbarEvents.emit(SnackbarMessage.Info("PIN 4 digit berhasil diaktifkan"))
        }
    }

    fun disablePin() {
        viewModelScope.launch {
            repository.setPinHash(null)
            _isUnlocked.value = true
            _snackbarEvents.emit(SnackbarMessage.Info("Kunci PIN dinonaktifkan"))
        }
    }

    // --- Beranda Actions ---
    fun shiftHomeMonth(delta: Int) {
        val (y, m) = _selectedHomeYearMonth.value
        _selectedHomeYearMonth.value = Formatters.shiftMonth(y, m, delta)
    }

    fun toggleCumulativeBalance() {
        viewModelScope.launch {
            repository.setShowCumulativeBalance(!settingsState.value.showCumulativeBalance)
        }
    }

    // --- Transaksi Filter Actions ---
    fun setTxFilterMode(mode: TxFilterMode) {
        _transaksiFilter.value = _transaksiFilter.value.copy(mode = mode)
    }

    fun selectTxDay(dayMillis: Long) {
        val cal = Calendar.getInstance().apply { timeInMillis = dayMillis }
        _transaksiFilter.value = _transaksiFilter.value.copy(
            selectedDayMillis = Formatters.startOfDay(dayMillis),
            selectedYear = cal.get(Calendar.YEAR),
            selectedMonth = cal.get(Calendar.MONTH)
        )
    }

    fun shiftTxMonth(delta: Int) {
        val cur = _transaksiFilter.value
        val (ny, nm) = Formatters.shiftMonth(cur.selectedYear, cur.selectedMonth, delta)
        _transaksiFilter.value = cur.copy(selectedYear = ny, selectedMonth = nm)
    }

    fun updateSearchQuery(query: String) {
        _transaksiFilter.value = _transaksiFilter.value.copy(searchQuery = query)
    }

    fun setTypeFilter(type: TxType?) {
        _transaksiFilter.value = _transaksiFilter.value.copy(typeFilter = type)
    }

    fun setCategoryFilter(categoryId: String?) {
        _transaksiFilter.value = _transaksiFilter.value.copy(categoryFilterId = categoryId)
    }

    fun setDateRangeFilter(startMillis: Long?, endMillis: Long?) {
        _transaksiFilter.value = _transaksiFilter.value.copy(
            rangeStartMillis = startMillis,
            rangeEndMillis = endMillis
        )
    }

    fun clearTxFilters() {
        val cur = _transaksiFilter.value
        _transaksiFilter.value = cur.copy(
            searchQuery = "",
            typeFilter = null,
            categoryFilterId = null,
            rangeStartMillis = null,
            rangeEndMillis = null
        )
    }

    // --- Transaction CRUD ---
    fun saveTransaction(
        existing: TransactionEntity?,
        type: TxType,
        amount: Long,
        categoryId: String,
        title: String,
        note: String?,
        timestamp: Long,
        recurring: RecurringType
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val tx = if (existing != null) {
                existing.copy(
                    type = type.name,
                    amount = amount,
                    categoryId = categoryId,
                    title = title.trim(),
                    note = note?.trim()?.takeIf { it.isNotEmpty() },
                    timestamp = timestamp,
                    recurring = recurring.name,
                    updatedAt = now
                )
            } else {
                TransactionEntity(
                    id = UUID.randomUUID().toString(),
                    type = type.name,
                    amount = amount,
                    categoryId = categoryId,
                    title = title.trim(),
                    note = note?.trim()?.takeIf { it.isNotEmpty() },
                    timestamp = timestamp,
                    recurring = recurring.name,
                    createdAt = now,
                    updatedAt = now
                )
            }
            repository.upsertTransaction(tx)
            if (existing == null) {
                val txCal = Calendar.getInstance().apply { timeInMillis = timestamp }
                val txYear = txCal.get(Calendar.YEAR)
                val txMonth = txCal.get(Calendar.MONTH)
                _selectedHomeYearMonth.value = txYear to txMonth
                _transaksiFilter.value = _transaksiFilter.value.copy(
                    selectedDayMillis = Formatters.startOfDay(timestamp),
                    selectedYear = txYear,
                    selectedMonth = txMonth
                )
            }
            val msg = if (existing != null) "Transaksi diperbarui" else "Transaksi tersimpan"
            _snackbarEvents.emit(SnackbarMessage.Info(msg))
        }
    }

    fun deleteTransactionWithUndo(tx: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(tx.id)
            _snackbarEvents.emit(SnackbarMessage.UndoDelete("Transaksi \"${tx.title}\" dihapus", tx))
        }
    }

    fun undoDelete(tx: TransactionEntity) {
        viewModelScope.launch {
            repository.restoreDeletedTransaction(tx)
            _snackbarEvents.emit(SnackbarMessage.Info("Transaksi dikembalikan"))
        }
    }

    // --- Statistik Actions ---
    fun setStatsPeriod(period: StatsPeriod) {
        _statsFilter.value = _statsFilter.value.copy(period = period)
    }

    fun setStatsCustomRange(startMillis: Long, endMillis: Long) {
        _statsFilter.value = _statsFilter.value.copy(
            period = StatsPeriod.KUSTOM,
            customStartMillis = startMillis,
            customEndMillis = endMillis
        )
    }

    // --- Pengaturan & Kategori Actions ---
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setMonthlyBudget(budget: Long) {
        viewModelScope.launch {
            repository.setMonthlyBudget(budget)
            _snackbarEvents.emit(
                SnackbarMessage.Info(
                    if (budget > 0) "Budget bulanan diatur ke ${Formatters.formatRupiah(budget)}"
                    else "Budget bulanan dinonaktifkan"
                )
            )
        }
    }

    fun setBudgetAlert80Enabled(enabled: Boolean) {
        viewModelScope.launch { repository.setBudgetAlert80Enabled(enabled) }
    }

    fun saveCategory(
        existing: CategoryEntity?,
        name: String,
        type: TxType,
        iconKey: String,
        colorHex: String
    ) {
        viewModelScope.launch {
            val cat = existing?.copy(
                name = name.trim(),
                iconKey = iconKey,
                colorHex = colorHex
            ) ?: CategoryEntity(
                id = "custom_${UUID.randomUUID().toString().take(8)}",
                name = name.trim(),
                type = type.name,
                iconKey = iconKey,
                colorHex = colorHex,
                isDefault = false
            )
            repository.upsertCategory(cat)
            _snackbarEvents.emit(SnackbarMessage.Info("Kategori \"${cat.name}\" disimpan"))
        }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            repository.deleteCategorySafely(category)
            _snackbarEvents.emit(SnackbarMessage.Info("Kategori dihapus. Transaksi dipindah ke Lainnya."))
        }
    }

    fun loadSampleData() {
        viewModelScope.launch {
            repository.loadSampleData()
            _snackbarEvents.emit(SnackbarMessage.Info("Data contoh berhasil dimuat"))
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            _isUnlocked.value = true
            _snackbarEvents.emit(SnackbarMessage.Info("Semua data berhasil dihapus"))
        }
    }

    suspend fun generateCsvForAll(): String = repository.exportCsv(null)
    suspend fun generateCsvForPeriod(txs: List<TransactionEntity>): String = repository.exportCsv(txs)
    suspend fun generateBackupJson(): String = repository.exportBackupJson()

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            val result = repository.importBackupJson(rawJson)
            result.onSuccess { count ->
                _snackbarEvents.emit(SnackbarMessage.Info("Berhasil memulihkan $count transaksi"))
            }.onFailure { err ->
                _snackbarEvents.emit(
                    SnackbarMessage.Info("Gagal impor: ${err.message ?: "File tidak valid"}")
                )
            }
        }
    }

    fun showMessage(text: String) {
        viewModelScope.launch { _snackbarEvents.emit(SnackbarMessage.Info(text)) }
    }

    class Factory(private val repository: DuitkuRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DuitkuViewModel(repository) as T
        }
    }
}
