package com.example.equipmentcatalog.presentation

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import android.util.Log
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Observer
import androidx.lifecycle.lifecycleScope
import com.example.equipmentcatalog.EquipmentCatalogApp
import com.example.equipmentcatalog.databinding.ActivityAuthBinding
import com.example.equipmentcatalog.presentation.auth.AuthViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AuthActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAuthBinding
    private val authViewModel: AuthViewModel by viewModels {
        EquipmentCatalogApp.getViewModelFactory()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Log.d("AuthActivity", "onCreate started")

        binding = ActivityAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)

        authViewModel.loadSavedUser()

        if (authViewModel.checkSavedSession()) {
            Log.d("AuthActivity", "User already logged in, navigating to Main")
            navigateToMain()
            return
        }

        setupToolbar()
        setupClickListeners()
        observeLoginState()

        Log.d("AuthActivity", "onCreate completed")
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "СибНИА НИО-9"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)
    }

    override fun onSupportNavigateUp(): Boolean {
        goBackToSplash()
        return true
    }

    override fun onBackPressed() {
        super.onBackPressed()
        goBackToSplash()
    }

    private fun goBackToSplash() {
        val intent = Intent(this, SplashActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
        startActivity(intent)
        finish()
    }

    private fun setupClickListeners() {
        binding.btnLogin.setOnClickListener {
            val login = binding.etLogin.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()

            if (validateInput(login, password)) {
                authViewModel.loginServer(login, password)
            }
        }
    }

    private fun validateInput(login: String, password: String): Boolean {
        var isValid = true

        if (login.isEmpty()) {
            binding.tilLogin.error = "Введите логин"
            isValid = false
        } else {
            binding.tilLogin.error = null
        }

        if (password.isEmpty()) {
            binding.tilPassword.error = "Введите пароль"
            isValid = false
        } else {
            binding.tilPassword.error = null
        }

        return isValid
    }

    private fun observeLoginState() {
        authViewModel.loginState.observe(this, Observer { state ->
            when (state) {
                is AuthViewModel.LoginState.Loading -> {
                    showLoading(true)
                }
                is AuthViewModel.LoginState.Success -> {
                    showLoading(false)

                    // Получаем значение из LiveData
                    val user = authViewModel.currentUser.value

                    Log.d("AuthActivity", "=== LOGIN SUCCESS ===")
                    Log.d("AuthActivity", "Username: ${user?.username}")
                    Log.d("AuthActivity", "Role: ${user?.role}")

                    val welcomeMessage = if (user?.role == "admin") {
                        "Добро пожаловать, Администратор!"
                    } else {
                        "Добро пожаловать, ${user?.username ?: "Пользователь"}!"
                    }

                    Toast.makeText(
                        this@AuthActivity,
                        welcomeMessage,
                        Toast.LENGTH_SHORT
                    ).show()

                    syncModulesAfterLogin()

                    navigateToMain()
                }
                is AuthViewModel.LoginState.Error -> {
                    showLoading(false)
                    Toast.makeText(
                        this@AuthActivity,
                        state.message,
                        Toast.LENGTH_LONG
                    ).show()
                }
                else -> {}
            }
        })
    }

    private fun syncModulesAfterLogin() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                Log.d("AuthActivity", "Starting initial sync after login...")
                val moduleRepository = EquipmentCatalogApp.getModuleRepository()

                // Проверяем доступность сети
                if (moduleRepository.isNetworkAvailable()) {
                    val result = moduleRepository.syncModules()
                    if (result.isSuccess) {
                        Log.d("AuthActivity", "Initial sync completed successfully")
                    } else {
                        Log.d("AuthActivity", "Initial sync failed, will retry later")
                    }
                } else {
                    Log.d("AuthActivity", "No network connection, using cached data")
                }
            } catch (e: Exception) {
                Log.e("AuthActivity", "Initial sync error: ${e.message}", e)
            }
        }
    }

    private fun showLoading(show: Boolean) {
        binding.progressBar.visibility = if (show) View.VISIBLE else View.GONE
        binding.btnLogin.isEnabled = !show
    }

    private fun navigateToMain(isGuest: Boolean = false) {
        Log.d("AuthActivity", "Navigating to MainActivity, isGuest=$isGuest")
        val intent = Intent(this, MainActivity::class.java).apply {
            putExtra("is_guest", isGuest)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }
}