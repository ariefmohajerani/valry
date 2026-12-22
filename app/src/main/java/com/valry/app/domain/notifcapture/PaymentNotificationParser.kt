package com.valry.app.domain.notifcapture

import com.valry.app.core.util.CurrencyFormatter
import com.valry.app.domain.model.TransactionType

object PaymentNotificationParser {

    private val AMOUNT_REGEX = Regex("""(?i)\b(?:rp\.?|idr)\s*([0-9][0-9.,]*)""")
    private val MERCHANT_REGEX = Regex(
        """(?i)\b(?:di|ke|dari|at|to|from|merchant\s*:?)\s+([A-Za-z0-9&.'/\-\s]{2,48})""",
    )
    private val TRAILING_NOISE_REGEX = Regex(
        """(?i)\b(?:berhasil|sukses|successful|success|sebesar|senilai|senilai:|sejumlah|rp\.?|idr|via|dengan|menggunakan|pada|sisa\s+saldo|saldo\s+akhir|telah|untuk\s+transaksi)\b.*$""",
    )
    private val MULTI_SPACE_REGEX = Regex("""\s+""")

    private val BALANCE_LOOKBEHIND_MARKERS = listOf(
        "sisa saldo",
        "saldo akhir",
        "saldo anda",
        "saldo kamu",
        "saldo sekarang",
        "saldo tersisa",
        "balance",
    )

    private val NOISE_BLOCKLIST = listOf(
        // Security / OTP
        "otp",
        "kode verifikasi",
        "verification code",
        "kode rahasia",
        "jangan berikan",
        "kode keamanan",
        "pin kamu",
        "login baru",
        "perangkat baru",
        "akses login",
        // Promo / Marketing
        "promo",
        "diskon",
        "voucher",
        "kupon",
        "potongan hingga",
        "cashback hingga",
        "dapatkan cashback",
        "hemat hingga",
        "klaim sekarang",
        "klaim hadiah",
        "gratis ongkir",
        "menangkan",
        "undian",
        "flash sale",
        "jangan lewatkan",
        "spesial untukmu",
        "penawaran",
        "yuk transaksi",
        "coba sekarang",
        "pakai kode",
        "cicilan 0%",
        "ajukan sekarang",
        "limit hingga",
        "bunga hingga",
        // Failed / Pending / Unpaid
        "gagal",
        "failed",
        "dibatalkan",
        "cancelled",
        "canceled",
        "ditolak",
        "declined",
        "kadaluarsa",
        "expired",
        "belum dibayar",
        "jatuh tempo",
        "segera bayar",
        "menunggu pembayaran",
        "waiting for payment",
        "pending",
        "sedang diproses",
        "saldo tidak cukup",
        "insufficient",
    )

    private val INCOME_SIGNALS = listOf(
        "dana masuk",
        "uang masuk",
        "saldo masuk",
        "transfer masuk",
        "pembayaran diterima",
        "berhasil diterima",
        "kamu menerima",
        "anda menerima",
        "menerima transfer",
        "menerima dana",
        "diterima dari",
        "received",
        "incoming transfer",
        "menerima sebesar",
        "masuk sebesar",
        "credited",
        "kredit sebesar",
        "saldo bertambah",
        "masuk ke rekening",
        "masuk ke saldo",
        "masuk ke kantong",
        "bunga masuk",
        "bunga tabungan",
        "refund berhasil",
        "pengembalian dana",
    )

    private val TOPUP_SIGNALS = listOf(
        "top up",
        "top-up",
        "isi saldo",
        "topup",
    )

    private val EXPENSE_SIGNALS = listOf(
        "debit",
        "terdebit",
        "didebit",
        "transaksi keluar",
        "dana keluar",
        "uang keluar",
        "pembayaran berhasil",
        "bayar berhasil",
        "berhasil bayar",
        "berhasil membayar",
        "kamu membayar",
        "anda membayar",
        "pembelian berhasil",
        "berhasil membeli",
        "transfer keluar",
        "transfer ke ",
        "berhasil transfer ke",
        "berhasil mengirim",
        "kirim uang ke",
        "kirim dana ke",
        "payment successful",
        "you paid",
        "paid ",
        "you spent",
        "spent ",
        "kamu menghabiskan",
        "pembayaran sebesar",
        "pembelian sebesar",
        "bayar sebesar",
        "transaksi sebesar",
        "pengeluaran sebesar",
        "transfer sebesar",
        "debited",
        "pembayaran qris",
        "qris",
        "tarik tunai",
        "withdrawal",
        "saldo berkurang",
        "terpotong",
        "berhasil transfer",
        "transaksi berhasil",
    )

    private val EXPENSE_SUCCESS_PATTERN = Regex(
        """(?i)\b(?:pembayaran|pembelian|bayar|transaksi|transfer|kirim\s+(?:uang|dana))\b.*\b(?:berhasil|sukses|selesai|successful|completed)\b""",
    )

    private val GENERIC_TITLES = setOf(
        "transaksi berhasil",
        "pembayaran berhasil",
        "pembayaran sukses",
        "transfer berhasil",
        "top up berhasil",
        "isi saldo berhasil",
        "isi saldo",
        "pengisian saldo",
        "top-up completed",
        "top up completed",
        "financial diary",
        "mybca",
        "m-bca",
        "bca mobile",
        "pembayaran",
        "pembelian",
        "transaksi",
        "notifikasi transaksi",
        "info transaksi",
        "dana masuk",
        "uang masuk",
        "payment successful",
        "transaction successful",
        "debit notification",
        "credit notification",
    )

    private val EXPENSE_CATEGORY_HINTS: List<Pair<String, List<String>>> = listOf(
        "Kopi" to listOf(
            "kopi", "coffee", "starbucks", "fore", "janji jiwa", "kenangan",
            "tuku", "tomoro", "chatime", "mixue", "haus", "point coffee", "camilan", "bakery",
        ),
        "Makan" to listOf(
            "gofood", "grabfood", "shopeefood", "warung", "resto", "restoran",
            "restaurant", "makan", "mie", "gacoan", "ayam", "bakso", "soto", "nasi",
            "mcd", "mcdonald", "kfc", "burger", "pizza", "sushi", "hokben", "solaria", "cafe",
        ),
        "Transport" to listOf(
            "goride", "gocar", "grabride", "grabcar", "grab", "gojek", "bluebird",
            "maxim", "krl", "mrt", "lrt", "transjakarta", "kereta", "kai", "tol",
            "pertamina", "shell", "bensin", "spbu", "parkir", "tiket.com", "traveloka",
        ),
        "Belanja" to listOf(
            "indomaret", "alfamart", "alfamidi", "superindo", "hypermart",
            "tokopedia", "shopee", "lazada", "blibli", "uniqlo", "ikea", "mr.diy",
            "guardian", "watsons", "belanja",
        ),
        "Tagihan" to listOf(
            "pln", "listrik", "token", "pdam", "bpjs", "indihome", "biznet",
            "myrepublic", "telkomsel", "xl", "indosat", "tri", "smartfren",
            "pulsa", "paket data", "wifi", "internet", "tagihan", "pajak",
        ),
        "Hiburan" to listOf(
            "xxi", "cgv", "cinepolis", "bioskop", "netflix", "spotify",
            "youtube", "disney", "vidio", "steam", "playstation", "roblox", "game", "google play",
        ),
        "Kesehatan" to listOf(
            "apotek", "kimia farma", "k24", "century", "halodoc", "alodokter",
            "rumah sakit", "klinik", "dokter", "rs ", "obat", "vitamin",
        ),
        "Transfer Keluar" to listOf(
            "top up", "top-up", "topup", "isi saldo", "transfer keluar",
            "transfer ke ", "kirim uang", "kirim dana", "tarik tunai",
        ),
    )

    private val INCOME_CATEGORY_HINTS: List<Pair<String, List<String>>> = listOf(
        "Gaji" to listOf("gaji", "payroll", "salary", "upah"),
        "Bonus" to listOf("bonus", "thr", "cashback", "hadiah", "reward", "refund", "bunga"),
        "Proyek" to listOf("proyek", "project", "freelance", "invoice", "fee"),
        "Transfer Masuk" to listOf(
            "top up", "top-up", "topup", "isi saldo", "pengisian saldo",
            "transfer masuk", "transfer dari", "dana masuk", "uang masuk",
            "saldo masuk", "you received",
        ),
    )

    fun parse(
        app: SupportedPaymentApp,
        title: String,
        text: String,
    ): ParsedPaymentNotification? {
        val cleanTitle = title.trim()
        val cleanText = text.trim()
        val combined = listOf(cleanTitle, cleanText)
            .filter { it.isNotEmpty() }
            .joinToString(" ")
        if (combined.length < 6) return null

        val lower = combined.lowercase()
        if (NOISE_BLOCKLIST.any { lower.contains(it) }) return null

        val amount = extractTransactionAmount(combined, lower) ?: return null
        val type = classifyType(app, lower) ?: return null
        val merchant = extractMerchant(app, cleanTitle, cleanText, lower, type)
        val suggestedNote = buildSuggestedNote(app, merchant)
        val categoryHintKey = detectCategoryHint(type, "$merchant $lower")

        return ParsedPaymentNotification(
            amount = amount,
            type = type,
            merchant = merchant,
            suggestedNote = suggestedNote,
            categoryHintKey = categoryHintKey,
        )
    }

    internal fun parseRupiahDigits(rawDigits: String): Long? {
        val trimmed = rawDigits.trim().trimEnd('.', ',')
        if (trimmed.isEmpty()) return null

        val withoutDecimals = when {
            Regex(""",\d{2}$""").containsMatchIn(trimmed) -> trimmed.dropLast(3)
            trimmed.contains(',') && Regex("""\.\d{2}$""").containsMatchIn(trimmed) -> trimmed.dropLast(3)
            trimmed.count { it == '.' } == 1 && Regex("""\.\d{2}$""").containsMatchIn(trimmed) -> trimmed.dropLast(3)
            else -> trimmed
        }

        val pureDigits = withoutDecimals.replace(".", "").replace(",", "")
        if (pureDigits.isEmpty() || !pureDigits.all { it.isDigit() }) return null
        val amount = pureDigits.toLongOrNull() ?: return null
        return amount.takeIf { it in 100L..CurrencyFormatter.MAX_AMOUNT }
    }

    private fun extractTransactionAmount(combined: String, lower: String): Long? {
        for (match in AMOUNT_REGEX.findAll(combined)) {
            val lookbehindStart = (match.range.first - 24).coerceAtLeast(0)
            val prefix = lower.substring(lookbehindStart, match.range.first)
            if (BALANCE_LOOKBEHIND_MARKERS.any { prefix.contains(it) }) {
                continue
            }
            val parsed = parseRupiahDigits(match.groupValues[1])
            if (parsed != null) return parsed
        }
        return null
    }

    private fun classifyType(app: SupportedPaymentApp, lower: String): TransactionType? {
        if (lower.contains("cashback") &&
            (lower.contains("masuk") || lower.contains("diterima") || lower.contains("berhasil"))
        ) {
            return TransactionType.INCOME
        }
        if (INCOME_SIGNALS.any { lower.contains(it) }) {
            return TransactionType.INCOME
        }
        if (TOPUP_SIGNALS.any { lower.contains(it) }) {
            if (app.category == PaymentAppCategory.EWALLET &&
                !lower.contains("bayar ke") &&
                !lower.contains("pembayaran ke")
            ) {
                return TransactionType.INCOME
            }
            if (app.category == PaymentAppCategory.BANK &&
                !lower.contains("masuk") &&
                !lower.contains("diterima")
            ) {
                return TransactionType.EXPENSE
            }
        }
        if (EXPENSE_SIGNALS.any { lower.contains(it) }) {
            return TransactionType.EXPENSE
        }
        if (EXPENSE_SUCCESS_PATTERN.containsMatchIn(lower)) {
            return TransactionType.EXPENSE
        }
        return null
    }

    private fun extractMerchant(
        app: SupportedPaymentApp,
        title: String,
        text: String,
        lower: String,
        type: TransactionType,
    ): String {
        val searchSource = text.ifBlank { title }
        val match = MERCHANT_REGEX.find(searchSource)
        if (match != null) {
            val cleaned = cleanMerchantFragment(match.groupValues[1])
            if (cleaned.length >= 2 && !isGenericMerchant(cleaned, app)) {
                return cleaned
            }
        }

        val cleanedTitle = cleanMerchantFragment(title)
        if (cleanedTitle.length >= 2 && !isGenericMerchant(cleanedTitle, app)) {
            return cleanedTitle
        }

        return when {
            lower.contains("qris") -> "Pembayaran QRIS"
            TOPUP_SIGNALS.any { lower.contains(it) } -> "Top Up"
            type == TransactionType.INCOME -> "Transfer Masuk"
            else -> "Transaksi ${app.shortLabel}"
        }
    }

    private fun cleanMerchantFragment(raw: String): String {
        val cutAtPunctuation = raw
            .substringBefore('\n')
            .substringBefore('.')
            .substringBefore(',')
            .substringBefore('!')
            .substringBefore('(')
        val withoutTrailing = TRAILING_NOISE_REGEX.replace(cutAtPunctuation, "")
        return MULTI_SPACE_REGEX.replace(withoutTrailing, " ")
            .trim()
            .trimEnd('-', '/', ':', ';')
            .take(48)
    }

    private fun isGenericMerchant(candidate: String, app: SupportedPaymentApp): Boolean {
        val norm = candidate.lowercase().trim()
        if (norm.isEmpty()) return true
        if (norm in GENERIC_TITLES) return true
        val shortLower = app.shortLabel.lowercase()
        if (norm == shortLower || norm == app.displayName.lowercase()) return true
        if (norm == "$shortLower-mu" || norm == "${shortLower}mu") return true
        return norm.startsWith("rp") || norm.startsWith("idr") || norm.all { it.isDigit() || it == '.' || it == ',' }
    }

    private fun buildSuggestedNote(app: SupportedPaymentApp, merchant: String): String {
        val note = if (merchant.contains(app.shortLabel, ignoreCase = true)) {
            merchant
        } else {
            "$merchant · ${app.shortLabel}"
        }
        return note.take(80)
    }

    private fun detectCategoryHint(type: TransactionType, haystack: String): String? {
        val lower = haystack.lowercase()
        val sanitizedForShopping = lower.replace("shopeepay", " ")
        val table = if (type == TransactionType.EXPENSE) EXPENSE_CATEGORY_HINTS else INCOME_CATEGORY_HINTS
        return table.firstOrNull { (label, keywords) ->
            val target = if (label == "Belanja") sanitizedForShopping else lower
            keywords.any { target.contains(it) }
        }?.first
    }
}
