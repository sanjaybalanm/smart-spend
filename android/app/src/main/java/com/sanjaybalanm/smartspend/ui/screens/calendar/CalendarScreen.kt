package com.sanjaybalanm.smartspend.ui.screens.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sanjaybalanm.smartspend.data.ExpenseItem
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    onNavigateBack: () -> Unit,
    viewModel: CalendarViewModel = viewModel()
) {
    val currentMonthExpenses by viewModel.currentMonthExpenses.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val selectedDateExpenses by viewModel.selectedDateExpenses.collectAsState()
    val displayMonth by viewModel.displayMonth.collectAsState()
    val displayYear by viewModel.displayYear.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Spending Calendar") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF8F9FA))
                .padding(paddingValues)
        ) {
            // Month Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { viewModel.previousMonth() }) {
                    Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Previous Month")
                }
                
                Text(
                    text = "${getMonthName(displayMonth)} $displayYear",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                
                IconButton(onClick = { viewModel.nextMonth() }) {
                    Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Next Month")
                }
            }

            // Summary Stats
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatBox("Total Spent", "₹${currentMonthExpenses.sumOf { it.amount }}")
                StatBox("Transactions", "${currentMonthExpenses.size}")
            }

            // Days of week header
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                listOf("S", "M", "T", "W", "T", "F", "S").forEach { day ->
                    Text(
                        text = day,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold,
                        color = Color.Gray
                    )
                }
            }

            // Calendar Grid
            val daysInMonth = getDaysInMonth(displayMonth, displayYear)
            val firstDayOfWeek = getFirstDayOfWeek(displayMonth, displayYear)
            
            Column(modifier = Modifier.padding(16.dp)) {
                var dayCounter = 1
                for (row in 0..5) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (col in 0..6) {
                            if (row == 0 && col < firstDayOfWeek) {
                                Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                            } else if (dayCounter <= daysInMonth) {
                                val currentDay = dayCounter
                                val cal = Calendar.getInstance().apply {
                                    set(Calendar.YEAR, displayYear)
                                    set(Calendar.MONTH, displayMonth)
                                    set(Calendar.DAY_OF_MONTH, currentDay)
                                }
                                val dayExpenses = viewModel.getExpensesForDay(currentDay)
                                val totalSpent = dayExpenses.sumOf { it.amount }
                                
                                val isSelected = selectedDate.get(Calendar.DAY_OF_MONTH) == currentDay &&
                                                selectedDate.get(Calendar.MONTH) == displayMonth &&
                                                selectedDate.get(Calendar.YEAR) == displayYear

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .padding(2.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) Color(0xFF6200EA).copy(alpha = 0.2f) else Color.Transparent)
                                        .clickable { viewModel.selectDate(cal) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = currentDay.toString(),
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) Color(0xFF6200EA) else Color.Black
                                        )
                                        if (totalSpent > 0) {
                                            val indicatorSize = when {
                                                totalSpent < 100 -> 4.dp
                                                totalSpent < 500 -> 6.dp
                                                else -> 8.dp
                                            }
                                            val indicatorColor = when {
                                                totalSpent < 100 -> Color.Green
                                                totalSpent < 500 -> Color(0xFFFFA000)
                                                else -> Color.Red
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(indicatorSize)
                                                    .background(indicatorColor, CircleShape)
                                            )
                                        }
                                    }
                                }
                                dayCounter++
                            } else {
                                Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                            }
                        }
                    }
                    if (dayCounter > daysInMonth) break
                }
            }

            Divider()

            // Selected Day Details
            val selectedDateFormatted = SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault()).format(selectedDate.time)
            
            if (selectedDateExpenses.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("No spending recorded on", color = Color.Gray)
                        Text(selectedDateFormatted, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp)
                ) {
                    item {
                        Text(selectedDateFormatted, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total: ₹${selectedDateExpenses.sumOf { it.amount }}")
                            Text("${selectedDateExpenses.size} Transactions")
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                    items(selectedDateExpenses.sortedBy { it.time }) { expense ->
                        TransactionRow(expense)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun StatBox(title: String, value: String) {
    Card(
        modifier = Modifier.width(140.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, color = Color.Gray, fontSize = 12.sp)
            Text(value, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF6200EA))
        }
    }
}

@Composable
fun TransactionRow(expense: ExpenseItem) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Color(0xFFE8EAF6), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(expense.icon, contentDescription = null, tint = Color(0xFF6200EA))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(expense.title, fontWeight = FontWeight.Bold)
                Text("${expense.category} • ${expense.time}", color = Color.Gray, fontSize = 12.sp)
            }
            Text("₹${expense.amount}", fontWeight = FontWeight.Bold, color = Color.Red)
        }
    }
}

fun getMonthName(month: Int): String {
    val cal = Calendar.getInstance()
    cal.set(Calendar.MONTH, month)
    return SimpleDateFormat("MMMM", Locale.getDefault()).format(cal.time)
}

fun getDaysInMonth(month: Int, year: Int): Int {
    val cal = Calendar.getInstance()
    cal.set(Calendar.YEAR, year)
    cal.set(Calendar.MONTH, month)
    return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
}

fun getFirstDayOfWeek(month: Int, year: Int): Int {
    val cal = Calendar.getInstance()
    cal.set(Calendar.YEAR, year)
    cal.set(Calendar.MONTH, month)
    cal.set(Calendar.DAY_OF_MONTH, 1)
    return cal.get(Calendar.DAY_OF_WEEK) - 1 // 0-based for my loop
}
