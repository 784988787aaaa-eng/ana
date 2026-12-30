package com.smartledger.aldaftar.ui.screens.habayeb.components

import com.smartledger.aldaftar.ui.theme.MizanDialogTokens
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartledger.aldaftar.R
import com.smartledger.aldaftar.platform.contacts.StringUtils
import com.smartledger.aldaftar.domain.model.FinancialPolicy
import com.smartledger.aldaftar.domain.model.TransactionType
import com.smartledger.aldaftar.ui.helper.HabayebMathHelper
import com.smartledger.aldaftar.ui.helper.rememberContactPicker
import com.smartledger.aldaftar.ui.screens.CalculatorDialog
import com.smartledger.aldaftar.ui.screens.habayeb.utils.ExchangeRateHelper
import com.smartledger.aldaftar.ui.theme.CairoFontFamily
import com.smartledger.aldaftar.ui.theme.mizanColors
import com.smartledger.aldaftar.ui.viewmodel.HabayebFinanceViewModel
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import com.smartledger.aldaftar.presentation.formatters.WesternDigits
import com.smartledger.aldaftar.ui.components.MizanAnimatedDialog
import com.smartledger.aldaftar.ui.components.MizanDialogCard
import com.smartledger.aldaftar.ui.components.MizanDialogHeader
import com.smartledger.aldaftar.ui.theme.isDark
import com.smartledger.aldaftar.ui.screens.habayeb.utils.CurrencyConfig
import java.math.BigDecimal
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun AddCustomerPopup(
    viewModel: HabayebFinanceViewModel,
    onDismiss: () -> Unit,
    onCustomerAdded: (String) -> Unit = {},
    activeThemeColor: Color,
    activeSubColor: Color,
    initialCategoryId: Int? = null,
    customCategories: List<com.smartledger.aldaftar.data.local.entities.CustomCategory> = emptyList()
) {
    val mizanColors = MaterialTheme.mizanColors
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var nameStr by rememberSaveable { mutableStateOf("") }
    var phoneStr by rememberSaveable { mutableStateOf("") }
    var notesStr by rememberSaveable { mutableStateOf("") }
    var initialAmountStr by rememberSaveable { mutableStateOf("") }
    var initialType by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedCategoryId by rememberSaveable(initialCategoryId) { mutableStateOf(initialCategoryId) }

    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val debtRed = mizanColors.debt
    val creditGreen = mizanColors.credit
    val defaultPrimary = MaterialTheme.colorScheme.primary

    val dynamicThemeColor = remember(initialType, debtRed, creditGreen, defaultPrimary) {
        when (initialType) {
            TransactionType.OWED_BY_THEM.value -> debtRed     // عند اختيار "عليه": يتلون بالأحمر المالي الجذاب
            TransactionType.OWED_TO_THEM.value -> creditGreen // عند اختيار "له": يتلون بالأخضر المالي الجذاب
            else -> defaultPrimary // أرجواني افتراضي قبل تحديد النوع
        }
    }
    val currencySymbol = settings.currencySymbol
    var selectedTransactionCurrency by rememberSaveable { mutableStateOf(currencySymbol) }
    var applyExchangeRate by rememberSaveable { mutableStateOf(false) }
    var showRateSetupOverlay by rememberSaveable { mutableStateOf(false) }
    var tempRateStr by rememberSaveable { mutableStateOf("") }
    var manualEditedRateStr by rememberSaveable(selectedTransactionCurrency) { mutableStateOf<String?>(null) }

    val manualOverrideRate = manualEditedRateStr?.toBigDecimalOrNull()?.takeIf { it > BigDecimal.ZERO }
    val settingsRate = remember(settings.exchangeRatesJson, currencySymbol, selectedTransactionCurrency, manualOverrideRate) {
        manualOverrideRate ?: ExchangeRateHelper.getRate(settings.exchangeRatesJson, selectedTransactionCurrency, currencySymbol)
    }

    var showCalculator by rememberSaveable { mutableStateOf(false) }
    var isSavingCustomer by rememberSaveable { mutableStateOf(false) }

    val existingCustomers by viewModel.habayebCustomersState.collectAsStateWithLifecycle()
    val normalizedExistingNames = remember(existingCustomers) {
        val set = HashSet<String>(existingCustomers.size)
        for (i in existingCustomers.indices) {
            val norm = StringUtils.normalizeArabic(existingCustomers[i].name.trim()).lowercase(Locale.ROOT)
            if (norm.isNotEmpty()) {
                set.add(norm)
            }
        }
        set
    }
    val normalizedInputName = remember(nameStr) {
        StringUtils.normalizeArabic(nameStr.trim()).lowercase(Locale.ROOT)
    }
    val isDuplicateName = remember(normalizedInputName, normalizedExistingNames, isSavingCustomer) {
        !isSavingCustomer && normalizedInputName.isNotEmpty() && normalizedExistingNames.contains(normalizedInputName)
    }

    var selectedCalendar by remember { mutableStateOf(Calendar.getInstance()) }
    var showCustomDatePicker by remember { mutableStateOf(false) }

    if (showCustomDatePicker) {
        CustomDateTimePickerDialog(
            initialMillis = selectedCalendar.timeInMillis,
            onDismiss = { showCustomDatePicker = false },
            onDateTimeSelected = { millis ->
                selectedCalendar = (selectedCalendar.clone() as Calendar).apply { timeInMillis = millis }
                showCustomDatePicker = false
            }
        )
    }

    val haptic = LocalHapticFeedback.current
    val focusRequester = remember { FocusRequester() }
    val phoneFocusRequester = remember { FocusRequester() }
    val initialAmountFocusRequester = remember { FocusRequester() }
    val notesFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val softwareKeyboardController = LocalSoftwareKeyboardController.current

    val onSanitizedInitialAmountChange: (String) -> Unit = { raw ->
        HabayebMathHelper.sanitizeAmountInput(raw)?.let { cleaned ->
            initialAmountStr = cleaned
        }
    }

    val launchContactPicker = rememberContactPicker { name, phone ->
        if (name.isNotBlank()) nameStr = name
        if (phone.isNotBlank()) phoneStr = phone
    }

    val isDark = MaterialTheme.isDark
    val dialogContainerColor = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface
    val dialogBorderColor = if (isDark) {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.60f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.95f)
    }

    MizanAnimatedDialog(
        onDismissRequest = onDismiss,
        dismissOnClickOutside = false
    ) { dismissDialog ->
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Card(
                shape = MizanDialogTokens.shape,
                colors = CardDefaults.cardColors(containerColor = dialogContainerColor),
                border = BorderStroke(1.dp, dialogBorderColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                modifier = Modifier
                    .widthIn(max = MizanDialogTokens.compactMaxWidth)
                    .fillMaxWidth()
                    .imePadding()
                    .padding(2.dp)
            ) {
                Crossfade(
                    targetState = showRateSetupOverlay,
                    label = "CustomerFormTransition",
                    animationSpec = androidx.compose.animation.core.tween(
                        durationMillis = com.smartledger.aldaftar.ui.theme.MizanAnimationTokens.DURATION_CROSSFADE,
                        easing = com.smartledger.aldaftar.ui.theme.MizanAnimationTokens.easeInOut
                    )
                ) { isSetup ->
                    if (isSetup) {
                        BackHandler {
                            showRateSetupOverlay = false
                            applyExchangeRate = false
                        }
                        ExchangeRateSetupContent(
                            selectedCurrency = selectedTransactionCurrency,
                            rateTargetCurrency = currencySymbol,
                            initialRateStr = tempRateStr,
                            activeThemeColor = dynamicThemeColor,
                            onDismiss = {
                                showRateSetupOverlay = false
                                applyExchangeRate = false
                            },
                            onConfirm = { newRate ->
                                manualEditedRateStr = FinancialPolicy.normalizeRate(newRate).toPlainString()
                                val newSettings = settings.copy(
                                    exchangeRatesJson = ExchangeRateHelper.setRate(settings.exchangeRatesJson, selectedTransactionCurrency, currencySymbol, newRate)
                                )
                                viewModel.saveSettings(newSettings)
                                applyExchangeRate = true
                                showRateSetupOverlay = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .navigationBarsPadding()
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(onClick = dismissDialog, modifier = Modifier.size(48.dp)) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(id = R.string.desc_close),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                val headerTitleColor = if (isDark && dynamicThemeColor == defaultPrimary) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    dynamicThemeColor
                                }
                                Text(
                                    text = stringResource(id = R.string.dialog_title_add_account),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    fontFamily = CairoFontFamily,
                                    color = headerTitleColor,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.size(48.dp))
                            }

                            val performSave: () -> Unit = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                val formData = AddCustomerFormData(
                                    nameStr = nameStr,
                                    phoneStr = phoneStr,
                                    notesStr = notesStr,
                                    initialAmountStr = initialAmountStr,
                                    initialType = initialType,
                                    selectedTransactionCurrency = selectedTransactionCurrency,
                                    currencySymbol = currencySymbol,
                                    applyExchangeRate = applyExchangeRate,
                                    selectedCalendar = selectedCalendar,
                                    settingsRate = settingsRate,
                                    isDuplicateName = isDuplicateName,
                                    categoryId = selectedCategoryId
                                )
                                coroutineScope.launch {
                                    AddCustomerSaveHelper.handleSave(
                                        context = context,
                                        viewModel = viewModel,
                                        formData = formData,
                                        onIsSavingChange = { isSavingCustomer = it },
                                        onShowRateSetup = { rate ->
                                            tempRateStr = rate
                                            showRateSetupOverlay = true
                                        },
                                        onSuccess = onCustomerAdded,
                                        onDismiss = dismissDialog
                                    )
                                }
                            }

                            AddCustomerFormFields(
                                nameStr = nameStr,
                                onNameChange = { nameStr = it },
                                phoneStr = phoneStr,
                                onPhoneChange = { phoneStr = it },
                                notesStr = notesStr,
                                onNotesChange = { notesStr = it },
                                initialAmountStr = initialAmountStr,
                                onInitialAmountChange = onSanitizedInitialAmountChange,
                                isDuplicateName = isDuplicateName,
                                selectedTransactionCurrency = selectedTransactionCurrency,
                                activeThemeColor = dynamicThemeColor,
                                onCalculatorClick = {
                                    focusManager.clearFocus()
                                    softwareKeyboardController?.hide()
                                    showCalculator = true
                                },
                                onCalendarClick = {
                                    focusManager.clearFocus()
                                    softwareKeyboardController?.hide()
                                    showCustomDatePicker = true
                                },
                                onContactPickerClick = { launchContactPicker() },
                                onDone = {
                                    focusManager.clearFocus()
                                    softwareKeyboardController?.hide()
                                },
                                focusRequester = focusRequester,
                                initialAmountFocusRequester = initialAmountFocusRequester,
                                notesFocusRequester = notesFocusRequester,
                                phoneFocusRequester = phoneFocusRequester
                            )

                            if (customCategories.isNotEmpty()) {
                                AddCustomerCategoryRow(
                                    categories = customCategories,
                                    selectedCategoryId = selectedCategoryId,
                                    activeThemeColor = dynamicThemeColor,
                                    onBeforeOpenPicker = {
                                        focusManager.clearFocus()
                                        softwareKeyboardController?.hide()
                                    },
                                    onSelectCategory = { selectedCategoryId = it }
                                )
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            AddCustomerTypeAndCurrencySelector(
                                currencySymbol = currencySymbol,
                                selectedTransactionCurrency = selectedTransactionCurrency,
                                onCurrencySelected = {
                                    selectedTransactionCurrency = it
                                    applyExchangeRate = false
                                    manualEditedRateStr = null
                                },
                                applyExchangeRate = applyExchangeRate,
                                onApplyExchangeRateChange = { applyExchangeRate = it },
                                initialType = initialType,
                                onTypeSelected = { initialType = it },
                                isSavingCustomer = isSavingCustomer,
                                onSaveClick = performSave,
                                activeThemeColor = dynamicThemeColor,
                                exchangeRatesJson = settings.exchangeRatesJson,
                                onRequestRateSetup = { rate ->
                                    tempRateStr = rate
                                    showRateSetupOverlay = true
                                },
                                manualOverrideRate = manualOverrideRate
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCalculator) {
        CalculatorDialog(
            onDismiss = { showCalculator = false },
            onValueConfirmed = { value ->
                val normalized = FinancialPolicy.normalize(value).stripTrailingZeros()
                initialAmountStr = if (normalized.compareTo(BigDecimal.ZERO) == 0) {
                    "0"
                } else if (normalized.scale() <= 0) {
                    normalized.toBigInteger().toString()
                } else {
                    normalized.toPlainString()
                }
                showCalculator = false
            },
            activeThemeColor = dynamicThemeColor,
            activeSubColor = activeSubColor
        )
    }
}

@Composable
private fun AddCustomerCategoryRow(
    categories: List<com.smartledger.aldaftar.data.local.entities.CustomCategory>,
    selectedCategoryId: Int?,
    activeThemeColor: Color,
    onBeforeOpenPicker: () -> Unit,
    onSelectCategory: (Int?) -> Unit
) {
    var showPicker by rememberSaveable { mutableStateOf(false) }
    val isDark = MaterialTheme.isDark
    val selectedCategory = remember(categories, selectedCategoryId) {
        selectedCategoryId?.let { id -> categories.find { it.id == id } }
    }
    val hasSelection = selectedCategory != null
    val defaultPrimary = MaterialTheme.colorScheme.primary
    val accentContent = if (isDark && activeThemeColor == defaultPrimary) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        activeThemeColor
    }
    val displayLabel = selectedCategory?.name ?: stringResource(id = R.string.habayeb_category_none)
    val selectorBg = if (hasSelection) {
        activeThemeColor.copy(alpha = if (isDark) 0.22f else 0.10f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.55f else 0.65f)
    }
    val selectorBorder = if (hasSelection) {
        if (isDark && activeThemeColor == defaultPrimary) {
            MaterialTheme.colorScheme.outline
        } else {
            activeThemeColor.copy(alpha = 0.45f)
        }
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(id = R.string.habayeb_category_assign_label),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = CairoFontFamily,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .clip(MizanDialogTokens.inputShape)
                .clickable {
                    onBeforeOpenPicker()
                    showPicker = true
                },
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp),
                shape = MizanDialogTokens.inputShape,
                color = selectorBg,
                border = BorderStroke(1.dp, selectorBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (hasSelection) Icons.Default.Folder else Icons.Outlined.FolderOff,
                        contentDescription = null,
                        tint = if (hasSelection) accentContent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = displayLabel,
                        fontSize = 13.sp,
                        fontWeight = if (hasSelection) FontWeight.Bold else FontWeight.Medium,
                        fontFamily = CairoFontFamily,
                        color = if (hasSelection) accentContent else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = if (hasSelection) accentContent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    if (showPicker) {
        MizanAnimatedDialog(
            onDismissRequest = { showPicker = false }
        ) { dismissPicker ->
            MizanDialogCard(
                maxWidth = MizanDialogTokens.compactMaxWidth,
                maxHeight = 400.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
            ) {
                MizanDialogHeader(
                    title = stringResource(id = R.string.habayeb_category_assign_label).trimEnd(':'),
                    subtitle = WesternDigits.normalize("${categories.size}"),
                    icon = Icons.Default.Folder,
                    iconTint = activeThemeColor,
                    onCloseClick = dismissPicker
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.7f)
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    item(key = "cat_none") {
                        CategoryPickerRowItem(
                            label = stringResource(id = R.string.habayeb_category_none),
                            isNone = true,
                            selected = selectedCategoryId == null,
                            activeThemeColor = activeThemeColor,
                            onClick = {
                                onSelectCategory(null)
                                dismissPicker()
                            }
                        )
                    }
                    items(categories, key = { it.id }) { cat ->
                        CategoryPickerRowItem(
                            label = cat.name,
                            isNone = false,
                            selected = selectedCategoryId == cat.id,
                            activeThemeColor = activeThemeColor,
                            onClick = {
                                onSelectCategory(cat.id)
                                dismissPicker()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryPickerRowItem(
    label: String,
    isNone: Boolean,
    selected: Boolean,
    activeThemeColor: Color,
    onClick: () -> Unit
) {
    val isDark = MaterialTheme.isDark
    val defaultPrimary = MaterialTheme.colorScheme.primary
    val accentContent = if (isDark && activeThemeColor == defaultPrimary) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        activeThemeColor
    }
    val rowBg = when {
        selected -> activeThemeColor.copy(alpha = if (isDark) 0.28f else 0.12f)
        else -> Color.Transparent
    }
    val rowBorder = if (selected) {
        BorderStroke(
            1.dp,
            if (isDark && activeThemeColor == defaultPrimary) {
                MaterialTheme.colorScheme.outline
            } else {
                activeThemeColor.copy(alpha = 0.40f)
            }
        )
    } else {
        null
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(MizanDialogTokens.inputShape)
            .clickable(onClick = onClick),
        shape = MizanDialogTokens.inputShape,
        color = rowBg,
        border = rowBorder
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isNone) Icons.Outlined.FolderOff else Icons.Default.Folder,
                contentDescription = null,
                tint = if (selected) accentContent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontFamily = CairoFontFamily,
                color = if (selected) accentContent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = accentContent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
