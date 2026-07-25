package com.sanjaybalanm.smartspend.ui.screens.analytics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import com.sanjaybalanm.smartspend.data.ExpenseRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(onNavigateBack: () -> Unit) {
    val expenses by ExpenseRepository.expenses.collectAsState()

    // Group expenses by category
    val categoryTotals = expenses.groupBy { 
        when(it.icon.name) {
            "Filled.ShoppingCart" -> "Food/Shopping"
            "Filled.LocationOn" -> "Transport"
            else -> "Other"
        }
    }.mapValues { it.value.sumOf { exp -> exp.amount } }

    val totalSpent = categoryTotals.values.sum()

    val colors = listOf(
        Color(0xFF6200EA), // Deep purple
        Color(0xFF03DAC5), // Teal
        Color(0xFFFFB300)  // Amber
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Analytics", fontWeight = FontWeight.Bold) },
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
                .background(Color(0xFFF3F4F6))
                .padding(paddingValues)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Total Spent", color = Color.Gray, fontSize = 16.sp)
                    Text("₹${String.format("%.2f", totalSpent)}", fontSize = 36.sp, fontWeight = FontWeight.ExtraBold)

                    Spacer(modifier = Modifier.height(32.dp))

                    if (totalSpent > 0) {
                        // Simple Pie Chart
                        Box(contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.size(200.dp)) {
                                var startAngle = -90f
                                categoryTotals.entries.forEachIndexed { index, entry ->
                                    val sweepAngle = ((entry.value / totalSpent) * 360f).toFloat()
                                    drawArc(
                                        color = colors[index % colors.size],
                                        startAngle = startAngle,
                                        sweepAngle = sweepAngle,
                                        useCenter = false,
                                        style = Stroke(width = 40f, cap = StrokeCap.Round)
                                    )
                                    startAngle += sweepAngle
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(32.dp))

                        // Legend
                        categoryTotals.entries.forEachIndexed { index, entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .background(colors[index % colors.size], RoundedCornerShape(4.dp))
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(entry.key, fontWeight = FontWeight.Medium)
                                }
                                Text("₹${String.format("%.2f", entry.value)}", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Text("No data to analyze yet!", color = Color.Gray)
                    }
                }
            }
        }
    }
}
