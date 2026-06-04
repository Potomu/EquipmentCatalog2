package com.example.equipmentcatalog.presentation.auth

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.equipmentcatalog.data.repository.AuthRepository
import com.example.equipmentcatalog.domain.model.User
import kotlinx.coroutines.launch

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _loginState = MutableLiveData<LoginState>()
    val loginState: LiveData<LoginState> get() = _loginState

    private val _currentUser = MutableLiveData<User?>()
    val currentUser: LiveData<User?> get() = _currentUser

    init {
        _currentUser.value = authRepository.getCurrentUser()
    }

    fun loginServer(username: String, password: String) {
        viewModelScope.launch {
            _loginState.value = LoginState.Loading

            val authResponse = authRepository.loginServer(username, password)

            if (authResponse != null) {
                _currentUser.value = authRepository.getCurrentUser()
                _loginState.value = LoginState.Success
            } else {
                _loginState.value = LoginState.Error("Неверный логин или пароль")
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            _currentUser.value = null
        }
    }

    fun loadSavedUser() {
        authRepository.loadUserFromSession()
    }

    fun checkSavedSession(): Boolean {
        return authRepository.isLoggedIn()
    }

    fun isAdmin(): Boolean {
        return authRepository.getUserRole() == "admin"
    }

    sealed class LoginState {
        object Idle : LoginState()
        object Loading : LoginState()
        object Success : LoginState()
        data class Error(val message: String) : LoginState()
    }
}