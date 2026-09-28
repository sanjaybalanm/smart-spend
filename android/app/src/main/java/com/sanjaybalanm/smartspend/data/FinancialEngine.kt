package com.sanjaybalanm.smartspend.data

import com.sanjaybalanm.smartspend.data.api.SavingRecommendationDto
import java.util.Calendar

data class FinancialSummary(
    val totalSpent: Double,
    val monthlyBudget: Double,
    val remainingBudget: Double,
    val budgetUsagePercent: Double,
    val daysRemaining: Int,
    val safeDailySpending: Double,
    val projectedMonthEnd: Double,
    val financialHealthScore: Int,
    val grade: String,
    val riskLevel: String,
    val riskReason: String,
    val healthWhy: String,
    val healthGoingWell: String,
    val healthImprove: String
)

data class PurchaseDecisionResult(
    val decision: String, // "SAFE_TO_BUY", "WAIT", "NOT_RECOMMENDED"
    val reason: String,
    val currentBudget: Double,
    val currentSpending: Double,
    val remainingBudget: Double,
    val purchasePrice: Double,
    val remainingAfterPurchase: Double,
    val projectedMonthEnd: Double,
    val riskLevel: String,
    val savingRecommendations: List<SavingRecommendationDto> = emptyList()
)

data class FinancialInsightResult(
    val grade: String,
    val riskLevel: String,
    val riskReason: String,
    val why: String,
    val goingWell: String,
    val improve: String
)

object FinancialEngine {

    fun calculateSummary(expenses: List<ExpenseItem>, budget: Double): FinancialSummary {
        val calendar = Calendar.getInstance()
        val currentDay = calendar.get(Calendar.DAY_OF_MONTH)
        val maxDays = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        val daysRemaining = (maxDays - currentDay).coerceAtLeast(1) // Avoid div by zero
        val elapsedDays = currentDay.coerceAtLeast(1)
        
        // Filter expenses for THIS month
        val startOfMonth = calendar.apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }.timeInMillis
        
        val monthExpenses = expenses.filter { it.date >= startOfMonth }
        val totalSpent = monthExpenses.sumOf { it.amount }
        val remainingBudget = (budget - totalSpent).coerceAtLeast(0.0)
        
        val usagePercent = if (budget > 0) (totalSpent / budget) * 100 else 0.0
        val safeDaily = remainingBudget / daysRemaining
        
        val averageDailySpend = totalSpent / elapsedDays
        val projectedEnd = totalSpent + (averageDailySpend * daysRemaining)
        
        // --- Deterministic Risk & Health Scoring ---
        var score = 100
        
        // 1. Budget Pace Penalty
        val idealPace = (elapsedDays.toDouble() / maxDays.toDouble()) * 100
        if (usagePercent > idealPace) {
            score -= ((usagePercent - idealPace) * 1.5).toInt()
        }
        
        // 2. Projected Overrun Penalty
        if (projectedEnd > budget) {
            score -= 20
        }
        
        // 3. Already Overspent
        if (totalSpent > budget) {
            score -= 40
        }
        
        score = score.coerceIn(0, 100)
        
        val insight = when {
            score >= 80 -> FinancialInsightResult(
                grade = "A", riskLevel = "LOW", riskReason = "Spending is well controlled and projected under budget.",
                why = "You are currently using ${usagePercent.toInt()}% of your monthly budget, which is below your expected pace.",
                goingWell = "Your current spending is below your budget pace.",
                improve = "Keep monitoring discretionary expenses."
            )
            score >= 60 -> FinancialInsightResult(
                grade = "B", riskLevel = "MODERATE", riskReason = "Spending is slightly high but manageable.",
                why = "You are at ${usagePercent.toInt()}% of your budget. If you continue this pace, you might get close to your limit.",
                goingWell = "You are tracking your expenses consistently.",
                improve = "Consider reducing spending in your top categories to stay safe."
            )
            score >= 40 -> FinancialInsightResult(
                grade = "C", riskLevel = "HIGH", riskReason = "Projected to overspend by month end.",
                why = "You have spent ${usagePercent.toInt()}% of your budget, exceeding the ideal pace for day $currentDay.",
                goingWell = "You still have ₹${remainingBudget.toInt()} left.",
                improve = "You need to stick to your safe daily limit of ₹${safeDaily.toInt()}."
            )
            else -> FinancialInsightResult(
                grade = "D", riskLevel = "CRITICAL", riskReason = "Budget limit exceeded or severe overspending.",
                why = "You have exhausted or are rapidly exhausting your budget.",
                goingWell = "You are actively tracking, which is the first step to recovery.",
                improve = "Stop non-essential purchases immediately."
            )
        }

        return FinancialSummary(
            totalSpent = totalSpent,
            monthlyBudget = budget,
            remainingBudget = remainingBudget,
            budgetUsagePercent = usagePercent,
            daysRemaining = daysRemaining,
            safeDailySpending = safeDaily,
            projectedMonthEnd = projectedEnd,
            financialHealthScore = score,
            grade = insight.grade,
            riskLevel = insight.riskLevel,
            riskReason = insight.riskReason,
            healthWhy = insight.why,
            healthGoingWell = insight.goingWell,
            healthImprove = insight.improve
        )
    }

    fun calculatePurchaseImpact(summary: FinancialSummary, price: Double): PurchaseDecisionResult {
        val remainingAfter = summary.remainingBudget - price
        val newProjected = summary.projectedMonthEnd + price
        
        val decision: String
        val reason: String
        val risk: String
        
        if (price > summary.remainingBudget) {
            decision = "NOT_RECOMMENDED"
            reason = "SmartSpend Local Analysis: This purchase exceeds your current remaining budget of ₹${summary.remainingBudget.toInt()}."
            risk = "CRITICAL"
        } else if (newProjected > summary.monthlyBudget) {
            decision = "WAIT"
            reason = "SmartSpend Local Analysis: While you have the funds now, this purchase will push your projected month-end spending to ₹${newProjected.toInt()}, exceeding your ₹${summary.monthlyBudget.toInt()} budget."
            risk = "HIGH"
        } else if (price > (summary.safeDailySpending * 3)) { // Arbitrary rule: purchase is more than 3 days of safe spending
            decision = "WAIT"
            reason = "SmartSpend Local Analysis: This is a large purchase representing multiple days of safe spending. Consider waiting 24 hours."
            risk = "MODERATE"
        } else {
            decision = "SAFE_TO_BUY"
            reason = "SmartSpend Local Analysis: Based on your local device data, you have spent ₹${summary.totalSpent.toInt()} this month. A purchase of ₹${price.toInt()} is well within your safe limit."
            risk = "LOW"
        }

        return PurchaseDecisionResult(
            decision = decision,
            reason = reason,
            currentBudget = summary.monthlyBudget,
            currentSpending = summary.totalSpent,
            remainingBudget = summary.remainingBudget,
            purchasePrice = price,
            remainingAfterPurchase = remainingAfter,
            projectedMonthEnd = newProjected,
            riskLevel = risk,
            savingRecommendations = emptyList()
        )
    }
}
