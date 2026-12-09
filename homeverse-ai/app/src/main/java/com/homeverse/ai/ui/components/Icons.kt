package com.homeverse.ai.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

object IconCatalog {
    val icons: Map<String, ImageVector> = linkedMapOf(
        "cart" to Icons.Filled.ShoppingCart,
        "grocery" to Icons.Filled.LocalGroceryStore,
        "bag" to Icons.Filled.ShoppingBag,
        "food" to Icons.Filled.Restaurant,
        "car" to Icons.Filled.DirectionsCar,
        "bus" to Icons.Filled.DirectionsBus,
        "fuel" to Icons.Filled.LocalGasStation,
        "bolt" to Icons.Filled.Bolt,
        "gas" to Icons.Filled.LocalFireDepartment,
        "water" to Icons.Filled.WaterDrop,
        "wifi" to Icons.Filled.Wifi,
        "phone" to Icons.Filled.PhoneAndroid,
        "school" to Icons.Filled.School,
        "medical" to Icons.Filled.MedicalServices,
        "home" to Icons.Filled.Home,
        "clothes" to Icons.Filled.Checkroom,
        "person" to Icons.Filled.Person,
        "family" to Icons.Filled.FamilyRestroom,
        "child" to Icons.Filled.ChildCare,
        "heart" to Icons.Filled.Favorite,
        "savings" to Icons.Filled.Savings,
        "pets" to Icons.Filled.Pets,
        "flight" to Icons.Filled.Flight,
        "movie" to Icons.Filled.Movie,
        "build" to Icons.Filled.Build,
        "receipt" to Icons.Filled.Receipt,
        "more" to Icons.Filled.MoreHoriz,
    )
    fun get(key: String): ImageVector = icons[key] ?: Icons.Filled.Category
}

val CategoryColors: List<Long> = listOf(
    0xFF2D7CFF, 0xFF00D1FF, 0xFF34D399, 0xFFA3E635, 0xFFFFB84D, 0xFFFF7A59,
    0xFFFF5C7A, 0xFFE879F9, 0xFFA78BFA, 0xFF6366F1, 0xFF14B8A6, 0xFF8A94B8,
)
