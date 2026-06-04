package com.example.equipmentcatalog.presentation.ui.scanner

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Toast
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.equipmentcatalog.EquipmentCatalogApp
import com.example.equipmentcatalog.R
import com.example.equipmentcatalog.databinding.FragmentBarcodeScannerBinding
import com.example.equipmentcatalog.domain.model.Module
import com.example.equipmentcatalog.presentation.MainActivity
import com.example.equipmentcatalog.presentation.AddModuleActivity
import com.example.equipmentcatalog.presentation.ui.details.ModuleDetailFragment
import com.example.equipmentcatalog.utils.BarcodeScanner
import com.google.mlkit.vision.barcode.common.Barcode
import kotlinx.coroutines.launch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class BarcodeScannerFragment : Fragment() {

    private var _binding: FragmentBarcodeScannerBinding? = null
    private val binding get() = _binding!!

    private var cameraExecutor: ExecutorService? = null
    private var barcodeScanner: BarcodeScanner? = null
    private var isScanning = true
    private var camera: Camera? = null
    private var isFlashOn = false

    private var lastBarcodeType: Int = Barcode.TYPE_UNKNOWN
    private var lastBarcodeRawValue: String = ""

    companion object {
        private const val CAMERA_PERMISSION_REQUEST = 1001
        private const val REQUEST_ADD_MODULE = 1002
        private const val TAG = "BarcodeScannerFragment"

        // Константы для типов штрих-кодов (для удобства)
        private const val TYPE_UNKNOWN = 0
        private const val TYPE_CODE_128 = 1
        private const val TYPE_CODE_39 = 2
        private const val TYPE_CODE_93 = 3
        private const val TYPE_CODABAR = 4
        private const val TYPE_DATA_MATRIX = 5
        private const val TYPE_EAN_13 = 6
        private const val TYPE_EAN_8 = 7
        private const val TYPE_ITF = 8
        private const val TYPE_QR_CODE = 9
        private const val TYPE_UPC_A = 10
        private const val TYPE_UPC_E = 11
        private const val TYPE_PDF417 = 12
        private const val TYPE_AZTEC = 13

        fun getBarcodeTypeName(type: Int): String {
            return when (type) {
                TYPE_UNKNOWN -> "Неизвестный"
                TYPE_CODE_128 -> "Code 128"
                TYPE_CODE_39 -> "Code 39"
                TYPE_CODE_93 -> "Code 93"
                TYPE_CODABAR -> "Codabar"
                TYPE_DATA_MATRIX -> "Data Matrix"
                TYPE_EAN_13 -> "EAN-13"
                TYPE_EAN_8 -> "EAN-8"
                TYPE_ITF -> "ITF"
                TYPE_QR_CODE -> "QR-код"
                TYPE_UPC_A -> "UPC-A"
                TYPE_UPC_E -> "UPC-E"
                TYPE_PDF417 -> "PDF417"
                TYPE_AZTEC -> "Aztec"
                else -> "Неизвестный ($type)"
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBarcodeScannerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        (requireActivity() as MainActivity).updateToolbarTitle("Сканирование штрихкода")
        (requireActivity() as MainActivity).showBackButton(true)

        setupClickListeners()
        checkCameraPermission()
    }

    private fun setupClickListeners() {
        binding.buttonFlash.setOnClickListener {
            toggleFlash()
        }

        binding.etManualInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performManualSearch()
                true
            } else {
                false
            }
        }

        binding.etManualInput.setOnClickListener {
            binding.etManualInput.isCursorVisible = true
        }
    }

    /**
     * Очищает значение штрих-кода от служебных символов
     * Особенно актуально для формата Code 39, который добавляет A по краям
     */
    private fun cleanBarcodeValue(rawValue: String, barcodeType: Int): String {
        var cleaned = rawValue.trim()

        // Используем те же числа, что и в getBarcodeTypeName
        when (barcodeType) {
            2 -> { // Code 39
                // Убираем символ A с начала и конца
                if (cleaned.startsWith("A")) {
                    cleaned = cleaned.substring(1)
                }
                if (cleaned.endsWith("A")) {
                    cleaned = cleaned.substring(0, cleaned.length - 1)
                }
                // Убираем звёздочки, если есть
                if (cleaned.startsWith("*")) {
                    cleaned = cleaned.substring(1)
                }
                if (cleaned.endsWith("*")) {
                    cleaned = cleaned.substring(0, cleaned.length - 1)
                }
                // Убираем символ $, если есть
                if (cleaned.startsWith("$")) {
                    cleaned = cleaned.substring(1)
                }
                if (cleaned.endsWith("$")) {
                    cleaned = cleaned.substring(0, cleaned.length - 1)
                }
            }
            4 -> { // Codabar
                if (cleaned.length > 2) {
                    val firstChar = cleaned.first()
                    val lastChar = cleaned.last()
                    if (firstChar in listOf('A', 'B', 'C', 'D') &&
                        lastChar in listOf('A', 'B', 'C', 'D')) {
                        cleaned = cleaned.substring(1, cleaned.length - 1)
                    }
                }
            }
            1 -> { // Code 128
                val nonPrintable = listOf("\u001D", "\u001E", "\u001F")
                for (char in nonPrintable) {
                    cleaned = cleaned.replace(char, "")
                }
            }
        }

        val charsToRemove = listOf("*", "$", "%", "^")
        for (char in charsToRemove) {
            if (cleaned.startsWith(char)) {
                cleaned = cleaned.substring(1)
            }
            if (cleaned.endsWith(char)) {
                cleaned = cleaned.substring(0, cleaned.length - 1)
            }
        }

        Log.d(TAG, "cleanBarcodeValue: original='$rawValue', cleaned='$cleaned', type=${getBarcodeTypeName(barcodeType)}")
        return cleaned
    }

    private fun vibrateOnCameraScan() {
        try {
            val vibrator = requireContext().getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            if (vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(200, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    vibrator.vibrate(200)
                }
                Log.d(TAG, "Vibration triggered for camera scan")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error vibrating", e)
        }
    }

    private fun performManualSearch() {
        val query = binding.etManualInput.text.toString().trim()
        if (query.isNotEmpty()) {
            hideKeyboard()
            if (!isScanning) {
                resumeScanning()
            } else {
                stopScanning()
            }
            // При ручном вводе тип неизвестен, но очистка всё равно нужна
            val cleanedQuery = cleanBarcodeValue(query, Barcode.TYPE_UNKNOWN)
            handleBarcodeResult(cleanedQuery, Barcode.TYPE_UNKNOWN)
        } else {
            Toast.makeText(requireContext(), "Введите штрихкод", Toast.LENGTH_SHORT).show()
        }
    }

    private fun hideKeyboard() {
        val imm = requireActivity().getSystemService(android.content.Context.INPUT_METHOD_SERVICE)
                as android.view.inputmethod.InputMethodManager
        imm.hideSoftInputFromWindow(binding.etManualInput.windowToken, 0)
        binding.etManualInput.clearFocus()
    }

    private fun checkCameraPermission() {
        when {
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED -> {
                startCamera()
            }
            else -> {
                requestPermissions(
                    arrayOf(Manifest.permission.CAMERA),
                    CAMERA_PERMISSION_REQUEST
                )
            }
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
                    startCamera()
                } else {
                    Toast.makeText(
                        requireContext(),
                        "Для сканирования необходимо разрешение на камеру",
                        Toast.LENGTH_LONG
                    ).show()
                    parentFragmentManager.popBackStack()
                }
            }
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(requireContext())

        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()

                val preview = Preview.Builder()
                    .setTargetResolution(android.util.Size(1280, 720))
                    .build()
                    .also {
                        it.setSurfaceProvider(binding.previewView.surfaceProvider)
                    }

                cameraExecutor = Executors.newSingleThreadExecutor()

                barcodeScanner = BarcodeScanner(
                    onBarcodeDetected = { barcodeValue, barcodeType ->
                        if (isScanning) {
                            Log.d(TAG, "Barcode detected by camera: $barcodeValue, type: $barcodeType")
                            isScanning = false
                            lastBarcodeType = barcodeType
                            lastBarcodeRawValue = barcodeValue
                            lifecycleScope.launch {
                                vibrateOnCameraScan()
                                // Очищаем значение штрих-кода от служебных символов
                                val cleanedValue = cleanBarcodeValue(barcodeValue, barcodeType)
                                handleBarcodeResult(cleanedValue, barcodeType)
                            }
                        }
                    },
                    onError = { error ->
                        Log.e(TAG, "Scanning error", error)
                        requireActivity().runOnUiThread {
                            Toast.makeText(
                                requireContext(),
                                "Ошибка сканирования: ${error.message}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )

                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setImageQueueDepth(2)
                    .setTargetResolution(android.util.Size(1280, 720))
                    .build()
                    .also {
                        it.setAnalyzer(cameraExecutor!!, barcodeScanner!!)
                    }

                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                cameraProvider.unbindAll()
                camera = cameraProvider.bindToLifecycle(
                    this,
                    cameraSelector,
                    preview,
                    imageAnalysis
                )

                try {
                    camera?.cameraControl?.setLinearZoom(0.5f)
                } catch (e: Exception) {
                    Log.d(TAG, "Zoom not supported")
                }

                binding.progressBar.visibility = View.GONE
                binding.previewView.visibility = View.VISIBLE

            } catch (e: Exception) {
                Log.e(TAG, "Camera start failed", e)
                Toast.makeText(
                    requireContext(),
                    "Не удалось запустить камеру: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
                closeScanner()
            }
        }, ContextCompat.getMainExecutor(requireContext()))
    }

    private fun handleBarcodeResult(barcodeValue: String, barcodeType: Int = Barcode.TYPE_UNKNOWN) {
        Log.d(TAG, "Handling barcode result: $barcodeValue, type: ${getBarcodeTypeName(barcodeType)}")

        if (barcodeValue.isBlank()) {
            resumeScanning()
            return
        }

        val barcodeTypeName = getBarcodeTypeName(barcodeType)

        if (isFlashOn) {
            try {
                camera?.cameraControl?.enableTorch(false)
                isFlashOn = false
                updateFlashButtonState()
            } catch (e: Exception) {
                Log.e(TAG, "Error turning off flash", e)
            }
        }

        binding.resultLayout.visibility = View.VISIBLE
        binding.textResult.text = """
            Найден код: $barcodeValue
            Тип: $barcodeTypeName
        """.trimIndent()

        searchModuleByBarcode(barcodeValue, barcodeTypeName)
        stopScanning()
    }

    private fun searchModuleByBarcode(barcodeValue: String, barcodeTypeName: String) {
        Log.d(TAG, "Searching for module with barcode: $barcodeValue")
        binding.textResult.append("\n\nПоиск модуля в базе данных...")

        lifecycleScope.launch {
            try {
                val moduleRepository = EquipmentCatalogApp.getModuleRepository()
                val module = moduleRepository.findModuleByBarcode(barcodeValue)
                val existingButtonsLayout = binding.resultLayout.findViewById<LinearLayout>(R.id.buttonsContainer)
                existingButtonsLayout?.let {
                    binding.resultLayout.removeView(it)
                }

                if (module != null) {
                    Log.d(TAG, "Module found: ${module.name}")
                    binding.textResult.text = """
                Найден код: $barcodeValue
                             
                Модуль найден в базе данных!
                
                Название: ${module.name}
                Тип: ${module.moduleType ?: "Не указан"}
                Серийный номер: ${module.serialNumber}
                Заводской номер: ${module.factoryNumber ?: "Не указан"}
                Идентификационный номер: ${module.identificationNumber ?: "Не указан"}
                Производитель: ${module.manufacturerName ?: "Не указан"}
                Группа: ${module.equipmentGroup ?: "Не указана"}
            """.trimIndent()

                    binding.buttonRetry.text = "Перейти к модулю"
                    binding.buttonRetry.visibility = View.VISIBLE
                    binding.buttonRetry.setOnClickListener {
                        openModuleDetails(module)
                    }
                    binding.buttonFlash.visibility = View.GONE

                } else {
                    Log.d(TAG, "Module not found for barcode: $barcodeValue")

                    val resultText = StringBuilder()
                    resultText.append("Найден код: $barcodeValue\n")
                    resultText.append("Тип: $barcodeTypeName\n\n")
                    resultText.append("Модуль не найден в базе данных\n\n")

                    binding.textResult.text = resultText.toString()

                    val mainButtonsLayout = LinearLayout(requireContext()).apply {
                        id = R.id.buttonsContainer
                        orientation = LinearLayout.VERTICAL
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply {
                            topMargin = 16
                        }
                    }

                    val isAdmin = checkIfAdmin()
                    Log.d(TAG, "Is admin: $isAdmin")

                    if (isAdmin) {
                        Log.d(TAG, "Showing add button for admin")

                        val addButton = Button(requireContext()).apply {
                            text = "Добавить модуль"
                            layoutParams = LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                            ).apply {
                                bottomMargin = 8
                            }
                            setOnClickListener { openAddModuleScreen(barcodeValue, barcodeTypeName) }
                            setTextColor(ContextCompat.getColor(requireContext(), android.R.color.white))
                            backgroundTintList = ColorStateList.valueOf(
                                ContextCompat.getColor(requireContext(), R.color.red)
                            )
                        }
                        mainButtonsLayout.addView(addButton)
                    } else {
                        Toast.makeText(requireContext(), "Модуль не найден", Toast.LENGTH_LONG).show()
                    }

                    val scanAgainButton = Button(requireContext()).apply {
                        text = "Сканировать снова"
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        )
                        setOnClickListener { resumeScanning() }
                        setTextColor(ContextCompat.getColor(requireContext(), android.R.color.white))
                        backgroundTintList = ColorStateList.valueOf(
                            ContextCompat.getColor(requireContext(), R.color.gray)
                        )
                    }
                    mainButtonsLayout.addView(scanAgainButton)

                    binding.resultLayout.addView(mainButtonsLayout)

                    binding.buttonRetry.visibility = View.GONE
                    binding.buttonFlash.visibility = View.GONE
                }

            } catch (e: Exception) {
                Log.e(TAG, "Error searching module", e)
                binding.textResult.append("\n\nОшибка поиска: ${e.message}")

                binding.buttonRetry.text = "Повторить"
                binding.buttonRetry.visibility = View.VISIBLE
                binding.buttonRetry.setOnClickListener {
                    searchModuleByBarcode(barcodeValue, barcodeTypeName)
                }
            }
        }
    }

    private fun checkIfAdmin(): Boolean {
        val tokenManager = com.example.equipmentcatalog.utils.TokenManager(requireContext())
        val userRole = tokenManager.getUserRole()
        return userRole == "admin"
    }

    private fun openAddModuleScreen(barcodeValue: String, barcodeTypeName: String) {
        val intent = Intent(requireContext(), AddModuleActivity::class.java).apply {
            putExtra("barcode", barcodeValue)
            putExtra("barcode_type", barcodeTypeName)
        }
        startActivityForResult(intent, REQUEST_ADD_MODULE)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == REQUEST_ADD_MODULE) {
            when (resultCode) {
                Activity.RESULT_OK -> {
                    Toast.makeText(requireContext(), "Модуль успешно добавлен", Toast.LENGTH_SHORT).show()
                    resumeScanning()
                }
                Activity.RESULT_CANCELED -> {
                    resumeScanning()
                }
            }
        }
    }

    private fun searchBarcodeOnInternet(barcodeValue: String) {
        try {
            val searchQuery = "https://www.google.com/search?q=$barcodeValue"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(searchQuery))
            startActivity(intent)
            Log.d(TAG, "Searching barcode on internet: $barcodeValue")
        } catch (e: Exception) {
            Log.e(TAG, "Error opening browser", e)
            Toast.makeText(requireContext(), "Не удалось открыть браузер", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openModuleDetails(module: Module) {
        try {
            val fragment = ModuleDetailFragment.newInstance(module.id)
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack("module_detail")
                .commit()
        } catch (e: Exception) {
            Log.e(TAG, "Error opening module details", e)
            Toast.makeText(requireContext(), "Ошибка открытия модуля", Toast.LENGTH_SHORT).show()
        }
    }

    private fun stopScanning() {
        isScanning = false
        binding.buttonFlash.visibility = View.GONE
    }

    private fun resumeScanning() {
        Log.d(TAG, "Resuming scanning")
        isScanning = true
        binding.resultLayout.visibility = View.GONE
        binding.buttonFlash.visibility = View.VISIBLE
        binding.buttonRetry.visibility = View.GONE
        binding.etManualInput.text?.clear()
        updateFlashButtonState()
    }

    private fun updateFlashButtonState() {
        val color = if (isFlashOn) {
            ContextCompat.getColor(requireContext(), android.R.color.holo_orange_light)
        } else {
            ContextCompat.getColor(requireContext(), android.R.color.white)
        }
        binding.buttonFlash.imageTintList = ColorStateList.valueOf(color)
        binding.buttonFlash.contentDescription = if (isFlashOn) {
            "Выключить вспышку"
        } else {
            "Включить вспышку"
        }
    }

    private fun toggleFlash() {
        try {
            val camera = this.camera ?: run {
                Toast.makeText(requireContext(), "Камера не инициализирована", Toast.LENGTH_SHORT).show()
                return
            }

            val cameraInfo = camera.cameraInfo
            if (!cameraInfo.hasFlashUnit()) {
                Toast.makeText(requireContext(), "Устройство не поддерживает вспышку", Toast.LENGTH_SHORT).show()
                return
            }

            isFlashOn = !isFlashOn
            camera.cameraControl.enableTorch(isFlashOn)
            updateFlashButtonState()

            Log.d(TAG, "Flash toggled: $isFlashOn")

        } catch (e: Exception) {
            Log.e(TAG, "Error toggling flash", e)
            Toast.makeText(requireContext(), "Ошибка при переключении вспышки", Toast.LENGTH_SHORT).show()
        }
    }

    private fun closeScanner() {
        try {
            camera?.cameraControl?.enableTorch(false)
        } catch (e: Exception) {
            Log.e(TAG, "Error turning off flash", e)
        }
        parentFragmentManager.popBackStack()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        cameraExecutor?.shutdown()
        barcodeScanner?.close()

        try {
            camera?.cameraControl?.enableTorch(false)
        } catch (e: Exception) {
            Log.e(TAG, "Error turning off flash", e)
        }

        _binding = null
    }
}