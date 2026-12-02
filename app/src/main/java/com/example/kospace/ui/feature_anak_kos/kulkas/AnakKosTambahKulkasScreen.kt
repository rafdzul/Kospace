package com.example.kospace.ui.feature_anak_kos.kulkas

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Remove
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.kospace.ui.components.KospaceTopBar
import com.example.kospace.ui.components.StatusAlertDialog
import com.example.kospace.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnakKosTambahKulkasScreen(
    onBackClick: () -> Unit,
    onItemAdded: () -> Unit,
    viewModel: KulkasViewModel = viewModel()
) {
    val context = LocalContext.current
    val isUploading by viewModel.isUploading.collectAsStateWithLifecycle()
    val uploadError by viewModel.uploadError.collectAsStateWithLifecycle()

    var itemName by remember { mutableStateOf("") }
    var quantity by remember { mutableIntStateOf(1) }
    var unit by remember { mutableStateOf("Botol") }
    var expirationDate by remember {
        mutableStateOf(
            SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")).format(
                Date(System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000)
            )
        )
    }
    var note by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var showPreviewModal by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedImageUri = uri
            validationError = null
            viewModel.clearUploadError()
        }
    }

    val unitOptions = listOf("Botol", "Porsi", "Lembar", "Slice", "Pcs", "Pack")
    var unitDropdownExpanded by remember { mutableStateOf(false) }

    // tambahan
    var addedDate by remember {
        mutableStateOf(
            SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")).format(Date())
        )
    }

    var showAddedDatePicker by remember { mutableStateOf(false) }

    var showExpirationDatePicker by remember {
        mutableStateOf(false)
    }

    Scaffold(
        topBar = {
            KospaceTopBar(
                title = "Tambah Barang ke Kulkas",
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
                    OutlinedTextField(
                        value = itemName,
                        onValueChange = { itemName = it },
                        label = { Text("Nama Makanan / Minuman") },
                        placeholder = { Text("misal: Susu UHT, Buah Apel") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Jumlah & Satuan",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Stepper
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .background(SurfaceLightBlue, RoundedCornerShape(8.dp))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            IconButton(onClick = { if (quantity > 1) quantity-- }) {
                                Icon(imageVector = Icons.Default.Remove, contentDescription = "Kurang")
                            }
                            Text(
                                text = "$quantity",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            IconButton(onClick = { quantity++ }) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = "Tambah")
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        // Satuan Dropdown
                        ExposedDropdownMenuBox(
                            expanded = unitDropdownExpanded,
                            onExpandedChange = { unitDropdownExpanded = !unitDropdownExpanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = unit,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Satuan") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitDropdownExpanded) },
                                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(
                                expanded = unitDropdownExpanded,
                                onDismissRequest = { unitDropdownExpanded = false }
                            ) {
                                unitOptions.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option) },
                                        onClick = {
                                            unit = option
                                            unitDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // tambahan
                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = addedDate,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Tanggal Masuk Kulkas") },
                        trailingIcon = {
                            IconButton(onClick = {
                                showAddedDatePicker = true
                            }) {
                                Icon(
                                    imageVector = Icons.Default.DateRange,
                                    contentDescription = "Pilih tanggal masuk"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showAddedDatePicker = true
                            }
                    )

                    if (showAddedDatePicker) {
                        val datePickerState = rememberDatePickerState(
                            initialSelectedDateMillis = System.currentTimeMillis()
                        )

                        DatePickerDialog(
                            onDismissRequest = {
                                showAddedDatePicker = false
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    datePickerState.selectedDateMillis?.let { millis ->
                                        addedDate = SimpleDateFormat(
                                            "dd MMM yyyy",
                                            Locale("id", "ID")
                                        ).apply {
                                            timeZone = TimeZone.getTimeZone("UTC")
                                        }.format(Date(millis))
                                    }
                                    showAddedDatePicker = false
                                }) {
                                    Text("Pilih")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = {
                                    showAddedDatePicker = false
                                }) {
                                    Text("Batal")
                                }
                            }
                        ) {
                            DatePicker(state = datePickerState)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = expirationDate,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Tanggal Kedaluwarsa") },
                        trailingIcon = {
                            IconButton(onClick = {
                                showExpirationDatePicker = true
                            }) {
                                Icon(
                                    imageVector = Icons.Default.DateRange,
                                    contentDescription = "Pilih tanggal kedaluwarsa"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    if (showExpirationDatePicker) {
                        val expirationPickerState = rememberDatePickerState(
                            initialSelectedDateMillis = System.currentTimeMillis()
                        )

                        DatePickerDialog(
                            onDismissRequest = {
                                showExpirationDatePicker = false
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    expirationPickerState.selectedDateMillis?.let { millis ->
                                        expirationDate = SimpleDateFormat(
                                            "dd MMM yyyy",
                                            Locale("id", "ID")
                                        ).apply {
                                            timeZone = TimeZone.getTimeZone("UTC")
                                        }.format(Date(millis))
                                    }

                                    showExpirationDatePicker = false
                                }) {
                                    Text("Pilih")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = {
                                    showExpirationDatePicker = false
                                }) {
                                    Text("Batal")
                                }
                            }
                        ) {
                            DatePicker(state = expirationPickerState)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Unggah Foto Wadah / Label",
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
                                    text = "Pilih Foto Wadah / Label",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PrimaryBlue
                                )
                                Text(
                                    text = "Format JPG, PNG dari galeri HP (Opsional)",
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
                                        .height(220.dp)
                                        .background(Color(0xFF12161F))
                                        .clickable(enabled = !isUploading) {
                                            showPreviewModal = true
                                        }
                                ) {
                                    AsyncImage(
                                        model = selectedImageUri,
                                        contentDescription = "Preview Foto Wadah",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )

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

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Catatan / Label Wadah (Opsional)") },
                        placeholder = { Text("misal: Label: Rian 04") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )

                    if (validationError != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = validationError!!,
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
                                if (itemName.isBlank()) {
                                    validationError = "Nama makanan/minuman tidak boleh kosong"
                                } else {
                                    validationError = null
                                    viewModel.tambahItem(
                                        context = context,
                                        imageUri = selectedImageUri,
                                        itemName = itemName.trim(),
                                        quantity = quantity,
                                        unit = unit,
                                        expirationDate = expirationDate,
                                        addedDate = addedDate,
                                        note = note,
                                        onSuccess = { showSuccessDialog = true }
                                    )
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
                                Text("Simpan ke Kulkas", fontWeight = FontWeight.Bold)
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
                        text = "Preview Foto Barang",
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
                            contentDescription = "Preview Penuh Foto Barang",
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

    if (showSuccessDialog) {
        StatusAlertDialog(
            isSuccess = true,
            title = "Berhasil Disimpan",
            message = "\"${itemName.trim()}\" berhasil ditambahkan ke Kulkas Bersama.",
            onDismiss = {
                showSuccessDialog = false
                onItemAdded()
            }
        )
    }

    if (uploadError != null) {
        StatusAlertDialog(
            isSuccess = false,
            title = "Gagal Menyimpan",
            message = uploadError ?: "Terjadi kesalahan saat menyimpan barang kulkas.",
            onDismiss = { viewModel.clearUploadError() }
        )
    }
}
