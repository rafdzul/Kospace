package com.example.kospace.data.repository

import com.example.kospace.data.model.PembayaranKos
import com.example.kospace.data.remote.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

object SupabasePembayaranRepository : PembayaranRepository {
    private val scope = CoroutineScope(Dispatchers.IO)

    private val _riwayatPembayaran = MutableStateFlow<List<PembayaranKos>>(emptyList())
    override val riwayatPembayaran: StateFlow<List<PembayaranKos>> = _riwayatPembayaran.asStateFlow()

    init {
        refresh()
    }

    override fun refresh() {
        scope.launch {
            try {
                val list = SupabaseClient.client
                    .from("pembayaran_kos")
                    .select()
                    .decodeList<PembayaranKos>()
                _riwayatPembayaran.value = list
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    override fun kirimBuktiBayar(pembayaran: PembayaranKos) {
        _riwayatPembayaran.update { listOf(pembayaran) + it }
        scope.launch {
            try {
                SupabaseClient.client.from("pembayaran_kos").insert(pembayaran)
                refresh()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    override suspend fun kirimBuktiBayarBatch(pembayaranList: List<PembayaranKos>) {
        if (pembayaranList.isEmpty()) return
        SupabaseClient.client.from("pembayaran_kos").insert(pembayaranList)
        _riwayatPembayaran.update { pembayaranList + it }
        refresh()
    }

    override suspend fun uploadBuktiTransfer(bytes: ByteArray, fileName: String): String {
        val bucket = SupabaseClient.client.storage.from("bukti-pembayaran")
        bucket.upload(fileName, bytes) {
            upsert = true
        }
        return bucket.publicUrl(fileName)
    }
}
