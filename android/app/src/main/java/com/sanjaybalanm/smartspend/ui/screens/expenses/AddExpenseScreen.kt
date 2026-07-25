package com.sanjaybalanm.smartspend.ui.screens.expenses

import android.widget.Toast
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import java.io.ByteArrayOutputStream
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddExpenseScreen(
    onNavigateBack: () -> Unit,
    onSaveSuccess: () -> Unit,
    viewModel: AddExpenseViewModel = viewModel()
) {
    var amount by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Expense") },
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
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { focusManager.clearFocus() })
                }
                .padding(paddingValues)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(32.dp))

            // Amount Input
            Text("Amount (₹)", color = Color.Gray, fontSize = 16.sp)
            TextField(
                value = amount,
                onValueChange = { amount = it },
                textStyle = TextStyle(
                    fontSize = 48.sp, 
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier.fillMaxWidth(),
                placeholder = { 
                    Text("0", fontSize = 48.sp, fontWeight = FontWeight.Bold, color = Color.LightGray, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) 
                }
            )

            Spacer(modifier = Modifier.height(16.dp))
            
            var isOcrLoading by remember { mutableStateOf(false) }
            val imagePickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.GetContent()
            ) { uri: Uri? ->
                uri?.let {
                    isOcrLoading = true
                    coroutineScope.launch(Dispatchers.IO) {
                        try {
                            val inputStream = context.contentResolver.openInputStream(uri)
                            val bitmap = BitmapFactory.decodeStream(inputStream)
                            val outputStream = ByteArrayOutputStream()
                            bitmap.compress(Bitmap.CompressFormat.JPEG, 70, outputStream)
                            val byteArray = outputStream.toByteArray()
                            val base64Image = Base64.encodeToString(byteArray, Base64.NO_WRAP)
                            
                            val result = com.sanjaybalanm.smartspend.util.GeminiHelper.analyzeReceiptImage(base64Image)
                            withContext(Dispatchers.Main) {
                                if (result != null) {
                                    title = result.first
                                    amount = result.second.toString()
                                    Toast.makeText(context, "Receipt Scanned Successfully!", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Failed to read receipt.", Toast.LENGTH_SHORT).show()
                                }
                                isOcrLoading = false
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                            withContext(Dispatchers.Main) {
                                Toast.makeText(context, "Error processing image.", Toast.LENGTH_SHORT).show()
                                isOcrLoading = false
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { imagePickerLauncher.launch("image/*") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isOcrLoading) {
                    CircularProgressIndicator(color = Color(0xFF6200EA), modifier = Modifier.size(24.dp))
                } else {
                    Text("📷 Scan Receipt (AI Vision)", color = Color(0xFF6200EA), fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Details Inputs
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title or Merchant") },
                leadingIcon = { Icon(Icons.Default.Info, contentDescription = "Title") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                label = { Text("Category") },
                leadingIcon = { Icon(Icons.Default.List, contentDescription = "Category") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            var isAiLoading by remember { mutableStateOf(false) }
            
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        isAiLoading = true
                        coroutineScope.launch {
                            val aiCat = com.sanjaybalanm.smartspend.util.GeminiHelper.categorizeExpense(title)
                            category = aiCat
                            isAiLoading = false
                        }
                    } else {
                        Toast.makeText(context, "Please enter a title first", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF03DAC5)),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isAiLoading) {
                    CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(24.dp))
                } else {
                    Text("✨ Auto-Categorize with AI", fontWeight = FontWeight.Bold, color = Color.Black)
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = {
                    focusManager.clearFocus()
                    viewModel.saveExpense(amount, title, category) { success, syncSuccess ->
                        if (success) {
                            if (category.isBlank() && title.isNotBlank()) {
                                Toast.makeText(context, "AI Auto-Categorized your expense!", Toast.LENGTH_SHORT).show()
                            }
                            
                            if (syncSuccess) {
                                Toast.makeText(context, "Saved & Synced to Cloud!", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Saved locally (Cloud Backend Offline)", Toast.LENGTH_LONG).show()
                            }
                            
                            onSaveSuccess()
                        } else {
                            Toast.makeText(context, "Please enter a valid amount", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6200EA)), // Deep purple
                shape = RoundedCornerShape(16.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
            ) {
                Text("Save Expense", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}
