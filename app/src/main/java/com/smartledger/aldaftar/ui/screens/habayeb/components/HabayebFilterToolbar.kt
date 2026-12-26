package com.smartledger.aldaftar.ui.screens.habayeb.components

import androidx.activity.compose.BackHandler
<<<<<<< HEAD
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
=======
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
<<<<<<< HEAD
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
=======
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import com.smartledger.aldaftar.ui.theme.isDark
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
<<<<<<< HEAD
=======
import androidx.compose.ui.graphics.luminance
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.smartledger.aldaftar.R
import com.smartledger.aldaftar.data.local.entities.CustomCategory
<<<<<<< HEAD
import com.smartledger.aldaftar.presentation.formatters.WesternDigits
import com.smartledger.aldaftar.ui.viewmodel.FinanceConstants
import kotlin.math.abs

private data class CategoryRenameTarget(
    val displayName: String,
    val isSystem: Boolean,
    val customCat: CustomCategory?
)

=======
import com.smartledger.aldaftar.ui.viewmodel.FinanceConstants
import kotlin.math.abs

>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HabayebFilterToolbar(
    selectedCategory: String?,
    customCategories: List<CustomCategory>,
    orderedCategories: List<String>,
    categoryCounts: Map<String, Int>,
    activeCustomersCount: Int,
    financialSortMode: Int,
    onFinancialSortModeChanged: (Int) -> Unit,
    historicalSortMode: Int,
    onHistoricalSortModeChanged: (Int) -> Unit,
    activeThemeColor: Color,
    activeSubColor: Color,
    haptic: HapticFeedback,
    onScrollToTop: () -> Unit,
    onCategorySelected: (String?) -> Unit,
    onAddCategoryClick: () -> Unit,
    onRenameCategory: (CustomCategory, String) -> Unit,
    onDeleteCategory: (CustomCategory, Boolean) -> Unit,
    onMoveCategoryLeft: (String) -> Unit,
    onMoveCategoryRight: (String) -> Unit,
    onReorderCategories: (List<String>) -> Unit,
    closedCategoryName: String,
    onRenameClosedCategory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var isSortMenuExpanded by remember { mutableStateOf(false) }
    var activeCategoryOptions by remember { mutableStateOf<String?>(null) }
    var categoryToDelete by remember { mutableStateOf<CustomCategory?>(null) }
<<<<<<< HEAD
    var renameTarget by remember { mutableStateOf<CategoryRenameTarget?>(null) }
=======
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4

    BackHandler(enabled = activeCategoryOptions != null) {
        activeCategoryOptions = null
    }

    var draggedCategoryKey by remember { mutableStateOf<String?>(null) }
    var dragOffsetX by remember { mutableStateOf(0f) }
<<<<<<< HEAD
    var totalDragMovedPx by remember { mutableStateOf(0f) }
    var pendingCustomOrder by remember { mutableStateOf<List<String>?>(null) }
    var lastOptionsKey by remember { mutableStateOf<String?>(null) }
    val itemPositions = remember { mutableStateMapOf<String, Float>() }
    val itemWidths = remember { mutableStateMapOf<String, Float>() }

    val baseCustomOrder = remember(orderedCategories, customCategories) {
        val customNames = customCategories.map { it.name }.toSet()
        val list = mutableListOf<String>()
        orderedCategories.forEach { if (it in customNames && it !in list) list.add(it) }
        customCategories.forEach { if (it.name !in list) list.add(it.name) }
        list
    }

    val activeCustomOrder = pendingCustomOrder ?: baseCustomOrder
    val fullCategoryList = remember(activeCustomOrder) {
        activeCustomOrder + FinanceConstants.CATEGORY_CLOSED
    }

    // Clear stale options panel if category was deleted or renamed outside
    LaunchedEffect(activeCustomOrder, selectedCategory) {
        val openKey = activeCategoryOptions
        if (openKey != null && openKey != FinanceConstants.CATEGORY_CLOSED && openKey !in baseCustomOrder) {
            activeCategoryOptions = null
        }
    }

    LaunchedEffect(activeCategoryOptions) {
        if (activeCategoryOptions != null) {
            lastOptionsKey = activeCategoryOptions
        }
    }

    val existingAllNames = remember(customCategories, closedCategoryName) {
        customCategories.map { it.name } + closedCategoryName
    }

=======
    val itemPositions = remember { mutableStateMapOf<String, Float>() }
    val itemWidths = remember { mutableStateMapOf<String, Float>() }

    val isDark = MaterialTheme.isDark
    val surfaceContainer = if (isDark) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
    val neutralWhite = MaterialTheme.colorScheme.surface
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val backgroundLight = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

    Column(
        modifier = modifier
            .fillMaxWidth()
<<<<<<< HEAD
            .padding(start = 6.dp, top = 0.dp, end = 6.dp, bottom = 0.dp)
=======
            .padding(start = 8.dp, top = 2.dp, end = 8.dp, bottom = 0.dp)
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
<<<<<<< HEAD
                .height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val isAllSelected = selectedCategory == null
            CustomCategoryChip(
                selected = isAllSelected,
                label = WesternDigits.normalize(stringResource(id = R.string.habayeb_filter_all) + " " + activeCustomersCount),
=======
                .height(32.dp)
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val isAllSelected = selectedCategory == null
            val allCount = activeCustomersCount
            CustomCategoryChip(
                selected = isAllSelected,
                label = stringResource(id = R.string.habayeb_filter_all) + " " + allCount,
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
                activeThemeColor = activeThemeColor,
                onClick = {
                    onCategorySelected(null)
                    activeCategoryOptions = null
                    onScrollToTop()
                },
                onLongClick = {}
            )

            val scrollState = rememberScrollState()
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(scrollState),
                verticalAlignment = Alignment.CenterVertically,
<<<<<<< HEAD
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
=======
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val fullCategoryList = remember(orderedCategories, customCategories) {
                    val customNames = customCategories.map { it.name }
                    val list = mutableListOf<String>()
                    list.addAll(orderedCategories.filter { it in customNames })
                    customNames.forEach { if (it !in list) list.add(it) }
                    list.add(FinanceConstants.CATEGORY_CLOSED)
                    list
                }

>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
                fullCategoryList.forEach { categoryKey ->
                    key(categoryKey) {
                        val isClosed = categoryKey == FinanceConstants.CATEGORY_CLOSED
                        val displayName = if (isClosed) closedCategoryName else categoryKey
                        val isSelected = selectedCategory == categoryKey
                        val isBeingDragged = draggedCategoryKey == categoryKey
                        val count = categoryCounts[categoryKey] ?: 0
<<<<<<< HEAD
                        val customCat = if (!isClosed) customCategories.find { it.name == categoryKey } else null
=======

                        val isCustomCat = !isClosed
                        val customCat = if (isCustomCat) customCategories.find { it.name == categoryKey } else null
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4

                        Box(
                            modifier = Modifier
                                .onGloballyPositioned { coordinates ->
                                    itemPositions[categoryKey] = coordinates.positionInParent().x
                                    itemWidths[categoryKey] = coordinates.size.width.toFloat()
                                }
                                .zIndex(if (isBeingDragged) 10f else 1f)
                                .graphicsLayer {
                                    if (isBeingDragged) {
                                        translationX = dragOffsetX
<<<<<<< HEAD
                                        scaleX = 1.06f
                                        scaleY = 1.06f
                                        shadowElevation = 6f
                                    }
                                }
                                .then(
                                    if (!isClosed && customCat != null) {
                                        Modifier.pointerInput(categoryKey, baseCustomOrder) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    activeCategoryOptions = null
                                                    draggedCategoryKey = categoryKey
                                                    dragOffsetX = 0f
                                                    totalDragMovedPx = 0f
                                                    pendingCustomOrder = baseCustomOrder
=======
                                        scaleX = 1.08f
                                        scaleY = 1.08f
                                        shadowElevation = 8f
                                    }
                                }
                                .then(
                                    if (isCustomCat && customCat != null) {
                                        Modifier.pointerInput(categoryKey, fullCategoryList) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    draggedCategoryKey = categoryKey
                                                    dragOffsetX = 0f
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragOffsetX += dragAmount.x
<<<<<<< HEAD
                                                    totalDragMovedPx += abs(dragAmount.x)

                                                    val workingOrder = pendingCustomOrder ?: baseCustomOrder
                                                    val currentIdx = workingOrder.indexOf(categoryKey)
                                                    if (currentIdx < 0) return@detectDragGesturesAfterLongPress

                                                    val selfPos = itemPositions[categoryKey] ?: return@detectDragGesturesAfterLongPress
                                                    val selfWidth = itemWidths[categoryKey] ?: return@detectDragGesturesAfterLongPress
                                                    val selfCenter = selfPos + selfWidth / 2f + dragOffsetX

                                                    val swapTargetIdx = workingOrder.indices.firstOrNull { idx ->
                                                        if (idx == currentIdx) return@firstOrNull false
                                                        val key = workingOrder[idx]
                                                        val targetPos = itemPositions[key] ?: return@firstOrNull false
                                                        val targetWidth = itemWidths[key] ?: return@firstOrNull false
                                                        val targetCenter = targetPos + targetWidth / 2f
                                                        // Require clear center-crossover hysteresis so chips never oscillate
                                                        abs(selfCenter - targetCenter) < targetWidth * 0.35f
                                                    }

                                                    if (swapTargetIdx != null) {
                                                        val targetKey = workingOrder[swapTargetIdx]
                                                        val targetPos = itemPositions[targetKey] ?: selfPos
                                                        val deltaX = targetPos - selfPos
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        val mutable = workingOrder.toMutableList()
                                                        mutable.removeAt(currentIdx)
                                                        mutable.add(swapTargetIdx, categoryKey)
                                                        pendingCustomOrder = mutable
                                                        dragOffsetX -= deltaX
                                                    }
                                                },
                                                onDragEnd = {
                                                    val finalOrder = pendingCustomOrder
                                                    val movedEnough = totalDragMovedPx >= 18f
                                                    draggedCategoryKey = null
                                                    dragOffsetX = 0f
                                                    totalDragMovedPx = 0f
                                                    pendingCustomOrder = null
                                                    if (!movedEnough) {
                                                        activeCategoryOptions = categoryKey
                                                    } else if (finalOrder != null && finalOrder != baseCustomOrder) {
                                                        onReorderCategories(finalOrder)
                                                    }
=======

                                                    val currentPos = (itemPositions[categoryKey] ?: 0f) + dragOffsetX
                                                    val currentIdx = fullCategoryList.indexOf(categoryKey)

                                                    fullCategoryList.forEachIndexed { targetIdx, targetKey ->
                                                        if (targetKey != categoryKey && targetKey != FinanceConstants.CATEGORY_CLOSED) {
                                                            val targetPos = itemPositions[targetKey] ?: 0f
                                                            val targetWidth = itemWidths[targetKey] ?: 0f
                                                            val targetCenter = targetPos + targetWidth / 2

                                                            if (abs(currentPos - targetCenter) < targetWidth / 2) {
                                                                if (currentIdx != targetIdx && targetIdx >= 0 && targetIdx < fullCategoryList.size - 1) {
                                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                    val mutable = fullCategoryList.toMutableList()
                                                                    mutable.removeAt(currentIdx)
                                                                    mutable.add(targetIdx, categoryKey)
                                                                    val customOnly = mutable.filter { it != FinanceConstants.CATEGORY_CLOSED }
                                                                    onReorderCategories(customOnly)
                                                                }
                                                            }
                                                        }
                                                    }
                                                },
                                                onDragEnd = {
                                                    draggedCategoryKey = null
                                                    dragOffsetX = 0f
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
                                                },
                                                onDragCancel = {
                                                    draggedCategoryKey = null
                                                    dragOffsetX = 0f
<<<<<<< HEAD
                                                    totalDragMovedPx = 0f
                                                    pendingCustomOrder = null
=======
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
                                                }
                                            )
                                        }
                                    } else Modifier
                                )
                        ) {
<<<<<<< HEAD
                            CustomCategoryChip(
                                selected = isSelected,
                                label = WesternDigits.normalize("$displayName $count"),
                                activeThemeColor = activeThemeColor,
                                onClick = {
                                    if (isSelected) {
                                        activeCategoryOptions = if (activeCategoryOptions == categoryKey) null else categoryKey
                                    } else {
                                        onCategorySelected(categoryKey)
                                        activeCategoryOptions = null
                                        onScrollToTop()
                                    }
                                },
                                onLongClick = if (isClosed || customCat == null) {
                                    {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        activeCategoryOptions = categoryKey
                                    }
                                } else null
                            )
=======
                            if (isCustomCat) {
                                CustomCategoryChip(
                                    selected = isSelected,
                                    label = "$displayName $count",
                                    activeThemeColor = activeThemeColor,
                                    onClick = {
                                        if (isSelected) {
                                            activeCategoryOptions = if (activeCategoryOptions == categoryKey) null else categoryKey
                                        } else {
                                            onCategorySelected(categoryKey)
                                            activeCategoryOptions = null
                                            onScrollToTop()
                                        }
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        activeCategoryOptions = categoryKey
                                    }
                                )
                            } else {
                                CustomCategoryChip(
                                    selected = isSelected,
                                    label = "$displayName $count",
                                    activeThemeColor = activeThemeColor,
                                    onClick = {
                                        if (isSelected) {
                                            activeCategoryOptions = if (activeCategoryOptions == categoryKey) null else categoryKey
                                        } else {
                                            onCategorySelected(categoryKey)
                                            activeCategoryOptions = null
                                            onScrollToTop()
                                        }
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        activeCategoryOptions = categoryKey
                                    }
                                )
                            }
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
<<<<<<< HEAD
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                IconButton(
                    onClick = onAddCategoryClick,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(activeThemeColor.copy(alpha = 0.14f)),
=======
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable {
                            onAddCategoryClick()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(activeThemeColor.copy(alpha = 0.12f)),
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(id = R.string.habayeb_category_add_desc),
                            tint = activeThemeColor,
<<<<<<< HEAD
                            modifier = Modifier.size(17.dp)
=======
                            modifier = Modifier.size(16.dp)
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
                        )
                    }
                }

                Box {
                    val isSortActive = financialSortMode != 0 || historicalSortMode != 1
                    val sortBtnBg = if (isSortActive) activeThemeColor else MaterialTheme.colorScheme.surfaceVariant
                    val sortIconTint = if (isSortActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant

<<<<<<< HEAD
                    IconButton(
                        onClick = { isSortMenuExpanded = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
=======
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                isSortMenuExpanded = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
                                .clip(RoundedCornerShape(8.dp))
                                .background(sortBtnBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapVert,
                                contentDescription = stringResource(id = R.string.filter_sort_default),
                                tint = sortIconTint,
<<<<<<< HEAD
                                modifier = Modifier.size(17.dp)
=======
                                modifier = Modifier.size(16.dp)
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
                            )
                        }
                    }

                    HabayebSortDropdownMenu(
                        expanded = isSortMenuExpanded,
                        onDismissRequest = { isSortMenuExpanded = false },
                        financialSortMode = financialSortMode,
                        historicalSortMode = historicalSortMode,
                        onFinancialSortModeChanged = onFinancialSortModeChanged,
                        onHistoricalSortModeChanged = onHistoricalSortModeChanged,
                        onScrollToTop = onScrollToTop,
                        neutralWhite = neutralWhite,
                        textPrimary = textPrimary,
                        backgroundLight = backgroundLight
                    )
                }
            }
        }

<<<<<<< HEAD
        AnimatedVisibility(
            visible = activeCategoryOptions != null,
            enter = expandVertically(
                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(durationMillis = 140)),
            exit = shrinkVertically(
                animationSpec = tween(durationMillis = 130, easing = FastOutLinearInEasing)
            ) + fadeOut(animationSpec = tween(durationMillis = 110))
        ) {
            val categoryKey = activeCategoryOptions ?: lastOptionsKey
            if (categoryKey != null) {
                val customIdx = baseCustomOrder.indexOf(categoryKey)
                val isClosed = categoryKey == FinanceConstants.CATEGORY_CLOSED
                val canMoveRight = !isClosed && customIdx > 0
                val canMoveLeft = !isClosed && customIdx in 0 until baseCustomOrder.lastIndex
                val count = categoryCounts[categoryKey] ?: 0
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    CategoryOptionsPanel(
                        categoryKey = categoryKey,
                        closedCategoryName = closedCategoryName,
                        customCategories = customCategories,
                        activeThemeColor = activeThemeColor,
                        accountCount = count,
                        canMoveRight = canMoveRight,
                        canMoveLeft = canMoveLeft,
                        onDismiss = { activeCategoryOptions = null },
                        onRequestRename = { _, displayName, isSystem, customCat ->
                            renameTarget = CategoryRenameTarget(
                                displayName = displayName,
                                isSystem = isSystem,
                                customCat = customCat
                            )
                        },
                        onDelete = { cat -> categoryToDelete = cat },
                        onMoveLeft = onMoveCategoryLeft,
                        onMoveRight = onMoveCategoryRight
                    )
                }
            }
        }
    }

    renameTarget?.let { target ->
        MicroRenameCategoryDialog(
            initialName = target.displayName,
            activeThemeColor = activeThemeColor,
            existingCategoryNames = existingAllNames,
            onDismiss = { renameTarget = null },
            onSave = { newName ->
                val trimmed = newName.trim()
                if (trimmed.isNotBlank()) {
                    if (target.isSystem) {
                        onRenameClosedCategory(trimmed)
                    } else if (target.customCat != null) {
                        onRenameCategory(target.customCat, trimmed)
                    }
                }
                activeCategoryOptions = null
            }
        )
    }

=======
        activeCategoryOptions?.let { categoryKey ->
            Spacer(modifier = Modifier.height(2.dp))
            CategoryOptionsPanel(
                categoryKey = categoryKey,
                closedCategoryName = closedCategoryName,
                customCategories = customCategories,
                activeThemeColor = activeThemeColor,
                onDismiss = { activeCategoryOptions = null },
                onRename = onRenameCategory,
                onRenameClosed = onRenameClosedCategory,
                onDelete = { cat -> categoryToDelete = cat },
                onMoveLeft = onMoveCategoryLeft,
                onMoveRight = onMoveCategoryRight
            )
        }
    }

>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
    categoryToDelete?.let { cat ->
        CategoryDeleteConfirmationDialog(
            categoryName = cat.name,
            activeThemeColor = activeThemeColor,
            onDismiss = { categoryToDelete = null },
            onConfirmDelete = { deleteLinkedAccounts ->
                onDeleteCategory(cat, deleteLinkedAccounts)
                categoryToDelete = null
                activeCategoryOptions = null
            }
        )
    }
}
