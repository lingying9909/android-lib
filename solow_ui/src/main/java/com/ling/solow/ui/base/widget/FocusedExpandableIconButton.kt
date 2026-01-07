package com.ling.solow.ui.base.widget

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.NativeKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ling.solow.ui.constraint.FillConstraint

@Composable
fun FocusedExpandableIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    focusRequirer: FocusRequester? = null,
    normalShape: Shape = IconButtonDefaults.filledShape,
    expendedShape: Shape = IconButtonDefaults.filledShape,
    normalFill: FillConstraint? = null,
    focusedFill: FillConstraint? = null,
    pressedFill: FillConstraint? = null,
    disabledFill: FillConstraint? = null,
    borderWidth: Dp = 0.dp,
    normalBorderColor: Color = Color.Transparent,
    focusedBorderColor: Color = Color.Transparent,
    pressedBorderColor: Color = Color.Transparent,
    disabledBorderColor: Color = Color.Transparent,
    content: @Composable (focusState: Boolean, pressState: Boolean, expendState: Boolean) -> Unit
) {
    val focusRequester = focusRequirer ?: remember { FocusRequester() }
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()

    var isExpanded by remember { mutableStateOf(false) }

    val background = when {
        null == normalFill && null == focusedFill && null == pressedFill && null == disabledFill -> null
        !enabled && null != disabledFill -> {
            when (disabledFill) {
                is FillConstraint.Default -> Modifier.background(
                    color = MaterialTheme.colorScheme.surface,
                    shape = normalShape
                )

                is FillConstraint.Colour -> Modifier.background(
                    color = disabledFill.color,
                    shape = normalShape
                )

                is FillConstraint.Gradient -> Modifier.background(
                    brush = disabledFill.brush,
                    shape = normalShape
                )
            }
        }

        isPressed && null != pressedFill -> {
            when (pressedFill) {
                is FillConstraint.Default -> Modifier.background(
                    color = MaterialTheme.colorScheme.surface,
                    shape = expendedShape
                )

                is FillConstraint.Colour -> Modifier.background(
                    color = pressedFill.color,
                    shape = expendedShape
                )

                is FillConstraint.Gradient -> Modifier.background(
                    brush = pressedFill.brush,
                    shape = expendedShape
                )
            }
        }

        isFocused && null != focusedFill -> {
            when (focusedFill) {
                is FillConstraint.Default -> Modifier.background(
                    color = MaterialTheme.colorScheme.surface,
                    shape = expendedShape
                )

                is FillConstraint.Colour -> Modifier.background(
                    color = focusedFill.color,
                    shape = expendedShape
                )

                is FillConstraint.Gradient -> Modifier.background(
                    brush = focusedFill.brush,
                    shape = expendedShape
                )
            }
        }

        else -> {
            when (normalFill) {
                null -> null
                is FillConstraint.Default -> Modifier.background(
                    color = MaterialTheme.colorScheme.surface,
                    shape = normalShape
                )

                is FillConstraint.Colour -> Modifier.background(
                    color = normalFill.color,
                    shape = normalShape
                )

                is FillConstraint.Gradient -> Modifier.background(
                    brush = normalFill.brush,
                    shape = normalShape
                )
            }
        }
    }

    LaunchedEffect(isFocused) {
        isExpanded = isFocused
    }

    Box(
        modifier = modifier
            .focusRequester(focusRequester)
            .focusable(interactionSource = interactionSource)
            .onFocusChanged { isExpanded = it.isFocused }
            .clip(if (isExpanded) expendedShape else normalShape)
            .border(
                width = borderWidth,
                color = when {
                    !enabled -> disabledBorderColor
                    isPressed -> pressedBorderColor
                    isFocused -> focusedBorderColor
                    else -> normalBorderColor
                },
                shape = if (isExpanded) expendedShape else normalShape
            )
            .then(background ?: Modifier)
            .onKeyEvent { event ->
                if (enabled && event.type == KeyEventType.KeyDown
                ) {
                    when (event.key.nativeKeyCode) {
                        NativeKeyEvent.KEYCODE_DPAD_CENTER, NativeKeyEvent.KEYCODE_ENTER -> {
                            onClick()
                            true
                        }

                        else -> false
                    }
                } else {
                    false
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        content(isFocused, isPressed, isExpanded)
    }
}