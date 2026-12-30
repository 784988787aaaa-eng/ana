package com.smartledger.aldaftar.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartledger.aldaftar.ui.theme.CairoFontFamily
import com.smartledger.aldaftar.ui.theme.MizanAnimationTokens
import com.smartledger.aldaftar.ui.theme.MizanElevation
import com.smartledger.aldaftar.ui.theme.MizanIconSizes
import com.smartledger.aldaftar.ui.theme.MizanRadii
import com.smartledger.aldaftar.ui.theme.MizanSpacing
import com.smartledger.aldaftar.ui.theme.MizanTouchTarget
import com.smartledger.aldaftar.ui.theme.mizanColors

/**
 * Mizan Button Variants
 */
enum class MizanButtonVariant {
    Primary,
    Secondary,
    Outlined,
    Danger,
    Text
}

/**
 * Mizan Button Sizes
 */
enum class MizanButtonSize {
    Small,
    Medium,
    Large
}

/**
 * Canonical Mizan Button with unified sizing, typography, tokens, loading state, and haptics.
 */
@Composable
fun MizanButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: MizanButtonVariant = MizanButtonVariant.Primary,
    size: MizanButtonSize = MizanButtonSize.Medium,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    shape: Shape = MizanRadii.shapeMd
) {
    val haptic = LocalHapticFeedback.current
    val height = when (size) {
        MizanButtonSize.Small -> MizanTouchTarget.compactButtonHeight
        MizanButtonSize.Medium -> MizanTouchTarget.standardButtonHeight
        MizanButtonSize.Large -> MizanTouchTarget.largeButtonHeight
    }
    val contentPadding = when (size) {
        MizanButtonSize.Small -> PaddingValues(horizontal = MizanSpacing.md, vertical = 0.dp)
        MizanButtonSize.Medium -> PaddingValues(horizontal = MizanSpacing.lg, vertical = 0.dp)
        MizanButtonSize.Large -> PaddingValues(horizontal = MizanSpacing.xl, vertical = 0.dp)
    }
    val fontSize = when (size) {
        MizanButtonSize.Small -> 12.sp
        MizanButtonSize.Medium -> 14.sp
        MizanButtonSize.Large -> 15.sp
    }
    val iconSize = when (size) {
        MizanButtonSize.Small -> MizanIconSizes.xs
        MizanButtonSize.Medium -> MizanIconSizes.sm
        MizanButtonSize.Large -> MizanIconSizes.md
    }

    val handleClick = {
        if (enabled && !isLoading) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        }
    }

    val buttonModifier = modifier
        .minimumInteractiveComponentSize()
        .height(height)
        .mizanPressScale(enabled = enabled && !isLoading)

    when (variant) {
        MizanButtonVariant.Primary -> {
            Button(
                onClick = handleClick,
                modifier = buttonModifier,
                enabled = enabled && !isLoading,
                shape = shape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                    disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                ),
                contentPadding = contentPadding
            ) {
                ButtonInnerContent(
                    text = text,
                    isLoading = isLoading,
                    leadingIcon = leadingIcon,
                    trailingIcon = trailingIcon,
                    fontSize = fontSize,
                    iconSize = iconSize,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
        MizanButtonVariant.Secondary -> {
            FilledTonalButton(
                onClick = handleClick,
                modifier = buttonModifier,
                enabled = enabled && !isLoading,
                shape = shape,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                contentPadding = contentPadding
            ) {
                ButtonInnerContent(
                    text = text,
                    isLoading = isLoading,
                    leadingIcon = leadingIcon,
                    trailingIcon = trailingIcon,
                    fontSize = fontSize,
                    iconSize = iconSize,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
        MizanButtonVariant.Outlined -> {
            OutlinedButton(
                onClick = handleClick,
                modifier = buttonModifier,
                enabled = enabled && !isLoading,
                shape = shape,
                border = BorderStroke(
                    1.dp,
                    if (enabled) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                contentPadding = contentPadding
            ) {
                ButtonInnerContent(
                    text = text,
                    isLoading = isLoading,
                    leadingIcon = leadingIcon,
                    trailingIcon = trailingIcon,
                    fontSize = fontSize,
                    iconSize = iconSize,
                    contentColor = MaterialTheme.colorScheme.primary
                )
            }
        }
        MizanButtonVariant.Danger -> {
            Button(
                onClick = handleClick,
                modifier = buttonModifier,
                enabled = enabled && !isLoading,
                shape = shape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                contentPadding = contentPadding
            ) {
                ButtonInnerContent(
                    text = text,
                    isLoading = isLoading,
                    leadingIcon = leadingIcon,
                    trailingIcon = trailingIcon,
                    fontSize = fontSize,
                    iconSize = iconSize,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            }
        }
        MizanButtonVariant.Text -> {
            TextButton(
                onClick = handleClick,
                modifier = buttonModifier,
                enabled = enabled && !isLoading,
                shape = shape,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                contentPadding = contentPadding
            ) {
                ButtonInnerContent(
                    text = text,
                    isLoading = isLoading,
                    leadingIcon = leadingIcon,
                    trailingIcon = trailingIcon,
                    fontSize = fontSize,
                    iconSize = iconSize,
                    contentColor = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ButtonInnerContent(
    text: String,
    isLoading: Boolean,
    leadingIcon: ImageVector?,
    trailingIcon: ImageVector?,
    fontSize: androidx.compose.ui.unit.TextUnit,
    iconSize: Dp,
    contentColor: Color
) {
    if (isLoading) {
        CircularProgressIndicator(
            modifier = Modifier.size(iconSize + 2.dp),
            strokeWidth = 2.dp,
            color = contentColor
        )
    } else {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(iconSize)
                )
                Spacer(modifier = Modifier.width(MizanSpacing.xs))
            }
            Text(
                text = text,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                fontFamily = CairoFontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (trailingIcon != null) {
                Spacer(modifier = Modifier.width(MizanSpacing.xs))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}

/**
 * Standard Mizan Card
 */
enum class MizanCardVariant {
    Elevated,
    Outlined,
    Filled,
    Container
}

@Composable
fun MizanCard(
    modifier: Modifier = Modifier,
    variant: MizanCardVariant = MizanCardVariant.Outlined,
    shape: Shape = MizanRadii.shapeMd,
    contentPadding: PaddingValues = PaddingValues(MizanSpacing.md),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val containerColor = when (variant) {
        MizanCardVariant.Elevated -> MaterialTheme.colorScheme.surface
        MizanCardVariant.Outlined -> MaterialTheme.colorScheme.surface
        MizanCardVariant.Filled -> MaterialTheme.colorScheme.surfaceVariant
        MizanCardVariant.Container -> MaterialTheme.colorScheme.surfaceContainer
    }
    val elevation = when (variant) {
        MizanCardVariant.Elevated -> CardDefaults.elevatedCardElevation(defaultElevation = MizanElevation.cardElevated)
        else -> CardDefaults.cardElevation(defaultElevation = MizanElevation.flat)
    }
    val border = when (variant) {
        MizanCardVariant.Outlined -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        else -> null
    }

    val cardModifier = if (onClick != null) {
        modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(),
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
        )
    } else {
        modifier
    }

    Card(
        modifier = cardModifier,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = elevation,
        border = border
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Standard Mizan Empty State Composable
 */
@Composable
fun MizanEmptyState(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    emojiOrIcon: String? = "📋",
    iconVector: ImageVector? = null,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(MizanSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (iconVector != null) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconVector,
                    contentDescription = null,
                    modifier = Modifier.size(MizanIconSizes.lg),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else if (!emojiOrIcon.isNullOrBlank()) {
            Text(
                text = emojiOrIcon,
                fontSize = 44.sp,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(MizanSpacing.md))

        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = CairoFontFamily,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(MizanSpacing.xs))
            Text(
                text = subtitle,
                fontSize = 13.sp,
                fontFamily = CairoFontFamily,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )
        }

        if (actionText != null && onActionClick != null) {
            Spacer(modifier = Modifier.height(MizanSpacing.lg))
            MizanButton(
                text = actionText,
                onClick = onActionClick,
                size = MizanButtonSize.Small,
                variant = MizanButtonVariant.Outlined
            )
        }
    }
}

/**
 * Standard Mizan Loading State Composable
 */
@Composable
fun MizanLoadingState(
    modifier: Modifier = Modifier,
    message: String? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(MizanSpacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(36.dp),
            strokeWidth = 3.dp,
            color = MaterialTheme.colorScheme.primary
        )
        if (!message.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(MizanSpacing.md))
            Text(
                text = message,
                fontSize = 13.sp,
                fontFamily = CairoFontFamily,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Standard Mizan Error State Composable
 */
@Composable
fun MizanErrorState(
    message: String,
    modifier: Modifier = Modifier,
    retryText: String? = null,
    onRetry: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(MizanSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = null,
                modifier = Modifier.size(MizanIconSizes.lg),
                tint = MaterialTheme.colorScheme.error
            )
        }
        Spacer(modifier = Modifier.height(MizanSpacing.md))
        Text(
            text = message,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = CairoFontFamily,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center
        )
        if (retryText != null && onRetry != null) {
            Spacer(modifier = Modifier.height(MizanSpacing.md))
            MizanButton(
                text = retryText,
                onClick = onRetry,
                size = MizanButtonSize.Small,
                variant = MizanButtonVariant.Outlined
            )
        }
    }
}

/**
 * Standard Mizan Financial Status Badge / Chip
 */
enum class MizanBadgeVariant {
    Credit,
    Debt,
    Neutral,
    Warning,
    Info
}

@Composable
fun MizanBadge(
    text: String,
    modifier: Modifier = Modifier,
    variant: MizanBadgeVariant = MizanBadgeVariant.Neutral,
    icon: ImageVector? = null,
    shape: Shape = MizanRadii.shapePill
) {
    val mizanColors = MaterialTheme.mizanColors
    val (bgColor, textColor, borderColor) = when (variant) {
        MizanBadgeVariant.Credit -> Triple(mizanColors.creditContainer, mizanColors.credit, mizanColors.creditBorder)
        MizanBadgeVariant.Debt -> Triple(mizanColors.debtContainer, mizanColors.debt, mizanColors.debtBorder)
        MizanBadgeVariant.Neutral -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
        MizanBadgeVariant.Warning -> Triple(mizanColors.warningContainer, mizanColors.warning, mizanColors.warningBorder)
        MizanBadgeVariant.Info -> Triple(mizanColors.infoContainer, mizanColors.info, mizanColors.info)
    }

    Surface(
        modifier = modifier,
        shape = shape,
        color = bgColor,
        border = BorderStroke(0.5.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = MizanSpacing.sm, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MizanSpacing.xxs)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(MizanIconSizes.xs),
                    tint = textColor
                )
            }
            Text(
                text = text,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = CairoFontFamily,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Tactile press-scale micro-interaction (0.96f) that observes down/up gestures
 * without consuming click events or interfering with Material ripples.
 */
fun Modifier.mizanPressScale(
    enabled: Boolean = true,
    pressedScale: Float = MizanAnimationTokens.PRESS_SCALE
): Modifier = composed {
    if (!enabled) return@composed this
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = tween(durationMillis = 110),
        label = "mizan_press_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(enabled) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                isPressed = true
                waitForUpOrCancellation()
                isPressed = false
            }
        }
}

/**
 * Smooth shimmer background brush for skeleton loading placeholders.
 */
fun Modifier.mizanShimmer(
    baseColor: Color? = null,
    highlightColor: Color? = null
): Modifier = composed {
    val resolvedBase = baseColor ?: MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val resolvedHighlight = highlightColor ?: MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f)
    val transition = rememberInfiniteTransition(label = "mizan_shimmer")
    val translateAnim by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mizan_shimmer_offset"
    )
    val brush = Brush.linearGradient(
        colors = listOf(resolvedBase, resolvedHighlight, resolvedBase),
        start = Offset(translateAnim, 0f),
        end = Offset(translateAnim + 320f, 180f)
    )
    this.background(brush)
}

/**
 * Unified, high-contrast rounded SnackbarHost matching Mizan Design Tokens.
 */
@Composable
fun MizanSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier
    ) { data ->
        val msg = data.visuals.message
        val isError = msg.contains("خطأ") || msg.contains("فشل") || msg.contains("تعذر")
        val isSuccess = msg.contains("تم ") || msg.contains("بنجاح")
        val mizanColors = MaterialTheme.mizanColors
        val containerColor = when {
            isError -> MaterialTheme.colorScheme.errorContainer
            isSuccess -> MaterialTheme.colorScheme.inverseSurface
            else -> MaterialTheme.colorScheme.inverseSurface
        }
        val contentColor = when {
            isError -> MaterialTheme.colorScheme.onErrorContainer
            else -> MaterialTheme.colorScheme.inverseOnSurface
        }
        val iconTint = when {
            isError -> MaterialTheme.colorScheme.error
            isSuccess -> mizanColors.credit
            else -> MaterialTheme.colorScheme.inversePrimary
        }
        val iconVector = when {
            isError -> Icons.Default.ErrorOutline
            isSuccess -> Icons.Default.CheckCircle
            else -> Icons.Default.Info
        }

        Surface(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            shape = RoundedCornerShape(14.dp),
            color = containerColor,
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = iconVector,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = msg,
                    fontFamily = CairoFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                data.visuals.actionLabel?.let { actionLabel ->
                    TextButton(
                        onClick = { data.performAction() },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = actionLabel,
                            fontFamily = CairoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.inversePrimary
                        )
                    }
                }
            }
        }
    }
}
