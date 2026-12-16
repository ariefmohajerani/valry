package com.valry.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable

@Serializable
data object JournalRoute

@Serializable
data object InsightsRoute

@Serializable
data object CategoriesRoute

enum class ValryTab(
    val label: String,
    val icon: ImageVector,
    val route: Any,
) {
    JOURNAL("Beranda", Icons.AutoMirrored.Rounded.ReceiptLong, JournalRoute),
    INSIGHTS("Analitik", Icons.Rounded.DonutLarge, InsightsRoute),
    CATEGORIES("Kategori", Icons.Rounded.GridView, CategoriesRoute),
}
