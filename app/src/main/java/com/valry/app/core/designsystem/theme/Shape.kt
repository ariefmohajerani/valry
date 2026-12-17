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
        "shopping", "fashion", "gift", "ewallet" -> MaterialShapes.Cookie6Sided
        "heart", "pets", "home", "wallet" -> MaterialShapes.Clover4Leaf
        "receipt", "bolt", "phone", "card" -> MaterialShapes.Cookie4Sided
        "payments", "work", "trending", "savings", "bank" -> MaterialShapes.Sunny
        "movie", "gaming" -> MaterialShapes.Puffy
        else -> MaterialShapes.Pentagon
    }
    return polygon.toShape()
}
