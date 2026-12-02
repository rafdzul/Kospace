package com.example.kospace.ui.feature_anak_kos.kerusakan

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kospace.data.model.LaporanKerusakan
import com.example.kospace.data.model.User
import com.example.kospace.data.repository.AuthRepository
import com.example.kospace.data.repository.KerusakanRepository
import com.example.kospace.data.repository.SupabaseAuthRepository
import com.example.kospace.data.repository.SupabaseKerusakanRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class KerusakanViewModel(
    private val kerusakanRepository: KerusakanRepository = SupabaseKerusakanRepository,
    private val authRepository: AuthRepository = SupabaseAuthRepository
) : ViewModel() {

    val currentUser: StateFlow<User?> = authRepository.currentUser

    private val _isUploading = MutableStateFlow(false)
    val isUploading: StateFlow<Boolean> = _isUploading.asStateFlow()

    private val _uploadError = MutableStateFlow<String?>(null)
    val uploadError: StateFlow<String?> = _uploadError.asStateFlow()

    // Hanya tampilkan laporan milik anak kos yang sedang login
    val laporanList: StateFlow<List<LaporanKerusakan>> = combine(
        kerusakanRepository.laporanList,
        authRepository.currentUser
    ) { list, user ->
        if (user == null) emptyList()
        else list.filter { it.tenantId == user.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedFilter = MutableStateFlow("Semua")
    val selectedFilter: StateFlow<String> = _selectedFilter.asStateFlow()

    val filteredList: StateFlow<List<LaporanKerusakan>> = combine(
        laporanList,
        _selectedFilter
    ) { list, filter ->
        when (filter) {
            "Diproses" -> list.filter { it.status == "Diproses" || it.status == "Pending" }
            "Selesai" -> list.filter { it.status == "Selesai" }
            else -> list
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun refresh() {
        kerusakanRepository.refresh()
    }

    fun setFilter(filter: String) {
        _selectedFilter.value = filter
    }

    fun clearUploadError() {
        _uploadError.value = null
    }

    fun getLaporanById(id: String): LaporanKerusakan? {
        return laporanList.value.find { it.id == id }
    }

    fun tambahLaporan(
        context: Context,
        imageUri: Uri?,
        title: String,
        locationCategory: String,
        description: String,
        onSuccess: () -> Unit
    ) {
        val user = currentUser.value ?: return
        if (user.name.isBlank() || _isUploading.value) return

        val nowMillis = System.currentTimeMillis()
        _isUploading.value = true
        _uploadError.value = null

        viewModelScope.launch {
            try {
                val uploadedUrl = if (imageUri != null) {
                    val bytes = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(imageUri)?.use { it.readBytes() }
                            ?: throw IllegalStateException("Gagal membaca foto dari galeri")
                    }
                    val mimeType = context.contentResolver.getType(imageUri)
                    val ext = when {
                        mimeType?.contains("png", ignoreCase = true) == true -> "png"
                        mimeType?.contains("webp", ignoreCase = true) == true -> "webp"
                        else -> "jpg"
                    }
                    val fileName = "kerusakan_${user.id}_${nowMillis}.$ext"
                    withContext(Dispatchers.IO) {
                        kerusakanRepository.uploadFotoKerusakan(bytes, fileName)
                    }
                } else {
                    null
                }

                val report = LaporanKerusakan(
                    id = "$nowMillis",
                    ticketCode = "REP-00${(4..99).random()}",
                    tenantId = user.id,
                    tenantName = user.name,
                    roomNumber = user.roomNumber ?: "Kamar 04",
                    title = title,
                    categoryLocation = locationCategory,
                    description = description,
                    imageUrl = uploadedUrl,
                    status = "Pending",
                    reportDate = "Hari ini, Baru saja"
                )
                kerusakanRepository.tambahLaporan(report)
                onSuccess()
            } catch (e: Exception) {
                e.printStackTrace()
                _uploadError.value = "Gagal mengirim laporan kerusakan: ${e.localizedMessage ?: "Coba lagi"}"
            } finally {
                _isUploading.value = false
            }
        }
    }

    fun batalkanLaporan(id: String) {
        kerusakanRepository.batalkanLaporan(id)
    }
}
