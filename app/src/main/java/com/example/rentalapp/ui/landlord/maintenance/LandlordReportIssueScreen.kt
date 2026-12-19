package com.example.rentalapp.ui.landlord.maintenance

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rentalapp.R
import com.example.rentalapp.data.model.ItemCondition
import com.example.rentalapp.data.model.RoomItem
import com.example.rentalapp.ui.components.AppDropdown
import com.example.rentalapp.ui.components.AppTextField
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.EmptyState
import com.example.rentalapp.ui.components.ErrorState
import com.example.rentalapp.ui.components.LoadingIndicator
import com.example.rentalapp.ui.components.PrimaryButton
import com.example.rentalapp.ui.components.SecondaryButton
import com.example.rentalapp.ui.components.labelRes
import com.example.rentalapp.ui.components.rememberFormBack
import com.example.rentalapp.ui.maintenance.LARGE_FONT_SCALE
import com.example.rentalapp.ui.theme.AppBackground
import com.example.rentalapp.ui.theme.AppSizes
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.ErrorText
import com.example.rentalapp.ui.theme.RentalAppTheme

private const val DESCRIPTION_MIN_LINES = 3

/** An item in good condition has no problem to report. */
private val reportableConditions = listOf(ItemCondition.DAMAGED, ItemCondition.LOST)

/**
 * Form where the Landlord reports a problem in a room.
 *
 * @param onSaveSuccess called once the report is saved. The caller confirms it and leaves.
 */
@Composable
fun LandlordReportIssueScreen(
    onBackClick: () -> Unit,
    onSaveSuccess: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LandlordReportIssueViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isSaved = (uiState as? LandlordReportIssueUiState.Content)?.isSaved == true
    val currentOnSaveSuccess by rememberUpdatedState(onSaveSuccess)
    LaunchedEffect(isSaved) {
        if (isSaved) currentOnSaveSuccess()
    }
    LandlordReportIssueContent(
        uiState = uiState,
        onBackClick = onBackClick,
        onRetryClick = viewModel::retry,
        onRetryItemsClick = viewModel::retryItems,
        onFormChange = viewModel::changeForm,
        onSaveReportClick = viewModel::saveReport,
        modifier = modifier
    )
}

@Composable
internal fun LandlordReportIssueContent(
    uiState: LandlordReportIssueUiState,
    onBackClick: () -> Unit,
    onRetryClick: () -> Unit,
    onRetryItemsClick: () -> Unit,
    onFormChange: (ReportIssueForm) -> Unit,
    onSaveReportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val content = uiState as? LandlordReportIssueUiState.Content
    val focusManager = LocalFocusManager.current
    val saveReport = {
        // Closes the keyboard, which could hide the field errors.
        focusManager.clearFocus()
        onSaveReportClick()
    }
    // In landscape, a fixed button and the keyboard would leave no room for the fields.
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
                title = stringResource(R.string.landlord_report_issue_title),
                onBackClick = requestBack
            )
        },
        bottomBar = {
            if (content != null && !isShortWindow) {
                SaveAction(
                    content = content,
                    onSaveReportClick = saveReport,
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
            LandlordReportIssueUiState.Loading -> LoadingIndicator(contentModifier)

            LandlordReportIssueUiState.NoRooms -> EmptyState(
                message = stringResource(R.string.report_issue_no_rooms),
                modifier = contentModifier
            )

            LandlordReportIssueUiState.Error -> ErrorState(
                message = stringResource(R.string.report_issue_load_failed),
                onRetryClick = onRetryClick,
                modifier = contentModifier
            )

            is LandlordReportIssueUiState.Content -> Column(
                modifier = contentModifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(AppSpacing.screen),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)
            ) {
                ReportCard(uiState, onFormChange, onRetryItemsClick)
                if (isShortWindow) SaveAction(uiState, saveReport)
            }
        }
    }
}

@Composable
private fun ReportCard(
    content: LandlordReportIssueUiState.Content,
    onFormChange: (ReportIssueForm) -> Unit,
    onRetryItemsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val form = content.form
    val isEnabled = !content.isSaving && !content.isSaved
    val requesters =
        remember { ReportIssueField.entries.associateWith { BringIntoViewRequester() } }
    fun fieldModifier(field: ReportIssueField) =
        Modifier.bringIntoViewRequester(requesters.getValue(field))
    LaunchedEffect(content.rejectedSaves) {
        val firstInvalid = content.invalidFields.minOrNull() ?: return@LaunchedEffect
        // The error texts get their place in the next frame.
        withFrameNanos {}
        requesters.getValue(firstInvalid).bringIntoView()
    }
    SectionCard(stringResource(R.string.report_issue_information), modifier) {
        AppDropdown(
            label = stringResource(R.string.maintenance_room),
            options = content.rooms,
            selectedOption = content.rooms.find { it.id == form.roomId },
            onOptionSelected = { onFormChange(form.copy(roomId = it.id)) },
            modifier = fieldModifier(ReportIssueField.ROOM),
            optionLabel = { it.number },
            placeholder = stringResource(R.string.report_issue_room_placeholder),
            errorMessage = content.errorMessage(ReportIssueField.ROOM),
            enabled = isEnabled
        )
        ItemField(content, onFormChange, isEnabled, fieldModifier(ReportIssueField.ITEM))
        if (content.items == RoomItemsUi.Error) {
            SecondaryButton(
                text = stringResource(R.string.try_again),
                onClick = onRetryItemsClick,
                enabled = isEnabled,
                fullWidth = false
            )
        }
        if (form.item == ReportedItem.Other) {
            AppTextField(
                value = form.otherItemName,
                onValueChange = { onFormChange(form.copy(otherItemName = it)) },
                label = stringResource(R.string.report_issue_item_name),
                modifier = fieldModifier(ReportIssueField.OTHER_ITEM_NAME),
                placeholder = stringResource(R.string.report_issue_item_name_placeholder),
                errorMessage = content.errorMessage(ReportIssueField.OTHER_ITEM_NAME),
                enabled = isEnabled
            )
        }
        val conditionModifier = fieldModifier(ReportIssueField.CONDITION)
        val costModifier = fieldModifier(ReportIssueField.ESTIMATED_COST)
        if (LocalDensity.current.fontScale >= LARGE_FONT_SCALE) {
            ConditionField(content, onFormChange, isEnabled, conditionModifier)
            EstimatedCostField(content, onFormChange, isEnabled, costModifier)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.compact)) {
                ConditionField(content, onFormChange, isEnabled, conditionModifier.weight(1f))
                EstimatedCostField(content, onFormChange, isEnabled, costModifier.weight(1f))
            }
        }
        AppTextField(
            value = form.description,
            onValueChange = { onFormChange(form.copy(description = it)) },
            label = stringResource(R.string.maintenance_description),
            modifier = fieldModifier(ReportIssueField.DESCRIPTION),
            placeholder = stringResource(R.string.report_issue_description_placeholder),
            errorMessage = content.errorMessage(ReportIssueField.DESCRIPTION),
            enabled = isEnabled,
            singleLine = false,
            minLines = DESCRIPTION_MIN_LINES
        )
    }
}

@Composable
private fun ItemField(
    content: LandlordReportIssueUiState.Content,
    onFormChange: (ReportIssueForm) -> Unit,
    isEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val form = content.form
    val items = (content.items as? RoomItemsUi.Loaded)?.items.orEmpty()
    val otherLabel = stringResource(R.string.report_issue_item_other)
    AppDropdown(
        label = stringResource(R.string.maintenance_item),
        options = items.map { ReportedItem.InRoom(it) } + ReportedItem.Other,
        selectedOption = form.item,
        onOptionSelected = { onFormChange(form.copy(item = it)) },
        modifier = modifier,
        optionLabel = {
            when (it) {
                is ReportedItem.InRoom -> it.item.name
                ReportedItem.Other -> otherLabel
            }
        },
        placeholder = when {
            form.roomId == null -> stringResource(R.string.report_issue_item_needs_room)
            content.items == RoomItemsUi.Loading -> stringResource(R.string.loading)
            else -> stringResource(R.string.report_issue_item_placeholder)
        },
        errorMessage = if (content.items == RoomItemsUi.Error) {
            stringResource(R.string.report_issue_items_load_failed)
        } else {
            content.errorMessage(ReportIssueField.ITEM)
        },
        enabled = isEnabled && form.roomId != null && content.items != RoomItemsUi.Loading
    )
}

@Composable
private fun ConditionField(
    content: LandlordReportIssueUiState.Content,
    onFormChange: (ReportIssueForm) -> Unit,
    isEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val resources = LocalResources.current
    AppDropdown(
        label = stringResource(R.string.maintenance_condition),
        options = reportableConditions,
        selectedOption = content.form.condition,
        onOptionSelected = { onFormChange(content.form.copy(condition = it)) },
        modifier = modifier,
        optionLabel = { resources.getString(it.labelRes) },
        placeholder = stringResource(R.string.report_issue_condition_placeholder),
        errorMessage = content.errorMessage(ReportIssueField.CONDITION),
        enabled = isEnabled
    )
}

@Composable
private fun EstimatedCostField(
    content: LandlordReportIssueUiState.Content,
    onFormChange: (ReportIssueForm) -> Unit,
    isEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    AppTextField(
        value = content.form.estimatedCost,
        onValueChange = { onFormChange(content.form.copy(estimatedCost = it)) },
        label = stringResource(R.string.report_issue_estimated_cost),
        modifier = modifier,
        placeholder = stringResource(R.string.not_specified),
        errorMessage = content.errorMessage(ReportIssueField.ESTIMATED_COST),
        enabled = isEnabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
    )
}

/** The error under [field], or `null` when it has none. */
@Composable
@ReadOnlyComposable
private fun LandlordReportIssueUiState.Content.errorMessage(field: ReportIssueField): String? {
    if (field !in invalidFields) return null
    return stringResource(
        when (field) {
            ReportIssueField.ROOM -> R.string.report_issue_room_required
            ReportIssueField.ITEM -> R.string.report_issue_item_required
            ReportIssueField.OTHER_ITEM_NAME -> R.string.report_issue_item_name_required
            ReportIssueField.CONDITION -> R.string.report_issue_condition_required
            ReportIssueField.ESTIMATED_COST -> R.string.maintenance_cost_invalid
            ReportIssueField.DESCRIPTION -> R.string.report_issue_description_required
        }
    )
}

@Composable
private fun SaveAction(
    content: LandlordReportIssueUiState.Content,
    onSaveReportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.medium)
    ) {
        if (content.saveError != null) {
            Text(
                text = stringResource(R.string.save_failed),
                style = MaterialTheme.typography.bodyMedium,
                color = ErrorText,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
        PrimaryButton(
            text = stringResource(R.string.report_issue_save),
            onClick = onSaveReportClick,
            isLoading = content.isSaving
        )
    }
}

@Preview
@Composable
private fun LandlordReportIssuePreview() {
    val fan = RoomItem(id = "fan", name = "Ceiling fan")
    RentalAppTheme {
        LandlordReportIssueContent(
            uiState = LandlordReportIssueUiState.Content(
                rooms = listOf(RoomOptionUi(id = "203", number = "P.203")),
                items = RoomItemsUi.Loaded(listOf(fan)),
                form = ReportIssueForm(
                    roomId = "203",
                    item = ReportedItem.InRoom(fan),
                    condition = ItemCondition.DAMAGED,
                    estimatedCost = "50000",
                    description = "Spins slowly and makes a loud noise"
                )
            ),
            onBackClick = {},
            onRetryClick = {},
            onRetryItemsClick = {},
            onFormChange = {},
            onSaveReportClick = {}
        )
    }
}
