package com.sanjaybalanm.smartspend.ui.screens.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sanjaybalanm.smartspend.data.ExpenseItem
import com.sanjaybalanm.smartspend.data.ExpenseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone

class CalendarViewModel : ViewModel() {
    private val allExpenses = ExpenseRepository.expenses

    private val _displayMonth = MutableStateFlow(Calendar.getInstance().get(Calendar.MONTH))
    val displayMonth = _displayMonth.asStateFlow()

    private val _displayYear = MutableStateFlow(Calendar.getInstance().get(Calendar.YEAR))
    val displayYear = _displayYear.asStateFlow()

    private val _currentMonthExpenses = MutableStateFlow<List<ExpenseItem>>(emptyList())
    val currentMonthExpenses = _currentMonthExpenses.asStateFlow()

    private val _selectedDate = MutableStateFlow(Calendar.getInstance())
    val selectedDate = _selectedDate.asStateFlow()

    private val _selectedDateExpenses = MutableStateFlow<List<ExpenseItem>>(emptyList())
    val selectedDateExpenses = _selectedDateExpenses.asStateFlow()

    init {
        viewModelScope.launch {
            allExpenses.collectLatest { expenses ->
                updateDerivedData()
            }
        }
    }

    private fun updateDerivedData() {
        val expenses = allExpenses.value
        val m = _displayMonth.value
        val y = _displayYear.value

        // Filter for month
        val monthList = expenses.filter {
            val cal = Calendar.getInstance()
            cal.timeInMillis = it.date
            cal.get(Calendar.MONTH) == m && cal.get(Calendar.YEAR) == y
        }
        _currentMonthExpenses.value = monthList

        // Filter for selected day
        val sDate = _selectedDate.value
        val dayList = expenses.filter {
            val cal = Calendar.getInstance()
            cal.timeInMillis = it.date
            cal.get(Calendar.DAY_OF_YEAR) == sDate.get(Calendar.DAY_OF_YEAR) && 
            cal.get(Calendar.YEAR) == sDate.get(Calendar.YEAR)
        }
        _selectedDateExpenses.value = dayList
    }

    fun getExpensesForDay(dayOfMonth: Int): List<ExpenseItem> {
        val m = _displayMonth.value
        val y = _displayYear.value
        return _currentMonthExpenses.value.filter {
            val cal = Calendar.getInstance()
            cal.timeInMillis = it.date
            cal.get(Calendar.DAY_OF_MONTH) == dayOfMonth && 
            cal.get(Calendar.MONTH) == m && 
            cal.get(Calendar.YEAR) == y
        }
    }

    fun selectDate(calendar: Calendar) {
        _selectedDate.value = calendar
        updateDerivedData()
    }

    fun nextMonth() {
        if (_displayMonth.value == Calendar.DECEMBER) {
            _displayMonth.value = Calendar.JANUARY
            _displayYear.value += 1
        } else {
            _displayMonth.value += 1
        }
        updateDerivedData()
    }

    fun previousMonth() {
        if (_displayMonth.value == Calendar.JANUARY) {
            _displayMonth.value = Calendar.DECEMBER
            _displayYear.value -= 1
        } else {
            _displayMonth.value -= 1
        }
        updateDerivedData()
    }
}
