package com.ling.solow.ui.base.widget

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.ling.solow.ui.constraint.FillConstraint
import kotlinx.coroutines.delay

@Composable
fun BgFillableButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    requireFocus: Boolean = false,
    focusRequirer: FocusRequester? = null,
    shape: Shape = CardDefaults.shape,
    normalFill: FillConstraint? = null,
    focusedFill: FillConstraint? = null,
    pressedFill: FillConstraint? = null,
    disabledFill: FillConstraint? = null,
    border: BorderStroke? = null,
    content: @Composable (focusState: Boolean, pressState: Boolean) -> Unit
) {
    val focusRequester = focusRequirer ?: remember { FocusRequester() }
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

    LaunchedEffect(requireFocus) {
        if (requireFocus) {
            // 延迟确保界面渲染完成
            delay(50)
            focusRequester.requestFocus()
        }
    }

    OutlinedButton(
        onClick = onClick,
        modifier = modifier.focusRequester(focusRequester),
        enabled = enabled,
        shape = shape,
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.Transparent,
            contentColor = Color.Transparent,
        ),
        border = border,
        contentPadding = PaddingValues(0.dp),
        interactionSource = interactionSource
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(background ?: Modifier),
            contentAlignment = Alignment.Center
        ) {
            content(isFocused, isPressed)
        }
    }
}