package com.example.kospace.ui.feature_anak_kos.pembayaran

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.kospace.data.model.MonthPeriodHelper
import com.example.kospace.ui.components.KospaceTopBar
import com.example.kospace.ui.components.StatusAlertDialog
import com.example.kospace.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnakKosBayarTagihanScreen(
    bulan: String,
    nominal: Double,
    onBackClick: () -> Unit,
    onPaymentSubmitted: () -> Unit,
    viewModel: PembayaranViewModel = viewModel()
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val riwayatPembayaran by viewModel.riwayatPembayaran.collectAsStateWithLifecycle()
    val isUploading by viewModel.isUploading.collectAsStateWithLifecycle()
    val uploadError by viewModel.uploadError.collectAsStateWithLifecycle()

    val upcomingMonths = remember { MonthPeriodHelper.generateUpcomingMonths(18) }

    val paidLabels = remember(riwayatPembayaran, upcomingMonths) {
        upcomingMonths
            .filter { opt ->
                MonthPeriodHelper.isMonthPaidInPayments(riwayatPembayaran, opt.monthNumber, opt.year)
            }
            .map { it.label }
            .toSet()
    }

    var selectedMonths by remember(bulan, paidLabels) {
        val defaultSelection = upcomingMonths
            .firstOrNull { it.label.equals(bulan, ignoreCase = true) && it.label !in paidLabels }
            ?.label
        mutableStateOf(if (defaultSelection != null) listOf(defaultSelection) else emptyList())
    }
    var nominalInput by remember { mutableStateOf("") }
    var monthDropdownExpanded by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var showPreviewModal by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedImageUri = uri
            errorMessage = null
            viewModel.clearUploadError()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    Scaffold(
        topBar = {
            KospaceTopBar(
                title = "Bayar Tagihan Kos",
                onBackClick = onBackClick
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(BackgroundLight)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Informasi Pembayaran",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    OutlinedTextField(
                        value = currentUser?.name ?: "-",
                        onValueChange = {},
                        enabled = false,
                        label = { Text("Pembayaran Atas Nama") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    ExposedDropdownMenuBox(
                        expanded = monthDropdownExpanded,
                        onExpandedChange = { monthDropdownExpanded = !monthDropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = if (selectedMonths.isEmpty()) "" else selectedMonths.joinToString(", "),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Pembayaran Untuk Bulan") },
                            placeholder = { Text("Pilih satu atau beberapa bulan") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = monthDropdownExpanded)
                            },
                            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )

                        ExposedDropdownMenu(
                            expanded = monthDropdownExpanded,
                            onDismissRequest = { monthDropdownExpanded = false }
                        ) {
                            // Hanya tampilkan bulan yang belum lunas
                            val availableMonths = upcomingMonths.filter { opt -> opt.label !in paidLabels }

                            if (availableMonths.isEmpty()) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Semua bulan sudah lunas ✓",
                                            color = TextSecondary,
                                            fontSize = 13.sp
                                        )
                                    },
                                    enabled = false,
                                    onClick = {}
                                )
                            } else {
                                availableMonths.forEach { option ->
                                    val isSelected = option.label in selectedMonths

                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Checkbox(
                                                    checked = isSelected,
                                                    onCheckedChange = null
                                                )
                                                Text(
                                                    text = option.label,
                                                    color = TextPrimary
                                                )
                                            }
                                        },
                                        onClick = {
                                            selectedMonths = if (isSelected) {
                                                selectedMonths - option.label
                                            } else {
                                                (selectedMonths + option.label).sortedBy { label ->
                                                    upcomingMonths.indexOfFirst { it.label == label }
                                                }
                                            }
                                            errorMessage = null
                                        }
                                    )
                                }
                            }

                            HorizontalDivider()
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Selesai (${selectedMonths.size} bulan dipilih)",
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryBlue
                                    )
                                },
                                onClick = { monthDropdownExpanded = false }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = nominalInput,
                        onValueChange = { input ->
                            if (input.all { it.isDigit() }) {
                                nominalInput = input
                                errorMessage = null
                            }
                        },
                        label = { Text("Nominal yang Ditransfer (Rp)") },
                        placeholder = { Text("Masukkan nominal transfer") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Unggah Bukti Transfer / Resi",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    if (selectedImageUri == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfaceLightBlue)
                                .border(
                                    width = 1.5.dp,
                                    color = CardBorderDivider,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable(enabled = !isUploading) {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudUpload,
                                    contentDescription = null,
                                    tint = PrimaryBlue,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Pilih Foto Bukti Transfer",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PrimaryBlue
                                )
                                Text(
                                    text = "Format JPG, PNG dari galeri HP",
                                    fontSize = 11.sp,
                                    color = TextSecondary
                                )
                            }
                        }
                    } else {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = StatusGreenContainer.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = 1.5.dp,
                                    color = StatusGreen,
                                    shape = RoundedCornerShape(14.dp)
                                )
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(240.dp)
                                        .background(Color(0xFF12161F))
                                        .clickable(enabled = !isUploading) {
                                            showPreviewModal = true
                                        }
                                ) {
                                    AsyncImage(
                                        model = selectedImageUri,
                                        contentDescription = "Preview Bukti Transfer",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )

                                    // Badge status di kiri atas
                                    Surface(
                                        color = StatusGreen,
                                        shape = RoundedCornerShape(20.dp),
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Foto Siap Diunggah",
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }

                                    // Hint perbesar di kanan bawah
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(20.dp),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ZoomIn,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Perbesar",
                                                color = Color.White,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }

                                // Bar aksi Ganti / Hapus
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color.White)
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        enabled = !isUploading,
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Image,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Ganti Foto", fontSize = 12.sp)
                                    }

                                    OutlinedButton(
                                        onClick = { selectedImageUri = null },
                                        enabled = !isUploading,
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusRed),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Hapus foto",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Hapus", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Catatan Tambahan (Opsional)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )

                    val activeError = errorMessage ?: uploadError
                    if (activeError != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = activeError,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onBackClick,
                            enabled = !isUploading,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Batal")
                        }

                        Button(
                            onClick = {
                                val amountVal = nominalInput.toDoubleOrNull()
                                val imageUri = selectedImageUri
                                when {
                                    selectedMonths.isEmpty() -> {
                                        errorMessage = "Silakan pilih minimal 1 bulan pembayaran"
                                    }
                                    amountVal == null || amountVal <= 0 -> {
                                        errorMessage = "Masukkan nominal transfer yang valid (lebih dari 0)"
                                    }
                                    imageUri == null -> {
                                        errorMessage = "Silakan pilih foto bukti transfer dari galeri terlebih dahulu"
                                    }
                                    else -> {
                                        viewModel.kirimBuktiBayar(
                                            context = context,
                                            imageUri = imageUri,
                                            monthPeriods = selectedMonths,
                                            totalAmount = amountVal,
                                            note = note,
                                            onSuccess = { showSuccessDialog = true }
                                        )
                                    }
                                }
                            },
                            enabled = !isUploading,
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            if (isUploading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Text("Kirim Bukti", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPreviewModal && selectedImageUri != null) {
        Dialog(
            onDismissRequest = { showPreviewModal = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .wrapContentHeight()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Preview Bukti Transfer",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 260.dp, max = 460.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF12161F)),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = selectedImageUri,
                            contentDescription = "Preview Penuh Bukti Transfer",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { showPreviewModal = false },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Tutup", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // Alert Status: Pembayaran Berhasil
    if (showSuccessDialog) {
        StatusAlertDialog(
            isSuccess = true,
            title = "Pembayaran Berhasil",
            message = "Bukti pembayaran untuk ${selectedMonths.joinToString(", ")} berhasil diunggah dan tercatat Lunas.",
            onDismiss = {
                showSuccessDialog = false
                onPaymentSubmitted()
            }
        )
    }

    // Alert Status: Pembayaran Gagal
    if (uploadError != null) {
        StatusAlertDialog(
            isSuccess = false,
            title = "Pembayaran Gagal",
            message = uploadError ?: "Terjadi kesalahan saat mengunggah bukti transfer.",
            onDismiss = { viewModel.clearUploadError() }
        )
    }
}
