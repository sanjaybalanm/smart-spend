package com.sanjaybalanm.smartspend.ui.screens.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiConsultantScreen(
    onNavigateBack: () -> Unit,
    viewModel: AiConsultantViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val chatMessages by viewModel.chatMessages.collectAsState()
    val isChatLoading by viewModel.isChatLoading.collectAsState()
    var currentQuery by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("SmartSpend AI", fontWeight = FontWeight.Bold, color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.smallTopAppBarColors(containerColor = Color(0xFF6200EA))
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF3F4F6))
                .padding(paddingValues)
        ) {
            when (val state = uiState) {
                is AiUiState.Loading -> {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color(0xFF6200EA))
                    }
                }
                is AiUiState.Error -> {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(state.message, color = Color.Red, modifier = Modifier.padding(bottom = 16.dp))
                        Button(onClick = { viewModel.fetchHealthScore() }) {
                            Text("Retry")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(onClick = onNavigateBack) {
                            Text("Continue Without AI")
                        }
                    }
                }
                is AiUiState.Success -> {
                    val health = state.health
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        item {
                            // Financial Health Card
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                elevation = CardDefaults.cardElevation(2.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Financial Health", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("${health.score} / 100", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF6200EA))
                                        Spacer(modifier = Modifier.width(16.dp))
                                        Text("Grade: ${health.grade}", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                                    }
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text("Why?", fontWeight = FontWeight.Bold, color = Color.DarkGray)
                                    Text(health.why, fontSize = 14.sp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("What is going well?", fontWeight = FontWeight.Bold, color = Color(0xFF00C853))
                                    Text(health.going_well, fontSize = 14.sp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("What should improve?", fontWeight = FontWeight.Bold, color = Color(0xFFFF5252))
                                    Text(health.improve, fontSize = 14.sp)
                                }
                            }
                        }

                        item {
                            // Budget Risk Card
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)),
                                elevation = CardDefaults.cardElevation(0.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Spending Risk: ${health.risk_level}", fontWeight = FontWeight.Bold, color = Color(0xFFE65100))
                                    Text(health.risk_reason, fontSize = 14.sp, color = Color(0xFFE65100))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("ESTIMATED month-end spending:", fontSize = 12.sp, color = Color.Gray)
                                    Text("₹${health.estimated_month_end_spending}", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                }
                            }
                        }

                        item {
                            Text("Quick Actions", fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp))
                            val questions = listOf(
                                "Where am I spending most?",
                                "How can I save money?",
                                "Am I overspending?",
                                "How much can I spend today?",
                                "What was my biggest expense?",
                                "Compare this month with last month."
                            )
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                questions.forEach { q ->
                                    SuggestionChip(
                                        onClick = { viewModel.askQuestion(q) },
                                        label = { Text(q) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                        }

                        // Chat Messages
                        items(chatMessages) { msg ->
                            val alignment = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart
                            val bgColor = if (msg.isUser) Color(0xFF6200EA) else Color(0xFFE0E0E0)
                            val textColor = if (msg.isUser) Color.White else Color.Black
                            
                            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = alignment) {
                                Box(
                                    modifier = Modifier
                                        .background(bgColor, RoundedCornerShape(12.dp))
                                        .padding(12.dp)
                                ) {
                                    Text(msg.text, color = textColor)
                                }
                            }
                        }
                        
                        if (isChatLoading) {
                            item {
                                Box(modifier = Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.CenterStart) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                }
                            }
                        }
                    }
                }
            }
            
            // Bottom Chat Input
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = currentQuery,
                    onValueChange = { currentQuery = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Ask about your finances...") },
                    shape = RoundedCornerShape(24.dp),
                    singleLine = true
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        viewModel.askQuestion(currentQuery)
                        currentQuery = ""
                    },
                    modifier = Modifier.background(Color(0xFF6200EA), CircleShape)
                ) {
                    Icon(Icons.Default.Send, contentDescription = "Send", tint = Color.White)
                }
            }
        }
    }
}
