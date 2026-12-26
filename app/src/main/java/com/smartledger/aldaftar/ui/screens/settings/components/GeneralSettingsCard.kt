package com.smartledger.aldaftar.ui.screens.settings.components

<<<<<<< HEAD
import androidx.compose.foundation.BorderStroke
=======
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
<<<<<<< HEAD
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartledger.aldaftar.R
import com.smartledger.aldaftar.domain.model.FinancialPolicy
import com.smartledger.aldaftar.ui.screens.habayeb.utils.CurrencyConfig
import com.smartledger.aldaftar.ui.theme.MizanTouchTarget
=======
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import com.smartledger.aldaftar.R
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4

@Composable
fun GeneralSettingsCard(
    currencySymbol: String,
    onCurrencySymbolChange: (String) -> Unit
) {
<<<<<<< HEAD
    val context = LocalContext.current
    val currencies = remember(context) { CurrencyConfig.getCurrencies(context) }
    val selectedCanonical = FinancialPolicy.canonicalCurrencySymbol(currencySymbol)
=======
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4

    ElevatedCard(
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
<<<<<<< HEAD
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.Start
=======
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.End
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
        ) {
            Text(
                text = stringResource(R.string.settings_currency_title),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 14.sp
            )
<<<<<<< HEAD
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                currencies.forEach { currency ->
                    val isSelected = FinancialPolicy.canonicalCurrencySymbol(currency.symbol) == selectedCanonical ||
                        currency.code.equals(currencySymbol.trim(), ignoreCase = true)
                    Surface(
                        onClick = { onCurrencySymbolChange(currency.symbol) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = MizanTouchTarget.minimum)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = currency.symbol,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1
                            )
                            Text(
                                text = currency.arabicName,
                                fontSize = 11.sp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
=======
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = currencySymbol,
                onValueChange = onCurrencySymbolChange,
                label = { Text(stringResource(R.string.settings_currency_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                }),
                textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Right)
            )
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
        }
    }
}
