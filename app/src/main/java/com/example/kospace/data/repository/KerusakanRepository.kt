package com.example.kospace.data.repository

import com.example.kospace.data.model.LaporanKerusakan
import kotlinx.coroutines.flow.StateFlow

interface KerusakanRepository {
    val laporanList: StateFlow<List<LaporanKerusakan>>
    fun refresh()
    fun updateStatusPenanganan(id: String, statusBaru: String, catatan: String?)
    fun tambahLaporan(laporan: LaporanKerusakan)
    fun batalkanLaporan(id: String)
    suspend fun uploadFotoKerusakan(bytes: ByteArray, fileName: String): String
}
