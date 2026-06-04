package com.example.equipmentcatalog.domain.model

import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.ceil

enum class VerificationStatus {
    ACTIVE,
    EXPIRING,
    EXPIRED,
    UNKNOWN
}

data class Verification(
    val id: Int,
    val moduleId: Int,
    val verificationDate: String,
    val verificationLink: String? = null,
    val verificationResult: String? = null,
    val createdAt: String? = null,
    val verificationOrganization: String? = null,
    val verificationEndDate: String? = null,
    val equipmentName: String? = null
) {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    private fun getEndDate(): Date? {
        return try {
            verificationEndDate?.let { dateFormat.parse(it) }
        } catch (e: Exception) {
            null
        }
    }

    private fun getCurrentDate(): Date {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.time
    }

    /**
     * Расчет количества дней до окончания поверки
     */
    fun getDaysUntilExpiry(): Int {
        val endDate = getEndDate() ?: return 0
        val currentDate = getCurrentDate()
        val diffInMillis = endDate.time - currentDate.time
        return ceil(diffInMillis / (1000.0 * 60 * 60 * 24)).toInt()
    }

    /**
     * Получение текста статуса
     */
    fun getStatusText(): String {
        val days = getDaysUntilExpiry()
        val status = getStatus()

        return when {
            verificationEndDate.isNullOrEmpty() -> "Дата не указана"
            status == VerificationStatus.EXPIRED -> "Просрочена"
            days == 0 -> "Заканчивается сегодня"
            days == 1 -> "Остался 1 день"
            days <= 4 -> "Осталось $days дня"
            else -> "Осталось $days дней"
        }
    }

    /**
     * Вычисление статуса для определения цвета
     */
    fun getStatus(): VerificationStatus {
        val endDate = getEndDate() ?: return VerificationStatus.UNKNOWN
        val days = getDaysUntilExpiry()

        return when {
            days < 0 -> VerificationStatus.EXPIRED
            days <= 30 -> VerificationStatus.EXPIRING
            else -> VerificationStatus.ACTIVE
        }
    }

    /**
     * Получение цвета статуса
     */
    fun getStatusColor(): Int {
        return when (getStatus()) {
            VerificationStatus.ACTIVE -> android.graphics.Color.parseColor("#4CAF50")
            VerificationStatus.EXPIRING -> android.graphics.Color.parseColor("#FF9800")
            VerificationStatus.EXPIRED -> android.graphics.Color.parseColor("#F44336")
            VerificationStatus.UNKNOWN -> android.graphics.Color.parseColor("#9E9E9E")
        }
    }
}