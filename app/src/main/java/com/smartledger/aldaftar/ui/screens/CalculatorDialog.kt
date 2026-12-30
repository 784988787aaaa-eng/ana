package com.smartledger.aldaftar.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartledger.aldaftar.R
import com.smartledger.aldaftar.domain.evaluateSimpleExpression
import com.smartledger.aldaftar.domain.model.FinancialPolicy
import com.smartledger.aldaftar.presentation.formatters.WesternDigits
import com.smartledger.aldaftar.ui.components.MizanAnimatedDialog
import com.smartledger.aldaftar.ui.components.mizanPressScale
import com.smartledger.aldaftar.ui.theme.CairoFontFamily
import com.smartledger.aldaftar.ui.theme.MizanDialogTokens
import com.smartledger.aldaftar.ui.theme.isDark
import com.smartledger.aldaftar.ui.theme.mizanColors
import java.math.BigDecimal

@Composable
fun CalculatorDialog(
    onDismiss: () -> Unit,
    onValueConfirmed: (BigDecimal) -> Unit,
    activeThemeColor: Color? = null,
    activeSubColor: Color? = null
) {
    var rawExpression by remember { mutableStateOf("") }
    val brandPrimary = activeThemeColor ?: MaterialTheme.colorScheme.primary
    val mizanColors = MaterialTheme.mizanColors
    val haptic = LocalHapticFeedback.current
    val expressionScrollState = rememberScrollState()

    val calculatedResult = remember(rawExpression) {
        if (rawExpression.isEmpty()) null
        else evaluateSimpleExpression(rawExpression)
    }

    val isExpressionValid = remember(rawExpression, calculatedResult) {
        if (rawExpression.isEmpty()) {
            true
        } else {
            calculatedResult != null || rawExpression.toBigDecimalOrNull() != null
        }
    }

    val formattedPreview = remember(calculatedResult, rawExpression) {
        if (calculatedResult == null) null
        else {
            val normalized = FinancialPolicy.normalize(calculatedResult).stripTrailingZeros()
            val plain = if (normalized.compareTo(BigDecimal.ZERO) == 0) {
                "0"
            } else if (normalized.scale() <= 0) {
                normalized.toBigInteger().toString()
            } else {
                normalized.toPlainString()
            }
            if (plain == rawExpression) null else WesternDigits.normalize(plain)
        }
    }

    LaunchedEffect(rawExpression) {
        expressionScrollState.scrollTo(expressionScrollState.maxValue)
    }

    fun handleDigit(digit: String) {
        if (digit == ".") {
            val lastSegment = rawExpression.takeLastWhile { it !in listOf('+', '-', '×', '÷') }
            if (lastSegment.contains('.')) return
            rawExpression = if (lastSegment.isEmpty()) rawExpression + "0." else "$rawExpression."
            return
        }
        rawExpression = if (rawExpression == "0") digit else rawExpression + digit
    }

    fun handleOperator(op: String) {
        if (rawExpression.isEmpty()) {
            if (op == "-") rawExpression = "-"
            return
        }
        val lastChar = rawExpression.last()
        rawExpression = if (lastChar in listOf('+', '-', '×', '÷')) {
            rawExpression.dropLast(1) + op
        } else {
            rawExpression + op
        }
    }

    fun handleClear() {
        rawExpression = ""
    }

    fun handleBackspace() {
        if (rawExpression.isNotEmpty()) {
            rawExpression = rawExpression.dropLast(1)
        }
    }

    fun evaluate() {
        val result = calculatedResult ?: evaluateSimpleExpression(rawExpression)
        if (result != null) {
            val normalized = FinancialPolicy.normalize(result).stripTrailingZeros()
            rawExpression = if (normalized.compareTo(BigDecimal.ZERO) == 0) {
                "0"
            } else if (normalized.scale() <= 0) {
                normalized.toBigInteger().toString()
            } else {
                normalized.toPlainString()
            }
        }
    }

    fun confirmAndDismiss() {
        if (!isExpressionValid) return
        val finalBigDecimal = calculatedResult ?: evaluateSimpleExpression(rawExpression)
        val finalValue: BigDecimal = finalBigDecimal ?: (rawExpression.toBigDecimalOrNull() ?: BigDecimal.ZERO)
        onValueConfirmed(FinancialPolicy.normalize(finalValue))
    }

    val isIncomeTheme = remember(activeThemeColor, mizanColors) {
        activeThemeColor == mizanColors.credit ||
            activeThemeColor == com.smartledger.aldaftar.ui.theme.CreditGreen ||
            activeThemeColor == com.smartledger.aldaftar.ui.theme.FinancialSelectionGreen
    }
    val isExpenseTheme = remember(activeThemeColor, mizanColors) {
        activeThemeColor == mizanColors.debt ||
            activeThemeColor == com.smartledger.aldaftar.ui.theme.DebtRed
    }

    val accentColor = when {
        isIncomeTheme -> mizanColors.credit
        isExpenseTheme -> mizanColors.debt
        else -> brandPrimary
    }

    val containerBg = if (MaterialTheme.isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surface
    }
    val displayBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
    val displayBorder = accentColor.copy(alpha = 0.35f)

    MizanAnimatedDialog(
        onDismissRequest = onDismiss
    ) { dismissDialog ->
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(MizanDialogTokens.dialogRadius),
                color = containerBg,
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                shadowElevation = 10.dp,
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .testTag("calculator_dialog_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(accentColor.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Calculate,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = stringResource(id = R.string.calc_title),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = CairoFontFamily,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                dismissDialog()
                            },
                            modifier = Modifier.testTag("calculator_close_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(id = R.string.calc_close_desc),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Display panel with reserved preview row to avoid vertical jumps
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = displayBg,
                        border = BorderStroke(1.25.dp, displayBorder)
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                val displayFontSize = when {
                                    rawExpression.length <= 10 -> 28.sp
                                    rawExpression.length <= 16 -> 22.sp
                                    else -> 18.sp
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(expressionScrollState),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = WesternDigits.normalize(
                                            rawExpression.ifEmpty { stringResource(id = R.string.calc_default_zero) }
                                        ),
                                        fontSize = displayFontSize,
                                        lineHeight = displayFontSize * 1.25f,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = CairoFontFamily,
                                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                        color = if (rawExpression.isEmpty()) {
                                            mizanColors.contentTertiary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.testTag("calculator_display_text")
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(22.dp),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    when {
                                        rawExpression.isNotEmpty() && !isExpressionValid -> {
                                            Text(
                                                text = stringResource(R.string.calc_invalid_expression),
                                                color = MaterialTheme.colorScheme.error,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                fontFamily = CairoFontFamily,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        formattedPreview != null -> {
                                            Text(
                                                text = "= $formattedPreview",
                                                fontSize = 15.sp,
                                                color = accentColor,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = CairoFontFamily,
                                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Uniform LTR keypad grid so digits always follow universal 7-8-9 layout
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CalcButton(text = "7", isNumber = true, brandPrimary = accentColor, modifier = Modifier.weight(1f)) { handleDigit("7") }
                                CalcButton(text = "8", isNumber = true, brandPrimary = accentColor, modifier = Modifier.weight(1f)) { handleDigit("8") }
                                CalcButton(text = "9", isNumber = true, brandPrimary = accentColor, modifier = Modifier.weight(1f)) { handleDigit("9") }
                                CalcButton(text = "", isBackspace = true, brandPrimary = accentColor, modifier = Modifier.weight(1f)) { handleBackspace() }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CalcButton(text = "4", isNumber = true, brandPrimary = accentColor, modifier = Modifier.weight(1f)) { handleDigit("4") }
                                CalcButton(text = "5", isNumber = true, brandPrimary = accentColor, modifier = Modifier.weight(1f)) { handleDigit("5") }
                                CalcButton(text = "6", isNumber = true, brandPrimary = accentColor, modifier = Modifier.weight(1f)) { handleDigit("6") }
                                CalcButton(text = "×", isOp = true, brandPrimary = accentColor, modifier = Modifier.weight(1f)) { handleOperator("×") }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CalcButton(text = "1", isNumber = true, brandPrimary = accentColor, modifier = Modifier.weight(1f)) { handleDigit("1") }
                                CalcButton(text = "2", isNumber = true, brandPrimary = accentColor, modifier = Modifier.weight(1f)) { handleDigit("2") }
                                CalcButton(text = "3", isNumber = true, brandPrimary = accentColor, modifier = Modifier.weight(1f)) { handleDigit("3") }
                                CalcButton(text = "-", isOp = true, brandPrimary = accentColor, modifier = Modifier.weight(1f)) { handleOperator("-") }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CalcButton(text = "C", isClear = true, brandPrimary = accentColor, modifier = Modifier.weight(1f)) { handleClear() }
                                CalcButton(text = "0", isNumber = true, brandPrimary = accentColor, modifier = Modifier.weight(1f)) { handleDigit("0") }
                                CalcButton(text = ".", isNumber = true, brandPrimary = accentColor, modifier = Modifier.weight(1f)) { handleDigit(".") }
                                CalcButton(text = "+", isOp = true, brandPrimary = accentColor, modifier = Modifier.weight(1f)) { handleOperator("+") }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CalcButton(text = "=", isEquals = true, brandPrimary = accentColor, modifier = Modifier.weight(1f)) { evaluate() }
                                CalcButton(text = "÷", isOp = true, brandPrimary = accentColor, modifier = Modifier.weight(1f)) { handleOperator("÷") }
                                CalcButton(
                                    text = stringResource(R.string.calc_ok_label),
                                    isAction = true,
                                    brandPrimary = accentColor,
                                    enabled = isExpressionValid,
                                    modifier = Modifier
                                        .weight(2f)
                                        .testTag("calculator_confirm_button")
                                ) { confirmAndDismiss() }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CalcButton(
    text: String,
    modifier: Modifier = Modifier,
    isNumber: Boolean = false,
    isOp: Boolean = false,
    isClear: Boolean = false,
    isBackspace: Boolean = false,
    isAction: Boolean = false,
    isEquals: Boolean = false,
    brandPrimary: Color = MaterialTheme.colorScheme.primary,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val backgroundColor = when {
        isAction -> brandPrimary
        isEquals -> brandPrimary.copy(alpha = 0.16f)
        isOp -> brandPrimary.copy(alpha = 0.10f)
        isClear || isBackspace -> colors.surfaceVariant.copy(alpha = 0.8f)
        else -> colors.surface
    }

    val textColor = when {
        isAction -> colors.onPrimary
        isEquals || isOp -> brandPrimary
        isClear -> colors.error
        isBackspace -> colors.onSurfaceVariant
        else -> colors.onSurface
    }

    val borderColor = when {
        isAction -> brandPrimary
        isEquals -> brandPrimary.copy(alpha = 0.45f)
        isOp -> brandPrimary.copy(alpha = 0.25f)
        else -> colors.outlineVariant.copy(alpha = 0.7f)
    }

    val haptic = LocalHapticFeedback.current

    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled,
        modifier = modifier
            .height(50.dp)
            .mizanPressScale(),
        shape = MizanDialogTokens.buttonShape,
        color = if (enabled) backgroundColor else backgroundColor.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, if (enabled) borderColor else borderColor.copy(alpha = 0.3f)),
        tonalElevation = if (isNumber && enabled) 1.dp else 0.dp
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            if (isBackspace) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = stringResource(R.string.calc_close_desc),
                    tint = if (enabled) textColor else textColor.copy(alpha = 0.4f),
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Text(
                    text = text,
                    fontSize = when {
                        isAction -> 15.sp
                        isOp || isEquals -> 22.sp
                        isClear -> 18.sp
                        else -> 21.sp
                    },
                    fontWeight = FontWeight.Bold,
                    fontFamily = CairoFontFamily,
                    color = if (enabled) textColor else textColor.copy(alpha = 0.4f),
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}
