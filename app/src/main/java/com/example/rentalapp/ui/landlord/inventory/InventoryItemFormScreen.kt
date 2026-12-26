package com.example.rentalapp.ui.landlord.inventory

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rentalapp.R
import com.example.rentalapp.data.model.DataError
import com.example.rentalapp.data.model.ItemCondition
import com.example.rentalapp.ui.components.AppDropdown
import com.example.rentalapp.ui.components.AppTextField
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.ConfirmationDialog
import com.example.rentalapp.ui.components.EmptyState
import com.example.rentalapp.ui.components.ErrorState
import com.example.rentalapp.ui.components.LoadingIndicator
import com.example.rentalapp.ui.components.PrimaryButton
import com.example.rentalapp.ui.components.labelRes
import com.example.rentalapp.ui.components.rememberFormBack
import com.example.rentalapp.ui.theme.AppBackground
import com.example.rentalapp.ui.theme.AppSizes
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.CardBackground
import com.example.rentalapp.ui.theme.ErrorText
import com.example.rentalapp.ui.theme.RentalAppTheme
import com.example.rentalapp.ui.theme.TextPrimary

private const val NOTES_MIN_LINES = 3
private const val LARGE_FONT_SCALE = 1.3f

/**
 * Add or edit one inventory item.
 *
 * @param itemId id of the item to edit, or an empty string to add a new item.
 * @param onSaveSuccess called once the item is saved. The caller confirms it and leaves.
 */
@Composable
fun InventoryItemFormScreen(
    roomId: String,
    roomNumber: String,
    itemId: String,
    onBackClick: () -> Unit,
    onSaveSuccess: () -> Unit,
    modifier: Modifier = Modifier,
    onDeleteSuccess: () -> Unit = onSaveSuccess,
    viewModel: InventoryItemFormViewModel =
        hiltViewModel<InventoryItemFormViewModel, InventoryItemFormViewModel.Factory>(
            key = roomId + itemId
        ) { factory -> factory.create(roomId, itemId) }
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isSaved = (uiState as? InventoryItemFormUiState.Content)?.isSaved == true
    val isDeleted = (uiState as? InventoryItemFormUiState.Content)?.isDeleted == true
    val currentOnSaved by rememberUpdatedState(onSaveSuccess)
    val currentOnDeleted by rememberUpdatedState(onDeleteSuccess)
    LaunchedEffect(isSaved) {
        if (isSaved) currentOnSaved()
    }
    LaunchedEffect(isDeleted) {
        if (isDeleted) currentOnDeleted()
    }
    InventoryItemFormContent(
        roomNumber = roomNumber,
        isEditing = itemId.isNotBlank(),
        uiState = uiState,
        onBackClick = onBackClick,
        onRetryClick = viewModel::retry,
        onItemNameChange = viewModel::changeItemName,
        onQuantityChange = viewModel::changeQuantity,
        onConditionChange = viewModel::changeCondition,
        onOwnerChange = viewModel::changeOwner,
        onNotesChange = viewModel::changeNotes,
        onSaveClick = viewModel::save,
        onDeleteClick = viewModel::delete,
        modifier = modifier
    )
}

@Composable
internal fun InventoryItemFormContent(
    roomNumber: String,
    isEditing: Boolean,
    uiState: InventoryItemFormUiState,
    onBackClick: () -> Unit,
    onRetryClick: () -> Unit,
    onItemNameChange: (String) -> Unit,
    onQuantityChange: (String) -> Unit,
    onConditionChange: (ItemCondition) -> Unit,
    onOwnerChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onSaveClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val content = uiState as? InventoryItemFormUiState.Content
    val focusManager = LocalFocusManager.current
    val save = {
        focusManager.clearFocus()
        onSaveClick()
    }
    var confirmingDelete by rememberSaveable { mutableStateOf(false) }
    val isShortWindow = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.height.toDp() < AppSizes.shortWindowHeight
    }
    val requestBack = rememberFormBack(
        isDirty = content?.hasUnsavedChanges == true,
        isSaving = content?.isSaving == true,
        onBack = onBackClick
    )
    Scaffold(
        modifier = modifier.fillMaxSize().imePadding(),
        containerColor = AppBackground,
        topBar = {
            AppTopBar(
                title = stringResource(
                    if (isEditing) {
                        R.string.inventory_edit_item_title
                    } else {
                        R.string.inventory_add_item_title
                    },
                    roomNumber
                ),
                onBackClick = requestBack
            )
        },
        bottomBar = {
            if (content != null && !isShortWindow) {
                SaveAction(
                    content = content,
                    isEditing = isEditing,
                    onSaveClick = save,
                    modifier = Modifier
                        .background(AppBackground)
                        .navigationBarsPadding()
                        .padding(AppSpacing.screen)
                )
            }
        }
    ) { padding ->
        val contentModifier = Modifier.padding(padding)
        when (uiState) {
            InventoryItemFormUiState.Loading -> LoadingIndicator(contentModifier)

            InventoryItemFormUiState.NotFound -> EmptyState(
                message = stringResource(R.string.inventory_item_not_found),
                modifier = contentModifier
            )

            InventoryItemFormUiState.Error -> ErrorState(
                message = stringResource(R.string.inventory_item_load_failed),
                onRetryClick = onRetryClick,
                modifier = contentModifier
            )

            is InventoryItemFormUiState.Content -> Column(
                modifier = contentModifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(AppSpacing.screen),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)
            ) {
                ItemInformationCard(
                    content = uiState,
                    onItemNameChange = onItemNameChange,
                    onQuantityChange = onQuantityChange,
                    onConditionChange = onConditionChange,
                    onOwnerChange = onOwnerChange,
                    onNotesChange = onNotesChange
                )
                if (isEditing) {
                    DeleteItemAction(uiState, onDeleteClick = { confirmingDelete = true })
                }
                if (isShortWindow) {
                    SaveAction(content = uiState, isEditing = isEditing, onSaveClick = save)
                }
            }
        }
        if (confirmingDelete) {
            ConfirmationDialog(
                title = stringResource(R.string.inventory_delete_confirm_title),
                message = stringResource(R.string.inventory_delete_confirm_message),
                onDismiss = { confirmingDelete = false },
                onConfirm = {
                    confirmingDelete = false
                    onDeleteClick()
                }
            )
        }
    }
}

@Composable
private fun ItemInformationCard(
    content: InventoryItemFormUiState.Content,
    onItemNameChange: (String) -> Unit,
    onQuantityChange: (String) -> Unit,
    onConditionChange: (ItemCondition) -> Unit,
    onOwnerChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val form = content.form
    val isEnabled = !content.isSaving && !content.isSaved && !content.isDeleting
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CardBackground, RoundedCornerShape(AppSizes.cardRadius))
            .padding(AppSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.compact)
    ) {
        Text(
            text = stringResource(R.string.inventory_item_information),
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            modifier = Modifier.semantics { heading() }
        )
        AppTextField(
            value = form.itemName,
            onValueChange = onItemNameChange,
            label = stringResource(R.string.inventory_item_name),
            placeholder = stringResource(R.string.inventory_item_name_placeholder),
            errorMessage = if (content.isItemNameInvalid) {
                stringResource(R.string.inventory_item_name_required)
            } else {
                null
            },
            enabled = isEnabled
        )
        if (LocalDensity.current.fontScale >= LARGE_FONT_SCALE) {
            QuantityField(content, onQuantityChange, isEnabled)
            ConditionField(form.itemCondition, onConditionChange, isEnabled)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.compact)) {
                QuantityField(content, onQuantityChange, isEnabled, Modifier.weight(1f))
                ConditionField(
                    form.itemCondition,
                    onConditionChange,
                    isEnabled,
                    Modifier.weight(1f)
                )
            }
        }
        AppTextField(
            value = form.owner,
            onValueChange = onOwnerChange,
            label = stringResource(R.string.inventory_owner),
            placeholder = stringResource(R.string.optional),
            enabled = isEnabled
        )
        AppTextField(
            value = form.notes,
            onValueChange = onNotesChange,
            label = stringResource(R.string.inventory_notes),
            placeholder = stringResource(R.string.optional),
            enabled = isEnabled,
            singleLine = false,
            minLines = NOTES_MIN_LINES
        )
    }
}

@Composable
private fun QuantityField(
    content: InventoryItemFormUiState.Content,
    onQuantityChange: (String) -> Unit,
    isEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    AppTextField(
        value = content.form.quantity,
        onValueChange = onQuantityChange,
        label = stringResource(R.string.inventory_quantity),
        modifier = modifier,
        errorMessage = if (content.isQuantityInvalid) {
            stringResource(R.string.inventory_quantity_invalid)
        } else {
            null
        },
        enabled = isEnabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
    )
}

@Composable
private fun ConditionField(
    condition: ItemCondition,
    onConditionChange: (ItemCondition) -> Unit,
    isEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val resources = LocalResources.current
    AppDropdown(
        label = stringResource(R.string.inventory_condition),
        options = ItemCondition.entries,
        selectedOption = condition,
        onOptionSelected = onConditionChange,
        modifier = modifier,
        optionLabel = { resources.getString(it.labelRes) },
        enabled = isEnabled
    )
}

@Composable
private fun SaveAction(
    content: InventoryItemFormUiState.Content,
    isEditing: Boolean,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.medium)
    ) {
        if (content.saveError != null) {
            Text(
                text = when (content.saveError) {
                    DataError.NOT_FOUND -> stringResource(R.string.inventory_item_not_found)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = ErrorText,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
        PrimaryButton(
            text = stringResource(
                if (isEditing) R.string.inventory_save_changes else R.string.inventory_save_item
            ),
            onClick = onSaveClick,
            enabled = content.hasUnsavedChanges && !content.isDeleting,
            isLoading = content.isSaving
        )
    }
}

@Preview
@Composable
private fun InventoryItemFormPreview() {
    RentalAppTheme {
        InventoryItemFormContent(
            roomNumber = "P.203",
            isEditing = false,
            uiState = InventoryItemFormUiState.Content(
                savedForm = InventoryItemForm(
                    itemName = "Ceiling fan",
                    quantity = "1",
                    itemCondition = ItemCondition.DAMAGED,
                    owner = "",
                    notes = ""
                )
            ),
            onBackClick = {},
            onRetryClick = {},
            onItemNameChange = {},
            onQuantityChange = {},
            onConditionChange = {},
            onOwnerChange = {},
            onNotesChange = {},
            onSaveClick = {},
            onDeleteClick = {}
        )
    }
}

@Composable
private fun DeleteItemAction(uiState: InventoryItemFormUiState.Content, onDeleteClick: () -> Unit) {
    if (uiState.isDeleted) return
    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.small)) {
        if (uiState.deleteError != null) {
            Text(
                stringResource(R.string.inventory_delete_failed),
                color = ErrorText,
                style = MaterialTheme.typography.bodySmall
            )
        }
        TextButton(
            onClick = onDeleteClick,
            enabled = !uiState.isSaving && !uiState.isDeleting
        ) {
            Text(stringResource(R.string.inventory_delete_item), color = ErrorText)
        }
    }
}
