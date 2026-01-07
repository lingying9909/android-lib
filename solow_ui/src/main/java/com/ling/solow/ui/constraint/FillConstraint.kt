package com.ling.solow.ui.constraint

sealed interface FillConstraint {
    object Default : FillConstraint
    data class Colour(val color: androidx.compose.ui.graphics.Color) : FillConstraint
    data class Gradient(val brush: androidx.compose.ui.graphics.Brush) : FillConstraint
}