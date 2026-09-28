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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Edit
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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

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
    var paymentMethod by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    // Date & Time states
    val calendar = Calendar.getInstance()
    var selectedDateMs by remember { mutableStateOf(calendar.timeInMillis) }
    var selectedTimeStr by remember { mutableStateOf(SimpleDateFormat("hh:mm a", Locale.getDefault()).format(calendar.time)) }
    
    val context = LocalContext.current
    
    // Formatted date for display
    val formattedDate = remember(selectedDateMs) {
        SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(selectedDateMs))
    }

    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val datePickerDialog = android.app.DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            val cal = Calendar.getInstance()
            cal.set(year, month, dayOfMonth)
            selectedDateMs = cal.timeInMillis
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    val timePickerDialog = android.app.TimePickerDialog(
        context,
        { _, hourOfDay, minute ->
            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, hourOfDay)
            cal.set(Calendar.MINUTE, minute)
            selectedTimeStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(cal.time)
        },
        calendar.get(Calendar.HOUR_OF_DAY),
        calendar.get(Calendar.MINUTE),
        false
    )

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
                .padding(horizontal = 24.dp)
                .verticalScroll(scrollState),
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
                },
                colors = TextFieldDefaults.textFieldColors(
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    containerColor = Color.Transparent
                )
            )

            Spacer(modifier = Modifier.height(16.dp))
            var isOcrLoading by remember { mutableStateOf(false) }
            var showImageSourceDialog by remember { mutableStateOf(false) }
            
            // Dialog State
            var showConfirmDialog by remember { mutableStateOf(false) }
            var parsedMerchant by remember { mutableStateOf("") }
            var parsedAmount by remember { mutableStateOf("") }
            var parsedDate by remember { mutableStateOf("") }
            var parsedTime by remember { mutableStateOf("") }
            var parsedCategory by remember { mutableStateOf("") }
            var aiConfidence by remember { mutableStateOf(0.0) }

            fun processBitmap(bitmap: Bitmap) {
                isOcrLoading = true
                try {
                    val image = com.google.mlkit.vision.common.InputImage.fromBitmap(bitmap, 0)
                    val recognizer = com.google.mlkit.vision.text.TextRecognition.getClient(com.google.mlkit.vision.text.latin.TextRecognizerOptions.DEFAULT_OPTIONS)
                    
                    recognizer.process(image)
                        .addOnSuccessListener { visionText ->
                            val rawText = visionText.text
                            if (rawText.isBlank()) {
                                Toast.makeText(context, "Could not read any text from image.", Toast.LENGTH_LONG).show()
                                isOcrLoading = false
                                return@addOnSuccessListener
                            }
                            
                            val parsed = com.sanjaybalanm.smartspend.util.ReceiptParser.parseReceiptText(rawText)
                            
                            coroutineScope.launch {
                                val aiResponse = com.sanjaybalanm.smartspend.util.GeminiHelper.analyzeReceiptData(
                                    parsed.merchant, parsed.amount, parsed.itemsContext
                                )
                                
                                parsedMerchant = parsed.merchant
                                parsedAmount = parsed.amount.toString()
                                parsedDate = parsed.date.ifEmpty { formattedDate }
                                parsedTime = parsed.time.ifEmpty { selectedTimeStr }
                                parsedCategory = aiResponse?.category ?: "Others"
                                aiConfidence = aiResponse?.confidence ?: 0.0
                                
                                val isDuplicate = viewModel.checkDuplicate(parsedAmount, selectedDateMs, parsedMerchant)
                                if (isDuplicate) {
                                    Toast.makeText(context, "⚠️ Possible duplicate expense detected!", Toast.LENGTH_LONG).show()
                                }

                                // We store parsed items in notes temporarily or pass directly
                                notes = parsed.itemsContext

                                isOcrLoading = false
                                showConfirmDialog = true
                            }
                        }
                        .addOnFailureListener { e ->
                            e.printStackTrace()
                            Toast.makeText(context, "OCR Failed: ${e.message}", Toast.LENGTH_LONG).show()
                            isOcrLoading = false
                        }
                } catch (e: Exception) {
                    e.printStackTrace()
                    Toast.makeText(context, "Error processing image", Toast.LENGTH_SHORT).show()
                    isOcrLoading = false
                }
            }

            val imagePickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.GetContent()
            ) { uri: Uri? ->
                uri?.let {
                    coroutineScope.launch(Dispatchers.IO) {
                        try {
                            val inputStream = context.contentResolver.openInputStream(uri)
                            val bitmap = BitmapFactory.decodeStream(inputStream)
                            withContext(Dispatchers.Main) {
                                if (bitmap != null) {
                                    processBitmap(bitmap)
                                } else {
                                    Toast.makeText(context, "Failed to decode image.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }
            }

            // Camera Launcher
            var photoUri by remember { mutableStateOf<Uri?>(null) }
            val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap: Bitmap? ->
                if (bitmap != null) {
                    processBitmap(bitmap)
                } else {
                    Toast.makeText(context, "Failed to capture image.", Toast.LENGTH_SHORT).show()
                }
            }

            val cameraPermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { isGranted ->
                if (isGranted) {
                    cameraLauncher.launch(null)
                } else {
                    Toast.makeText(context, "Camera permission denied.", Toast.LENGTH_LONG).show()
                }
            }

            if (showImageSourceDialog) {
                AlertDialog(
                    onDismissRequest = { showImageSourceDialog = false },
                    title = { Text("Select Receipt Source") },
                    text = {
                        Column {
                            TextButton(onClick = { 
                                showImageSourceDialog = false
                                cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
                            }, modifier = Modifier.fillMaxWidth()) { 
                                Text("Take Photo (Camera)") 
                            }
                            TextButton(onClick = { 
                                showImageSourceDialog = false
                                imagePickerLauncher.launch("image/*") 
                            }, modifier = Modifier.fillMaxWidth()) { 
                                Text("Choose from Gallery") 
                            }
                        }
                    },
                    confirmButton = {},
                    dismissButton = {
                        TextButton(onClick = { showImageSourceDialog = false }) { Text("Cancel") }
                    }
                )
            }

            if (showConfirmDialog) {
                ConfirmReceiptDialog(
                    initialMerchant = parsedMerchant,
                    initialAmount = parsedAmount,
                    initialDate = parsedDate,
                    initialTime = parsedTime,
                    initialCategory = parsedCategory,
                    parsedItems = notes, // We stored items in notes
                    confidence = aiConfidence,
                    onDismiss = { showConfirmDialog = false },
                    onConfirm = { m, a, d, t, c, items ->
                        title = m
                        amount = a
                        category = c
                        notes = items // The user-edited items become the notes
                        showConfirmDialog = false
                        Toast.makeText(context, "Receipt data imported! Review and click Save.", Toast.LENGTH_LONG).show()
                    }
                )
            }

            OutlinedButton(
                onClick = { showImageSourceDialog = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isOcrLoading) {
                    Text("Analyzing receipt...", color = Color(0xFF6200EA), modifier = Modifier.padding(end = 8.dp))
                    CircularProgressIndicator(color = Color(0xFF6200EA), modifier = Modifier.size(24.dp))
                } else {
                    Text("📷 Smart Scan Receipt", color = Color(0xFF6200EA), fontWeight = FontWeight.Bold)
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
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { datePickerDialog.show() },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp)
                ) {
                    Icon(Icons.Default.DateRange, contentDescription = "Date")
                    Spacer(Modifier.width(8.dp))
                    Text(formattedDate, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                }

                OutlinedButton(
                    onClick = { timePickerDialog.show() },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp)
                ) {
                    Icon(Icons.Default.Build, contentDescription = "Time") // Using Build icon as placeholder for Time
                    Spacer(Modifier.width(8.dp))
                    Text(selectedTimeStr, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = paymentMethod,
                onValueChange = { paymentMethod = it },
                label = { Text("Payment Method (e.g. Cash, Card)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (Optional)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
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

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    focusManager.clearFocus()
                    viewModel.saveExpense(
                        amount, title, category, selectedDateMs, selectedTimeStr, paymentMethod, notes
                    ) { success, syncSuccess ->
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
                    .height(56.dp)
                    .padding(bottom = 16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6200EA)), // Deep purple
                shape = RoundedCornerShape(16.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
            ) {
                Text("Save Expense", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}
