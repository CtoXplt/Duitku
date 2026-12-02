package com.example

import com.example.data.model.CategoryCatalog
import com.example.data.model.TxType
import com.example.util.ReceiptParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

class ReceiptParserTest {

    private val defaultCategories = CategoryCatalog.defaultCategories()

    @Test
    fun parseIndomaretReceipt_extractsTotalMerchantCategoryAndDate() {
        val raw = """
            PT. INDOMARCO PRISMATAMA
            INDOMARET SUDIRMAN
            JL. JEND SUDIRMAN NO 12
            14/11/2026 19:35
            ROTI TAWAR         18.500
            AQUA 600ML          4.000
            SUBTOTAL           22.500
            DISKON              2.000
            TOTAL BELANJA  Rp 20.500
            TUNAI             50.000
            KEMBALI           29.500
            TERIMA KASIH
        """.trimIndent()

        val parsed = ReceiptParser.parse(raw, defaultCategories)
        assertEquals(TxType.EXPENSE, parsed.type)
        assertEquals(20_500L, parsed.amount)
        assertEquals("Indomaret", parsed.title)
        assertEquals("exp_shopping", parsed.categoryId)
        assertNotNull(parsed.timestamp)

        val cal = Calendar.getInstance().apply { timeInMillis = parsed.timestamp!! }
        assertEquals(2026, cal.get(Calendar.YEAR))
        assertEquals(Calendar.NOVEMBER, cal.get(Calendar.MONTH))
        assertEquals(14, cal.get(Calendar.DAY_OF_MONTH))
        assertEquals(19, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(35, cal.get(Calendar.MINUTE))
    }

    @Test
    fun parseCoffeeShopReceipt_prefersGrandTotalOverSubtotalAndChange() {
        val raw = """
            KOPI KENANGAN
            GRAND INDONESIA
            20 Nov 2026 09:15
            ES KOPI KENANGAN MANTAN  24.000
            CROISSANT                22.000
            SUBTOTAL                 46.000
            PB1 10%                   4.600
            GRAND TOTAL            Rp 50.600,00
            CASH                   100.000
            CHANGE                  49.400
        """.trimIndent()

        val parsed = ReceiptParser.parse(raw, defaultCategories)
        assertEquals(TxType.EXPENSE, parsed.type)
        assertEquals(50_600L, parsed.amount)
        assertEquals("Kopi Kenangan", parsed.title)
        assertEquals("exp_food", parsed.categoryId)
    }

    @Test
    fun parseEmptyText_returnsEmptyFieldsGracefully() {
        val parsed = ReceiptParser.parse("   \n  ", defaultCategories)
        assertNull(parsed.amount)
        assertNull(parsed.title)
        assertNull(parsed.categoryId)
        assertNull(parsed.timestamp)
    }

    @Test
    fun parseIncomeTransferReceipt_detectsIncomeType() {
        val raw = """
            SEABANK INDONESIA
            DANA MASUK BERHASIL
            01/12/2026 08:20
            NOMINAL TRANSAKSI Rp 1.500.000
        """.trimIndent()

        val parsed = ReceiptParser.parse(raw, defaultCategories)
        assertEquals(TxType.INCOME, parsed.type)
        assertEquals(1_500_000L, parsed.amount)
    }

    @Test
    fun parseFamilyMartReceipt_extractsTotalMerchantCategoryAndDate() {
        val raw = """
            FamilyMart
            STORE : KEMENTERIAN PARIWISATA
            30/11/2026 08:38 POS ID : 002
            RCT NO : 9126113000290967
            CASHIER : Anggun Puspita
            *SALES RECEIPT*
            Astor W D Cho 150Gr
            20,500 X 2 41,000
            Reg Astor150g18500 -4,000
            SerenaTogoChocSnd128
            9,500 X 1 9,500
            Kanzler Sgl Bakso GC
            8,500 X 1 8,500
            TOTAL Rp 55,000
            DANA 55,000
            Z9878TW67R6JP0
            TOTAL PAID Rp 55,000
            CHANGES 0
            # ITEM SOLD 4
            ANDA HEMAT : 4,000
            DPP Nilai Lain : 45,421
            DPP : 49,550 PPN : 5,450
            PB1 : 0
            Harga sudah termasuk pajak
            PT Fajar Mitra Indah
            WA Business : 0898-3862-898
        """.trimIndent()

        val parsed = ReceiptParser.parse(raw, defaultCategories)
        assertEquals(TxType.EXPENSE, parsed.type)
        assertEquals(55_000L, parsed.amount)
        assertEquals("FamilyMart", parsed.title)
        assertEquals("exp_shopping", parsed.categoryId)
        assertNotNull(parsed.timestamp)

        val cal = Calendar.getInstance().apply { timeInMillis = parsed.timestamp!! }
        assertEquals(2026, cal.get(Calendar.YEAR))
        assertEquals(Calendar.NOVEMBER, cal.get(Calendar.MONTH))
        assertEquals(30, cal.get(Calendar.DAY_OF_MONTH))
        assertEquals(8, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(38, cal.get(Calendar.MINUTE))
    }
}
