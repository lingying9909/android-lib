package com.ling.solow.ui.base.widget

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

@Composable
fun FocusedScaledIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    requireFocus: Boolean = false,
    focusRequirer: FocusRequester? = null,
    shape: Shape = IconButtonDefaults.filledShape,
    normalContainerColor: Color,
    focusedContainerColor: Color,
    pressedContainerColor: Color,
    disabledContainerColor: Color,
    normalContentColor: Color,
    focusedContentColor: Color,
    pressedContentColor: Color,
    disabledContentColor: Color,
    borderWidth: Dp = 0.dp,
    normalBorderColor: Color = Color.Transparent,
    focusedBorderColor: Color = Color.Transparent,
    pressedBorderColor: Color = Color.Transparent,
    disabledBorderColor: Color = Color.Transparent,
    contentDescription: String? = "",
    icon: ImageVector,
    iconModifier: Modifier = Modifier.fillMaxSize(),
    normalIconTint: Color,
    focusedIconTint: Color,
    pressedIconTint: Color,
    disabledIconTint: Color,
    imageModifier: Modifier = Modifier.fillMaxSize(),
    imageUrl: String? = null,
    scaleFactor: Float,
    dampingRatio: Float = 0.3f,
) {
    val focusRequester = focusRequirer ?: remember { FocusRequester() }
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isFocused) scaleFactor else 1f,
        animationSpec = spring(dampingRatio = dampingRatio, stiffness = Spring.StiffnessLow),
        label = "scaledIconButton"
    )

    LaunchedEffect(requireFocus) {
        if (requireFocus) {
            // 延迟确保界面渲染完成
            delay(50)
            focusRequester.requestFocus()
        }
    }

    IconButton(
        onClick = onClick,
        modifier = modifier
            .focusRequester(focusRequester)
            .border(
                width = borderWidth,
                color = when {
                    !enabled -> disabledBorderColor
                    isPressed -> pressedBorderColor
                    isFocused -> focusedBorderColor
                    else -> normalBorderColor
                },
                shape = shape // 圆形边框
            )
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin.Center
            },
        enabled = enabled,
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = when {
                isPressed -> pressedContainerColor
                isFocused -> focusedContainerColor
                else -> normalContainerColor
            },
            contentColor = when {
                isPressed -> pressedContentColor
                isFocused -> focusedContentColor
                else -> normalContentColor
            },
            disabledContainerColor = disabledContainerColor,
            disabledContentColor = disabledContentColor
        ),
        interactionSource = interactionSource,
    ) {
        when {
            imageUrl.isNullOrBlank() -> {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    modifier = iconModifier,
                    tint = when {
                        !enabled -> disabledIconTint
                        isPressed -> pressedIconTint
                        isFocused -> focusedIconTint
                        else -> normalIconTint
                    }
                )
            }
            else -> {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = contentDescription,
                    modifier = imageModifier
                        .clip(shape),
                    contentScale = ContentScale.Crop,
                )
            }
        }
    }
}