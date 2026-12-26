package com.smartledger.aldaftar.ui.screens

<<<<<<< HEAD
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
=======
import androidx.compose.material3.MaterialTheme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
<<<<<<< HEAD
import com.smartledger.aldaftar.R
import com.smartledger.aldaftar.domain.evaluateSimpleExpression
import com.smartledger.aldaftar.domain.model.FinancialPolicy
import com.smartledger.aldaftar.presentation.formatters.WesternDigits
import com.smartledger.aldaftar.ui.components.MizanAnimatedDialog
import com.smartledger.aldaftar.ui.theme.CairoFontFamily
import com.smartledger.aldaftar.ui.theme.MizanDialogTokens
import com.smartledger.aldaftar.ui.theme.mizanColors
import java.math.BigDecimal
=======
import androidx.compose.ui.window.Dialog
import com.smartledger.aldaftar.R
import com.smartledger.aldaftar.domain.evaluateSimpleExpression
import com.smartledger.aldaftar.domain.model.FinancialPolicy

import java.math.BigDecimal
import com.smartledger.aldaftar.ui.theme.mizanColors
import com.smartledger.aldaftar.ui.theme.MizanDialogTokens
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4

@Composable
fun CalculatorDialog(
    onDismiss: () -> Unit,
    onValueConfirmed: (BigDecimal) -> Unit,
    activeThemeColor: Color? = null,
    activeSubColor: Color? = null
) {
    var rawExpression by remember { mutableStateOf("") }
<<<<<<< HEAD
    val brandPrimary = activeThemeColor ?: MaterialTheme.colorScheme.primary
    val mizanColors = MaterialTheme.mizanColors
    val haptic = LocalHapticFeedback.current
    val expressionScrollState = rememberScrollState()
=======
    
    val brandPrimary = activeThemeColor ?: MaterialTheme.colorScheme.primary
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4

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

<<<<<<< HEAD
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
=======
    fun handleDigit(digit: String) {
        if (rawExpression == "0") {
            rawExpression = digit
        } else {
            rawExpression += digit
        }
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
    }

    fun handleOperator(op: String) {
        if (rawExpression.isEmpty()) {
<<<<<<< HEAD
            if (op == "-") rawExpression = "-"
            return
        }
        val lastChar = rawExpression.last()
        rawExpression = if (lastChar in listOf('+', '-', '×', '÷')) {
            rawExpression.dropLast(1) + op
        } else {
            rawExpression + op
=======
            if (op == "-") {
                rawExpression = "-"
            }
            return
        }
        val lastChar = rawExpression.last()
        if (lastChar in listOf('+', '-', '×', '÷')) {
            rawExpression = rawExpression.dropLast(1) + op
        } else {
            rawExpression += op
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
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
<<<<<<< HEAD
            rawExpression = if (normalized.compareTo(BigDecimal.ZERO) == 0) {
                "0"
            } else if (normalized.scale() <= 0) {
=======
            rawExpression = if (normalized.scale() <= 0) {
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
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

<<<<<<< HEAD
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

    val containerBg = MaterialTheme.colorScheme.surface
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
                                                fontSize = 14.5.sp,
                                                color = accentColor,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = CairoFontFamily,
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
=======
    val mizanColors = MaterialTheme.mizanColors
    val isIncomeTheme = remember(activeThemeColor, mizanColors) {
        activeThemeColor == mizanColors.credit || activeThemeColor == com.smartledger.aldaftar.ui.theme.CreditGreen || activeThemeColor == com.smartledger.aldaftar.ui.theme.FinancialSelectionGreen
    }
    val isExpenseTheme = remember(activeThemeColor, mizanColors) {
        activeThemeColor == mizanColors.debt || activeThemeColor == com.smartledger.aldaftar.ui.theme.DebtRed
    }

    val surfaceVarColor = MaterialTheme.colorScheme.surfaceVariant
    val calcBgColor = remember(isIncomeTheme, isExpenseTheme, mizanColors, surfaceVarColor) {
        when {
            isIncomeTheme -> mizanColors.creditContainer
            isExpenseTheme -> mizanColors.debtContainer
            else -> surfaceVarColor
        }
    }

    val calcBorderColor = remember(isIncomeTheme, isExpenseTheme, mizanColors, brandPrimary) {
        when {
            isIncomeTheme -> mizanColors.credit
            isExpenseTheme -> mizanColors.debt
            else -> brandPrimary
        }
    }

    com.smartledger.aldaftar.ui.components.MizanAnimatedDialog(
        onDismissRequest = onDismiss
    ) { dismissDialog ->
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = calcBgColor
            ),
            border = BorderStroke(1.dp, calcBorderColor.copy(alpha = 0.8f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp), // دون ارتفاع. to remove automatic gray overlays
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth(0.92f)
                .padding(4.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = dismissDialog) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(id = R.string.calc_close_desc),
                            tint = brandPrimary
                        )
                    }

                    Text(
                        text = stringResource(id = R.string.calc_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = brandPrimary,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                val displayBgColor = MaterialTheme.colorScheme.surface
                
                val displayBorderColor = when {
                    isIncomeTheme -> mizanColors.credit.copy(alpha = 0.6f)
                    isExpenseTheme -> mizanColors.debt.copy(alpha = 0.6f)
                    else -> MaterialTheme.colorScheme.outlineVariant
                }

                val displayTextColor = MaterialTheme.colorScheme.onSurface

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = displayBgColor),
                    border = BorderStroke(1.5.dp, displayBorderColor)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.End
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = rawExpression.ifEmpty { stringResource(id = R.string.calc_default_zero) },
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (rawExpression.isEmpty()) MaterialTheme.mizanColors.contentTertiary else displayTextColor,
                                textAlign = TextAlign.Right,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (calculatedResult != null && calculatedResult.toPlainString() != rawExpression) {
                            val normalizedPreview = FinancialPolicy.normalize(calculatedResult).stripTrailingZeros()
                            val formattedPreview = if (normalizedPreview.scale() <= 0) {
                                normalizedPreview.toBigInteger().toString()
                            } else {
                                normalizedPreview.toPlainString()
                            }
                            Text(
                                text = "= $formattedPreview",
                                fontSize = 16.sp,
                                color = brandPrimary,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Right
                            )
                        }
                    }
                }

                if (rawExpression.isNotEmpty() && !isExpressionValid) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.calc_invalid_expression),
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CalcButton(text = "⌫", isBackspace = true, brandPrimary = brandPrimary, modifier = Modifier.weight(1f)) { handleBackspace() }
                            CalcButton(text = "9", isNumber = true, brandPrimary = brandPrimary, modifier = Modifier.weight(1f)) { handleDigit("9") }
                            CalcButton(text = "8", isNumber = true, brandPrimary = brandPrimary, modifier = Modifier.weight(1f)) { handleDigit("8") }
                            CalcButton(text = "7", isNumber = true, brandPrimary = brandPrimary, modifier = Modifier.weight(1f)) { handleDigit("7") }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CalcButton(text = "×", isOp = true, brandPrimary = brandPrimary, modifier = Modifier.weight(1f)) { handleOperator("×") }
                            CalcButton(text = "6", isNumber = true, brandPrimary = brandPrimary, modifier = Modifier.weight(1f)) { handleDigit("6") }
                            CalcButton(text = "5", isNumber = true, brandPrimary = brandPrimary, modifier = Modifier.weight(1f)) { handleDigit("5") }
                            CalcButton(text = "4", isNumber = true, brandPrimary = brandPrimary, modifier = Modifier.weight(1f)) { handleDigit("4") }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CalcButton(text = "-", isOp = true, brandPrimary = brandPrimary, modifier = Modifier.weight(1f)) { handleOperator("-") }
                            CalcButton(text = "3", isNumber = true, brandPrimary = brandPrimary, modifier = Modifier.weight(1f)) { handleDigit("3") }
                            CalcButton(text = "2", isNumber = true, brandPrimary = brandPrimary, modifier = Modifier.weight(1f)) { handleDigit("2") }
                            CalcButton(text = "1", isNumber = true, brandPrimary = brandPrimary, modifier = Modifier.weight(1f)) { handleDigit("1") }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CalcButton(text = "+", isOp = true, brandPrimary = brandPrimary, modifier = Modifier.weight(1f)) { handleOperator("+") }
                            CalcButton(text = "C", isOp = true, brandPrimary = brandPrimary, modifier = Modifier.weight(1f)) { handleClear() }
                            CalcButton(text = "0", isNumber = true, brandPrimary = brandPrimary, modifier = Modifier.weight(1f)) { handleDigit("0") }
                            CalcButton(text = ".", isNumber = true, brandPrimary = brandPrimary, modifier = Modifier.weight(1f)) { handleDigit(".") }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CalcButton(text = "=", isEquals = true, brandPrimary = brandPrimary, modifier = Modifier.weight(2f)) { evaluate() }
                            CalcButton(text = "÷", isOp = true, brandPrimary = brandPrimary, modifier = Modifier.weight(1f)) { handleOperator("÷") }
                            CalcButton(text = "OK", isAction = true, brandPrimary = brandPrimary, enabled = isExpressionValid, modifier = Modifier.weight(1f)) { confirmAndDismiss() }
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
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
<<<<<<< HEAD
    isClear: Boolean = false,
=======
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
    isBackspace: Boolean = false,
    isAction: Boolean = false,
    isEquals: Boolean = false,
    brandPrimary: Color = MaterialTheme.colorScheme.primary,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
<<<<<<< HEAD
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
        modifier = modifier.height(50.dp),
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
=======
    val isIncomeTheme = brandPrimary == MaterialTheme.mizanColors.credit || brandPrimary == MaterialTheme.mizanColors.selection
    val isExpenseTheme = brandPrimary == MaterialTheme.mizanColors.debt

    val backgroundColor = when {
        isEquals -> brandPrimary
        isBackspace || isOp || isAction -> {
            if (isIncomeTheme) MaterialTheme.mizanColors.creditContainer
            else if (isExpenseTheme) MaterialTheme.mizanColors.debtContainer
            else MaterialTheme.colorScheme.surfaceVariant
        }
        else -> { // Numbers
            if (isIncomeTheme) MaterialTheme.mizanColors.creditContainer
            else if (isExpenseTheme) MaterialTheme.mizanColors.debtContainer
            else MaterialTheme.colorScheme.surface
        }
    }

    val textColor = when {
        isEquals -> MaterialTheme.mizanColors.contentOnBrand
        isBackspace || isOp || isAction -> brandPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }

    val buttonBorderColor = when {
        isIncomeTheme -> MaterialTheme.mizanColors.creditBorder
        isExpenseTheme -> MaterialTheme.mizanColors.debtBorder
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    val haptic = LocalHapticFeedback.current
    val clickableModifier = if (enabled) {
        Modifier.clickable {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
    } else {
        Modifier
    }

    Card(
        modifier = modifier
            .heightIn(min = 52.dp)
            .wrapContentHeight()
            .then(clickableModifier),
        shape = MizanDialogTokens.buttonShape,
        colors = CardDefaults.cardColors(
            containerColor = if (enabled) backgroundColor else backgroundColor.copy(alpha = 0.5f)
        ),
        border = BorderStroke(1.dp, if (enabled) buttonBorderColor else buttonBorderColor.copy(alpha = 0.3f)),
        elevation = CardDefaults.cardElevation(defaultElevation = if (enabled) 1.dp else 0.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                fontSize = if (isAction) 16.sp else 22.sp,
                fontWeight = FontWeight.Bold,
                color = if (enabled) textColor else textColor.copy(alpha = 0.4f),
                textAlign = TextAlign.Center
            )
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
        }
    }
}
