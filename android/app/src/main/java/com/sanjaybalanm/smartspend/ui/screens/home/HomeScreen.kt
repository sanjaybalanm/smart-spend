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
import androidx.compose.material.icons.filled.DateRange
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToAddExpense: () -> Unit,
    onNavigateToAnalytics: () -> Unit,
    onNavigateToCalendar: () -> Unit,
    onNavigateToAiConsultant: () -> Unit,
    onNavigateToPurchaseAdvisor: () -> Unit,
    viewModel: HomeViewModel = viewModel()
) {
    val expenses by viewModel.expenses.collectAsState()
    val totalSpent by viewModel.totalSpent.collectAsState()
    val budgetProgress by viewModel.budgetProgress.collectAsState()
    val safeDailySpending by viewModel.safeDailySpending.collectAsState()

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
                        Row {
                            IconButton(onClick = onNavigateToCalendar) {
                                Icon(Icons.Default.DateRange, contentDescription = "Calendar", tint = Color.White)
                            }
                            IconButton(onClick = onNavigateToAnalytics) {
                                Icon(Icons.Default.Info, contentDescription = "Analytics", tint = Color.White)
                            }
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
                    val statusColor = when {
                        animatedProgress < 0.5f -> Color(0xFF00E676) // Healthy
                        animatedProgress < 0.75f -> Color(0xFFFFEB3B) // Normal
                        animatedProgress < 0.85f -> Color(0xFFFF9800) // Caution
                        animatedProgress < 1.0f -> Color(0xFFFF5722) // Warning
                        else -> Color(0xFFFF5252) // Exceeded
                    }

                    LinearProgressIndicator(
                        progress = animatedProgress,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = statusColor,
                        trackColor = Color.White.copy(alpha = 0.2f)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Safe Daily Spending: ₹${String.format("%.2f", safeDailySpending)}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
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
                    .clickable { onNavigateToAiConsultant() },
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AI Consultant", fontWeight = FontWeight.Bold, color = Color(0xFF006064))
                        Text(
                            text = aiInsightText,
                            color = Color(0xFF00838F),
                            fontSize = 12.sp
                        )
                    }
                    Text(
                        text = "View Details",
                        color = Color(0xFF00838F),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            
            // Can I Buy This? Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .clickable { onNavigateToPurchaseAdvisor() },
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)), // Light Orange
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🛍️", fontSize = 24.sp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Can I Buy This?", fontWeight = FontWeight.Bold, color = Color(0xFFE65100))
                        Text(
                            text = "Check if a purchase fits your budget",
                            color = Color(0xFFE65100),
                            fontSize = 12.sp
                        )
                    }
                    Text(
                        text = "Check Now",
                        color = Color(0xFFE65100),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp), 
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Transactions",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onNavigateToCalendar) {
                    Text("View Calendar", color = Color(0xFF6200EA), fontWeight = FontWeight.Bold, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Visible)
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))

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
                    contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(expenses) { expense ->
                        ExpenseCard(
                            expense = expense,
                            onDelete = {
                                viewModel.deleteExpense(expense.id)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExpenseCard(expense: ExpenseItem, onDelete: () -> Unit) {
    val dateString = remember(expense.date) {
        SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(expense.date))
    }

    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Expense") },
            text = { Text("Are you sure you want to delete this expense?") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    onDelete()
                }) {
                    Text("Delete", color = Color(0xFFFF5252))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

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
                Text("$dateString • ${expense.time}", color = Color.Gray, fontSize = 12.sp)
            }
            
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "-₹${String.format("%.2f", expense.amount)}",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFF5252), // Modern Red
                    fontSize = 16.sp
                )
                Text(
                    text = "Delete",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    modifier = Modifier
                        .clickable { showDeleteDialog = true }
                        .padding(top = 4.dp)
                )
            }
        }
    }
}
