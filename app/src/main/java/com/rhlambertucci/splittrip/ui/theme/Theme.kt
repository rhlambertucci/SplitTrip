package com.rhlambertucci.splittrip.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.rhlambertucci.splittrip.model.DefaultCategories

@Immutable
data class SplitTripExtendedColors(
    val credit: Color,
    val creditContainer: Color,
    val onCreditContainer: Color,
    val debt: Color,
    val debtContainer: Color,
    val onDebtContainer: Color,
    val partial: Color,
    val partialContainer: Color,
    val onPartialContainer: Color,
    val settledSurface: Color,
    val categoryLodging: Color,
    val categoryFood: Color,
    val categoryDrinks: Color,
    val categoryBbq: Color,
    val categoryTransport: Color,
    val categoryActivities: Color,
    val categoryOther: Color
) {
    fun colorForCategory(categoryId: String): Color = when (categoryId) {
        DefaultCategories.LODGING_ID -> categoryLodging
        DefaultCategories.FOOD_ID -> categoryFood
        DefaultCategories.DRINKS_ID -> categoryDrinks
        DefaultCategories.BBQ_ID -> categoryBbq
        DefaultCategories.TRANSPORT_ID -> categoryTransport
        DefaultCategories.ACTIVITIES_ID -> categoryActivities
        else -> categoryOther
    }
}

private val LightExtendedColors = SplitTripExtendedColors(
    credit = BotanicalSage,
    creditContainer = SageContainerLight,
    onCreditContainer = OnSageContainerLight,
    debt = BrickCrimson,
    debtContainer = CrimsonContainerLight,
    onDebtContainer = OnCrimsonContainerLight,
    partial = SunlitOchre,
    partialContainer = OchreContainerLight,
    onPartialContainer = OnOchreContainerLight,
    settledSurface = Color(0xFFF0EFEA),
    categoryLodging = CatLodgingLight,
    categoryFood = CatFoodLight,
    categoryDrinks = CatDrinksLight,
    categoryBbq = CatBbqLight,
    categoryTransport = CatTransportLight,
    categoryActivities = CatActivitiesLight,
    categoryOther = CatOtherLight
)

private val DarkExtendedColors = SplitTripExtendedColors(
    credit = SageDark,
    creditContainer = SageContainerDark,
    onCreditContainer = OnSageContainerDark,
    debt = CrimsonDark,
    debtContainer = CrimsonContainerDark,
    onDebtContainer = OnCrimsonContainerDark,
    partial = OchreDark,
    partialContainer = OchreContainerDark,
    onPartialContainer = OnOchreContainerDark,
    settledSurface = Color(0xFF1A1916),
    categoryLodging = CatLodgingDark,
    categoryFood = CatFoodDark,
    categoryDrinks = CatDrinksDark,
    categoryBbq = CatBbqDark,
    categoryTransport = CatTransportDark,
    categoryActivities = CatActivitiesDark,
    categoryOther = CatOtherDark
)

val LocalSplitTripColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = BurntTerracotta,
    onPrimary = Color.White,
    primaryContainer = TerracottaContainerLight,
    onPrimaryContainer = OnTerracottaContainerLight,
    secondary = BotanicalSage,
    onSecondary = Color.White,
    secondaryContainer = SageContainerLight,
    onSecondaryContainer = OnSageContainerLight,
    tertiary = SunlitOchre,
    onTertiary = Color.White,
    tertiaryContainer = OchreContainerLight,
    onTertiaryContainer = OnOchreContainerLight,
    background = LimestoneLinen,
    onBackground = AtlanticInk,
    surface = LimestoneLinen,
    onSurface = AtlanticInk,
    surfaceVariant = SandClayLight,
    onSurfaceVariant = SlateMutedLight,
    surfaceContainerLowest = WarmCardLight,
    surfaceContainerLow = LimestoneLinen,
    surfaceContainer = SandClayLight,
    surfaceContainerHigh = SandClayHighLight,
    surfaceContainerHighest = Color(0xFFDAD0C0),
    outline = Color(0xFF8B8275),
    outlineVariant = HairlineLight,
    error = BrickCrimson,
    onError = Color.White,
    errorContainer = CrimsonContainerLight,
    onErrorContainer = OnCrimsonContainerLight,
    inverseSurface = AtlanticInk,
    inverseOnSurface = WarmIvory,
    inversePrimary = TerracottaDark
)

private val DarkColorScheme = darkColorScheme(
    primary = TerracottaDark,
    onPrimary = OnTerracottaDark,
    primaryContainer = TerracottaContainerDark,
    onPrimaryContainer = OnTerracottaContainerDark,
    secondary = SageDark,
    onSecondary = OnSageDark,
    secondaryContainer = SageContainerDark,
    onSecondaryContainer = OnSageContainerDark,
    tertiary = OchreDark,
    onTertiary = Color(0xFF3E2B07),
    tertiaryContainer = OchreContainerDark,
    onTertiaryContainer = OnOchreContainerDark,
    background = EspressoNight,
    onBackground = WarmIvory,
    surface = EspressoNight,
    onSurface = WarmIvory,
    surfaceVariant = SandClayDark,
    onSurfaceVariant = SlateMutedDark,
    surfaceContainerLowest = WarmCardDark,
    surfaceContainerLow = EspressoNight,
    surfaceContainer = SandClayDark,
    surfaceContainerHigh = SandClayHighDark,
    surfaceContainerHighest = Color(0xFF3D352E),
    outline = Color(0xFF968B7D),
    outlineVariant = HairlineDark,
    error = CrimsonDark,
    onError = OnCrimsonDark,
    errorContainer = CrimsonContainerDark,
    onErrorContainer = OnCrimsonContainerDark,
    inverseSurface = WarmIvory,
    inverseOnSurface = AtlanticInk,
    inversePrimary = BurntTerracotta
)

val SplitTripShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun SplitTripTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalSplitTripColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SplitTripTypography,
            shapes = SplitTripShapes,
            content = content
        )
    }
}
