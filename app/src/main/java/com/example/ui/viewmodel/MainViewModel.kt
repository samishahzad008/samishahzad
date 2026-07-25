package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SalesRepository
import com.example.data.UserSettings
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class AppTab(val route: String, val title: String) {
    DASHBOARD("dashboard", "Dashboard"),
    BILLS("bills", "Bills"),
    CLOSING("closing", "Closing Sheet"),
    INVENTORY("inventory", "Inventory"),
    SETTINGS("settings", "Settings")
}

class MainViewModel(private val repository: SalesRepository) : ViewModel() {

    private val _selectedTab = MutableStateFlow(AppTab.DASHBOARD)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _isDarkTheme = MutableStateFlow(true)
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    val userSettings: StateFlow<UserSettings?> = repository.userSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _isUnlocked = MutableStateFlow(true)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    init {
        viewModelScope.launch {
            repository.userSettings.collect { settings ->
                if (settings != null && settings.isPinEnabled) {
                    // Lock if PIN enabled
                    _isUnlocked.value = false
                } else {
                    _isUnlocked.value = true
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun toggleTheme() {
        _isDarkTheme.value = !_isDarkTheme.value
    }

    fun verifyPin(enteredPin: String): Boolean {
        val pin = userSettings.value?.securityPin ?: "1234"
        val correct = enteredPin == pin
        if (correct) {
            _isUnlocked.value = true
        }
        return correct
    }

    fun lockApp() {
        if (userSettings.value?.isPinEnabled == true) {
            _isUnlocked.value = false
        }
    }
}
