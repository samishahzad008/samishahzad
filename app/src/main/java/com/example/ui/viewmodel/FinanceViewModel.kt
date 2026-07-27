package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Expense
import com.example.data.LedgerEntry
import com.example.data.Party
import com.example.data.SalesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FinanceViewModel(private val repository: SalesRepository) : ViewModel() {
    val allExpenses = repository.allExpenses.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val customers = repository.getPartiesByType("Customer").stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val vendors = repository.getPartiesByType("Vendor").stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedPartyId = MutableStateFlow<Int?>(null)
    val selectedPartyId: StateFlow<Int?> = _selectedPartyId

    val ledgerEntries = MutableStateFlow<List<LedgerEntry>>(emptyList())

    fun selectParty(partyId: Int?) {
        _selectedPartyId.value = partyId
        if (partyId != null) {
            viewModelScope.launch {
                repository.getLedgerForParty(partyId).collect {
                    ledgerEntries.value = it
                }
            }
        } else {
            ledgerEntries.value = emptyList()
        }
    }

    fun addExpense(amount: Double, description: String, category: String) {
        viewModelScope.launch {
            repository.insertExpense(
                Expense(
                    dateTimestamp = System.currentTimeMillis(),
                    amount = amount,
                    description = description,
                    category = category
                )
            )
        }
    }

    fun deleteExpense(expense: Expense) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
        }
    }

    fun addParty(name: String, type: String, phone: String) {
        viewModelScope.launch {
            repository.insertParty(
                Party(name = name, type = type, phone = phone)
            )
        }
    }

    fun addLedgerEntry(partyId: Int, amount: Double, type: String, description: String) {
        viewModelScope.launch {
            val entry = LedgerEntry(
                partyId = partyId,
                dateTimestamp = System.currentTimeMillis(),
                amount = amount,
                type = type,
                description = description
            )
            repository.insertLedgerEntry(entry)
            // Update party balance
            val party = repository.getPartyById(partyId)
            if (party != null) {
                // Customer: Credit means they paid us (balance goes down). Debit means they bought more (balance goes up).
                // Vendor: Credit means we paid them (balance goes up, they owe us). Debit means we bought from them (balance goes down, we owe them).
                // To keep it simple: Balance is Party owes us.
                val balanceChange = if (type == "Debit") amount else -amount
                repository.updateParty(party.copy(balance = party.balance + balanceChange))
            }
        }
    }
}
