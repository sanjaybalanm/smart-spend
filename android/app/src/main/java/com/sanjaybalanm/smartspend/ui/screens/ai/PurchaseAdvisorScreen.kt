package com.sanjaybalanm.smartspend.ui.screens.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sanjaybalanm.smartspend.data.local.PurchaseCheckEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseAdvisorScreen(
    onNavigateBack: () -> Unit,
    onNavigateToAddExpense: (String, String, String) -> Unit,
    viewModel: PurchaseAdvisorViewModel = viewModel()
) {
    val isLoading by viewModel.isLoading.collectAsState()
    val result by viewModel.result.collectAsState()
    val error by viewModel.error.collectAsState()
    val history by viewModel.history.collectAsState(initial = emptyList())

    var productName by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Can I Buy This?") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.smallTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { paddingValues ->
        if (result != null) {
            // Show Result Screen
            ResultView(
                result = result!!,
                productName = productName,
                price = price,
                modifier = Modifier.padding(paddingValues),
                onBackToForm = { viewModel.resetResult() },
                onIBoughtIt = { onNavigateToAddExpense(productName, price, category) }
            )
        } else {
            // Show Input Form & History
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp)
            ) {
                item {
                    Text(
                        text = "Check a purchase against your current budget.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = productName,
                        onValueChange = { productName = it },
                        label = { Text("Product Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it },
                        label = { Text("Price (₹)") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category (Optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    if (error != null) {
                        Text(
                            text = error!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    Button(
                        onClick = { viewModel.checkPurchase(productName, price, category) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isLoading
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(Icons.Default.ShoppingCart, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Check Purchase")
                        }
                    }
                    Spacer(modifier = Modifier.height(32.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Previous Checks",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (history.isNotEmpty()) {
                            TextButton(onClick = { viewModel.clearHistory() }) {
                                Text("Clear")
                            }
                        }
                    }
                    Divider()
                }

                items(history) { check ->
                    HistoryItem(check)
                }
            }
        }
    }
}

@Composable
fun HistoryItem(check: PurchaseCheckEntity) {
    val (color, iconText) = when (check.decision) {
        "SAFE_TO_BUY" -> Color(0xFF4CAF50) to "✓"
        "WAIT" -> Color(0xFFFFC107) to "!"
        else -> Color(0xFFF44336) to "×"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(check.productName, fontWeight = FontWeight.Bold)
                Text("₹${check.price}", style = MaterialTheme.typography.bodyMedium)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = check.decision.replace("_", " "),
                    color = color,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(color, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(iconText, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ResultView(
    result: com.sanjaybalanm.smartspend.data.api.PurchaseCheckResponseDto,
    productName: String,
    price: String,
    modifier: Modifier = Modifier,
    onBackToForm: () -> Unit,
    onIBoughtIt: () -> Unit
) {
    val (decisionColor, decisionTitle, decisionIcon) = when (result.decision) {
        "SAFE_TO_BUY" -> Triple(Color(0xFF4CAF50), "SAFE TO BUY", "✓")
        "WAIT" -> Triple(Color(0xFFFF9800), "WAIT", "!")
        else -> Triple(Color(0xFFF44336), "NOT RECOMMENDED", "×")
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        item {
            // Decision Header
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = decisionColor.copy(alpha = 0.1f))
            ) {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(decisionColor, RoundedCornerShape(32.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(decisionIcon, color = Color.White, style = MaterialTheme.typography.headlineLarge)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = decisionTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = decisionColor
                    )
                    Text(
                        text = "$productName — ₹$price",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))

            // Financial Breakdown
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Financial Breakdown", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    FinancialRow("Current Budget", "₹${result.current_budget}")
                    FinancialRow("Current Spending", "₹${result.current_spending}")
                    FinancialRow("Remaining Budget", "₹${result.remaining}")
                    Divider(modifier = Modifier.padding(vertical = 8.dp))
                    FinancialRow("Purchase Price", "₹${result.purchase_price}")
                    FinancialRow("Remaining After Purchase", "₹${result.remaining_after_purchase}", isBold = true)
                    Divider(modifier = Modifier.padding(vertical = 8.dp))
                    FinancialRow("Projected Month-End", "₹${result.projected_month_end_spending}")
                    FinancialRow("Financial Health", result.financial_health)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // AI Explanation
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Why?", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(result.ai_explanation, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }

            // Savings Recommendations (if wait or not recommended)
            if (result.saving_recommendations.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text("How can I afford it?", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                
                result.saving_recommendations.forEach { rec ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(rec.category)
                            Text("Save ₹${rec.amount_to_save}", color = Color(0xFF4CAF50), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Savings Plan
            if (result.saving_plan != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Suggested Saving Plan", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Daily", color = MaterialTheme.colorScheme.onTertiaryContainer)
                            Text("₹${result.saving_plan.daily}", fontWeight = FontWeight.Bold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Weekly", color = MaterialTheme.colorScheme.onTertiaryContainer)
                            Text("₹${result.saving_plan.weekly}", fontWeight = FontWeight.Bold)
                        }
                        Divider(modifier = Modifier.padding(vertical = 8.dp))
                        Text(
                            "Estimated time: ${result.saving_plan.estimated_weeks} weeks",
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                OutlinedButton(onClick = onBackToForm, modifier = Modifier.weight(1f)) {
                    Text("Check Another")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = onIBoughtIt, modifier = Modifier.weight(1f)) {
                    Text("I Bought It")
                }
            }
            
            // Extra padding to ensure buttons are never cut off by system bars
            Spacer(modifier = Modifier.height(48.dp))
        }
    }
}

@Composable
fun FinancialRow(label: String, value: String, isBold: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
