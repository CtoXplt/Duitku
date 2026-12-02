package com.example

import com.example.data.model.CategoryCatalog
import com.example.data.model.SettingsState
import com.example.data.model.ThemeMode
import com.example.data.model.TransactionEntity
import com.example.data.model.TxType
import com.example.util.BackupExportManager
import com.example.util.Formatters
import com.example.util.SecurityHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DuitkuCoreTest {

    @Test
    fun `rupiah formatting uses Indonesian dot grouping`() {
        assertEquals("Rp 1.250.000", Formatters.formatRupiah(1_250_000L))
        assertEquals("-Rp 50.000", Formatters.formatRupiah(-50_000L))
        assertEquals("+ Rp 750.000", Formatters.formatRupiahSigned(750_000L, TxType.INCOME))
        assertEquals("- Rp 25.000", Formatters.formatRupiahSigned(25_000L, TxType.EXPENSE))
    }

    @Test
    fun `pin hashing and verification works safely`() {
        val hash = SecurityHelper.hashPin("1234")
        assertFalse(hash == "1234")
        assertTrue(SecurityHelper.verifyPin("1234", hash))
        assertFalse(SecurityHelper.verifyPin("9999", hash))
    }

    @Test
    fun `json backup roundtrip preserves transactions categories and settings`() {
        val categories = CategoryCatalog.defaultCategories()
        val tx = TransactionEntity(
            id = "tx-1",
            type = TxType.EXPENSE.name,
            amount = 45_000L,
            categoryId = "exp_food",
            title = "Makan Siang",
            note = "Nasi Padang",
            timestamp = 1_730_000_000_000L
        )
        val settings = SettingsState(
            themeMode = ThemeMode.DARK,
            monthlyBudget = 3_500_000L,
            budgetAlert80Enabled = false,
            pinHash = "secret-hash-not-exported",
            showCumulativeBalance = true
        )

        val json = BackupExportManager.buildBackupJson(settings, categories, listOf(tx))
        val restored = BackupExportManager.parseBackupJson(json).getOrThrow()

        assertEquals(ThemeMode.DARK, restored.settings.themeMode)
        assertEquals(3_500_000L, restored.settings.monthlyBudget)
        assertEquals(false, restored.settings.budgetAlert80Enabled)
        assertEquals(true, restored.settings.showCumulativeBalance)
        assertEquals(categories.size, restored.categories.size)
        assertEquals(1, restored.transactions.size)
        assertEquals("Makan Siang", restored.transactions.first().title)
        assertEquals(45_000L, restored.transactions.first().amount)
    }

    @Test
    fun `csv export escapes commas and includes header`() {
        val categories = CategoryCatalog.defaultCategories().associateBy { it.id }
        val tx = TransactionEntity(
            id = "tx-csv",
            type = TxType.EXPENSE.name,
            amount = 30_000L,
            categoryId = "exp_food",
            title = "Kopi, Roti",
            note = "Pagi",
            timestamp = 1_730_000_000_000L
        )
        val csv = BackupExportManager.buildCsv(listOf(tx), categories)
        assertTrue(csv.contains("Tanggal,Jam,Jenis,Kategori,Judul,Nominal (IDR),Catatan,Berulang"))
        assertTrue(csv.contains("\"Kopi, Roti\""))
        assertTrue(csv.contains("30000"))
    }
}
