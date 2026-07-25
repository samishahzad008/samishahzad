package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SalesRepository
import com.example.data.UserSettings
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class SecurityStep {
    SETTINGS_MAIN,
    EDIT_ACCOUNT,
    CHANGE_PIN,
    FORGOT_PASSWORD_VERIFY,
    RESET_PIN_SUCCESS
}

class SettingsViewModel(private val repository: SalesRepository) : ViewModel() {

    val userSettings: StateFlow<UserSettings?> = repository.userSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _currentSecurityStep = MutableStateFlow(SecurityStep.SETTINGS_MAIN)
    val currentSecurityStep: StateFlow<SecurityStep> = _currentSecurityStep.asStateFlow()

    private val _forgotAnswerInput = MutableStateFlow("")
    val forgotAnswerInput: StateFlow<String> = _forgotAnswerInput.asStateFlow()

    private val _newPinInput = MutableStateFlow("")
    val newPinInput: StateFlow<String> = _newPinInput.asStateFlow()

    private val _securityMessage = MutableStateFlow<String?>(null)
    val securityMessage: StateFlow<String?> = _securityMessage.asStateFlow()

    fun updateUserSettings(settings: UserSettings) {
        viewModelScope.launch {
            repository.updateUserSettings(settings)
            _securityMessage.value = "Account details updated successfully!"
        }
    }

    fun setSecurityStep(step: SecurityStep) {
        _currentSecurityStep.value = step
        _securityMessage.value = null
        _forgotAnswerInput.value = ""
        _newPinInput.value = ""
    }

    fun onForgotAnswerChanged(answer: String) {
        _forgotAnswerInput.value = answer
    }

    fun onNewPinChanged(pin: String) {
        _newPinInput.value = pin
    }

    fun verifyForgotPasswordAnswer(): Boolean {
        val settings = userSettings.value ?: return false
        val isCorrect = _forgotAnswerInput.value.trim().equals(settings.securityAnswer.trim(), ignoreCase = true)
        if (isCorrect) {
            _securityMessage.value = "Security Answer verified! Enter your new PIN below."
        } else {
            _securityMessage.value = "Incorrect security answer. Please try again."
        }
        return isCorrect
    }

    fun resetPin(newPin: String) {
        val settings = userSettings.value ?: return
        if (newPin.length < 4) {
            _securityMessage.value = "PIN must be at least 4 digits."
            return
        }
        val updated = settings.copy(
            isPinEnabled = true,
            securityPin = newPin
        )
        viewModelScope.launch {
            repository.updateUserSettings(updated)
            _securityMessage.value = "PIN reset successfully! Your new PIN is $newPin."
            _currentSecurityStep.value = SecurityStep.RESET_PIN_SUCCESS
        }
    }

    fun togglePinProtection(enabled: Boolean) {
        val settings = userSettings.value ?: return
        viewModelScope.launch {
            repository.updateUserSettings(settings.copy(isPinEnabled = enabled))
        }
    }

    fun seedSampleData() {
        viewModelScope.launch {
            repository.seedSampleDataIfEmpty()
            _securityMessage.value = "Sample inventory & sales loaded successfully!"
        }
    }

    fun clearSecurityMessage() {
        _securityMessage.value = null
    }
}
