package com.stylo.shop.feature.admin.ui.users

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stylo.shop.R
import com.stylo.shop.core.model.UserRole
import com.stylo.shop.core.network.ApiResult
import com.stylo.shop.core.ui.UiEffect
import com.stylo.shop.feature.admin.data.AdminUsersRepository
import com.stylo.shop.feature.admin.model.NewAdminUser
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminUserCreateUiState(
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val password: String = "",
    val role: UserRole = UserRole.STAFF,
    val nameError: Boolean = false,
    val emailError: Boolean = false,
    val passwordError: Boolean = false,
    val saving: Boolean = false,
    val created: Boolean = false,
)

@HiltViewModel
class AdminUserCreateViewModel @Inject constructor(
    private val repository: AdminUsersRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminUserCreateUiState())
    val uiState: StateFlow<AdminUserCreateUiState> = _uiState.asStateFlow()

    private val _effects = Channel<UiEffect>(Channel.BUFFERED)
    val effects: Flow<UiEffect> = _effects.receiveAsFlow()

    fun onFullNameChange(value: String) {
        _uiState.update { it.copy(fullName = value, nameError = false) }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, emailError = false) }
    }

    fun onPhoneChange(value: String) {
        _uiState.update { it.copy(phone = value) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, passwordError = false) }
    }

    fun onRoleSelected(role: UserRole) {
        _uiState.update { it.copy(role = role) }
    }

    fun submit() {
        val state = _uiState.value
        if (state.saving) return

        val nameError = state.fullName.isBlank()
        val emailError = !EMAIL_PATTERN.matches(state.email.trim())
        val passwordError = state.password.length < MIN_PASSWORD_LENGTH
        if (nameError || emailError || passwordError) {
            _uiState.update {
                it.copy(nameError = nameError, emailError = emailError, passwordError = passwordError)
            }
            return
        }

        _uiState.update { it.copy(saving = true) }
        viewModelScope.launch {
            val result = repository.createUser(
                NewAdminUser(
                    email = state.email.trim(),
                    password = state.password,
                    fullName = state.fullName.trim(),
                    phone = state.phone.trim().ifEmpty { null },
                    role = state.role,
                ),
            )
            when (result) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(saving = false, created = true) }
                    _effects.send(UiEffect.ShowMessageRes(R.string.admin_user_created))
                }

                is ApiResult.Failure -> {
                    _uiState.update { it.copy(saving = false) }
                    _effects.send(UiEffect.ShowError(result.error))
                }
            }
        }
    }

    private companion object {
        val EMAIL_PATTERN = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
        const val MIN_PASSWORD_LENGTH = 8
    }
}
