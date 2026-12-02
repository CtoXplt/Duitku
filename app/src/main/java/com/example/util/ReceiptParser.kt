package com.example.util

import com.example.data.model.CategoryCatalog
import com.example.data.model.CategoryEntity
import com.example.data.model.TxType
import java.util.Calendar
import java.util.Locale

data class ParsedReceipt(
    val type: TxType,
    val amount: Long?,
    val title: String?,
    val categoryId: String?,
    val timestamp: Long?,
    val note: String?,
    val rawText: String
)

object ReceiptParser {

    private val priorityTotalKeywords = listOf(
        "grand total",
        "total bayar",
        "total belanja",
        "total pembayaran",
        "total paid",
        "amount paid",
        "jumlah dibayar",
        "total harga",
        "total tagihan",
        "jumlah bayar",
        "total transaksi",
        "nominal transaksi",
        "total"
    )

    private val excludedAmountKeywords = listOf(
        "subtotal",
        "sub total",
        "sub-total",
        "kembali",
        "kembalian",
        "changes",
        "change",
        "tunai",
        "cash",
        "uang pas",
        "bayar tunai",
        "diskon",
        "discount",
        "anda hemat",
        "hemat",
        "potongan",
        "total item",
        "total qty",
        "total pcs",
        "item sold",
        "qty",
        "dpp",
        "ppn",
        "pb1",
        "poin",
        "point",
        "npwp",
        "telp",
        "tlp",
        "hp ",
        "wa ",
        "wa business",
        "fax",
        "no.",
        "struk",
        "trx",
        "ref"
    )

    private val nonMerchantPrefixes = listOf(
        "struk",
        "nota",
        "receipt",
        "invoice",
        "kwitansi",
        "bukti transaksi",
        "transaksi berhasil",
        "pembayaran berhasil",
        "jl.",
        "jln.",
        "jalan ",
        "npwp",
        "telp",
        "tlp",
        "fax",
        "kasir",
        "operator",
        "tanggal",
        "tgl",
        "waktu",
        "no.",
        "ref",
        "id ",
        "terima kasih",
        "thank you",
        "selamat datang",
        "welcome",
        "---",
        "==="
    )

    private val knownMerchants = listOf(
        "Indomaret", "Alfamart", "Alfamidi", "Lawson", "FamilyMart", "Circle K",
        "Superindo", "Hypermart", "Transmart", "Lotte Mart", "Ranch Market",
        "Kopi Kenangan", "Fore Coffee", "Janji Jiwa", "Starbucks", "Point Coffee",
        "McDonald", "KFC", "Burger King", "Pizza Hut", "HokBen", "Mixue",
        "Solaria", "Marugame Udon", "Bakmi GM", "Chatime", "Gokana",
        "Pertamina", "Shell", "BP AKR", "Grab", "Gojek", "Bluebird",
        "Shopee", "Tokopedia", "Lazada", "Blibli", "Uniqlo", "Miniso", "MR.DIY",
        "Kimia Farma", "Apotek K-24", "Guardian", "Watson",
        "PLN", "Telkomsel", "IndiHome", "Biznet", "XL", "Indosat",
        "DANA", "SeaBank", "GoPay", "OVO", "ShopeePay", "QRIS", "BCA", "BRI", "Mandiri", "BNI"
    )

    private val incomeKeywords = listOf(
        "dana masuk",
        "transfer masuk",
        "uang masuk",
        "pembayaran diterima",
        "terima transfer",
        "terima dana",
        "gaji",
        "salary",
        "payroll",
        "cashback diterima",
        "refund berhasil"
    )

    fun parse(
        rawText: String,
        categories: List<CategoryEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): ParsedReceipt {
        val cleanedLines = rawText
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (cleanedLines.isEmpty()) {
            return ParsedReceipt(
                type = TxType.EXPENSE,
                amount = null,
                title = null,
                categoryId = null,
                timestamp = null,
                note = null,
                rawText = rawText
            )
        }

        val lowerFull = cleanedLines.joinToString("\n").lowercase(Locale.ROOT)
        val detectedType = if (incomeKeywords.any { lowerFull.contains(it) }) {
            TxType.INCOME
        } else {
            TxType.EXPENSE
        }

        val amount = extractTotalAmount(cleanedLines)
        val title = extractMerchantTitle(cleanedLines)
        val categoryId = matchCategoryId(
            lowerText = lowerFull,
            title = title,
            type = detectedType,
            categories = categories
        )
        val timestamp = extractDateTime(cleanedLines, nowMillis)
        val note = buildNoteSummary(cleanedLines, title)

        return ParsedReceipt(
            type = detectedType,
            amount = amount,
            title = title,
            categoryId = categoryId,
            timestamp = timestamp,
            note = note,
            rawText = rawText
        )
    }

    internal fun extractTotalAmount(lines: List<String>): Long? {
        // Pass 1: Look from bottom-up for lines matching explicit total keywords
        for (keyword in priorityTotalKeywords) {
            for (i in lines.indices.reversed()) {
                val line = lines[i]
                val lower = line.lowercase(Locale.ROOT)
                if (!lower.contains(keyword)) continue

                // Skip subtotal/item-count/change lines unless keyword is more specific (e.g. "total bayar")
                val hasExcluded = excludedAmountKeywords.any { excl ->
                    lower.contains(excl) && !keyword.contains(excl)
                }
                if (hasExcluded) continue

                val sameLineAmount = extractAmountsFromLine(line).lastOrNull()
                if (sameLineAmount != null) return sameLineAmount

                // Sometimes OCR puts "TOTAL" on one line and "Rp 45.000" on the next line
                if (i + 1 < lines.size) {
                    val nextLineLower = lines[i + 1].lowercase(Locale.ROOT)
                    if (excludedAmountKeywords.none { nextLineLower.contains(it) }) {
                        val nextAmount = extractAmountsFromLine(lines[i + 1]).firstOrNull()
                        if (nextAmount != null) return nextAmount
                    }
                }
            }
        }

        // Pass 2: Look for lines with "Rp" / "IDR" excluding change/cash/phone lines
        val rpCandidates = mutableListOf<Long>()
        for (line in lines) {
            val lower = line.lowercase(Locale.ROOT)
            if (excludedAmountKeywords.any { lower.contains(it) }) continue
            if (lower.contains("rp") || lower.contains("idr")) {
                rpCandidates += extractAmountsFromLine(line)
            }
        }
        if (rpCandidates.isNotEmpty()) {
            return rpCandidates.maxOrNull()
        }

        // Pass 3: Largest plausible currency-like number (e.g., 15.000) excluding metadata lines
        val fallbackCandidates = mutableListOf<Long>()
        for (line in lines) {
            val lower = line.lowercase(Locale.ROOT)
            if (excludedAmountKeywords.any { lower.contains(it) }) continue
            if (lower.contains("/") && lower.count { it == '/' } >= 2) continue // date line
            extractAmountsFromLine(line, requireSeparatorOrRp = true).forEach { amt ->
                if (amt in 500L..100_000_000L) {
                    fallbackCandidates += amt
                }
            }
        }
        return fallbackCandidates.maxOrNull()
    }

    internal fun extractAmountsFromLine(
        line: String,
        requireSeparatorOrRp: Boolean = false
    ): List<Long> {
        // Match currency patterns such as:
        // "Rp 125.000", "Rp125.000,-", "IDR 45,000", "125.000,00", "45.500", "15000"
        val pattern = Regex(
            pattern = """(?:(?:rp|idr)\.?\s*)?(\d{1,3}(?:[.,]\d{3})+(?:[.,]\d{2})?|\d{3,9})(?:\s*,-)?""",
            option = RegexOption.IGNORE_CASE
        )
        val hasCurrencyPrefix = line.contains("rp", ignoreCase = true) ||
            line.contains("idr", ignoreCase = true)

        val results = mutableListOf<Long>()
        for (match in pattern.findAll(line)) {
            val rawNum = match.groupValues[1]
            // Avoid matching date fragments like 2026 or phone-number chunks > 9 digits
            val hasGroupSeparator = rawNum.contains('.') || rawNum.contains(',')
            if (requireSeparatorOrRp && !hasGroupSeparator && !hasCurrencyPrefix) continue

            // Skip likely year numbers (1990..2035) if standalone without Rp/separator
            val parsed = parseIndonesianCurrencyDigits(rawNum) ?: continue
            if (!hasCurrencyPrefix && !hasGroupSeparator && parsed in 1990L..2035L) continue
            if (parsed in 100L..500_000_000L) {
                results += parsed
            }
        }
        return results
    }

    private fun parseIndonesianCurrencyDigits(token: String): Long? {
        var working = token.trim()
        // Strip trailing decimal cents like ",00" or ".00" (when preceded by separator + 3 digits)
        if (Regex(""".*[.,]\d{3}[.,]\d{2}$""").matches(working)) {
            working = working.dropLast(3)
        } else if (Regex("""^\d+[.,]\d{2}$""").matches(working)) {
            // Ambiguous like "50.00" vs "12.50" -> treat trailing .00 as cents if ends in 00
            if (working.endsWith(".00") || working.endsWith(",00")) {
                working = working.dropLast(3)
            }
        }
        val digitsOnly = working.replace(".", "").replace(",", "")
        return digitsOnly.toLongOrNull()
    }

    internal fun extractMerchantTitle(lines: List<String>): String? {
        val fullText = lines.joinToString(" ")
        knownMerchants.firstOrNull { merchant ->
            fullText.contains(merchant, ignoreCase = true)
        }?.let { return it }

        // Otherwise pick the cleanest top line (first 6 lines) that looks like a store name
        for (line in lines.take(6)) {
            val cleaned = line.replace(Regex("""[*#=_\-~]+"""), " ").trim()
            if (cleaned.length < 3 || cleaned.length > 42) continue
            val lower = cleaned.lowercase(Locale.ROOT)
            if (nonMerchantPrefixes.any { lower.startsWith(it) || lower == it }) continue
            val letterCount = cleaned.count { it.isLetter() }
            val digitCount = cleaned.count { it.isDigit() }
            if (letterCount >= 3 && letterCount > digitCount) {
                return cleaned
            }
        }
        return null
    }

    internal fun matchCategoryId(
        lowerText: String,
        title: String?,
        type: TxType,
        categories: List<CategoryEntity>
    ): String? {
        val typedCats = categories.filter { it.txType() == type }
        if (typedCats.isEmpty()) return null

        val lowerTitle = title.orEmpty().lowercase(Locale.ROOT)
        val combined = "$lowerTitle $lowerText"

        if (type == TxType.INCOME) {
            val preferredId = when {
                containsAny(combined, "gaji", "salary", "payroll") -> "inc_salary"
                containsAny(combined, "bonus", "insentif", "thr") -> "inc_bonus"
                containsAny(combined, "usaha", "jualan", "penjualan", "invoice") -> "inc_business"
                containsAny(combined, "dividen", "investasi", "reksadana", "saham", "bunga") -> "inc_investment"
                containsAny(combined, "hadiah", "cashback", "reward") -> "inc_gift"
                else -> CategoryCatalog.OTHER_INCOME_ID
            }
            return typedCats.firstOrNull { it.id == preferredId }?.id
                ?: typedCats.firstOrNull { it.id == CategoryCatalog.OTHER_INCOME_ID }?.id
                ?: typedCats.first().id
        }

        fun resolveExpenseCategoryId(target: String): String {
            return when {
                containsAny(
                    target,
                    "kopi", "coffee", "kenangan", "fore", "starbucks", "janji jiwa", "mixue",
                    "chatime", "resto", "restoran", "warung", "warteg", "cafe", "kafe",
                    "makan", "minum", "nasi", "ayam", "bakso", "mie", "soto", "sate",
                    "mcdonald", "kfc", "hokben", "pizza", "burger", "solaria", "marugame",
                    "gofood", "grabfood", "shopeefood", "bakery", "roti"
                ) -> "exp_food"

                containsAny(
                    target,
                    "pertamina", "shell", "spbu", "bensin", "pertalite", "pertamax", "solar",
                    "parkir", "tol ", "e-toll", "grab", "gojek", "goride", "gocar", "bluebird",
                    "maxim", "indriver", "kai", "kereta", "tiket", "busway", "transjakarta", "mrt"
                ) -> "exp_transport"

                containsAny(
                    target,
                    "indomaret", "alfamart", "alfamidi", "lawson", "familymart", "circle k",
                    "superindo", "hypermart", "transmart", "lotte", "shopee", "tokopedia",
                    "lazada", "blibli", "uniqlo", "miniso", "mr.diy", "belanja", "swalayan", "mart"
                ) -> "exp_shopping"

                containsAny(
                    target,
                    "pln", "token listrik", "tagihan listrik", "pdam", "air ", "bpjs",
                    "pajak", "iuran", "cicilan", "angsuran"
                ) -> "exp_bills"

                containsAny(
                    target,
                    "apotek", "kimia farma", "k-24", "k24", "guardian", "watson",
                    "klinik", "rumah sakit", "rs ", "dokter", "halodoc", "obat", "vitamin"
                ) -> "exp_health"

                containsAny(
                    target,
                    "telkomsel", "indosat", "xl ", "axis", "smartfren", "tri ",
                    "indihome", "biznet", "myrepublic", "first media", "pulsa", "paket data", "kuota", "wifi"
                ) -> "exp_internet"

                containsAny(
                    target,
                    "xxi", "cgv", "cinepolis", "bioskop", "netflix", "spotify", "youtube",
                    "game", "steam", "playstation", "nintendo", "karaoke"
                ) -> "exp_entertainment"

                containsAny(
                    target,
                    "buku", "gramedia", "sekolah", "kuliah", "kursus", "les ", "pendidikan"
                ) -> "exp_education"

                else -> CategoryCatalog.OTHER_EXPENSE_ID
            }
        }

        val fromTitle = if (lowerTitle.isNotBlank()) {
            resolveExpenseCategoryId(lowerTitle)
        } else {
            CategoryCatalog.OTHER_EXPENSE_ID
        }
        val preferredId = if (fromTitle != CategoryCatalog.OTHER_EXPENSE_ID) {
            fromTitle
        } else {
            resolveExpenseCategoryId(combined)
        }

        // Fallback: also match directly against custom category names
        val matchedById = typedCats.firstOrNull { it.id == preferredId }
        if (matchedById != null) return matchedById.id

        return typedCats.firstOrNull { cat ->
            cat.name.lowercase(Locale.ROOT).split(" ", "&")
                .any { word -> word.length >= 4 && combined.contains(word) }
        }?.id ?: typedCats.firstOrNull { it.id == CategoryCatalog.OTHER_EXPENSE_ID }?.id
            ?: typedCats.first().id
    }

    internal fun extractDateTime(lines: List<String>, nowMillis: Long): Long? {
        val currentYear = Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.YEAR)
        var foundDate: Triple<Int, Int, Int>? = null // day, month(0-based), year
        var foundTime: Pair<Int, Int>? = null // hour, minute

        val numericDateRegex = Regex("""\b(\d{1,2})[/.\-](\d{1,2})[/.\-](\d{2,4})\b""")
        val isoDateRegex = Regex("""\b(20\d{2})[/\-](\d{1,2})[/\-](\d{1,2})\b""")
        val monthNameRegex = Regex(
            """\b(\d{1,2})\s+(jan|feb|mar|apr|mei|may|jun|jul|agu|agt|aug|sep|okt|oct|nov|des|dec)[a-z]*\s+(20\d{2}|\d{2})\b""",
            RegexOption.IGNORE_CASE
        )
        val timeRegex = Regex("""\b([01]?\d|2[0-3]):([0-5]\d)(?::[0-5]\d)?\b""")

        for (line in lines) {
            if (foundDate == null) {
                isoDateRegex.find(line)?.let { m ->
                    val y = m.groupValues[1].toIntOrNull()
                    val mo = m.groupValues[2].toIntOrNull()
                    val d = m.groupValues[3].toIntOrNull()
                    if (y != null && mo != null && d != null && mo in 1..12 && d in 1..31 && y in 2020..(currentYear + 1)) {
                        foundDate = Triple(d, mo - 1, y)
                    }
                }
            }
            if (foundDate == null) {
                monthNameRegex.find(line)?.let { m ->
                    val d = m.groupValues[1].toIntOrNull()
                    val mo = parseShortMonthZeroBased(m.groupValues[2])
                    val rawY = m.groupValues[3].toIntOrNull()
                    val y = if (rawY != null && rawY < 100) 2000 + rawY else rawY
                    if (d != null && mo != null && y != null && d in 1..31 && y in 2020..(currentYear + 1)) {
                        foundDate = Triple(d, mo, y)
                    }
                }
            }
            if (foundDate == null) {
                numericDateRegex.find(line)?.let { m ->
                    val d = m.groupValues[1].toIntOrNull()
                    val mo = m.groupValues[2].toIntOrNull()
                    val rawY = m.groupValues[3].toIntOrNull()
                    val y = if (rawY != null && rawY < 100) 2000 + rawY else rawY
                    if (d != null && mo != null && y != null && mo in 1..12 && d in 1..31 && y in 2020..(currentYear + 1)) {
                        foundDate = Triple(d, mo - 1, y)
                    }
                }
            }
            if (foundTime == null) {
                timeRegex.find(line)?.let { m ->
                    val h = m.groupValues[1].toIntOrNull()
                    val min = m.groupValues[2].toIntOrNull()
                    if (h != null && min != null) {
                        foundTime = h to min
                    }
                }
            }
        }

        if (foundDate == null && foundTime == null) return null

        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            foundDate?.let { (d, m, y) ->
                set(Calendar.YEAR, y)
                set(Calendar.MONTH, m)
                set(Calendar.DAY_OF_MONTH, d)
            }
            foundTime?.let { (h, min) ->
                set(Calendar.HOUR_OF_DAY, h)
                set(Calendar.MINUTE, min)
                set(Calendar.SECOND, 0)
            }
        }
        return cal.timeInMillis
    }

    private fun parseShortMonthZeroBased(token: String): Int? {
        return when (token.lowercase(Locale.ROOT).take(3)) {
            "jan" -> Calendar.JANUARY
            "feb" -> Calendar.FEBRUARY
            "mar" -> Calendar.MARCH
            "apr" -> Calendar.APRIL
            "mei", "may" -> Calendar.MAY
            "jun" -> Calendar.JUNE
            "jul" -> Calendar.JULY
            "agu", "agt", "aug" -> Calendar.AUGUST
            "sep" -> Calendar.SEPTEMBER
            "okt", "oct" -> Calendar.OCTOBER
            "nov" -> Calendar.NOVEMBER
            "des", "dec" -> Calendar.DECEMBER
            else -> null
        }
    }

    private fun buildNoteSummary(lines: List<String>, merchantTitle: String?): String? {
        val snippet = lines
            .filterNot { it.equals(merchantTitle, ignoreCase = true) }
            .filter { line ->
                val lower = line.lowercase(Locale.ROOT)
                !lower.startsWith("npwp") &&
                    !lower.startsWith("telp") &&
                    !lower.startsWith("terima kasih") &&
                    line.length >= 4
            }
            .take(3)
            .joinToString(" • ")
            .take(120)
        return snippet.ifBlank { null }?.let { "Scan struk: $it" }
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean {
        return keywords.any { text.contains(it) }
    }
}
