package com.valry.app.domain.category

import com.valry.app.domain.model.Category
import com.valry.app.domain.model.TransactionType
import kotlinx.serialization.Serializable

@Serializable
data class CategoryLearningProfile(
    val tokenCategoryCounts: Map<String, Map<Long, Int>> = emptyMap(),
)

object SmartCategoryClassifier {
    private const val MIN_CONFIDENCE_SCORE = 4
    private const val MAX_LEARNED_TERMS_PER_SAVE = 8
    private const val MAX_LEARNED_COUNT_CAP = 5

    private val NON_ALNUM_REGEX = Regex("""[^a-z0-9\s]+""")
    private val MULTI_SPACE_REGEX = Regex("""\s+""")

    private val STOP_WORDS = setOf(
        "di", "ke", "dari", "dan", "yang", "untuk", "via", "dengan", "pada",
        "pembayaran", "transaksi", "berhasil", "sukses", "transfer", "qris",
        "rp", "idr", "gopay", "dana", "ovo", "shopeepay", "bca", "mandiri",
        "bri", "bni", "bsi", "jago", "seabank", "blu", "tunai", "cash",
        "bayar", "beli", "uang", "saldo", "masuk", "keluar", "telah", "oleh",
        "ini", "itu", "atau", "nya", "the", "at", "to", "from", "for", "of",
        "in", "and", "payment", "paid", "successful", "success", "received",
    )

    private val BUILT_IN_ICON_KEYWORDS: Map<String, List<String>> = mapOf(
        "restaurant" to listOf(
            "gofood", "grabfood", "shopeefood", "warung", "resto", "restoran",
            "restaurant", "makan", "makanan", "lunch", "dinner", "breakfast",
            "sarapan", "mie", "gacoan", "ayam", "bakso", "soto", "nasi",
            "warteg", "padang", "mcd", "mcdonald", "kfc", "burger", "pizza",
            "sushi", "hokben", "solaria", "ramen", "satay", "sate", "seblak",
            "food", "meal", "diner",
        ),
        "cafe" to listOf(
            "kopi", "coffee", "starbucks", "fore", "janji jiwa", "kenangan",
            "kopi kenangan", "tuku", "tomoro", "chatime", "mixue", "haus",
            "point coffee", "camilan", "snack", "bakery", "roti", "donut",
            "donat", "boba", "matcha", "latte", "espresso", "cafe", "kafe",
            "tea", "teh",
        ),
        "car" to listOf(
            "goride", "gocar", "grabride", "grabcar", "grab", "gojek",
            "bluebird", "maxim", "indrive", "ojol", "ojek", "taxi", "taksi",
            "krl", "mrt", "lrt", "transjakarta", "kereta", "kai", "whoosh",
            "tol", "e-toll", "etoll", "pertamina", "shell", "bensin", "spbu",
            "parkir", "parking", "tiket.com", "traveloka", "transport",
            "busway", "angkot", "servis motor", "oli",
        ),
        "shopping" to listOf(
            "indomaret", "alfamart", "alfamidi", "superindo", "hypermart",
            "transmart", "tokopedia", "shopee", "lazada", "blibli", "tiktok shop",
            "uniqlo", "ikea", "mr.diy", "mrdiy", "guardian", "watsons",
            "belanja", "groceries", "grocery", "supermarket", "minimarket",
            "pasar", "mall", "sabun", "skincare", "baju", "sepatu", "shopping",
        ),
        "receipt" to listOf(
            "pln", "listrik", "token", "pdam", "bpjs", "indihome", "biznet",
            "myrepublic", "first media", "telkomsel", "xl", "indosat", "tri",
            "smartfren", "pulsa", "paket data", "kuota", "wifi", "internet",
            "tagihan", "pajak", "iuran", "kos", "kontrakan", "sewa", "rent",
            "bill", "utility", "utilities", "electricity", "water",
        ),
        "movie" to listOf(
            "xxi", "cgv", "cinepolis", "bioskop", "cinema", "movie", "film",
            "netflix", "spotify", "youtube", "disney", "vidio", "viu",
            "steam", "playstation", "nintendo", "roblox", "valorant", "game",
            "gaming", "google play", "hiburan", "entertainment", "konser",
            "concert", "karaoke",
        ),
        "heart" to listOf(
            "apotek", "kimia farma", "k24", "century", "halodoc", "alodokter",
            "rumah sakit", "klinik", "dokter", "rsud", "obat", "vitamin",
            "kesehatan", "health", "hospital", "clinic", "doctor", "dental",
            "gigi", "gym", "fitness", "lab", "medical",
        ),
        "payments" to listOf(
            "gaji", "payroll", "salary", "upah", "thr bulanan", "penghasilan",
            "wage", "paycheck",
        ),
        "work" to listOf(
            "proyek", "project", "freelance", "invoice", "fee", "klien",
            "client", "jasa", "commission", "komisi", "honor", "side job",
            "sidehustle",
        ),
        "trending" to listOf(
            "dividen", "dividend", "reksadana", "reksa dana", "saham", "stock",
            "obligasi", "sbn", "deposito", "yield", "imbal hasil", "bunga",
            "investasi", "investment", "bibit", "ajaib", "bareksa", "crypto",
        ),
        "gift" to listOf(
            "bonus", "thr", "cashback", "hadiah", "reward", "refund",
            "pengembalian", "angpao", "gift", "prize", "kompensasi",
        ),
        "transfer_out" to listOf(
            "transfer keluar", "transfer ke", "kirim uang", "kirim dana",
            "top up", "topup", "isi saldo", "tarik tunai", "pindah saldo",
        ),
        "transfer_in" to listOf(
            "transfer masuk", "transfer dari", "top up", "topup", "isi saldo",
            "dana masuk", "uang masuk", "saldo masuk", "pindah saldo",
        ),
    )

    private val HINT_KEY_TO_ICON: Map<String, String> = mapOf(
        "kopi" to "cafe",
        "makan" to "restaurant",
        "transport" to "car",
        "belanja" to "shopping",
        "tagihan" to "receipt",
        "hiburan" to "movie",
        "kesehatan" to "heart",
        "gaji" to "payments",
        "proyek" to "work",
        "investasi" to "trending",
        "bonus" to "gift",
        "transfer keluar" to "transfer_out",
        "transfer masuk" to "transfer_in",
    )

    fun tokenize(text: String): List<String> {
        val normalized = normalize(text)
        if (normalized.isEmpty()) return emptyList()
        val rawWords = normalized.split(' ').filter { it.isNotEmpty() }
        val unigrams = rawWords.filter { word ->
            word.length >= 2 &&
                word.any { it.isLetter() } &&
                word !in STOP_WORDS
        }
        val terms = LinkedHashSet<String>()
        terms.addAll(unigrams)
        for (i in 0 until unigrams.lastIndex) {
            terms.add("${unigrams[i]} ${unigrams[i + 1]}")
        }
        return terms.toList()
    }

    fun classify(
        text: String,
        type: TransactionType,
        categories: List<Category>,
        learningProfile: CategoryLearningProfile = CategoryLearningProfile(),
        hintKey: String? = null,
    ): Long? {
        val normalized = normalize(text)
        if (normalized.length < 2) return null

        val candidates = categories.filter { cat ->
            !cat.isArchived &&
                cat.type == type &&
                !isFallbackCategoryName(cat.name)
        }
        if (candidates.isEmpty()) return null

        val extractedTerms = tokenize(text)
        val unigramSet = extractedTerms.filterTo(HashSet()) { ' ' !in it }
        val hintIcon = hintKey?.lowercase()?.trim()?.let { HINT_KEY_TO_ICON[it] }

        var bestCategoryId: Long? = null
        var bestScore = 0

        for (category in candidates) {
            var score = 0
            val catNameNorm = normalize(category.name)

            if (catNameNorm.length >= 3 && containsPhrase(normalized, catNameNorm)) {
                score += 8
            } else {
                val catNameTokens = catNameNorm.split(' ').filter { it.length >= 3 && it !in STOP_WORDS }
                for (nameToken in catNameTokens) {
                    if (nameToken in unigramSet) {
                        score += 5
                    }
                }
            }

            val keywords = BUILT_IN_ICON_KEYWORDS[category.iconKey].orEmpty()
            for (keyword in keywords) {
                val keyNorm = normalize(keyword)
                if (keyNorm.isEmpty()) continue
                if (' ' in keyNorm) {
                    if (containsPhrase(normalized, keyNorm)) {
                        score += 6
                    }
                } else if (keyNorm in unigramSet) {
                    score += 4
                } else if (keyNorm.length >= 4 && unigramSet.any { it.contains(keyNorm) }) {
                    score += 2
                }
            }

            if (hintKey != null) {
                val hintNorm = hintKey.trim()
                if (
                    (hintNorm.isNotEmpty() && category.name.startsWith(hintNorm, ignoreCase = true)) ||
                    (hintIcon != null && category.iconKey == hintIcon)
                ) {
                    score += 3
                }
            }

            for (term in extractedTerms) {
                val learnedCount = learningProfile.tokenCategoryCounts[term]?.get(category.id) ?: 0
                if (learnedCount > 0) {
                    val weight = if (' ' in term) 9 else 6
                    score += minOf(learnedCount, MAX_LEARNED_COUNT_CAP) * weight
                }
            }

            if (score > bestScore) {
                bestScore = score
                bestCategoryId = category.id
            }
        }

        return bestCategoryId.takeIf { bestScore >= MIN_CONFIDENCE_SCORE }
    }

    fun recordLearning(
        profile: CategoryLearningProfile,
        text: String,
        categoryId: Long,
        maxKeys: Int = 300,
    ): CategoryLearningProfile {
        val terms = tokenize(text).take(MAX_LEARNED_TERMS_PER_SAVE)
        if (terms.isEmpty() || categoryId <= 0L) return profile

        val mutable = LinkedHashMap<String, MutableMap<Long, Int>>()
        profile.tokenCategoryCounts.forEach { (term, counts) ->
            mutable[term] = counts.toMutableMap()
        }
        for (term in terms) {
            val counts = mutable.getOrPut(term) { mutableMapOf() }
            counts[categoryId] = (counts[categoryId] ?: 0) + 1
        }

        val pruned = if (mutable.size > maxKeys) {
            mutable.entries
                .sortedByDescending { entry -> entry.value.values.sum() }
                .take(maxKeys)
                .associate { it.key to it.value.toMap() }
        } else {
            mutable.mapValues { it.value.toMap() }
        }
        return CategoryLearningProfile(tokenCategoryCounts = pruned)
    }

    fun isFallbackCategoryName(name: String): Boolean {
        val normalized = name.trim().lowercase()
        return normalized == "lainnya" || normalized == "other" || normalized == "others"
    }

    private fun normalize(raw: String): String =
        MULTI_SPACE_REGEX.replace(NON_ALNUM_REGEX.replace(raw.lowercase(), " "), " ").trim()

    private fun containsPhrase(haystack: String, needle: String): Boolean =
        " $haystack ".contains(" $needle ")
}
