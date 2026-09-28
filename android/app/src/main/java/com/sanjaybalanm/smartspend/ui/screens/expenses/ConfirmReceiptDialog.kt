package com.sanjaybalanm.smartspend.ui.screens.expenses

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfirmReceiptDialog(
    initialMerchant: String,
    initialAmount: String,
    initialDate: String,
    initialTime: String,
    initialCategory: String,
    parsedItems: String, // Added this field
    confidence: Double,
    onDismiss: () -> Unit,
    onConfirm: (merchant: String, amount: String, date: String, time: String, category: String, items: String) -> Unit
) {
    var merchant by remember { mutableStateOf(initialMerchant) }
    var amount by remember { mutableStateOf(initialAmount) }
    var date by remember { mutableStateOf(initialDate) }
    var time by remember { mutableStateOf(initialTime) }
    var category by remember { mutableStateOf(initialCategory) }
    var items by remember { mutableStateOf(parsedItems) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .wrapContentHeight(),
            shape = RoundedCornerShape(16.dp),
            color = Color.White
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Review Receipt", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6200EA))
                Spacer(modifier = Modifier.height(8.dp))

                val confidenceText = when {
                    confidence >= 0.90 -> "High Confidence"
                    confidence >= 0.70 -> "Medium Confidence"
                    else -> "Please verify carefully (Low Confidence)"
                }
                val confidenceColor = when {
                    confidence >= 0.90 -> Color(0xFF00E676)
                    confidence >= 0.70 -> Color(0xFFFF9800)
                    else -> Color(0xFFFF5252)
                }

                Text(confidenceText, color = confidenceColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = merchant,
                    onValueChange = { merchant = it },
                    label = { Text("Merchant") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount (₹)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                
                OutlinedTextField(
                    value = items,
                    onValueChange = { items = it },
                    label = { Text("Scanned Items / Foods") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it },
                        label = { Text("Date") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = time,
                        onValueChange = { time = it },
                        label = { Text("Time") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = onDismiss) {
                        Text("RESCAN", color = Color.Gray)
                    }
                    Button(
                        onClick = { onConfirm(merchant, amount, date, time, category, items) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6200EA))
                    ) {
                        Text("SAVE EXPENSE", color = Color.White)
                    }
                }
            }
        }
    }
}
