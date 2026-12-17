package com.valry.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object TransactionsRoute

@Serializable
data object WalletsRoute

@Serializable
data object PlanningRoute

@Serializable
data object SettingsRoute

enum class ValryTab(
    val label: String,
    val icon: ImageVector,
    val route: Any,
) {
    HOME("Beranda", Icons.Rounded.GridView, HomeRoute),
    TRANSACTIONS("Transaksi", Icons.AutoMirrored.Rounded.FormatListBulleted, TransactionsRoute),
    WALLETS("Dompet", Icons.Rounded.AccountBalanceWallet, WalletsRoute),
    PLANNING("Perencanaan", Icons.Rounded.CalendarMonth, PlanningRoute),
    SETTINGS("Pengaturan", Icons.Rounded.Settings, SettingsRoute),
}
