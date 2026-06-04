package com.example.equipmentcatalog.presentation

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.example.equipmentcatalog.databinding.ActivitySplashBinding
import com.example.equipmentcatalog.utils.TokenManager

class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding
    private lateinit var tokenManager: TokenManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        tokenManager = TokenManager(this)

        setupClickListeners()

        // Проверяем, есть ли сохраненная сессия
        checkAutoLogin()
    }

    private fun checkAutoLogin() {
        // Проверяем, есть ли токены и не истекли ли они
        val hasTokens = tokenManager.hasTokens()
        val isExpired = tokenManager.isTokenExpired()

        if (hasTokens && !isExpired) {
            // Токен есть и не истек - автоматически входим
            Handler(Looper.getMainLooper()).postDelayed({
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            }, 500)
        }
        // Если нет токенов - показываем экран с кнопкой входа
    }

    private fun setupClickListeners() {
        binding.buttonLogin.setOnClickListener {
            startActivity(Intent(this, AuthActivity::class.java))
            finish()
        }

        binding.buttonHelp.setOnClickListener {
            showHelpDialog()
        }
    }

    private fun showHelpDialog() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Помощь")
            .setMessage("""
                Данное приложение предназначено для сотрудников ФАО СибНИА.
                
                Возможности:
                - Просмотр каталога оборудования
                - Поиск по штрихкоду
                - Добавление оборудования
                - Отслеживание поверок и премещений
                
                Для начала работы нажмите "Войти в систему"
            """.trimIndent())
            .setPositiveButton("OK", null)
            .show()
    }
}