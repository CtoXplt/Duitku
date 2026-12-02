package com.example.util

import com.example.data.model.RecurringType
import com.example.data.model.TransactionEntity
import com.example.data.model.TxType
import java.util.Calendar
import java.util.UUID

object SeedDataGenerator {
    fun generateSampleTransactions(now: Long = System.currentTimeMillis()): List<TransactionEntity> {
        fun atDaysAgo(daysAgo: Int, hour: Int, minute: Int): Long {
            val cal = Calendar.getInstance().apply {
                timeInMillis = now
                add(Calendar.DAY_OF_YEAR, -daysAgo)
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return cal.timeInMillis
        }

        fun atDayOfMonth(monthsBack: Int, day: Int, hour: Int, minute: Int): Long {
            val cal = Calendar.getInstance().apply {
                timeInMillis = now
                add(Calendar.MONTH, -monthsBack)
                val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
                set(Calendar.DAY_OF_MONTH, day.coerceAtMost(maxDay))
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return minOf(cal.timeInMillis, now)
        }

        val items = mutableListOf<TransactionEntity>()

        fun addTx(
            type: TxType,
            amount: Long,
            catId: String,
            title: String,
            note: String?,
            ts: Long,
            recurring: RecurringType = RecurringType.NONE
        ) {
            items += TransactionEntity(
                id = UUID.randomUUID().toString(),
                type = type.name,
                amount = amount,
                categoryId = catId,
                title = title,
                note = note,
                timestamp = ts,
                recurring = recurring.name,
                lastGeneratedTimestamp = if (recurring != RecurringType.NONE) ts else null,
                createdAt = ts,
                updatedAt = ts
            )
        }

        // Today & recent 7 days
        addTx(TxType.EXPENSE, 28_000, "exp_food", "Kopi Susu & Sarapan", "Kedai kopi dekat kantor", atDaysAgo(0, 8, 25))
        addTx(TxType.EXPENSE, 45_000, "exp_food", "Makan Siang Nasi Padang", null, atDaysAgo(0, 12, 40))
        addTx(TxType.EXPENSE, 22_000, "exp_transport", "Ojek Online Pulang", "Macet sore", atDaysAgo(0, 17, 50))

        addTx(TxType.EXPENSE, 185_000, "exp_shopping", "Belanja Kebutuhan Harian", "Sabun, tisu, buah", atDaysAgo(1, 18, 15))
        addTx(TxType.EXPENSE, 64_000, "exp_food", "Makan Malam Ayam Bakar", "Bersama teman", atDaysAgo(1, 20, 10))
        addTx(TxType.INCOME, 750_000, "inc_business", "Proyek Desain Landing Page", "DP klien lokal", atDaysAgo(2, 14, 30))
        addTx(TxType.EXPENSE, 150_000, "exp_transport", "Isi BBM Pertamax", null, atDaysAgo(2, 9, 10))
        addTx(TxType.EXPENSE, 95_000, "exp_entertainment", "Tiket Bioskop Weekend", "2 tiket studio reguler", atDaysAgo(3, 19, 0))
        addTx(TxType.EXPENSE, 125_000, "exp_health", "Vitamin & Obat Flu", "Apotek terdekat", atDaysAgo(4, 11, 20))
        addTx(TxType.EXPENSE, 52_000, "exp_food", "Bakmi Goreng & Es Teh", null, atDaysAgo(5, 13, 5))
        addTx(TxType.INCOME, 350_000, "inc_investment", "Dividen Reksa Dana", "Pencairan bulanan", atDaysAgo(5, 10, 0))
        addTx(TxType.EXPENSE, 299_000, "exp_internet", "Paket Internet Fiber", "Tagihan Wi-Fi rumah", atDaysAgo(6, 9, 45), RecurringType.MONTHLY)

        // Current month earlier entries
        addTx(TxType.INCOME, 8_500_000, "inc_salary", "Gaji Bulanan", "Transfer masuk rekening utama", atDayOfMonth(0, 1, 9, 0))
        addTx(TxType.EXPENSE, 1_500_000, "exp_home", "Sewa Kos / Kontrakan", "Pembayaran rutin bulanan", atDayOfMonth(0, 2, 10, 0), RecurringType.MONTHLY)
        addTx(TxType.EXPENSE, 420_000, "exp_bills", "Token Listrik & PDAM", "Pemakaian rumah", atDayOfMonth(0, 4, 15, 30))
        addTx(TxType.EXPENSE, 320_000, "exp_education", "Buku & Kursus Online", "Materi Android Compose", atDayOfMonth(0, 6, 20, 0))
        addTx(TxType.INCOME, 1_200_000, "inc_bonus", "Bonus Target Kuartal", "Insentif performa", atDayOfMonth(0, 10, 16, 15))
        addTx(TxType.EXPENSE, 540_000, "exp_shopping", "Sepatu Lari Diskon", "Promo akhir pekan", atDayOfMonth(0, 11, 14, 20))

        // Previous month entries (for MoM comparison & trend chart)
        addTx(TxType.INCOME, 8_500_000, "inc_salary", "Gaji Bulan Lalu", null, atDayOfMonth(1, 1, 9, 0))
        addTx(TxType.INCOME, 600_000, "inc_gift", "Hadiah Ulang Tahun", "Dari keluarga", atDayOfMonth(1, 14, 18, 0))
        addTx(TxType.EXPENSE, 1_500_000, "exp_home", "Sewa Kos / Kontrakan", null, atDayOfMonth(1, 2, 10, 0))
        addTx(TxType.EXPENSE, 390_000, "exp_bills", "Listrik & Air", null, atDayOfMonth(1, 5, 11, 0))
        addTx(TxType.EXPENSE, 980_000, "exp_food", "Belanja Dapur & Makan", "Akumulasi bulanan", atDayOfMonth(1, 12, 17, 30))
        addTx(TxType.EXPENSE, 450_000, "exp_transport", "Transportasi & Tol", null, atDayOfMonth(1, 18, 8, 45))
        addTx(TxType.EXPENSE, 299_000, "exp_internet", "Paket Internet Fiber", null, atDayOfMonth(1, 20, 9, 30))
        addTx(TxType.EXPENSE, 410_000, "exp_entertainment", "Liburan Singkat", "Kuliner & parkir", atDayOfMonth(1, 24, 16, 0))

        return items
    }
}
