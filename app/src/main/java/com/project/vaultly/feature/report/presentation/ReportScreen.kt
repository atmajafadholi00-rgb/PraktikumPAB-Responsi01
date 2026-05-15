package com.project.vaultly.feature.report.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.project.vaultly.core.navigation.LocalBackStack
import com.project.vaultly.core.navigation.navigateBack
import com.project.vaultly.feature.auth.data.UserRepository
import com.project.vaultly.feature.budgeting.presentation.BudgetViewModel
import com.project.vaultly.feature.transaction.presentation.TransactionViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(
    email: String = UserRepository.getCurrentUserEmail() ?: ""
) {
    val backStack = LocalBackStack.current
    val transactionViewModel: TransactionViewModel = viewModel()
    val budgetViewModel: BudgetViewModel = viewModel()

    var selectedPeriod by remember { mutableStateOf("Bulan Ini") }
    val periods = listOf("Bulan Ini", "Bulan Lalu", "3 Bulan Terakhir", "Tahun Ini", "Semua")

    // Load data untuk user
    LaunchedEffect(email) {
        if (email.isNotEmpty()) {
            transactionViewModel.loadTransactionsForUser(email)
            budgetViewModel.loadBudgetsForUser(email)
        }
    }

    // Sinkronisasi budget spent dengan transaksi
    LaunchedEffect(transactionViewModel.transactions.size) {
        budgetViewModel.recalculateSpent(transactionViewModel.transactions)
    }

    val transactions = transactionViewModel.transactions
    val budgets = budgetViewModel.budgets

    // Filter transaksi berdasarkan periode
    val filteredTransactions = filterTransactionsByPeriod(transactions, selectedPeriod)

    // Hitung statistik
    val totalIncome = filteredTransactions.filter { !it.isExpense }.sumOf { it.amount }
    val totalExpense = filteredTransactions.filter { it.isExpense }.sumOf { it.amount }
    val balance = totalIncome - totalExpense
    val totalBudget = budgetViewModel.getTotalBudget()
    val totalSpent = budgetViewModel.getTotalSpent()
    val budgetRemaining = totalBudget - totalSpent

    // Statistik per kategori pengeluaran
    val expenseByCategory = filteredTransactions
        .filter { it.isExpense }
        .groupBy { it.category }
        .mapValues { it.value.sumOf { transaksi -> transaksi.amount } }
        .toList()
        .sortedByDescending { it.second }

    // Statistik per kategori pemasukan
    val incomeByCategory = filteredTransactions
        .filter { !it.isExpense }
        .groupBy { it.category }
        .mapValues { it.value.sumOf { transaksi -> transaksi.amount } }
        .toList()
        .sortedByDescending { it.second }

    // Transaksi terbaru
    val recentTransactions = filteredTransactions.take(10)

    // Cek defisit
    val isDeficit = checkDeficit(transactions)

    // Nama user
    val userName = UserRepository.getUserName(email) ?: "User"

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Laporan Keuangan", fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = { backStack.navigateBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            // Header dengan nama user
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Person, contentDescription = "User Avatar", modifier = Modifier.size(40.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Laporan untuk:", style = MaterialTheme.typography.bodySmall)
                        Text(userName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Pilih Periode
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Periode Laporan", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        periods.forEach { period ->
                            FilterChip(
                                selected = selectedPeriod == period,
                                onClick = { selectedPeriod = period },
                                label = { Text(period, fontSize = 11.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Alert Defisit
            if (isDeficit) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = "Warning", tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "⚠️ Perhatian! Pengeluaran melebihi pemasukan dalam 2 bulan terakhir",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            // Ringkasan Keuangan
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Ringkasan Keuangan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = "Pemasukan", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                            Text("Pemasukan", style = MaterialTheme.typography.labelSmall)
                            Text(
                                formatRupiah(totalIncome),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 16.sp
                            )
                        }
                        VerticalDivider(modifier = Modifier.height(60.dp))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = "Pengeluaran", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(24.dp))
                            Text("Pengeluaran", style = MaterialTheme.typography.labelSmall)
                            Text(
                                formatRupiah(totalExpense),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 16.sp
                            )
                        }
                        VerticalDivider(modifier = Modifier.height(60.dp))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.AccountBalance, contentDescription = "Saldo", modifier = Modifier.size(24.dp))
                            Text("Saldo", style = MaterialTheme.typography.labelSmall)
                            Text(
                                formatRupiah(balance),
                                fontWeight = FontWeight.Bold,
                                color = if (balance >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }

            // Perbandingan Budget vs Realisasi
            if (budgets.isNotEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Anggaran vs Realisasi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Total Anggaran", style = MaterialTheme.typography.labelSmall)
                                Text(formatRupiah(totalBudget), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Total Realisasi", style = MaterialTheme.typography.labelSmall)
                                Text(formatRupiah(totalSpent), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Sisa", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    formatRupiah(budgetRemaining),
                                    fontWeight = FontWeight.Bold,
                                    color = if (budgetRemaining >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        val budgetProgress = if (totalBudget > 0) (totalSpent / totalBudget).toFloat() else 0f
                        LinearProgressIndicator(
                            progress = budgetProgress.coerceIn(0f, 1f),
                            modifier = Modifier.fillMaxWidth(),
                            color = if (budgetProgress > 0.8f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${(budgetProgress * 100).toInt()}% anggaran terpakai",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.align(Alignment.End)
                        )
                    }
                }
            }

            // Pengeluaran per Kategori
            if (expenseByCategory.isNotEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Pengeluaran per Kategori", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))

                        expenseByCategory.forEach { (category, amount) ->
                            val percentage = if (totalExpense > 0) (amount / totalExpense * 100).toInt() else 0
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(category, style = MaterialTheme.typography.bodyMedium)
                                    Text(formatRupiah(amount), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    LinearProgressIndicator(
                                        progress = (percentage / 100f),
                                        modifier = Modifier.weight(1f),
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Text("$percentage%", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }

            // Pemasukan per Kategori
            if (incomeByCategory.isNotEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Pemasukan per Kategori", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))

                        incomeByCategory.forEach { (category, amount) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(category, style = MaterialTheme.typography.bodyMedium)
                                Text(formatRupiah(amount), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            // Detail Budget per Kategori
            if (budgets.isNotEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Detail Budget per Kategori", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))

                        budgets.forEach { budget ->
                            val percentage = if (budget.amount > 0) ((budget.spent / budget.amount) * 100).toInt() else 0
                            val isOverBudget = budget.spent > budget.amount

                            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(budget.category, fontWeight = FontWeight.Medium)
                                    Text(
                                        if (isOverBudget) "⚠️ Melebihi budget" else "Sisa ${formatRupiah(budget.amount - budget.spent)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isOverBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Target: ${formatRupiah(budget.amount)}", style = MaterialTheme.typography.bodySmall)
                                    Text("Realisasi: ${formatRupiah(budget.spent)}", style = MaterialTheme.typography.bodySmall)
                                }
                                LinearProgressIndicator(
                                    progress = (percentage / 100f).coerceIn(0f, 1f),
                                    modifier = Modifier.fillMaxWidth(),
                                    color = when {
                                        percentage > 100 -> MaterialTheme.colorScheme.error
                                        percentage > 80 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                        else -> MaterialTheme.colorScheme.primary
                                    }
                                )
                                Text("$percentage% terpakai", style = MaterialTheme.typography.bodySmall)
                            }
                            if (budgets.last() != budget) HorizontalDivider()
                        }
                    }
                }
            }

            // Transaksi Terbaru
            if (recentTransactions.isNotEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Transaksi Terbaru", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))

                        recentTransactions.forEach { transaction ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(transaction.title, fontWeight = FontWeight.Medium)
                                    Text(transaction.category, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        formatDate(transaction.id.toLong()),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = if (transaction.isExpense) "- ${formatRupiah(transaction.amount)}" else "+ ${formatRupiah(transaction.amount)}",
                                    color = if (transaction.isExpense) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (recentTransactions.last() != transaction) HorizontalDivider()
                        }
                    }
                }
            }

            // Footer
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Dibuat pada: ${SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp)
            )
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

// Filter transaksi berdasarkan periode
private fun filterTransactionsByPeriod(
    transactions: List<com.project.vaultly.feature.transaction.presentation.Transaction>,
    period: String
): List<com.project.vaultly.feature.transaction.presentation.Transaction> {
    val calendar = Calendar.getInstance()

    return when (period) {
        "Bulan Ini" -> {
            val year = calendar.get(Calendar.YEAR)
            val month = calendar.get(Calendar.MONTH)
            transactions.filter { transaction ->
                val transDate = Date(transaction.id.toLong())
                val transCalendar = Calendar.getInstance().apply { time = transDate }
                transCalendar.get(Calendar.YEAR) == year && transCalendar.get(Calendar.MONTH) == month
            }
        }
        "Bulan Lalu" -> {
            calendar.add(Calendar.MONTH, -1)
            val year = calendar.get(Calendar.YEAR)
            val month = calendar.get(Calendar.MONTH)
            transactions.filter { transaction ->
                val transDate = Date(transaction.id.toLong())
                val transCalendar = Calendar.getInstance().apply { time = transDate }
                transCalendar.get(Calendar.YEAR) == year && transCalendar.get(Calendar.MONTH) == month
            }
        }
        "3 Bulan Terakhir" -> {
            val threeMonthsAgo = Calendar.getInstance().apply { add(Calendar.MONTH, -3) }.time
            transactions.filter { transaction ->
                Date(transaction.id.toLong()) >= threeMonthsAgo
            }
        }
        "Tahun Ini" -> {
            val year = calendar.get(Calendar.YEAR)
            transactions.filter { transaction ->
                val transDate = Date(transaction.id.toLong())
                val transCalendar = Calendar.getInstance().apply { time = transDate }
                transCalendar.get(Calendar.YEAR) == year
            }
        }
        else -> transactions
    }
}

// Cek defisit (pengeluaran > pemasukan dalam 2 bulan terakhir)
private fun checkDeficit(
    transactions: List<com.project.vaultly.feature.transaction.presentation.Transaction>
): Boolean {
    val calendar = Calendar.getInstance()
    val currentMonth = calendar.get(Calendar.MONTH)
    val currentYear = calendar.get(Calendar.YEAR)

    var thisMonthIncome = 0.0
    var thisMonthExpense = 0.0

    calendar.add(Calendar.MONTH, -1)
    val lastMonth = calendar.get(Calendar.MONTH)
    val lastYear = calendar.get(Calendar.YEAR)
    var lastMonthIncome = 0.0
    var lastMonthExpense = 0.0

    transactions.forEach { transaction ->
        val transDate = Date(transaction.id.toLong())
        val transCalendar = Calendar.getInstance().apply { time = transDate }
        val transMonth = transCalendar.get(Calendar.MONTH)
        val transYear = transCalendar.get(Calendar.YEAR)

        when {
            transYear == currentYear && transMonth == currentMonth -> {
                if (transaction.isExpense) thisMonthExpense += transaction.amount
                else thisMonthIncome += transaction.amount
            }
            transYear == lastYear && transMonth == lastMonth -> {
                if (transaction.isExpense) lastMonthExpense += transaction.amount
                else lastMonthIncome += transaction.amount
            }
        }
    }

    val thisMonthDeficit = thisMonthExpense > thisMonthIncome
    val lastMonthDeficit = lastMonthExpense > lastMonthIncome

    return thisMonthDeficit && lastMonthDeficit
}

private fun formatDate(timestamp: Long): String {
    return SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")).format(Date(timestamp))
}

private fun formatRupiah(amount: Double): String {
    return "Rp ${String.format("%,.0f", amount).replace(',', '.')}"
}