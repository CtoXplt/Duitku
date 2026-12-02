package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.CategoryCatalog
import com.example.data.model.CategoryEntity
import com.example.data.model.SettingsState
import com.example.data.model.ThemeMode
import com.example.data.model.TxType
import com.example.data.model.parseHexColor
import com.example.ui.components.CategoryBadge
import com.example.ui.components.NeoBrutalCard
import com.example.ui.components.NeoBrutalCircleButton
import com.example.ui.components.NeoBrutalPill
import com.example.ui.components.SparkleDoodle
import com.example.ui.theme.DuitkuTheme
import com.example.ui.theme.InkBlack
import com.example.util.Formatters

@Composable
fun PengaturanScreen(
    settings: SettingsState,
    categories: List<CategoryEntity>,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetMonthlyBudget: (Long) -> Unit,
    onSetBudgetAlert80: (Boolean) -> Unit,
    onSaveCategory: (CategoryEntity?, String, TxType, String, String) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    onExportJsonBackup: () -> Unit,
    onImportJsonBackup: () -> Unit,
    onExportCsvAll: () -> Unit,
    onLoadSampleData: () -> Unit,
    onSetPin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onClearAllData: () -> Unit,
    onBack: () -> Unit = {},
    openBudgetDialogImmediately: Boolean = false,
    onBudgetDialogConsumed: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = DuitkuTheme.colors
    var showBudgetDialog by remember(openBudgetDialogImmediately) {
        mutableStateOf(openBudgetDialogImmediately)
    }
    var showCategoryManager by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var showCategoryEditor by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var deleteStep by remember { mutableStateOf(0) }

    if (openBudgetDialogImmediately) {
        onBudgetDialogConsumed()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 124.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NeoBrutalCircleButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali",
                        onClick = onBack,
                        containerColor = colors.cardYellow,
                        size = 42.dp,
                        modifier = Modifier.testTag("settings_back_btn")
                    )
                    Text(
                        text = "Pengaturan",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.text,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // Theme Card (Lavender)
            item {
                NeoBrutalCard(
                    containerColor = colors.cardLavender,
                    cornerRadius = 22.dp,
                    shadowOffset = 4.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, tint = colors.onPastel)
                            Text(
                                text = "Tampilan Tema",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onPastel,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                val selected = settings.themeMode == mode
                                NeoBrutalPill(
                                    text = mode.label,
                                    selected = selected,
                                    selectedColor = colors.cardMint,
                                    unselectedColor = colors.surface,
                                    fillWidth = true,
                                    onClick = { onSetThemeMode(mode) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_theme_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            // Budget & Kategori (White)
            item {
                NeoBrutalCard(
                    containerColor = colors.surface,
                    cornerRadius = 22.dp,
                    shadowOffset = 4.dp
                ) {
                    Column {
                        SettingsActionRow(
                            icon = Icons.Rounded.Savings,
                            title = "Budget Bulanan",
                            subtitle = if (settings.monthlyBudget > 0L) {
                                Formatters.formatRupiah(settings.monthlyBudget)
                            } else {
                                "Belum diatur"
                            },
                            textColor = colors.text,
                            subColor = colors.textMuted,
                            onClick = { showBudgetDialog = true },
                            testTag = "settings_budget_row"
                        )
                        HorizontalDivider(thickness = 1.5.dp, color = colors.inkBorder.copy(alpha = 0.2f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pengingat Budget 80%",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.text,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Tampilkan peringatan saat pemakaian mencapai 80%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted
                                )
                            }
                            Switch(
                                checked = settings.budgetAlert80Enabled,
                                onCheckedChange = onSetBudgetAlert80
                            )
                        }
                        HorizontalDivider(thickness = 1.5.dp, color = colors.inkBorder.copy(alpha = 0.2f))
                        SettingsActionRow(
                            icon = Icons.Rounded.Category,
                            title = "Kelola Kategori",
                            subtitle = "${categories.size} kategori aktif",
                            textColor = colors.text,
                            subColor = colors.textMuted,
                            onClick = { showCategoryManager = true },
                            testTag = "settings_categories_row"
                        )
                    }
                }
            }

            // Keamanan & Backup Data (Warm Butter Yellow)
            item {
                NeoBrutalCard(
                    containerColor = colors.cardYellow,
                    cornerRadius = 22.dp,
                    shadowOffset = 4.dp
                ) {
                    Column {
                        SettingsActionRow(
                            icon = Icons.Rounded.Lock,
                            title = "Kunci PIN 4 Digit",
                            subtitle = if (settings.pinHash != null) "Aktif — ketuk untuk ubah atau matikan" else "Nonaktif",
                            textColor = colors.onPastel,
                            subColor = colors.onPastel.copy(alpha = 0.78f),
                            onClick = { showPinSetupDialog = true },
                            testTag = "settings_pin_row"
                        )
                        HorizontalDivider(thickness = 1.5.dp, color = colors.inkBorder.copy(alpha = 0.25f))
                        SettingsActionRow(
                            icon = Icons.Rounded.DataObject,
                            title = "Backup Data (JSON)",
                            subtitle = "Simpan seluruh transaksi, kategori & pengaturan",
                            textColor = colors.onPastel,
                            subColor = colors.onPastel.copy(alpha = 0.78f),
                            onClick = onExportJsonBackup,
                            testTag = "settings_backup_json"
                        )
                        HorizontalDivider(thickness = 1.5.dp, color = colors.inkBorder.copy(alpha = 0.25f))
                        SettingsActionRow(
                            icon = Icons.Rounded.FileUpload,
                            title = "Restore Data (JSON)",
                            subtitle = "Pulihkan data dari file backup Duitku",
                            textColor = colors.onPastel,
                            subColor = colors.onPastel.copy(alpha = 0.78f),
                            onClick = onImportJsonBackup,
                            testTag = "settings_restore_json"
                        )
                        HorizontalDivider(thickness = 1.5.dp, color = colors.inkBorder.copy(alpha = 0.25f))
                        SettingsActionRow(
                            icon = Icons.Rounded.FileDownload,
                            title = "Ekspor Semua ke CSV",
                            subtitle = "Format tabel untuk Excel / Google Sheets",
                            textColor = colors.onPastel,
                            subColor = colors.onPastel.copy(alpha = 0.78f),
                            onClick = onExportCsvAll,
                            testTag = "settings_export_csv"
                        )
                    }
                }
            }

            // Data Contoh & Reset (Bubblegum Pink)
            item {
                NeoBrutalCard(
                    containerColor = colors.cardPink,
                    cornerRadius = 22.dp,
                    shadowOffset = 4.dp
                ) {
                    Column {
                        SettingsActionRow(
                            icon = Icons.Rounded.Science,
                            title = "Muat Data Contoh",
                            subtitle = "Isi transaksi contoh untuk mencoba grafik & laporan",
                            textColor = colors.onPastel,
                            subColor = colors.onPastel.copy(alpha = 0.78f),
                            onClick = onLoadSampleData,
                            testTag = "settings_load_seed"
                        )
                        HorizontalDivider(thickness = 1.5.dp, color = colors.inkBorder.copy(alpha = 0.25f))
                        SettingsActionRow(
                            icon = Icons.Rounded.DeleteForever,
                            title = "Hapus Semua Data",
                            subtitle = "Kosongkan seluruh catatan transaksi dan pengaturan",
                            textColor = colors.onPastel,
                            subColor = colors.onPastel.copy(alpha = 0.78f),
                            tintColor = InkBlack,
                            onClick = { deleteStep = 1 },
                            testTag = "settings_clear_all"
                        )
                    }
                }
            }

            // Footer khusus
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 8.dp)
                        .testTag("settings_footer"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "By",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SparkleDoodle(
                            fillColor = colors.cardYellow,
                            size = 14.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "CtoXplt",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.text,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        SparkleDoodle(
                            fillColor = colors.cardLavender,
                            size = 14.dp
                        )
                    }
                }
            }
        }
    }

    // Monthly Budget Dialog
    if (showBudgetDialog) {
        var budgetDigits by remember {
            mutableStateOf(if (settings.monthlyBudget > 0L) settings.monthlyBudget.toString() else "")
        }
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            title = { Text("Atur Budget Bulanan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Masukkan batas pengeluaran bulanan (isi 0 atau kosongkan untuk menonaktifkan).",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                    OutlinedTextField(
                        value = budgetDigits,
                        onValueChange = { raw -> budgetDigits = raw.filter { it.isDigit() }.take(12) },
                        prefix = { Text("Rp ") },
                        supportingText = {
                            val formatted = Formatters.formatDigitsPreview(budgetDigits)
                            Text(if (formatted.isNotEmpty()) "Rp $formatted" else "Tidak ada batas")
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSetMonthlyBudget(budgetDigits.toLongOrNull() ?: 0L)
                        showBudgetDialog = false
                    }
                ) { Text("Simpan", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showBudgetDialog = false }) { Text("Batal") }
            }
        )
    }

    // Category Manager Dialog
    if (showCategoryManager) {
        AlertDialog(
            onDismissRequest = { showCategoryManager = false },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Kelola Kategori")
                    TextButton(
                        onClick = {
                            editingCategory = null
                            showCategoryEditor = true
                        }
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Baru")
                    }
                }
            },
            text = {
                LazyColumn(
                    modifier = Modifier.height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(categories.size, key = { categories[it].id }) { idx ->
                        val cat = categories[idx]
                        val isProtectedOther = cat.id == CategoryCatalog.OTHER_EXPENSE_ID ||
                            cat.id == CategoryCatalog.OTHER_INCOME_ID
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CategoryBadge(category = cat, size = 36.dp, iconSize = 18.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cat.name, style = MaterialTheme.typography.titleSmall, color = colors.text)
                                Text(cat.txType().label, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            }
                            IconButton(
                                onClick = {
                                    editingCategory = cat
                                    showCategoryEditor = true
                                }
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Ubah kategori", modifier = Modifier.size(18.dp))
                            }
                            if (!isProtectedOther) {
                                IconButton(onClick = { onDeleteCategory(cat) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Hapus kategori",
                                        tint = colors.expense,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCategoryManager = false }) { Text("Tutup") }
            }
        )
    }

    if (showCategoryEditor) {
        CategoryEditorDialog(
            existing = editingCategory,
            onDismiss = { showCategoryEditor = false },
            onSave = { name, type, iconKey, colorHex ->
                onSaveCategory(editingCategory, name, type, iconKey, colorHex)
                showCategoryEditor = false
            }
        )
    }

    // 4-Digit PIN Dialog
    if (showPinSetupDialog) {
        var newPin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var pinErr by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showPinSetupDialog = false },
            title = { Text(if (settings.pinHash != null) "Kelola Kunci PIN" else "Aktifkan PIN 4 Digit") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { raw ->
                            newPin = raw.filter { it.isDigit() }.take(4)
                            pinErr = null
                        },
                        label = { Text("PIN Baru (4 angka)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { raw ->
                            confirmPin = raw.filter { it.isDigit() }.take(4)
                            pinErr = null
                        },
                        label = { Text("Ulangi PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    pinErr?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = colors.expense)
                    }
                    if (settings.pinHash != null) {
                        TextButton(
                            onClick = {
                                onDisablePin()
                                showPinSetupDialog = false
                            },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Matikan Kunci PIN", color = colors.expense, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        when {
                            newPin.length != 4 -> pinErr = "PIN harus tepat 4 digit"
                            newPin != confirmPin -> pinErr = "Konfirmasi PIN tidak cocok"
                            else -> {
                                onSetPin(newPin)
                                showPinSetupDialog = false
                            }
                        }
                    }
                ) { Text("Simpan", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showPinSetupDialog = false }) { Text("Batal") }
            }
        )
    }

    if (deleteStep == 1) {
        AlertDialog(
            onDismissRequest = { deleteStep = 0 },
            title = { Text("Hapus Semua Data?") },
            text = { Text("Seluruh riwayat transaksi, kategori kustom, budget, dan PIN akan dihapus permanen. Sebaiknya buat backup JSON terlebih dahulu.") },
            confirmButton = {
                TextButton(onClick = { deleteStep = 2 }) {
                    Text("Lanjutkan", color = colors.expense, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteStep = 0 }) { Text("Batal") }
            }
        )
    } else if (deleteStep == 2) {
        var confirmWord by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { deleteStep = 0 },
            title = { Text("Konfirmasi Terakhir") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ketik HAPUS untuk mengonfirmasi penghapusan seluruh data:")
                    OutlinedTextField(
                        value = confirmWord,
                        onValueChange = { confirmWord = it },
                        singleLine = true,
                        placeholder = { Text("HAPUS") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAllData()
                        deleteStep = 0
                    },
                    enabled = confirmWord.trim().equals("HAPUS", ignoreCase = true),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.expense, contentColor = Color.White)
                ) { Text("Hapus Permanen") }
            },
            dismissButton = {
                TextButton(onClick = { deleteStep = 0 }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    textColor: Color,
    subColor: Color,
    tintColor: Color? = null,
    testTag: String? = null,
    onClick: () -> Unit
) {
    val effectiveTint = tintColor ?: textColor
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = effectiveTint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = textColor,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = subColor
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = subColor
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryEditorDialog(
    existing: CategoryEntity?,
    onDismiss: () -> Unit,
    onSave: (name: String, type: TxType, iconKey: String, colorHex: String) -> Unit
) {
    val colors = DuitkuTheme.colors
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var type by remember(existing) { mutableStateOf(existing?.txType() ?: TxType.EXPENSE) }
    var iconKey by remember(existing) { mutableStateOf(existing?.iconKey ?: "restaurant") }
    var colorHex by remember(existing) { mutableStateOf(existing?.colorHex ?: CategoryCatalog.colorPalette.first()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Tambah Kategori" else "Ubah Kategori") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        error = null
                    },
                    label = { Text("Nama Kategori") },
                    isError = error != null,
                    supportingText = error?.let { { Text(it, color = colors.expense) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (existing == null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(TxType.EXPENSE, TxType.INCOME).forEach { t ->
                            val selected = type == t
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) colors.cardMint else colors.surfaceElevated)
                                    .border(1.5.dp, colors.inkBorder, RoundedCornerShape(10.dp))
                                    .clickable { type = t }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    t.label,
                                    color = if (selected) colors.onPastel else colors.text,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Text("Pilih Warna", style = MaterialTheme.typography.labelMedium, color = colors.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CategoryCatalog.colorPalette.forEach { hex ->
                        val selected = colorHex == hex
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(hex))
                                .border(
                                    if (selected) 3.dp else 1.5.dp,
                                    colors.inkBorder,
                                    CircleShape
                                )
                                .clickable { colorHex = hex }
                        )
                    }
                }

                Text("Pilih Ikon", style = MaterialTheme.typography.labelMedium, color = colors.text)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(120.dp)
                ) {
                    CategoryCatalog.iconOptions.take(16).forEach { opt ->
                        val selected = iconKey == opt.key
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) parseHexColor(colorHex).copy(alpha = 0.25f) else colors.surfaceElevated
                                )
                                .border(
                                    if (selected) 2.dp else 1.5.dp,
                                    colors.inkBorder,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { iconKey = opt.key },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = opt.icon,
                                contentDescription = opt.label,
                                tint = parseHexColor(colorHex),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.trim().isEmpty()) {
                        error = "Nama kategori wajib diisi"
                    } else {
                        onSave(name, type, iconKey, colorHex)
                    }
                }
            ) { Text("Simpan", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
