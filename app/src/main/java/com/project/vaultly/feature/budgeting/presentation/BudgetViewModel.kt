package com.project.vaultly.feature.budgeting.presentation

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.lifecycle.ViewModel
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.project.vaultly.feature.auth.data.UserRepository
import com.project.vaultly.feature.transaction.presentation.Transaction

data class Budget(
    val id: String,
    val category: String,
    val amount: Double,
    val spent: Double = 0.0
)

class BudgetViewModel : ViewModel() {
    private val gson = Gson()
    private var currentUserEmail: String? = null

    private val _budgets = mutableStateListOf<Budget>()
    val budgets: SnapshotStateList<Budget> = _budgets

    fun loadBudgetsForUser(email: String) {
        currentUserEmail = email
        val savedBudgets = getBudgetsFromStorage(email)
        _budgets.clear()
        _budgets.addAll(savedBudgets)
    }

    fun recalculateSpent(transactions: List<Transaction>) {
        val categorySpent = mutableMapOf<String, Double>()

        transactions.filter { it.isExpense }.forEach { transaction ->
            val currentSpent = categorySpent[transaction.category] ?: 0.0
            categorySpent[transaction.category] = currentSpent + transaction.amount
        }

        for (i in _budgets.indices) {
            val budget = _budgets[i]
            val spent = categorySpent[budget.category] ?: 0.0
            _budgets[i] = budget.copy(spent = spent)
        }

        saveBudgetsToStorage()
    }

    fun addBudget(category: String, amount: Double) {
        val newId = System.currentTimeMillis().toString()
        _budgets.add(Budget(newId, category, amount, 0.0))
        saveBudgetsToStorage()
    }

    fun updateBudget(id: String, amount: Double) {
        val index = _budgets.indexOfFirst { it.id == id }
        if (index != -1) {
            _budgets[index] = _budgets[index].copy(amount = amount)
            saveBudgetsToStorage()
        }
    }

    fun deleteBudget(id: String) {
        _budgets.removeAll { it.id == id }
        saveBudgetsToStorage()
    }

    private fun getBudgetsFromStorage(email: String): List<Budget> {
        val json = UserRepository.getBudgets(email)
        if (json.isEmpty() || json == "[]") return emptyList()
        val type = object : TypeToken<List<Budget>>() {}.type
        return gson.fromJson(json, type)
    }

    private fun saveBudgetsToStorage() {
        currentUserEmail?.let { email ->
            val json = gson.toJson(_budgets)
            UserRepository.saveBudgets(email, json)
        }
    }

    fun getTotalBudget(): Double = _budgets.sumOf { it.amount }
    fun getTotalSpent(): Double = _budgets.sumOf { it.spent }
    fun getRemainingBudget(): Double = getTotalBudget() - getTotalSpent()
}