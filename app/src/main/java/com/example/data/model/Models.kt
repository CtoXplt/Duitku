package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

enum class TxType(val label: String) {
    EXPENSE("Pengeluaran"),
    INCOME("Pemasukan")
}

enum class RecurringType(val label: String) {
    NONE("Tidak berulang"),
    DAILY("Harian"),
    WEEKLY("Mingguan"),
    MONTHLY("Bulanan")
}

enum class ThemeMode(val label: String) {
    LIGHT("Terang"),
    DARK("Gelap"),
    SYSTEM("Ikuti Sistem")
}

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val type: String, // "INCOME" or "EXPENSE"
    val amount: Long,
    val categoryId: String,
    val title: String,
    val note: String? = null,
    val timestamp: Long,
    val recurring: String = RecurringType.NONE.name,
    val recurringParentId: String? = null,
    val lastGeneratedTimestamp: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun txType(): TxType = if (type == TxType.INCOME.name) TxType.INCOME else TxType.EXPENSE
    fun recurringType(): RecurringType =
        RecurringType.entries.firstOrNull { it.name == recurring } ?: RecurringType.NONE
}

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: String, // "INCOME" or "EXPENSE"
    val iconKey: String,
    val colorHex: String,
    val isDefault: Boolean = false
) {
    fun txType(): TxType = if (type == TxType.INCOME.name) TxType.INCOME else TxType.EXPENSE
    fun parsedColor(): Color = parseHexColor(colorHex)
}

data class SettingsState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val monthlyBudget: Long = 0L,
    val budgetAlert80Enabled: Boolean = true,
    val pinHash: String? = null,
    val showCumulativeBalance: Boolean = false
)

fun parseHexColor(hex: String): Color {
    return try {
        val cleaned = hex.removePrefix("#")
        val value = cleaned.toLong(16)
        when (cleaned.length) {
            6 -> Color(0xFF000000 or value)
            8 -> Color(value)
            else -> Color(0xFF073358)
        }
    } catch (_: Exception) {
        Color(0xFF073358)
    }
}

data class IconOption(
    val key: String,
    val label: String,
    val icon: ImageVector
)

object CategoryCatalog {
    const val OTHER_EXPENSE_ID = "exp_other"
    const val OTHER_INCOME_ID = "inc_other"

    val iconOptions: List<IconOption> = listOf(
        IconOption("restaurant", "Makan", Icons.Rounded.Restaurant),
        IconOption("coffee", "Kopi", Icons.Rounded.Coffee),
        IconOption("car", "Transport", Icons.Rounded.DirectionsCar),
        IconOption("fuel", "Bensin", Icons.Rounded.LocalGasStation),
        IconOption("shopping", "Belanja", Icons.Rounded.ShoppingBag),
        IconOption("receipt", "Tagihan", Icons.Rounded.ReceiptLong),
        IconOption("health", "Kesehatan", Icons.Rounded.Favorite),
        IconOption("movie", "Hiburan", Icons.Rounded.Movie),
        IconOption("game", "Game", Icons.Rounded.SportsEsports),
        IconOption("school", "Pendidikan", Icons.Rounded.School),
        IconOption("home", "Rumah", Icons.Rounded.Home),
        IconOption("wifi", "Internet", Icons.Rounded.Wifi),
        IconOption("flight", "Travel", Icons.Rounded.Flight),
        IconOption("fitness", "Olahraga", Icons.Rounded.FitnessCenter),
        IconOption("child", "Keluarga", Icons.Rounded.ChildCare),
        IconOption("pets", "Peliharaan", Icons.Rounded.Pets),
        IconOption("payments", "Gaji", Icons.Rounded.Payments),
        IconOption("gift", "Bonus", Icons.Rounded.CardGiftcard),
        IconOption("store", "Usaha", Icons.Rounded.Storefront),
        IconOption("trending", "Investasi", Icons.Rounded.TrendingUp),
        IconOption("redeem", "Hadiah", Icons.Rounded.Redeem),
        IconOption("savings", "Tabungan", Icons.Rounded.Savings),
        IconOption("work", "Kerja", Icons.Rounded.Work),
        IconOption("wallet", "Dompet", Icons.Rounded.AccountBalanceWallet),
        IconOption("more", "Lainnya", Icons.Rounded.MoreHoriz)
    )

    val colorPalette: List<String> = listOf(
        "#F23456", "#EA580C", "#D97706", "#0DA574",
        "#0284C7", "#073358", "#7C3AED", "#DB2777",
        "#0D9488", "#4F46E5", "#65A30D", "#6B7A90"
    )

    fun iconForKey(key: String): ImageVector {
        return iconOptions.firstOrNull { it.key == key }?.icon ?: Icons.Rounded.MoreHoriz
    }

    fun defaultCategories(): List<CategoryEntity> = listOf(
        // Expense defaults (10)
        CategoryEntity("exp_food", "Makan & Minum", TxType.EXPENSE.name, "restaurant", "#EA580C", true),
        CategoryEntity("exp_transport", "Transportasi", TxType.EXPENSE.name, "car", "#0284C7", true),
        CategoryEntity("exp_shopping", "Belanja", TxType.EXPENSE.name, "shopping", "#DB2777", true),
        CategoryEntity("exp_bills", "Tagihan & Utilitas", TxType.EXPENSE.name, "receipt", "#D97706", true),
        CategoryEntity("exp_health", "Kesehatan", TxType.EXPENSE.name, "health", "#F23456", true),
        CategoryEntity("exp_entertainment", "Hiburan", TxType.EXPENSE.name, "movie", "#7C3AED", true),
        CategoryEntity("exp_education", "Pendidikan", TxType.EXPENSE.name, "school", "#4F46E5", true),
        CategoryEntity("exp_home", "Rumah", TxType.EXPENSE.name, "home", "#0D9488", true),
        CategoryEntity("exp_internet", "Pulsa & Internet", TxType.EXPENSE.name, "wifi", "#073358", true),
        CategoryEntity(OTHER_EXPENSE_ID, "Lainnya", TxType.EXPENSE.name, "more", "#6B7A90", true),

        // Income defaults (6)
        CategoryEntity("inc_salary", "Gaji", TxType.INCOME.name, "payments", "#0DA574", true),
        CategoryEntity("inc_bonus", "Bonus", TxType.INCOME.name, "gift", "#0D9488", true),
        CategoryEntity("inc_business", "Usaha", TxType.INCOME.name, "store", "#0284C7", true),
        CategoryEntity("inc_investment", "Investasi", TxType.INCOME.name, "trending", "#7C3AED", true),
        CategoryEntity("inc_gift", "Hadiah", TxType.INCOME.name, "redeem", "#D97706", true),
        CategoryEntity(OTHER_INCOME_ID, "Lainnya", TxType.INCOME.name, "more", "#6B7A90", true)
    )
}
