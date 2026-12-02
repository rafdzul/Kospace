package com.example.kospace.ui.feature_anak_kos.kulkas

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kospace.data.model.ItemKulkas
import com.example.kospace.data.model.User
import com.example.kospace.data.repository.AuthRepository
import com.example.kospace.data.repository.KulkasRepository
import com.example.kospace.data.repository.SupabaseAuthRepository
import com.example.kospace.data.repository.SupabaseKulkasRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class KulkasViewModel(
    private val kulkasRepository: KulkasRepository = SupabaseKulkasRepository,
    private val authRepository: AuthRepository = SupabaseAuthRepository
) : ViewModel() {

    val currentUser: StateFlow<User?> = authRepository.currentUser

    private val _selectedTab = MutableStateFlow(0) // 0: Semua Barang, 1: Barang Saya
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    private val _isUploading = MutableStateFlow(false)
    val isUploading: StateFlow<Boolean> = _isUploading.asStateFlow()

    private val _uploadError = MutableStateFlow<String?>(null)
    val uploadError: StateFlow<String?> = _uploadError.asStateFlow()

    val filteredItems: StateFlow<List<ItemKulkas>> = combine(
        kulkasRepository.items,
        _selectedTab,
        authRepository.currentUser
    ) { items, tab, user ->
        if (tab == 1) {
            items.filter { it.ownerId == user?.id }
        } else {
            items
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allItemsCount: StateFlow<Int> = kulkasRepository.items
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val myItemCount: StateFlow<Int> = combine(
        kulkasRepository.items,
        authRepository.currentUser
    ) { items, user ->
        items.count { it.ownerId == user?.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun refresh() {
        kulkasRepository.refresh()
    }

    fun setTab(index: Int) {
        _selectedTab.value = index
    }

    fun clearUploadError() {
        _uploadError.value = null
    }

    fun hapusItem(id: String) {
        kulkasRepository.hapusItem(id)
    }

    fun tambahItem(
        context: Context,
        imageUri: Uri?,
        itemName: String,
        quantity: Int,
        unit: String,
        expirationDate: String,
        addedDate: String,
        note: String?,
        onSuccess: () -> Unit
    ) {
        if (_isUploading.value) return
        val user = currentUser.value
        val ownerId = user?.id ?: "u2"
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
                    val fileName = "kulkas_${ownerId}_${nowMillis}.$ext"
                    withContext(Dispatchers.IO) {
                        kulkasRepository.uploadFotoKulkas(bytes, fileName)
                    }
                } else {
                    null
                }

                val newItem = ItemKulkas(
                    id = "k_$nowMillis",
                    ownerId = ownerId,
                    ownerName = user?.name ?: "Dimas Saputra",
                    roomNumber = user?.roomNumber ?: "Kamar 04",
                    itemName = itemName,
                    quantity = quantity,
                    unit = unit,
                    expirationDate = expirationDate,
                    note = note?.ifBlank { null },
                    imageUrl = uploadedUrl,
                    addedDate = addedDate
                )
                kulkasRepository.tambahItem(newItem)
                onSuccess()
            } catch (e: Exception) {
                e.printStackTrace()
                _uploadError.value = "Gagal menyimpan barang kulkas: ${e.localizedMessage ?: "Coba lagi"}"
            } finally {
                _isUploading.value = false
            }
        }
    }
}
