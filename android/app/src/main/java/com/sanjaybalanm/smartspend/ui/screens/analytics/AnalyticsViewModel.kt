package com.sanjaybalanm.smartspend.ui.screens.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sanjaybalanm.smartspend.data.ExpenseItem
import com.sanjaybalanm.smartspend.data.ExpenseRepository
import com.sanjaybalanm.smartspend.data.local.CategoryTotal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar
import java.text.SimpleDateFormat
import java.util.Locale

enum class DateRangeFilter(val displayName: String) {
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month"),
    LAST_MONTH("Last Month"),
    LAST_3_MONTHS("Last 3 Months"),
    THIS_YEAR("This Year"),
    ALL_TIME("All Time")
}

data class TimeRange(val startMs: Long, val endMs: Long)

data class TrendDataPoint(
    val label: String,
    val value: Double
)

data class TimeOfDayStats(
    val morning: Double, // 6 AM - 12 PM
    val afternoon: Double, // 12 PM - 5 PM
    val evening: Double, // 5 PM - 9 PM
    val night: Double // 9 PM - 6 AM
)

class AnalyticsViewModel : ViewModel() {

    private val _selectedFilter = MutableStateFlow(DateRangeFilter.THIS_MONTH)
    val selectedFilter = _selectedFilter.asStateFlow()

    fun setFilter(filter: DateRangeFilter) {
        _selectedFilter.value = filter
    }

    // A flow that emits the TimeRange (start/end milliseconds) for the currently selected filter
    private val timeRangeFlow = _selectedFilter.map { calculateTimeRange(it) }

    // A flow that emits the TimeRange for the PREVIOUS period (for comparison)
    private val prevTimeRangeFlow = _selectedFilter.map { calculatePreviousTimeRange(it) }

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentExpenses: StateFlow<List<ExpenseItem>> = timeRangeFlow
        .flatMapLatest { range -> ExpenseRepository.getExpensesByDateRange(range.startMs, range.endMs) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val totalSpent: StateFlow<Double> = timeRangeFlow
        .flatMapLatest { range -> ExpenseRepository.getTotalSpentInDateRange(range.startMs, range.endMs) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val prevTotalSpent: StateFlow<Double> = prevTimeRangeFlow
        .flatMapLatest { range -> ExpenseRepository.getTotalSpentInDateRange(range.startMs, range.endMs) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val transactionCount: StateFlow<Int> = timeRangeFlow
        .flatMapLatest { range -> ExpenseRepository.getTransactionCount(range.startMs, range.endMs) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val highestExpense: StateFlow<ExpenseItem?> = timeRangeFlow
        .flatMapLatest { range -> ExpenseRepository.getHighestExpense(range.startMs, range.endMs) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val categoryTotals: StateFlow<List<CategoryTotal>> = timeRangeFlow
        .flatMapLatest { range -> ExpenseRepository.getCategoryTotals(range.startMs, range.endMs) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Complex Aggregations done on Dispatchers.Default ---

    val dailyAverage: StateFlow<Double> = combine(totalSpent, timeRangeFlow) { total, range ->
        if (total == 0.0) return@combine 0.0
        val days = ((range.endMs - range.startMs) / (1000 * 60 * 60 * 24)).coerceAtLeast(1)
        total / days
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val averageTransaction: StateFlow<Double> = combine(totalSpent, transactionCount) { total, count ->
        if (count == 0) 0.0 else total / count
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val highestSpendingDay: StateFlow<Pair<String, Double>?> = currentExpenses.map { expenses ->
        if (expenses.isEmpty()) return@map null
        
        val sdf = SimpleDateFormat("EEE, MMM dd", Locale.getDefault())
        val groupedByDay = expenses.groupBy { 
            val cal = Calendar.getInstance().apply { timeInMillis = it.date }
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            cal.timeInMillis
        }
        
        val maxDay = groupedByDay.maxByOrNull { it.value.sumOf { e -> e.amount } }
        maxDay?.let {
            sdf.format(java.util.Date(it.key)) to it.value.sumOf { e -> e.amount }
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val trendData: StateFlow<List<TrendDataPoint>> = combine(currentExpenses, _selectedFilter) { expenses, filter ->
        if (expenses.isEmpty()) return@combine emptyList()
        
        when (filter) {
            DateRangeFilter.THIS_WEEK, DateRangeFilter.THIS_MONTH, DateRangeFilter.LAST_MONTH -> {
                // Daily grouping
                val sdf = SimpleDateFormat("MMM dd", Locale.getDefault())
                val grouped = expenses.groupBy { 
                    val cal = Calendar.getInstance().apply { timeInMillis = it.date }
                    cal.set(Calendar.HOUR_OF_DAY, 0)
                    cal.set(Calendar.MINUTE, 0)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    cal.timeInMillis
                }.mapValues { it.value.sumOf { e -> e.amount } }
                
                grouped.entries.sortedBy { it.key }.map { 
                    TrendDataPoint(sdf.format(java.util.Date(it.key)), it.value)
                }
            }
            DateRangeFilter.LAST_3_MONTHS, DateRangeFilter.THIS_YEAR -> {
                // Monthly grouping
                val sdf = SimpleDateFormat("MMM yyyy", Locale.getDefault())
                val grouped = expenses.groupBy {
                    val cal = Calendar.getInstance().apply { timeInMillis = it.date }
                    cal.set(Calendar.DAY_OF_MONTH, 1)
                    cal.set(Calendar.HOUR_OF_DAY, 0)
                    cal.set(Calendar.MINUTE, 0)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    cal.timeInMillis
                }.mapValues { it.value.sumOf { e -> e.amount } }
                
                grouped.entries.sortedBy { it.key }.map { 
                    TrendDataPoint(sdf.format(java.util.Date(it.key)), it.value)
                }
            }
            DateRangeFilter.ALL_TIME -> {
                // Yearly grouping
                val sdf = SimpleDateFormat("yyyy", Locale.getDefault())
                val grouped = expenses.groupBy {
                    val cal = Calendar.getInstance().apply { timeInMillis = it.date }
                    cal.set(Calendar.DAY_OF_YEAR, 1)
                    cal.set(Calendar.HOUR_OF_DAY, 0)
                    cal.set(Calendar.MINUTE, 0)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    cal.timeInMillis
                }.mapValues { it.value.sumOf { e -> e.amount } }
                
                grouped.entries.sortedBy { it.key }.map { 
                    TrendDataPoint(sdf.format(java.util.Date(it.key)), it.value)
                }
            }
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val weekendVsWeekday: StateFlow<Pair<Double, Double>> = currentExpenses.map { expenses ->
        var weekdayTotal = 0.0
        var weekendTotal = 0.0
        
        expenses.forEach { exp ->
            val cal = Calendar.getInstance().apply { timeInMillis = exp.date }
            val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
            if (dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY) {
                weekendTotal += exp.amount
            } else {
                weekdayTotal += exp.amount
            }
        }
        Pair(weekdayTotal, weekendTotal)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Pair(0.0, 0.0))

    val timeOfDayStats: StateFlow<TimeOfDayStats> = currentExpenses.map { expenses ->
        var m = 0.0; var a = 0.0; var e = 0.0; var n = 0.0
        
        expenses.forEach { exp ->
            val cal = Calendar.getInstance().apply { timeInMillis = exp.date }
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            
            when (hour) {
                in 6..11 -> m += exp.amount
                in 12..16 -> a += exp.amount
                in 17..20 -> e += exp.amount
                else -> n += exp.amount
            }
        }
        TimeOfDayStats(m, a, e, n)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TimeOfDayStats(0.0, 0.0, 0.0, 0.0))

    private fun calculateTimeRange(filter: DateRangeFilter): TimeRange {
        val cal = Calendar.getInstance()
        val end = System.currentTimeMillis()
        
        val start = when (filter) {
            DateRangeFilter.THIS_WEEK -> {
                cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
                cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis
            }
            DateRangeFilter.THIS_MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis
            }
            DateRangeFilter.LAST_MONTH -> {
                cal.add(Calendar.MONTH, -1)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis
            }
            DateRangeFilter.LAST_3_MONTHS -> {
                cal.add(Calendar.MONTH, -3)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis
            }
            DateRangeFilter.THIS_YEAR -> {
                cal.set(Calendar.DAY_OF_YEAR, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis
            }
            DateRangeFilter.ALL_TIME -> 0L
        }
        
        // For LAST_MONTH, end time shouldn't be now, it should be end of last month
        val finalEnd = if (filter == DateRangeFilter.LAST_MONTH) {
            val endCal = Calendar.getInstance()
            endCal.set(Calendar.DAY_OF_MONTH, 1)
            endCal.add(Calendar.DAY_OF_MONTH, -1)
            endCal.set(Calendar.HOUR_OF_DAY, 23); endCal.set(Calendar.MINUTE, 59); endCal.set(Calendar.SECOND, 59); endCal.set(Calendar.MILLISECOND, 999)
            endCal.timeInMillis
        } else {
            end
        }
        
        return TimeRange(start, finalEnd)
    }

    private fun calculatePreviousTimeRange(filter: DateRangeFilter): TimeRange {
        val currentRange = calculateTimeRange(filter)
        val diff = currentRange.endMs - currentRange.startMs
        return TimeRange(currentRange.startMs - diff - 1, currentRange.startMs - 1)
    }

    val topCategoryTrend: StateFlow<Pair<CategoryTotal, Double>?> = combine(categoryTotals, prevTimeRangeFlow) { totals, prevRange ->
        val topCategory = totals.firstOrNull() ?: return@combine null
        val prevTotal = ExpenseRepository.getCategoryTotals(prevRange.startMs, prevRange.endMs).first().find { it.category == topCategory.category }?.total ?: 0.0
        val change = if (prevTotal > 0) ((topCategory.total - prevTotal) / prevTotal) * 100 else 100.0
        Pair(topCategory, change)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val heatmapData: StateFlow<List<TrendDataPoint>> = _selectedFilter.flatMapLatest { filter ->
        // Heatmap always shows the last 30 days to fill a small grid
        val end = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -30) }
        val start = cal.timeInMillis
        ExpenseRepository.getExpensesByDateRange(start, end).map { expenses ->
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val grouped = expenses.groupBy { 
                val c = Calendar.getInstance().apply { timeInMillis = it.date }
                c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
                c.timeInMillis
            }.mapValues { it.value.sumOf { e -> e.amount } }
            
            val daysList = mutableListOf<TrendDataPoint>()
            val c = Calendar.getInstance().apply { timeInMillis = start }
            while (c.timeInMillis <= end) {
                val sum = grouped[c.timeInMillis] ?: 0.0
                daysList.add(TrendDataPoint(sdf.format(c.time), sum))
                c.add(Calendar.DAY_OF_YEAR, 1)
            }
            daysList
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _aiSummary = MutableStateFlow<com.sanjaybalanm.smartspend.data.api.AiSummaryResponseDto?>(null)
    val aiSummary = _aiSummary.asStateFlow()

    private val _budgetProgress = MutableStateFlow<com.sanjaybalanm.smartspend.data.api.BudgetProgressResponseDto?>(null)
    val budgetProgress = _budgetProgress.asStateFlow()

    private val _savingRecommendations = MutableStateFlow<com.sanjaybalanm.smartspend.data.api.AiSavingRecommendationsResponseDto?>(null)
    val savingRecommendations = _savingRecommendations.asStateFlow()

    private val _isApiLoading = MutableStateFlow(false)
    val isApiLoading = _isApiLoading.asStateFlow()

    init {
        viewModelScope.launch {
            _selectedFilter.collectLatest { filter ->
                fetchApiData(filter)
            }
        }
    }

    private suspend fun fetchApiData(filter: DateRangeFilter) {
        _isApiLoading.value = true
        val periodString = when(filter) {
            DateRangeFilter.THIS_WEEK -> "weekly"
            DateRangeFilter.THIS_MONTH -> "monthly"
            DateRangeFilter.THIS_YEAR -> "yearly"
            else -> "monthly"
        }
        try {
            _aiSummary.value = com.sanjaybalanm.smartspend.data.api.RetrofitClient.api.getSummary(periodString)
            _budgetProgress.value = com.sanjaybalanm.smartspend.data.api.RetrofitClient.api.getBudgetProgress()
            _savingRecommendations.value = com.sanjaybalanm.smartspend.data.api.RetrofitClient.api.getSavingRecommendations()
        } catch (e: Exception) {
            e.printStackTrace()
            // FALLBACK: Offline or Backend down
            _aiSummary.value = com.sanjaybalanm.smartspend.data.api.AiSummaryResponseDto(
                summary = "Offline Insight: Connect to the internet for cloud AI analysis.",
                top_category = "N/A",
                highest_expense = 0.0,
                budget_usage_percent = 0.0,
                recommendation = "Sync data for detailed insights.",
                potential_savings = 0.0
            )
            val fallbackSpent = totalSpent.value
            val fallbackBudget = ExpenseRepository.budgetLimit.value
            _budgetProgress.value = com.sanjaybalanm.smartspend.data.api.BudgetProgressResponseDto(
                total_spent = fallbackSpent,
                budget_limit = fallbackBudget,
                percentage = if(fallbackBudget>0) (fallbackSpent/fallbackBudget)*100 else 0.0,
                remaining = fallbackBudget - fallbackSpent,
                month = "Current",
                year = Calendar.getInstance().get(Calendar.YEAR)
            )
            _savingRecommendations.value = null
        } finally {
            _isApiLoading.value = false
        }
    }
}
