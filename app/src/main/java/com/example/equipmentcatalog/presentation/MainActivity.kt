package com.example.equipmentcatalog.presentation

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.equipmentcatalog.EquipmentCatalogApp
import com.example.equipmentcatalog.R
import com.example.equipmentcatalog.presentation.ui.details.*
import com.example.equipmentcatalog.presentation.ui.menu.MainMenuFragment
import com.example.equipmentcatalog.databinding.ActivityMainBinding
import com.example.equipmentcatalog.presentation.ui.scanner.BarcodeScannerFragment
import com.example.equipmentcatalog.presentation.ui.search.SearchActivity
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var currentFragmentTitle: String = "Список оборудования"
    private var isGuest: Boolean = false

    companion object {
        private const val CAMERA_PERMISSION_REQUEST = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        isGuest = intent.getBooleanExtra("is_guest", false)
        Log.d("MainActivity", "onCreate, isGuest=$isGuest")


        setupToolbar()

        val openModuleId = intent.getIntExtra("open_module_id", -1)
        val openModuleDetails = intent.getBooleanExtra("open_module_details", false)

        if (savedInstanceState == null) {
            if (openModuleDetails && openModuleId != -1) {
                val fragment = ModuleDetailFragment.newInstance(openModuleId)
                supportFragmentManager.beginTransaction()
                    .replace(R.id.fragment_container, fragment)
                    .commit()
                updateToolbarTitle("Детали модуля")
                showBackButton(true)
            } else {
                loadInitialFragment()
            }
        }
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(false)
            setDisplayShowHomeEnabled(false)
            title = currentFragmentTitle
        }

        binding.toolbar.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_search -> {
                val intent = Intent(this, SearchActivity::class.java)
                startActivity(intent)
                true
            }
            R.id.action_scan -> {
                openScanner()
                true
            }
            R.id.action_info -> {
                showInfoDialog()
                true
            }
            R.id.action_logout -> {
                logout()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showInfoDialog() {
        AlertDialog.Builder(this)
            .setTitle("Информация")
            .setMessage("Версия приложения: 1.0.0\n\nПриложение для учета оборудования СибНИА")
            .setPositiveButton("OK", null)
            .show()
    }

    private fun openScanner() {
        Log.d("MainActivity", "Opening barcode scanner")

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED) {

            navigateToScanner()
        } else {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.CAMERA),
                CAMERA_PERMISSION_REQUEST
            )
        }
    }

    private fun navigateToScanner() {
        try {
            val fragment = BarcodeScannerFragment()

            supportFragmentManager.popBackStack(null, androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE)

            supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack("scanner")
                .commit()

            updateToolbarTitle("Сканирование")
            showBackButton(true)
        } catch (e: Exception) {
            Log.e("MainActivity", "Error navigating to scanner", e)
            Toast.makeText(this, "Ошибка открытия сканера", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        when (requestCode) {
            CAMERA_PERMISSION_REQUEST -> {
                if (grantResults.isNotEmpty() &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    navigateToScanner()
                } else {
                    Toast.makeText(
                        this,
                        "Нет доступа к камере",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun logout() {
        Log.d("MainActivity", "Logout called")

        lifecycleScope.launch {
            EquipmentCatalogApp.getAuthRepository().logout()
            val intent = Intent(this@MainActivity, AuthActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }

    override fun onBackPressed() {
        Log.d("MainActivity", "backStackEntryCount: ${supportFragmentManager.backStackEntryCount}")

        if (supportFragmentManager.backStackEntryCount > 0) {
            super.onBackPressed()
            Log.d("MainActivity", "after pop, backStackEntryCount: ${supportFragmentManager.backStackEntryCount}")

            if (supportFragmentManager.backStackEntryCount == 0) {
                showBackButton(false)
                updateToolbarTitle("Список оборудования")
            }
        } else {
            if (isGuest) {
                goBackToAuth()
            } else {
                finishAffinity()
            }
        }
    }

    private fun loadInitialFragment() {
        val fragment = MainMenuFragment()
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commitNow()
        updateToolbarTitle("Список оборудования")
        showBackButton(false)
    }

    private fun goBackToAuth() {
        val intent = Intent(this, AuthActivity::class.java)
        startActivity(intent)
        finish()
    }

    fun updateToolbarTitle(title: String) {
        currentFragmentTitle = title
        supportActionBar?.title = title
    }

    fun showBackButton(show: Boolean) {
        supportActionBar?.setDisplayHomeAsUpEnabled(show)
        supportActionBar?.setDisplayShowHomeEnabled(show)
    }
}