package com.smartledger.aldaftar.ui.screens.habayeb

import com.smartledger.aldaftar.data.local.entities.HabayebCustomer
import com.smartledger.aldaftar.data.local.entities.HabayebTransaction
import com.smartledger.aldaftar.domain.model.TransactionType
import com.smartledger.aldaftar.ui.state.CustomerUiState

sealed interface HabayebDialogState {
    object None : HabayebDialogState
<<<<<<< HEAD
    data class AddCustomer(
        val initialCategoryId: Int? = null,
        val initialCategoryName: String? = null
    ) : HabayebDialogState
=======
    object AddCustomer : HabayebDialogState
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
    data class AddTransaction(
        val customer: HabayebCustomer,
        val defaultType: String = TransactionType.OWED_BY_THEM.value,
        val editingTx: HabayebTransaction? = null
    ) : HabayebDialogState
    data class EditCustomer(val customer: HabayebCustomer) : HabayebDialogState
    object DeleteConfirm : HabayebDialogState
    object AddCategory : HabayebDialogState
    object BulkAssignCategory : HabayebDialogState
    data class ContextMenu(val customer: CustomerUiState) : HabayebDialogState
}
