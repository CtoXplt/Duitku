package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.CategoryCatalog
import com.example.data.model.CategoryEntity
import com.example.data.model.RecurringType
import com.example.data.model.TransactionEntity
import com.example.data.model.TxType
import com.example.ui.components.NeoBrutalCard
import com.example.ui.components.NeoBrutalCircleButton
import com.example.ui.components.NeoBrutalPill
import com.example.ui.theme.DuitkuTheme
import com.example.ui.theme.InkBlack
import com.example.ui.theme.tabularNumbers
import com.example.util.Formatters
import com.example.util.ReceiptOcrScanner
import com.example.util.ReceiptParser
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorSheet(
    existingTransaction: TransactionEntity?,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (
        existing: TransactionEntity?,
        type: TxType,
        amount: Long,
        categoryId: String,
        title: String,
        note: String?,
        timestamp: Long,
        recurring: RecurringType
    ) -> Unit,
    onDelete: ((TransactionEntity) -> Unit)? = null
) {
    val colors = DuitkuTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedType by remember(existingTransaction) {
        mutableStateOf(existingTransaction?.txType() ?: TxType.EXPENSE)
    }
    var amountDigits by remember(existingTransaction) {
        mutableStateOf(existingTransaction?.amount?.toString() ?: "")
    }
    val filteredCategories = remember(categories, selectedType) {
        categories.filter { it.txType() == selectedType }
    }
    var selectedCategoryId by remember(existingTransaction) {
        val initial = existingTransaction?.categoryId
            ?: categories.firstOrNull { it.txType() == TxType.EXPENSE }?.id.orEmpty()
        mutableStateOf(initial)
    }
    var title by remember(existingTransaction) {
        mutableStateOf(existingTransaction?.title ?: "")
    }
    var note by remember(existingTransaction) {
        mutableStateOf(existingTransaction?.note ?: "")
    }
    var timestamp by remember(existingTransaction) {
        mutableLongStateOf(existingTransaction?.timestamp ?: System.currentTimeMillis())
    }
    var recurring by remember(existingTransaction) {
        mutableStateOf(existingTransaction?.recurringType() ?: RecurringType.NONE)
    }

    var amountError by remember { mutableStateOf<String?>(null) }
    var categoryError by remember { mutableStateOf<String?>(null) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    // Offline ML Kit OCR state
    var isScanningReceipt by remember { mutableStateOf(false) }
    var scanStatusSuccess by remember { mutableStateOf<Boolean?>(null) }
    var scanStatusMessage by remember { mutableStateOf<String?>(null) }
    var rawScannedText by remember { mutableStateOf<String?>(null) }
    var showRawOcrText by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    fun processReceiptUri(uri: Uri, tempFileToCleanup: File? = null) {
        isScanningReceipt = true
        scanStatusMessage = null
        scanStatusSuccess = null
        showRawOcrText = false
        scope.launch {
            val result = ReceiptOcrScanner.recognizeTextFromUri(context, uri)
            tempFileToCleanup?.delete()
            isScanningReceipt = false
            result.onSuccess { text ->
                val trimmed = text.trim()
                rawScannedText = trimmed.takeIf { it.isNotEmpty() }
                if (trimmed.isEmpty()) {
                    scanStatusSuccess = false
                    scanStatusMessage = "Teks struk tidak terdeteksi. Coba foto di tempat lebih terang."
                    return@onSuccess
                }
                val parsed = ReceiptParser.parse(trimmed, categories)
                selectedType = parsed.type
                if (parsed.amount != null && parsed.amount > 0L) {
                    amountDigits = parsed.amount.toString()
                    amountError = null
                }
                val resolvedCategory = parsed.categoryId
                    ?: categories.firstOrNull { it.txType() == parsed.type }?.id
                if (!resolvedCategory.isNullOrBlank()) {
                    selectedCategoryId = resolvedCategory
                    categoryError = null
                }
                if (!parsed.title.isNullOrBlank()) {
                    title = parsed.title
                }
                if (parsed.timestamp != null) {
                    timestamp = parsed.timestamp
                }
                if (!parsed.note.isNullOrBlank() && (existingTransaction == null || note.isBlank())) {
                    note = parsed.note
                }
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                scanStatusSuccess = true
                scanStatusMessage = if (parsed.amount != null) {
                    "Struk terbaca! Periksa nominal & kategori sebelum menyimpan."
                } else {
                    "Teks terbaca, tapi total nominal tidak ditemukan. Isi nominal secara manual."
                }
            }.onFailure {
                scanStatusSuccess = false
                scanStatusMessage = "Gagal memproses gambar struk. Silakan coba gambar lain."
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            processReceiptUri(uri)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        val file = pendingCameraFile
        pendingCameraUri = null
        pendingCameraFile = null
        if (success && uri != null) {
            processReceiptUri(uri, file)
        } else {
            file?.delete()
        }
    }

    fun launchCameraCapture() {
        val (uri, file) = ReceiptOcrScanner.createTempReceiptUri(context)
        pendingCameraUri = uri
        pendingCameraFile = file
        takePictureLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            scanStatusSuccess = false
            scanStatusMessage = "Izin kamera ditolak. Anda tetap bisa scan lewat tombol Galeri."
        }
    }

    val activePastel = if (selectedType == TxType.INCOME) colors.cardMint else colors.cardCoral

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existingTransaction == null) "Tambah Transaksi" else "Edit Transaksi",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.text,
                    fontWeight = FontWeight.ExtraBold
                )
                if (existingTransaction != null && onDelete != null) {
                    NeoBrutalCircleButton(
                        icon = Icons.Rounded.DeleteOutline,
                        contentDescription = "Hapus transaksi",
                        containerColor = colors.cardCoral,
                        size = 40.dp,
                        onClick = {
                            onDelete(existingTransaction)
                            onDismiss()
                        }
                    )
                }
            }

            // Segmented Pill Toggle: Pengeluaran | Pemasukan
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(TxType.EXPENSE, TxType.INCOME).forEach { type ->
                    val isSelected = selectedType == type
                    val pillColor = if (type == TxType.INCOME) colors.cardMint else colors.cardCoral
                    NeoBrutalPill(
                        text = type.label,
                        selected = isSelected,
                        selectedColor = pillColor,
                        unselectedColor = colors.surface,
                        fillWidth = true,
                        onClick = {
                            selectedType = type
                            selectedCategoryId = categories.firstOrNull { it.txType() == type }?.id.orEmpty()
                            categoryError = null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sheet_type_${type.name.lowercase()}")
                    )
                }
            }

            // Offline ML Kit Receipt Scanner Card
            NeoBrutalCard(
                containerColor = colors.cardSky,
                cornerRadius = 20.dp,
                shadowOffset = 4.dp,
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DocumentScanner,
                            contentDescription = "Scan Struk",
                            tint = colors.onPastel,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Scan Struk Otomatis",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onPastel,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeoBrutalPill(
                            text = "Kamera",
                            selected = false,
                            unselectedColor = colors.surface,
                            leadingIcon = Icons.Rounded.PhotoCamera,
                            fillWidth = true,
                            onClick = {
                                if (!isScanningReceipt) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.CAMERA
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        launchCameraCapture()
                                    } else {
                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sheet_scan_camera")
                        )
                        NeoBrutalPill(
                            text = "Galeri",
                            selected = false,
                            unselectedColor = colors.surface,
                            leadingIcon = Icons.Rounded.PhotoLibrary,
                            fillWidth = true,
                            onClick = {
                                if (!isScanningReceipt) {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sheet_scan_gallery")
                        )
                    }

                    if (isScanningReceipt) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.5.dp,
                                color = colors.onPastel
                            )
                            Text(
                                text = "Membaca teks struk...",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onPastel,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    scanStatusMessage?.let { msg ->
                        val bannerBg = if (scanStatusSuccess == true) colors.cardMint else colors.cardCoral
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(bannerBg)
                                .border(1.5.dp, colors.inkBorder, RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onPastel,
                                fontWeight = FontWeight.Bold
                            )
                            if (!rawScannedText.isNullOrBlank()) {
                                Text(
                                    text = if (showRawOcrText) "Sembunyikan teks struk" else "Lihat teks struk",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onPastel,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.clickable { showRawOcrText = !showRawOcrText }
                                )
                                AnimatedVisibility(visible = showRawOcrText) {
                                    Text(
                                        text = rawScannedText.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onPastel.copy(alpha = 0.85f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Framed Large Nominal Input
            NeoBrutalCard(
                containerColor = activePastel,
                cornerRadius = 20.dp,
                shadowOffset = 4.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                OutlinedTextField(
                    value = amountDigits,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(13)
                        amountDigits = digits
                        amountError = null
                    },
                    label = { Text("Nominal (IDR)", color = colors.onPastel) },
                    prefix = {
                        Text(
                            text = "Rp ",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.onPastel
                        )
                    },
                    supportingText = {
                        val preview = Formatters.formatDigitsPreview(amountDigits)
                        Text(
                            text = amountError ?: if (preview.isNotEmpty()) "Terformat: Rp $preview" else "Masukkan angka tanpa titik atau koma",
                            color = if (amountError != null) colors.expense else colors.onPastel.copy(alpha = 0.78f),
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    isError = amountError != null,
                    textStyle = MaterialTheme.typography.headlineSmall.tabularNumbers().copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.onPastel
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sheet_amount_input")
                )
            }

            // Category Icon Grid
            Column {
                Text(
                    text = "Kategori",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.text,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    maxItemsInEachRow = 4
                ) {
                    filteredCategories.forEach { cat ->
                        val isSelected = selectedCategoryId == cat.id
                        val catColor = cat.parsedColor()
                        Column(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) colors.cardYellow else colors.surface)
                                .border(
                                    width = 2.dp,
                                    color = colors.inkBorder,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    selectedCategoryId = cat.id
                                    categoryError = null
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp)
                                .testTag("sheet_cat_${cat.id}"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = CategoryCatalog.iconForKey(cat.iconKey),
                                contentDescription = cat.name,
                                tint = if (isSelected) InkBlack else catColor,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = cat.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) colors.onPastel else colors.text,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                if (categoryError != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = categoryError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.expense,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Title & Note inside Neobrutal cards
            NeoBrutalCard(
                containerColor = colors.surface,
                cornerRadius = 16.dp,
                shadowOffset = 3.dp
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul / Keterangan") },
                    placeholder = {
                        val catName = filteredCategories.firstOrNull { it.id == selectedCategoryId }?.name ?: "Transaksi"
                        Text("Contoh: $catName")
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sheet_title_input")
                )
            }

            NeoBrutalCard(
                containerColor = colors.surface,
                cornerRadius = 16.dp,
                shadowOffset = 3.dp
            ) {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Catatan (opsional)") },
                    maxLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sheet_note_input")
                )
            }

            // Date & Time Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NeoBrutalPill(
                    text = Formatters.formatMediumDate(timestamp),
                    selected = false,
                    unselectedColor = colors.surface,
                    leadingIcon = Icons.Rounded.CalendarToday,
                    fillWidth = true,
                    onClick = { showDatePicker = true },
                    modifier = Modifier.weight(1.3f)
                )
                NeoBrutalPill(
                    text = Formatters.formatTime(timestamp),
                    selected = false,
                    unselectedColor = colors.surface,
                    leadingIcon = Icons.Rounded.AccessTime,
                    fillWidth = true,
                    onClick = { showTimePicker = true },
                    modifier = Modifier.weight(0.9f)
                )
            }

            // Recurring Option
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Repeat,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Transaksi Berulang",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.text,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RecurringType.entries.forEach { rec ->
                        NeoBrutalPill(
                            text = rec.label,
                            selected = recurring == rec,
                            selectedColor = colors.cardLavender,
                            unselectedColor = colors.surface,
                            onClick = { recurring = rec }
                        )
                    }
                }
            }

            // Screen 3 signature Ink Black Capsule CTA Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(CircleShape)
                    .background(InkBlack)
                    .border(2.dp, colors.inkBorder, CircleShape)
                    .clickable {
                        val parsedAmount = amountDigits.toLongOrNull() ?: 0L
                        var valid = true
                        if (parsedAmount <= 0L) {
                            amountError = "Nominal harus lebih dari Rp 0"
                            valid = false
                        }
                        if (selectedCategoryId.isBlank()) {
                            categoryError = "Pilih salah satu kategori"
                            valid = false
                        }
                        if (!valid) return@clickable

                        val finalTitle = title.trim().ifEmpty {
                            filteredCategories.firstOrNull { it.id == selectedCategoryId }?.name ?: selectedType.label
                        }
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSave(
                            existingTransaction,
                            selectedType,
                            parsedAmount,
                            selectedCategoryId,
                            finalTitle,
                            note,
                            timestamp,
                            recurring
                        )
                        onDismiss()
                    }
                    .testTag("sheet_save_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (existingTransaction == null) "Simpan ${selectedType.label}" else "Simpan Perubahan",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = timestamp)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { pickedDate ->
                            val pickedCal = Calendar.getInstance().apply { timeInMillis = pickedDate }
                            val currentCal = Calendar.getInstance().apply { timeInMillis = timestamp }
                            currentCal.set(
                                pickedCal.get(Calendar.YEAR),
                                pickedCal.get(Calendar.MONTH),
                                pickedCal.get(Calendar.DAY_OF_MONTH)
                            )
                            timestamp = currentCal.timeInMillis
                        }
                        showDatePicker = false
                    }
                ) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val cal = remember(timestamp) { Calendar.getInstance().apply { timeInMillis = timestamp } }
        val timePickerState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Pilih Jam") },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val updated = Calendar.getInstance().apply {
                            timeInMillis = timestamp
                            set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                            set(Calendar.MINUTE, timePickerState.minute)
                        }
                        timestamp = updated.timeInMillis
                        showTimePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Batal") }
            }
        )
    }
}
