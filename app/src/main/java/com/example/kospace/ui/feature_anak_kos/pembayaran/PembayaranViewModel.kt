package com.example.kospace.ui.feature_anak_kos.pembayaran

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kospace.data.model.MonthPeriodHelper
import com.example.kospace.data.model.PembayaranKos
import com.example.kospace.data.model.User
import com.example.kospace.data.repository.AuthRepository
import com.example.kospace.data.repository.PembayaranRepository
import com.example.kospace.data.repository.SupabaseAuthRepository
import com.example.kospace.data.repository.SupabasePembayaranRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PembayaranViewModel(
    private val pembayaranRepository: PembayaranRepository = SupabasePembayaranRepository,
    private val authRepository: AuthRepository = SupabaseAuthRepository
) : ViewModel() {

    val currentUser: StateFlow<User?> = authRepository.currentUser

    private val _isUploading = MutableStateFlow(false)
    val isUploading: StateFlow<Boolean> = _isUploading.asStateFlow()

    private val _uploadError = MutableStateFlow<String?>(null)
    val uploadError: StateFlow<String?> = _uploadError.asStateFlow()

    val riwayatPembayaran: StateFlow<List<PembayaranKos>> = combine(
        pembayaranRepository.riwayatPembayaran,
        authRepository.currentUser
    ) { list, user ->
        if (user == null) emptyList()
        else list
            .filter { it.tenantId == user.id }
            .sortedByDescending { p -> MonthPeriodHelper.parseMonthPeriodKey(p.monthPeriod) ?: 0 }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun refresh() {
        pembayaranRepository.refresh()
    }

    fun clearUploadError() {
        _uploadError.value = null
    }

    fun kirimBuktiBayar(
        context: Context,
        imageUri: Uri,
        monthPeriods: List<String>,
        totalAmount: Double,
        note: String?,
        onSuccess: () -> Unit
    ) {
        val user = currentUser.value ?: return
        if (monthPeriods.isEmpty() || _isUploading.value) return

        _isUploading.value = true
        _uploadError.value = null

        viewModelScope.launch {
            try {
                val nowMillis = System.currentTimeMillis()
                val bytes = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(imageUri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("Gagal membaca file gambar dari galeri")
                }

                val mimeType = context.contentResolver.getType(imageUri)
                val ext = when {
                    mimeType?.contains("png", ignoreCase = true) == true -> "png"
                    mimeType?.contains("webp", ignoreCase = true) == true -> "webp"
                    else -> "jpg"
                }
                val fileName = "bukti_${user.id}_${nowMillis}.$ext"

                val proofUrl = withContext(Dispatchers.IO) {
                    pembayaranRepository.uploadBuktiTransfer(bytes, fileName)
                }

                val amountPerMonth = totalAmount / monthPeriods.size
                val dateLabel = MonthPeriodHelper.shortDateLabel()
                val cleanNote = note?.ifBlank { null }

                val payments = monthPeriods.mapIndexed { index, period ->
                    PembayaranKos(
                        id = "p_${nowMillis}_$index",
                        tenantId = user.id,
                        tenantName = user.name,
                        roomNumber = user.roomNumber ?: "-",
                        monthPeriod = period,
                        amount = amountPerMonth,
                        paymentDate = dateLabel,
                        status = "Lunas",
                        proofImageUrl = proofUrl,
                        note = cleanNote
                    )
                }

                withContext(Dispatchers.IO) {
                    pembayaranRepository.kirimBuktiBayarBatch(payments)
                }

                onSuccess()
            } catch (e: Exception) {
                e.printStackTrace()
                _uploadError.value = "Gagal mengunggah bukti transfer: ${e.localizedMessage ?: "Coba lagi"}"
            } finally {
                _isUploading.value = false
            }
        }
    }
}
