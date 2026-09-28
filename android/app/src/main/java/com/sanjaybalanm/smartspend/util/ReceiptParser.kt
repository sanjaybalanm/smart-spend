package com.sanjaybalanm.smartspend.util

import android.util.Log

object ReceiptParser {

    private val DATE_REGEXES = listOf(
        Regex("""\d{1,2}[-/.]\d{1,2}[-/.]\d{2,4}"""),
        Regex("""\d{4}[-/.]\d{1,2}[-/.]\d{1,2}""")
    )

    private val TIME_REGEX = Regex("""\d{1,2}:\d{2}\s?(AM|PM|am|pm)?""")
    
    private val AMOUNT_REGEX = Regex("""\d+\.\d{2}""")
    
    private val TOTAL_KEYWORDS = listOf("total", "amount payable", "net amount", "grand total", "net")
    private val EXCLUDE_KEYWORDS = listOf("subtotal", "tax", "gst", "cgst", "sgst", "discount", "change", "cash")

    fun parseReceiptText(rawText: String): ParsedReceipt {
        val lines = rawText.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
        
        var merchant = "Unknown Merchant"
        var date = ""
        var time = ""
        var amount = 0.0
        val items = mutableListOf<String>()

        // 1. Merchant Extraction (usually top lines, ignoring dates/numbers)
        for (line in lines) {
            if (!line.matches(Regex(".*\\d.*")) && line.length > 2) {
                merchant = line
                break
            }
        }

        // 2. Date and Time Extraction
        for (line in lines) {
            for (regex in DATE_REGEXES) {
                val match = regex.find(line)
                if (match != null && date.isEmpty()) {
                    date = match.value
                }
            }
            
            val timeMatch = TIME_REGEX.find(line)
            if (timeMatch != null && time.isEmpty()) {
                time = timeMatch.value
            }
        }

        // 3. Total Amount Extraction
        // We look for 'total' and find the amount near it.
        var foundAmount = false
        for (i in lines.indices) {
            val lowerLine = lines[i].lowercase()
            
            // Check if it matches a total keyword but NOT an exclude keyword
            val hasTotalKeyword = TOTAL_KEYWORDS.any { lowerLine.contains(it) }
            val hasExcludeKeyword = EXCLUDE_KEYWORDS.any { lowerLine.contains(it) }
            
            if (hasTotalKeyword && !hasExcludeKeyword) {
                val match = AMOUNT_REGEX.find(lines[i])
                if (match != null) {
                    amount = match.value.toDoubleOrNull() ?: 0.0
                    foundAmount = true
                    break
                }
                
                // Sometimes the amount is on the next line
                if (i + 1 < lines.size) {
                    val nextMatch = AMOUNT_REGEX.find(lines[i+1])
                    if (nextMatch != null) {
                        amount = nextMatch.value.toDoubleOrNull() ?: 0.0
                        foundAmount = true
                        break
                    }
                }
            }
        }
        
        // Fallback: Just grab the largest currency amount if we couldn't find "Total"
        if (!foundAmount) {
            var maxAmount = 0.0
            for (line in lines) {
                val matches = AMOUNT_REGEX.findAll(line)
                for (match in matches) {
                    val value = match.value.toDoubleOrNull() ?: 0.0
                    if (value > maxAmount) {
                        maxAmount = value
                    }
                }
            }
            amount = maxAmount
        }

        // Combine all lines as "items" context for AI (limiting length to avoid huge payloads)
        val itemsStr = lines.take(20).joinToString(", ")

        return ParsedReceipt(merchant, amount, date, time, itemsStr, rawText)
    }
}

data class ParsedReceipt(
    val merchant: String,
    val amount: Double,
    val date: String,
    val time: String,
    val itemsContext: String,
    val rawText: String
)
