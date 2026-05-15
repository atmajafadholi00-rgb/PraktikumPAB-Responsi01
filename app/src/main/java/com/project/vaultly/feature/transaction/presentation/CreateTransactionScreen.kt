package com.project.vaultly.feature.transaction.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.project.vaultly.core.navigation.LocalBackStack
import com.project.vaultly.core.navigation.navigateBack

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateTransactionScreen(
    transactionViewModel: TransactionViewModel = viewModel()
) {
    val backStack = LocalBackStack.current

    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var isExpense by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf("") }

    var expanded by remember { mutableStateOf(false) } // Untuk dropdown

    val categories = listOf("Makanan", "Transportasi", "Belanja", "Hiburan", "Kesehatan", "Pendapatan", "Lainnya")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tambah Transaksi") },
                navigationIcon = {
                    IconButton(onClick = { backStack.navigateBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Tipe transaksi
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                FilterChip(
                    selected = !isExpense,
                    onClick = { isExpense = false },
                    label = { Text("Pemasukan") },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = isExpense,
                    onClick = { isExpense = true },
                    label = { Text("Pengeluaran") },
                    modifier = Modifier.weight(1f)
                )
            }

            // Judul transaksi
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    errorMessage = ""
                },
                label = { Text("Judul Transaksi") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // Nominal
            OutlinedTextField(
                value = amount,
                onValueChange = {
                    if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d*$"))) {
                        amount = it
                        errorMessage = ""
                    }
                },
                label = { Text("Nominal") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                leadingIcon = { Text("Rp ") }
            )

            // Kategori dengan Dropdown yang berfungsi
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = it }
            ) {
                OutlinedTextField(
                    value = category,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Kategori") },
                    placeholder = { Text("Pilih kategori") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    colors = ExposedDropdownMenuDefaults.textFieldColors()
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    categories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat) },
                            onClick = {
                                category = cat
                                expanded = false
                                errorMessage = ""
                            }
                        )
                    }
                }
            }

            // Error message
            if (errorMessage.isNotEmpty()) {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Tombol simpan
            Button(
                onClick = {
                    when {
                        title.isBlank() -> errorMessage = "Judul transaksi harus diisi"
                        amount.isBlank() -> errorMessage = "Nominal harus diisi"
                        category.isBlank() -> errorMessage = "Kategori harus dipilih"
                        else -> {
                            val amountValue = amount.replace(",", ".").toDoubleOrNull()
                            if (amountValue == null || amountValue <= 0) {
                                errorMessage = "Nominal tidak valid"
                            } else {
                                transactionViewModel.addTransaction(
                                    title = title,
                                    amount = amountValue,
                                    category = category,
                                    isExpense = isExpense
                                )
                                backStack.navigateBack()
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Simpan Transaksi")
            }
        }
    }
}