package com.rhlambertucci.splittrip.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.OutdoorGrill
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.ui.graphics.vector.ImageVector
import com.rhlambertucci.splittrip.model.CategoryIcon

fun CategoryIcon.toVector(): ImageVector = when (this) {
    CategoryIcon.LODGING -> Icons.Rounded.Home
    CategoryIcon.FOOD -> Icons.Rounded.Restaurant
    CategoryIcon.DRINKS -> Icons.Rounded.LocalBar
    CategoryIcon.BBQ -> Icons.Rounded.OutdoorGrill
    CategoryIcon.TRANSPORT -> Icons.Rounded.DirectionsCar
    CategoryIcon.ACTIVITIES -> Icons.Rounded.Explore
    CategoryIcon.SHOPPING -> Icons.Rounded.ShoppingBag
    CategoryIcon.OTHER -> Icons.Rounded.Category
}
