package com.ling.solow.ui.base.widget

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ling.solow.ui.constraint.FillConstraint

@Composable
fun BgFillableCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CardDefaults.shape,
    normalFill: FillConstraint? = null,
    focusedFill: FillConstraint? = null,
    pressedFill: FillConstraint? = null,
    disabledFill: FillConstraint? = null,
    borderWidth: Dp = 0.dp,
    normalBorderColor: Color = Color.Transparent,
    focusedBorderColor: Color = Color.Transparent,
    pressedBorderColor: Color = Color.Transparent,
    disabledBorderColor: Color = Color.Transparent,
    content: @Composable (focusState: Boolean, pressState: Boolean) -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()

    val background = when {
        null == normalFill && null == focusedFill && null == pressedFill && null == disabledFill -> null
        !enabled && null != disabledFill -> {
            when (disabledFill) {
                is FillConstraint.Default -> Modifier.background(
                    color = MaterialTheme.colorScheme.surface,
                    shape = shape
                )

                is FillConstraint.Colour -> Modifier.background(
                    color = disabledFill.color,
                    shape = shape
                )

                is FillConstraint.Gradient -> Modifier.background(
                    brush = disabledFill.brush,
                    shape = shape
                )
            }
        }

        isPressed && null != pressedFill -> {
            when (pressedFill) {
                is FillConstraint.Default -> Modifier.background(
                    color = MaterialTheme.colorScheme.surface,
                    shape = shape
                )

                is FillConstraint.Colour -> Modifier.background(
                    color = pressedFill.color,
                    shape = shape
                )

                is FillConstraint.Gradient -> Modifier.background(
                    brush = pressedFill.brush,
                    shape = shape
                )
            }
        }

        isFocused && null != focusedFill -> {
            when (focusedFill) {
                is FillConstraint.Default -> Modifier.background(
                    color = MaterialTheme.colorScheme.surface,
                    shape = shape
                )

                is FillConstraint.Colour -> Modifier.background(
                    color = focusedFill.color,
                    shape = shape
                )

                is FillConstraint.Gradient -> Modifier.background(
                    brush = focusedFill.brush,
                    shape = shape
                )
            }
        }

        else -> {
            when (normalFill) {
                null -> null
                is FillConstraint.Default -> Modifier.background(
                    color = MaterialTheme.colorScheme.surface,
                    shape = shape
                )

                is FillConstraint.Colour -> Modifier.background(
                    color = normalFill.color,
                    shape = shape
                )

                is FillConstraint.Gradient -> Modifier.background(
                    brush = normalFill.brush,
                    shape = shape
                )
            }
        }
    }

    Card(
        onClick = onClick,
        modifier = modifier
            .clickable(
                interactionSource = interactionSource, // 关联交互源
                indication = null,
                onClick = onClick
            )
            .focusable(interactionSource = interactionSource)
            .onKeyEvent { keyEvent ->
                // 处理键盘/遥控器的确认键
                if (keyEvent.type == KeyEventType.KeyDown && isFocused) {
                    when (keyEvent.key) {
                        Key.Enter, Key.DirectionCenter -> {
                            onClick()
                            true // 消费事件
                        }

                        else -> false
                    }
                } else {
                    false
                }
            },
        enabled = enabled,
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent,
            contentColor = Color.Unspecified,
        ),
        interactionSource = interactionSource
    ) {
        Box(
            modifier = Modifier
                .clip(shape)
                .border(
                    width = borderWidth,
                    color = when {
                        !enabled -> disabledBorderColor
                        isPressed -> pressedBorderColor
                        isFocused -> focusedBorderColor
                        else -> normalBorderColor
                    },
                    shape = shape
                )
                .then(background ?: Modifier)
        ) {
            content(isFocused, isPressed)
        }
    }
}