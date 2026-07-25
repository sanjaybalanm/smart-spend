package com.sanjaybalanm.smartspend.ui.screens.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sanjaybalanm.smartspend.data.ExpenseItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToAddExpense: () -> Unit,
    onNavigateToAnalytics: () -> Unit,
    viewModel: HomeViewModel = viewModel()
) {
    val expenses by viewModel.expenses.collectAsState()
    val totalSpent by viewModel.totalSpent.collectAsState()
    val budgetProgress by viewModel.budgetProgress.collectAsState()

    // Smooth animation for progress bar
    val animatedProgress by animateFloatAsState(
        targetValue = budgetProgress,
        animationSpec = tween(durationMillis = 1000)
    )

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToAddExpense,
                containerColor = Color(0xFF6200EA), // Deep purple
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp),
                elevation = FloatingActionButtonDefaults.elevation(8.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Expense", modifier = Modifier.size(28.dp))
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF3F4F6)) // Light gray background
                .padding(paddingValues)
        ) {
            // Premium Gradient Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFF6200EA), Color(0xFF3700B3))
                        ),
                        shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
                    )
                    .padding(24.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Dashboard",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        IconButton(onClick = onNavigateToAnalytics) {
                            Icon(Icons.Default.Info, contentDescription = "Analytics", tint = Color.White)
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))

                    Text("Total Spent This Month", color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
                    Text("₹${String.format("%.2f", totalSpent)}", fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    var showBudgetDialog by remember { mutableStateOf(false) }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showBudgetDialog = true }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Monthly Budget (Tap to edit)", fontSize = 12.sp, color = Color.White.copy(alpha = 0.8f))
                        val limit by viewModel.budgetLimit.collectAsState()
                        Text("₹${String.format("%.2f", limit)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    
                    if (showBudgetDialog) {
                        var budgetInput by remember { mutableStateOf("") }
                        AlertDialog(
                            onDismissRequest = { showBudgetDialog = false },
                            title = { Text("Set Monthly Budget") },
                            text = {
                                OutlinedTextField(
                                    value = budgetInput,
                                    onValueChange = { budgetInput = it },
                                    label = { Text("Amount (₹)") },
                                    singleLine = true
                                )
                            },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        budgetInput.toDoubleOrNull()?.let {
                                            viewModel.setBudget(it)
                                        }
                                        showBudgetDialog = false
                                    }
                                ) {
                                    Text("Save")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showBudgetDialog = false }) {
                                    Text("Cancel")
                                }
                            }
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    // Animated Progress Bar
                    LinearProgressIndicator(
                        progress = animatedProgress,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = if (animatedProgress > 0.8f) Color(0xFFFF5252) else Color(0xFF00E676),
                        trackColor = Color.White.copy(alpha = 0.2f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            
            // AI Insights Card
            val aiInsightText by viewModel.aiInsight.collectAsState()
            val isInsightLoading by viewModel.isInsightLoading.collectAsState()
            
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .clickable { viewModel.generateInsight() },
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE0F7FA)), // Light Cyan
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isInsightLoading) {
                        CircularProgressIndicator(color = Color(0xFF00838F), modifier = Modifier.size(24.dp))
                    } else {
                        Text("✨", fontSize = 24.sp)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("AI Insight", fontWeight = FontWeight.Bold, color = Color(0xFF006064))
                        Text(
                            text = aiInsightText,
                            color = Color(0xFF00838F),
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            
            Text(
                text = "Recent Transactions",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            
            Spacer(modifier = Modifier.height(16.dp))

            if (expenses.isEmpty()) {
                // Beautiful Empty State
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Default.List,
                        contentDescription = "Empty",
                        modifier = Modifier.size(80.dp),
                        tint = Color.LightGray
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "No expenses yet!",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Gray
                    )
                    Text(
                        "Tap the + button to add your first expense.",
                        fontSize = 14.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 80.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(expenses) { expense ->
                        ExpenseCard(expense)
                    }
                }
            }
        }
    }
}

@Composable
fun ExpenseCard(expense: ExpenseItem) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { /* Future: Open expense details */ },
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFEDE7F6)), // Light purple tint
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = expense.icon,
                    contentDescription = expense.title,
                    tint = Color(0xFF6200EA) // Deep purple
                )
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(expense.title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.DarkGray)
                Text(expense.date, color = Color.Gray, fontSize = 12.sp)
            }
            
            Text(
                text = "-₹${String.format("%.2f", expense.amount)}",
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFF5252), // Modern Red
                fontSize = 16.sp
            )
        }
    }
}
