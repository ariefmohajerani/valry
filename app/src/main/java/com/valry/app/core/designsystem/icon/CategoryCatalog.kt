package com.valry.app.core.designsystem.icon

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Work
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

@Immutable
data class CategoryIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector,
)

@Immutable
data class ValryColorToken(
    val key: String,
    val label: String,
    val accentLight: Color,
    val containerLight: Color,
    val accentDark: Color,
    val containerDark: Color,
) {
    fun accent(isDark: Boolean): Color = if (isDark) accentDark else accentLight
    fun container(isDark: Boolean): Color = if (isDark) containerDark else containerLight
}

object CategoryCatalog {
    val icons: List<CategoryIconOption> = listOf(
        CategoryIconOption("restaurant", "Makan", Icons.Rounded.Restaurant),
        CategoryIconOption("cafe", "Kopi", Icons.Rounded.LocalCafe),
        CategoryIconOption("car", "Transport", Icons.Rounded.DirectionsCar),
        CategoryIconOption("shopping", "Belanja", Icons.Rounded.ShoppingBag),
        CategoryIconOption("receipt", "Tagihan", Icons.AutoMirrored.Rounded.ReceiptLong),
        CategoryIconOption("movie", "Hiburan", Icons.Rounded.Movie),
        CategoryIconOption("heart", "Kesehatan", Icons.Rounded.Favorite),
        CategoryIconOption("home", "Rumah", Icons.Rounded.Home),
        CategoryIconOption("payments", "Gaji", Icons.Rounded.Payments),
        CategoryIconOption("work", "Kerja", Icons.Rounded.Work),
        CategoryIconOption("gift", "Hadiah", Icons.Rounded.CardGiftcard),
        CategoryIconOption("trending", "Investasi", Icons.AutoMirrored.Rounded.TrendingUp),
        CategoryIconOption("flight", "Travel", Icons.Rounded.Flight),
        CategoryIconOption("school", "Edukasi", Icons.Rounded.School),
        CategoryIconOption("fitness", "Olahraga", Icons.Rounded.FitnessCenter),
        CategoryIconOption("pets", "Peliharaan", Icons.Rounded.Pets),
        CategoryIconOption("bolt", "Listrik", Icons.Rounded.Bolt),
        CategoryIconOption("phone", "Pulsa/Data", Icons.Rounded.Smartphone),
        CategoryIconOption("fashion", "Pakaian", Icons.Rounded.Checkroom),
        CategoryIconOption("savings", "Tabungan", Icons.Rounded.Savings),
        CategoryIconOption("spa", "Perawatan", Icons.Rounded.Spa),
        CategoryIconOption("gaming", "Game", Icons.Rounded.SportsEsports),
        CategoryIconOption("tools", "Perbaikan", Icons.Rounded.Build),
        CategoryIconOption("other", "Lainnya", Icons.Rounded.Category),
        CategoryIconOption("wallet", "Dompet", Icons.Rounded.AccountBalanceWallet),
        CategoryIconOption("bank", "Bank", Icons.Rounded.AccountBalance),
        CategoryIconOption("card", "Kartu", Icons.Rounded.CreditCard),
        CategoryIconOption("ewallet", "E-Wallet", Icons.Rounded.QrCode2),
        CategoryIconOption("flag", "Target", Icons.Rounded.Flag),
        CategoryIconOption("transfer_out", "Transfer Keluar", Icons.Rounded.NorthEast),
        CategoryIconOption("transfer_in", "Transfer Masuk", Icons.Rounded.SouthWest),
        CategoryIconOption("transfer", "Transfer", Icons.Rounded.SwapHoriz),
    )

    private val walletKeys = setOf(
        "wallet",
        "bank",
        "card",
        "ewallet",
        "savings",
        "payments",
        "trending",
        "home",
        "shopping",
        "work",
        "flight",
        "other",
    )

    val walletIcons: List<CategoryIconOption> by lazy {
        val byKey = icons.associateBy { it.key }
        walletKeys.mapNotNull { byKey[it] }
    }

    val goalIcons: List<CategoryIconOption> by lazy {
        val keys = listOf("flag", "savings", "home", "flight", "car", "school", "heart", "gift", "shopping", "payments", "trending", "other")
        val byKey = icons.associateBy { it.key }
        keys.mapNotNull { byKey[it] }
    }

    val colors: List<ValryColorToken> = listOf(
        ValryColorToken(
            key = "indigo",
            label = "Indigo",
            accentLight = Color(0xFF44538F),
            containerLight = Color(0xFFE0E4FA),
            accentDark = Color(0xFFB8C4FF),
            containerDark = Color(0xFF252E52),
        ),
        ValryColorToken(
            key = "jade",
            label = "Eucalyptus",
            accentLight = Color(0xFF2B6649),
            containerLight = Color(0xFFDCF0E4),
            accentDark = Color(0xFF97CFA9),
            containerDark = Color(0xFF1E3B2B),
        ),
        ValryColorToken(
            key = "amber",
            label = "Amber",
            accentLight = Color(0xFF8A511A),
            containerLight = Color(0xFFF8E6D4),
            accentDark = Color(0xFFE6B68A),
            containerDark = Color(0xFF442B14),
        ),
        ValryColorToken(
            key = "cobalt",
            label = "Cobalt",
            accentLight = Color(0xFF2B5994),
            containerLight = Color(0xFFDDE8F8),
            accentDark = Color(0xFF9CC0F0),
            containerDark = Color(0xFF1D314D),
        ),
        ValryColorToken(
            key = "coral",
            label = "Terracotta",
            accentLight = Color(0xFFA43D33),
            containerLight = Color(0xFFFBE1DE),
            accentDark = Color(0xFFEBA098),
            containerDark = Color(0xFF4A211D),
        ),
        ValryColorToken(
            key = "sage",
            label = "Olive",
            accentLight = Color(0xFF336343),
            containerLight = Color(0xFFDFEFE4),
            accentDark = Color(0xFFA4CEB1),
            containerDark = Color(0xFF203A29),
        ),
        ValryColorToken(
            key = "slate",
            label = "Slate",
            accentLight = Color(0xFF465666),
            containerLight = Color(0xFFE2E8EE),
            accentDark = Color(0xFFAABCCF),
            containerDark = Color(0xFF26313B),
        ),
        ValryColorToken(
            key = "plum",
            label = "Plum",
            accentLight = Color(0xFF754468),
            containerLight = Color(0xFFF3E1ED),
            accentDark = Color(0xFFDCA8CD),
            containerDark = Color(0xFF412339),
        ),
        ValryColorToken(
            key = "teal",
            label = "Mist",
            accentLight = Color(0xFF1F6573),
            containerLight = Color(0xFFDAEBF0),
            accentDark = Color(0xFF92C8D4),
            containerDark = Color(0xFF183A42),
        ),
        ValryColorToken(
            key = "ochre",
            label = "Ochre",
            accentLight = Color(0xFF755B14),
            containerLight = Color(0xFFF5EBCE),
            accentDark = Color(0xFFDEC478),
            containerDark = Color(0xFF3D3010),
        ),
        ValryColorToken(
            key = "rose",
            label = "Rose",
            accentLight = Color(0xFF983E5A),
            containerLight = Color(0xFFF9E1E8),
            accentDark = Color(0xFFE69EB4),
            containerDark = Color(0xFF471F2C),
        ),
        ValryColorToken(
            key = "moss",
            label = "Moss",
            accentLight = Color(0xFF4F662A),
            containerLight = Color(0xFFE6EED6),
            accentDark = Color(0xFFB3CC8A),
            containerDark = Color(0xFF2A3618),
        ),
    )

    val walletBrandColors: List<ValryColorToken> = listOf(
        ValryColorToken(
            key = "gopay",
            label = "GoPay",
            accentLight = Color(0xFF0C703B),
            containerLight = Color(0xFFD9F2E3),
            accentDark = Color(0xFF84D9A6),
            containerDark = Color(0xFF163A26),
        ),
        ValryColorToken(
            key = "dana",
            label = "DANA",
            accentLight = Color(0xFF0A62B8),
            containerLight = Color(0xFFD8ECFF),
            accentDark = Color(0xFF8CC4FF),
            containerDark = Color(0xFF163250),
        ),
        ValryColorToken(
            key = "ovo",
            label = "OVO",
            accentLight = Color(0xFF5B35A6),
            containerLight = Color(0xFFEAE0FA),
            accentDark = Color(0xFFCCB3FF),
            containerDark = Color(0xFF2F2052),
        ),
        ValryColorToken(
            key = "shopeepay",
            label = "ShopeePay",
            accentLight = Color(0xFFB83514),
            containerLight = Color(0xFFFCE1D8),
            accentDark = Color(0xFFFFA68B),
            containerDark = Color(0xFF4A1F14),
        ),
        ValryColorToken(
            key = "bca",
            label = "BCA",
            accentLight = Color(0xFF0B4EA2),
            containerLight = Color(0xFFDCE8FA),
            accentDark = Color(0xFF94C0FF),
            containerDark = Color(0xFF162E52),
        ),
        ValryColorToken(
            key = "mandiri",
            label = "Mandiri",
            accentLight = Color(0xFF1B4080),
            containerLight = Color(0xFFDDE6F7),
            accentDark = Color(0xFF9DBBFF),
            containerDark = Color(0xFF1B2C4D),
        ),
        ValryColorToken(
            key = "bri",
            label = "BRI",
            accentLight = Color(0xFF0056A3),
            containerLight = Color(0xFFD8E9FA),
            accentDark = Color(0xFF8EC4FF),
            containerDark = Color(0xFF142F4D),
        ),
        ValryColorToken(
            key = "bni",
            label = "BNI",
            accentLight = Color(0xFF006570),
            containerLight = Color(0xFFD6EEF0),
            accentDark = Color(0xFF82D4DE),
            containerDark = Color(0xFF14373D),
        ),
        ValryColorToken(
            key = "bsi",
            label = "BSI",
            accentLight = Color(0xFF006E63),
            containerLight = Color(0xFFD6F0EC),
            accentDark = Color(0xFF7DD8CD),
            containerDark = Color(0xFF133A36),
        ),
        ValryColorToken(
            key = "jago",
            label = "Jago",
            accentLight = Color(0xFF8A5200),
            containerLight = Color(0xFFF9EAD0),
            accentDark = Color(0xFFF0C165),
            containerDark = Color(0xFF422C0D),
        ),
        ValryColorToken(
            key = "seabank",
            label = "SeaBank",
            accentLight = Color(0xFFB34209),
            containerLight = Color(0xFFFBE3D4),
            accentDark = Color(0xFFFFB082),
            containerDark = Color(0xFF472210),
        ),
        ValryColorToken(
            key = "blu",
            label = "blu",
            accentLight = Color(0xFF006587),
            containerLight = Color(0xFFD6EEF7),
            accentDark = Color(0xFF7FD2F0),
            containerDark = Color(0xFF143542),
        ),
    )

    private val iconMap = icons.associateBy { it.key }
    private val colorMap = (colors + walletBrandColors).associateBy { it.key }

    fun iconFor(key: String): ImageVector = iconMap[key]?.icon ?: Icons.Rounded.Category

    fun colorFor(key: String): ValryColorToken = colorMap[key] ?: colors.first()
}
