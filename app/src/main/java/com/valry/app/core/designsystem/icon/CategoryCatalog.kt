package com.valry.app.core.designsystem.icon

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsEsports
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
    )

    val colors: List<ValryColorToken> = listOf(
        ValryColorToken(
            key = "jade",
            label = "Jade",
            accentLight = Color(0xFF0D6B55),
            containerLight = Color(0xFFD7F2E7),
            accentDark = Color(0xFF63D6B7),
            containerDark = Color(0xFF0F3D31),
        ),
        ValryColorToken(
            key = "amber",
            label = "Amber",
            accentLight = Color(0xFF965114),
            containerLight = Color(0xFFFAE6D1),
            accentDark = Color(0xFFF0B478),
            containerDark = Color(0xFF472C12),
        ),
        ValryColorToken(
            key = "cobalt",
            label = "Cobalt",
            accentLight = Color(0xFF28599C),
            containerLight = Color(0xFFDCE8FA),
            accentDark = Color(0xFF8DB7F7),
            containerDark = Color(0xFF1A2F4F),
        ),
        ValryColorToken(
            key = "coral",
            label = "Coral",
            accentLight = Color(0xFFB33E32),
            containerLight = Color(0xFFFCE0DC),
            accentDark = Color(0xFFF28F85),
            containerDark = Color(0xFF4A1E19),
        ),
        ValryColorToken(
            key = "sage",
            label = "Sage",
            accentLight = Color(0xFF3E6A4E),
            containerLight = Color(0xFFDDF0E2),
            accentDark = Color(0xFF8FD1A5),
            containerDark = Color(0xFF1D3B28),
        ),
        ValryColorToken(
            key = "slate",
            label = "Slate",
            accentLight = Color(0xFF475866),
            containerLight = Color(0xFFE1E8EE),
            accentDark = Color(0xFFA7BCCF),
            containerDark = Color(0xFF26313A),
        ),
        ValryColorToken(
            key = "plum",
            label = "Plum",
            accentLight = Color(0xFF774368),
            containerLight = Color(0xFFF3E0EC),
            accentDark = Color(0xFFDB9EC9),
            containerDark = Color(0xFF422238),
        ),
        ValryColorToken(
            key = "teal",
            label = "Teal",
            accentLight = Color(0xFF0F6B7A),
            containerLight = Color(0xFFD6EFF4),
            accentDark = Color(0xFF6DD2E3),
            containerDark = Color(0xFF113C44),
        ),
        ValryColorToken(
            key = "ochre",
            label = "Ochre",
            accentLight = Color(0xFF7A5D0E),
            containerLight = Color(0xFFF7ECCC),
            accentDark = Color(0xFFE3C468),
            containerDark = Color(0xFF3F310C),
        ),
        ValryColorToken(
            key = "rose",
            label = "Rose",
            accentLight = Color(0xFFA43D5B),
            containerLight = Color(0xFFFAE0E8),
            accentDark = Color(0xFFEB90AC),
            containerDark = Color(0xFF471C2A),
        ),
        ValryColorToken(
            key = "moss",
            label = "Moss",
            accentLight = Color(0xFF566B2B),
            containerLight = Color(0xFFE7F0D5),
            accentDark = Color(0xFFB3CF7A),
            containerDark = Color(0xFF2B3715),
        ),
        ValryColorToken(
            key = "indigo",
            label = "Dusk",
            accentLight = Color(0xFF444F8C),
            containerLight = Color(0xFFE2E5F7),
            accentDark = Color(0xFFA0ABEA),
            containerDark = Color(0xFF22294A),
        ),
    )

    private val iconMap = icons.associateBy { it.key }
    private val colorMap = colors.associateBy { it.key }

    fun iconFor(key: String): ImageVector = iconMap[key]?.icon ?: Icons.Rounded.Category

    fun colorFor(key: String): ValryColorToken = colorMap[key] ?: colors.first()
}
