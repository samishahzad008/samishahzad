package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.viewmodel.FinanceViewModel
import com.example.utils.DateUtils
import com.example.data.Party

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerScreen(
    viewModel: FinanceViewModel,
    currencySymbol: String
) {
    val customers by viewModel.customers.collectAsState()
    val vendors by viewModel.vendors.collectAsState()
    val selectedPartyId by viewModel.selectedPartyId.collectAsState()
    val ledgerEntries by viewModel.ledgerEntries.collectAsState()

    var showAddPartyDialog by remember { mutableStateOf(false) }

    if (selectedPartyId == null) {
        Scaffold(
            floatingActionButton = {
                FloatingActionButton(onClick = { showAddPartyDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Party")
                }
            }
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item { Text("Customers", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) }
                items(customers, key = { it.id }) { party ->
                    PartyCard(party, currencySymbol) { viewModel.selectParty(party.id) }
                }
                if (customers.isEmpty()) {
                    item { Text("No customers added.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
                
                item { Text("Vendors", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) }
                items(vendors, key = { it.id }) { party ->
                    PartyCard(party, currencySymbol) { viewModel.selectParty(party.id) }
                }
                if (vendors.isEmpty()) {
                    item { Text("No vendors added.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
    } else {
        // Detailed Ledger View
        val party = (customers + vendors).find { it.id == selectedPartyId }
        var showAddEntryDialog by remember { mutableStateOf(false) }

        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(16.dp).fillMaxWidth()
            ) {
                IconButton(onClick = { viewModel.selectParty(null) }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                }
                Text(party?.name ?: "Ledger", style = MaterialTheme.typography.titleLarge)
            }

            if (party != null) {
                Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Current Balance (They owe you)", style = MaterialTheme.typography.labelMedium)
                        Text("$currencySymbol ${party.balance}", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.End) {
                Button(onClick = { showAddEntryDialog = true }) {
                    Text("Add Transaction")
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ledgerEntries, key = { it.id }) { entry ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.description, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Text(DateUtils.formatDate(entry.dateTimestamp), style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                text = if (entry.type == "Credit") "- $currencySymbol ${entry.amount}" else "+ $currencySymbol ${entry.amount}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (entry.type == "Credit") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        if (showAddEntryDialog && party != null) {
            var amount by remember { mutableStateOf("") }
            var description by remember { mutableStateOf("") }
            var type by remember { mutableStateOf("Debit") } // Debit = They owe more, Credit = They paid

            AlertDialog(
                onDismissRequest = { showAddEntryDialog = false },
                title = { Text("Add Transaction") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = type == "Debit", onClick = { type = "Debit" }, label = { Text("Given (Debit)") })
                            FilterChip(selected = type == "Credit", onClick = { type = "Credit" }, label = { Text("Received (Credit)") })
                        }
                        OutlinedTextField(
                            value = amount,
                            onValueChange = { amount = it },
                            label = { Text("Amount ($currencySymbol)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Description") }
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        val amt = amount.toDoubleOrNull() ?: 0.0
                        if (amt > 0 && description.isNotBlank()) {
                            viewModel.addLedgerEntry(party.id, amt, type, description)
                            showAddEntryDialog = false
                        }
                    }) {
                        Text("Save")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddEntryDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }

    if (showAddPartyDialog) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("Customer") }

        AlertDialog(
            onDismissRequest = { showAddPartyDialog = false },
            title = { Text("Add Party") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = type == "Customer", onClick = { type = "Customer" }, label = { Text("Customer") })
                        FilterChip(selected = type == "Vendor", onClick = { type = "Vendor" }, label = { Text("Vendor") })
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Name") }
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        viewModel.addParty(name, type, phone)
                        showAddPartyDialog = false
                    }
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddPartyDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun PartyCard(party: Party, currencySymbol: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(party.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                if (party.phone.isNotBlank()) Text(party.phone, style = MaterialTheme.typography.bodySmall)
            }
            Text("$currencySymbol ${party.balance}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        }
    }
}
