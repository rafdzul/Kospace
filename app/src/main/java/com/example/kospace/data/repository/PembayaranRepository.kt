package com.example.kospace.data.repository

import com.example.kospace.data.model.PembayaranKos
import kotlinx.coroutines.flow.StateFlow

interface PembayaranRepository {
    val riwayatPembayaran: StateFlow<List<PembayaranKos>>
    fun refresh()
    fun kirimBuktiBayar(pembayaran: PembayaranKos)
    suspend fun kirimBuktiBayarBatch(pembayaranList: List<PembayaranKos>)
    suspend fun uploadBuktiTransfer(bytes: ByteArray, fileName: String): String
}
