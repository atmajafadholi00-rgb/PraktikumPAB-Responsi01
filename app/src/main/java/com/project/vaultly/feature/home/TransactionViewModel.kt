package com.project.vaultly.feature.transaction.presentation

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.lifecycle.ViewModel
import com.project.vaultly.feature.auth.data.UserRepository

data class Transaction(
    val id: String,
    val title: String,
    val amount: Double,
    val category: String,
    val isExpense: Boolean
)

class TransactionViewModel : ViewModel() {
    private val _transactions = mutableStateListOf<Transaction>()
    val transactions: SnapshotStateList<Transaction> = _transactions

    private var currentUserEmail: String? = null

    // Load transaksi untuk user yang sedang login
    fun loadTransactionsForUser(email: String) {
        currentUserEmail = email
        val savedTransactions = UserRepository.getTransactions(email)
        _transactions.clear()
        _transactions.addAll(savedTransactions)
    }

    fun addTransaction(title: String, amount: Double, category: String, isExpense: Boolean) {
        val newId = System.currentTimeMillis().toString()
        val newTransaction = Transaction(newId, title, amount, category, isExpense)
        _transactions.add(0, newTransaction)

        currentUserEmail?.let { email ->
            UserRepository.addTransaction(email, newTransaction)
        }
    }

    fun deleteTransaction(transactionId: String) {
        _transactions.removeAll { it.id == transactionId }

        currentUserEmail?.let { email ->
            UserRepository.deleteTransaction(email, transactionId)
        }
    }

    fun getTotalIncome(): Double {
        return _transactions.filter { !it.isExpense }.sumOf { it.amount }
    }

    fun getTotalExpense(): Double {
        return _transactions.filter { it.isExpense }.sumOf { it.amount }
    }

    fun getBalance(): Double {
        return getTotalIncome() - getTotalExpense()
    }

    fun getTransactionById(id: String): Transaction? {
        return _transactions.find { it.id == id }
    }
}