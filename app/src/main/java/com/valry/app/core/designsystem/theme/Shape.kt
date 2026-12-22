package com.valry.app.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Shapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val ValryShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

fun groupedItemShape(
    index: Int,
    count: Int,
    outerRadius: Dp = 26.dp,
    innerRadius: Dp = 6.dp,
): RoundedCornerShape {
    if (count <= 1) return RoundedCornerShape(outerRadius)
    return when (index) {
        0 -> RoundedCornerShape(
            topStart = outerRadius,
            topEnd = outerRadius,
            bottomStart = innerRadius,
            bottomEnd = innerRadius,
        )
        count - 1 -> RoundedCornerShape(
            topStart = innerRadius,
            topEnd = innerRadius,
            bottomStart = outerRadius,
            bottomEnd = outerRadius,
        )
        else -> RoundedCornerShape(innerRadius)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun categoryExpressiveShape(iconKey: String): Shape {
    val polygon = when (iconKey) {
        "restaurant", "cafe", "spa" -> MaterialShapes.Cookie9Sided
        "car", "flight", "fitness", "flag" -> MaterialShapes.SoftBurst
        "shopping", "fashion", "gift", "ewallet", "transfer" -> MaterialShapes.Cookie6Sided
        "heart", "pets", "home", "wallet", "transfer_in" -> MaterialShapes.Clover4Leaf
        "receipt", "bolt", "phone", "card", "transfer_out" -> MaterialShapes.Cookie4Sided
        "payments", "work", "trending", "savings", "bank" -> MaterialShapes.Sunny
        "movie", "gaming" -> MaterialShapes.Puffy
        else -> MaterialShapes.Pentagon
    }
    return polygon.toShape()
}

internal const val WALLET_SHAPE_POOL_SIZE = 8

/**
 * Maps a wallet identity to a stable index across the expressive polygon pool.
 * Uses SplitMix64 bit mixing so sequential seed IDs and timestamp-shifted IDs spread evenly.
 */
internal fun walletExpressiveShapeIndex(
    walletId: Long,
    fallbackSeed: String = "",
): Int {
    val raw = if (walletId > 0L) {
        walletId
    } else {
        fallbackSeed.lowercase().trim().hashCode().toLong()
    }
    var z = raw + 0x9E3779B97F4A7C15UL.toLong()
    z = (z xor (z ushr 30)) * 0xBF58476D1CE4E5B9UL.toLong()
    z = (z xor (z ushr 27)) * 0x94D049BB133111EBUL.toLong()
    z = z xor (z ushr 31)
    return ((z and Long.MAX_VALUE) % WALLET_SHAPE_POOL_SIZE.toLong()).toInt()
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun walletExpressiveShape(
    walletId: Long,
    fallbackSeed: String = "",
): Shape {
    val polygon = when (walletExpressiveShapeIndex(walletId, fallbackSeed)) {
        0 -> MaterialShapes.Cookie9Sided
        1 -> MaterialShapes.SoftBurst
        2 -> MaterialShapes.Cookie6Sided
        3 -> MaterialShapes.Clover4Leaf
        4 -> MaterialShapes.Cookie4Sided
        5 -> MaterialShapes.Sunny
        6 -> MaterialShapes.Puffy
        else -> MaterialShapes.Flower
    }
    return polygon.toShape()
}
