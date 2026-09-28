package com.sanjaybalanm.smartspend.ui.screens.analytics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sanjaybalanm.smartspend.data.ExpenseItem
import com.sanjaybalanm.smartspend.data.local.CategoryTotal
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    onNavigateBack: () -> Unit,
    viewModel: AnalyticsViewModel = viewModel()
) {
    val selectedFilter by viewModel.selectedFilter.collectAsState()
    val totalSpent by viewModel.totalSpent.collectAsState()
    val prevTotalSpent by viewModel.prevTotalSpent.collectAsState()
    val transactionCount by viewModel.transactionCount.collectAsState()
    val dailyAverage by viewModel.dailyAverage.collectAsState()
    val averageTransaction by viewModel.averageTransaction.collectAsState()
    val highestExpense by viewModel.highestExpense.collectAsState()
    val highestSpendingDay by viewModel.highestSpendingDay.collectAsState()
    val categoryTotals by viewModel.categoryTotals.collectAsState()
    val trendData by viewModel.trendData.collectAsState()
    val weekendVsWeekday by viewModel.weekendVsWeekday.collectAsState()
    val timeOfDayStats by viewModel.timeOfDayStats.collectAsState()
    val topCategoryTrend by viewModel.topCategoryTrend.collectAsState()
    val heatmapData by viewModel.heatmapData.collectAsState()
    val aiSummary by viewModel.aiSummary.collectAsState()
    val budgetProgress by viewModel.budgetProgress.collectAsState()
    val savingRecommendations by viewModel.savingRecommendations.collectAsState()
    val isApiLoading by viewModel.isApiLoading.collectAsState()

    var showFilterMenu by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Analytics", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Box {
                        TextButton(onClick = { showFilterMenu = true }) {
                            Text(selectedFilter.displayName, color = MaterialTheme.colorScheme.onSurface)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(expanded = showFilterMenu, onDismissRequest = { showFilterMenu = false }) {
                            DateRangeFilter.values().forEach { filter ->
                                DropdownMenuItem(
                                    text = { Text(filter.displayName) },
                                    onClick = { 
                                        viewModel.setFilter(filter)
                                        showFilterMenu = false 
                                    }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        if (transactionCount == 0) {
            EmptyAnalyticsState(Modifier.padding(paddingValues))
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFF3F4F6))
                    .padding(paddingValues)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    SummaryRow(totalSpent, prevTotalSpent, transactionCount, dailyAverage)
                }
                
                item {
                    if (budgetProgress != null && budgetProgress!!.budget_limit > 0) {
                        BudgetCard(budgetProgress!!, aiSummary)
                    }
                }

                item {
                    TrendCard(trendData, selectedFilter)
                }

                item {
                    if (categoryTotals.isNotEmpty()) {
                        CategoryBreakdownCard(categoryTotals)
                        Spacer(modifier = Modifier.height(16.dp))
                        CategoryTrendCard(topCategoryTrend)
                    }
                }

                item {
                    TopSpendingCard(highestExpense, highestSpendingDay, categoryTotals.firstOrNull())
                }

                item {
                    SpendingPatternsCard(weekendVsWeekday, timeOfDayStats)
                }

                item {
                    HeatmapCard(heatmapData)
                }

                item {
                    if (isApiLoading) {
                        CircularProgressIndicator(modifier = Modifier.padding(16.dp))
                    } else {
                        AiInsightsCard(aiSummary, savingRecommendations)
                    }
                }
                
                item {
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }
    }
}

@Composable
fun EmptyAnalyticsState(modifier: Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(64.dp), tint = Color.LightGray)
        Spacer(modifier = Modifier.height(16.dp))
        Text("Your spending insights will appear here.", fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(8.dp))
        Text("Add your first expense to start analyzing your spending.", color = Color.Gray, textAlign = TextAlign.Center)
    }
}

@Composable
fun SummaryRow(totalSpent: Double, prevTotalSpent: Double, count: Int, average: Double) {
    val percentChange = if (prevTotalSpent > 0) ((totalSpent - prevTotalSpent) / prevTotalSpent) * 100 else 0.0
    val trendColor = if (percentChange > 0) Color(0xFFF44336) else Color(0xFF4CAF50)
    val trendIcon = if (percentChange > 0) "↑" else "↓"
    val changeText = if (prevTotalSpent > 0) "$trendIcon ${String.format("%.1f", abs(percentChange))}% vs prev" else "No prev data"

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        // Total Spent Card
        Card(
            modifier = Modifier.weight(1.5f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Total Spent", color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f), fontSize = 12.sp)
                Text("₹${String.format("%.0f", totalSpent)}", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(changeText, fontSize = 10.sp, color = if (prevTotalSpent > 0) Color.White else Color.White.copy(alpha=0.6f))
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Transactions", fontSize = 11.sp, color = Color.Gray)
                    Text("$count", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Daily Avg", fontSize = 11.sp, color = Color.Gray)
                    Text("₹${String.format("%.0f", average)}", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun BudgetCard(progress: com.sanjaybalanm.smartspend.data.api.BudgetProgressResponseDto, aiSummary: com.sanjaybalanm.smartspend.data.api.AiSummaryResponseDto?) {
    val pct = (progress.percentage * 100).coerceAtMost(100.0)
    val color = when {
        pct < 50 -> Color(0xFF4CAF50)
        pct < 85 -> Color(0xFFFFC107)
        else -> Color(0xFFF44336)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Budget Status", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Spent", color = Color.Gray, fontSize = 12.sp)
                    Text("₹${String.format("%.0f", progress.total_spent)}", fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Remaining", color = Color.Gray, fontSize = 12.sp)
                    Text("₹${String.format("%.0f", progress.remaining)}", fontWeight = FontWeight.Bold)
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = (pct / 100).toFloat(),
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = color,
                trackColor = Color.LightGray.copy(alpha = 0.5f)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${String.format("%.1f", pct)}% Used", fontSize = 10.sp, color = Color.Gray)
                Text("Limit: ₹${String.format("%.0f", progress.budget_limit)}", fontSize = 10.sp, color = Color.Gray)
            }
            
            if (aiSummary != null && aiSummary.highest_expense > 0) {
                Divider(modifier = Modifier.padding(vertical = 12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("PREDICTED", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(4.dp)).padding(horizontal=4.dp, vertical=2.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(aiSummary.recommendation, fontSize = 12.sp, color = Color.DarkGray)
                }
            }
        }
    }
}

@Composable
fun TrendCard(data: List<TrendDataPoint>, filter: DateRangeFilter) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Spending Trend", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(16.dp))
            
            if (data.isEmpty()) {
                Text("Not enough data to show trend.", color = Color.Gray)
            } else {
                val scrollState = rememberScrollState()
                val maxVal = data.maxOfOrNull { it.value } ?: 1.0
                
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(scrollState), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
                    data.forEach { point ->
                        val heightPct = (point.value / maxVal).toFloat().coerceIn(0f, 1f)
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(bottom = 4.dp)) {
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .height(120.dp),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight(heightPct)
                                        .background(if (point.value == 0.0) Color.Transparent else MaterialTheme.colorScheme.primary, RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(point.label, fontSize = 10.sp, color = Color.Gray, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryBreakdownCard(totals: List<CategoryTotal>) {
    val totalSum = totals.sumOf { it.total }
    val colors = listOf(Color(0xFF6200EA), Color(0xFF03DAC5), Color(0xFFFFB300), Color(0xFFE91E63), Color(0xFF3F51B5), Color(0xFF4CAF50))

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Category Breakdown", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                // Donut Chart
                Box(modifier = Modifier.size(120.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        var startAngle = -90f
                        totals.forEachIndexed { index, entry ->
                            val sweepAngle = ((entry.total / totalSum) * 360f).toFloat()
                            drawArc(
                                color = colors[index % colors.size],
                                startAngle = startAngle,
                                sweepAngle = sweepAngle,
                                useCenter = false,
                                style = Stroke(width = 30f, cap = StrokeCap.Round)
                            )
                            startAngle += sweepAngle
                        }
                    }
                }
                
                Spacer(modifier = Modifier.width(24.dp))
                
                // List
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    totals.take(4).forEachIndexed { index, entry ->
                        val pct = ((entry.total / totalSum) * 100).toInt()
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(12.dp).background(colors[index % colors.size], CircleShape))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(entry.category, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("₹${String.format("%.0f", entry.total)} ($pct%)", fontSize = 10.sp, color = Color.Gray)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryTrendCard(trend: Pair<CategoryTotal, Double>?) {
    if (trend == null) return
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Category Trend", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(trend.first.category, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("Top Category", fontSize = 12.sp, color = Color.Gray)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("₹${String.format("%.0f", trend.first.total)}", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    val changeColor = if (trend.second > 0) Color(0xFFF44336) else Color(0xFF4CAF50)
                    val sign = if (trend.second > 0) "+" else ""
                    Text("$sign${String.format("%.1f", trend.second)}% vs Prev", fontSize = 12.sp, color = changeColor)
                }
            }
        }
    }
}

@Composable
fun TopSpendingCard(highestExpense: ExpenseItem?, highestSpendingDay: Pair<String, Double>?, topCategory: CategoryTotal?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Top Spending", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(16.dp))
            
            if (topCategory != null) {
                TopStatRow("Top Category", topCategory.category, "₹${String.format("%.0f", topCategory.total)}")
                Divider(modifier = Modifier.padding(vertical = 8.dp))
            }
            if (highestSpendingDay != null) {
                TopStatRow("Highest Spending Day", highestSpendingDay.first, "₹${String.format("%.0f", highestSpendingDay.second)}")
                Divider(modifier = Modifier.padding(vertical = 8.dp))
            }
            if (highestExpense != null) {
                TopStatRow("Largest Expense", highestExpense.title, "₹${String.format("%.0f", highestExpense.amount)}")
            }
        }
    }
}

@Composable
fun TopStatRow(label: String, value: String, amount: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column {
            Text(label, fontSize = 12.sp, color = Color.Gray)
            Text(value, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
        Text(amount, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
fun SpendingPatternsCard(weekendVsWeekday: Pair<Double, Double>, timeOfDayStats: TimeOfDayStats) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Spending Patterns", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(16.dp))
            
            // Weekday vs Weekend
            val weekday = weekendVsWeekday.first
            val weekend = weekendVsWeekday.second
            val total = weekday + weekend
            if (total > 0) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Weekdays", fontSize = 12.sp, color = Color.Gray)
                        Text("₹${String.format("%.0f", weekday)}", fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Weekends", fontSize = 12.sp, color = Color.Gray)
                        Text("₹${String.format("%.0f", weekend)}", fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = (weekday / total).toFloat(),
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = Color(0xFF2196F3),
                    trackColor = Color(0xFFFF9800)
                )
            }
            
            Divider(modifier = Modifier.padding(vertical = 16.dp))
            
            // Time of Day
            Text("Time of Day", fontSize = 12.sp, color = Color.Gray)
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TimeStat("Morning", timeOfDayStats.morning, "6A-12P")
                TimeStat("Afternoon", timeOfDayStats.afternoon, "12P-5P")
                TimeStat("Evening", timeOfDayStats.evening, "5P-9P")
                TimeStat("Night", timeOfDayStats.night, "9P-6A")
            }
        }
    }
}

@Composable
fun TimeStat(label: String, amount: Double, time: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Text("₹${String.format("%.0f", amount)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
        Text(time, fontSize = 8.sp, color = Color.Gray)
    }
}

@Composable
fun HeatmapCard(heatmapData: List<TrendDataPoint>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("30-Day Spending Intensity", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(16.dp))
            if (heatmapData.isEmpty()) {
                Text("No data.", color = Color.Gray)
            } else {
                val maxVal = heatmapData.maxOfOrNull { it.value } ?: 1.0
                // Simple Grid using LazyRow or just Rows
                // 30 days is about 4.2 weeks. We can just draw a horizontal scrolling row of 7 columns
                val scrollState = rememberScrollState()
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(scrollState), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    val chunked = heatmapData.chunked(7)
                    chunked.forEach { week ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            week.forEach { day ->
                                val intensity = if (day.value == 0.0) 0f else (day.value / maxVal).toFloat().coerceIn(0.2f, 1f)
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .background(
                                            if (day.value == 0.0) Color.LightGray.copy(alpha=0.3f) else MaterialTheme.colorScheme.primary.copy(alpha = intensity),
                                            RoundedCornerShape(2.dp)
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AiInsightsCard(aiSummary: com.sanjaybalanm.smartspend.data.api.AiSummaryResponseDto?, savings: com.sanjaybalanm.smartspend.data.api.AiSavingRecommendationsResponseDto?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("✨", fontSize = 20.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("AI Analytics Summary", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
            }
            Spacer(modifier = Modifier.height(12.dp))
            
            if (aiSummary != null) {
                Text(aiSummary.summary, color = MaterialTheme.colorScheme.onTertiaryContainer, fontSize = 14.sp)
            } else {
                Text("AI summary temporarily unavailable.", color = MaterialTheme.colorScheme.onTertiaryContainer, fontSize = 14.sp)
            }
            
            if (savings != null && savings.recommendations.isNotEmpty()) {
                Divider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha=0.2f))
                Text("Potential Savings: ₹${String.format("%.0f", savings.total_potential_saving)}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
                Spacer(modifier = Modifier.height(8.dp))
                savings.recommendations.take(2).forEach { rec ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Cut back on ${rec.category}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onTertiaryContainer)
                        Text("Save ₹${String.format("%.0f", rec.potential_saving)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                    }
                }
            }
        }
    }
}
