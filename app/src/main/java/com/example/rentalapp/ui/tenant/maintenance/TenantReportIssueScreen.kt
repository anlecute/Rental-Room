package com.example.rentalapp.ui.tenant.maintenance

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rentalapp.R
import com.example.rentalapp.data.model.RoomItem
import com.example.rentalapp.ui.components.AppTextField
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.EmptyState
import com.example.rentalapp.ui.components.ErrorState
import com.example.rentalapp.ui.components.LoadingIndicator
import com.example.rentalapp.ui.components.PrimaryButton
import com.example.rentalapp.ui.components.SecondaryButton
import com.example.rentalapp.ui.components.rememberFormBack
import com.example.rentalapp.ui.maintenance.LARGE_FONT_SCALE
import com.example.rentalapp.ui.maintenance.ReportItemField
import com.example.rentalapp.ui.maintenance.ReportedItem
import com.example.rentalapp.ui.maintenance.RoomItemsUi
import com.example.rentalapp.ui.theme.AppBackground
import com.example.rentalapp.ui.theme.AppSizes
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.CardBackground
import com.example.rentalapp.ui.theme.ErrorText
import com.example.rentalapp.ui.theme.Primary
import com.example.rentalapp.ui.theme.RentalAppTheme
import com.example.rentalapp.ui.theme.TextPrimary
import com.example.rentalapp.ui.theme.TextSecondary

private const val DESCRIPTION_MIN_LINES = 3

/**
 * Form where the Tenant reports a problem in their own room.
 *
 * @param onSubmitSuccess called once the request is saved. The caller confirms it and leaves.
 */
@Composable
fun TenantReportIssueScreen(
    onBackClick: () -> Unit,
    onSubmitSuccess: () -> Unit,
    modifier: Modifier = Modifier,
    onLandlordViewClick: (() -> Unit)? = null,
    viewModel: TenantReportIssueViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isSaved = (uiState as? TenantReportIssueUiState.Content)?.isSaved == true
    val currentOnSubmitSuccess by rememberUpdatedState(onSubmitSuccess)
    LaunchedEffect(isSaved) {
        if (isSaved) currentOnSubmitSuccess()
    }
    TenantReportIssueContent(
        uiState = uiState,
        onBackClick = onBackClick,
        onRetryClick = viewModel::retry,
        onRetryItemsClick = viewModel::retryItems,
        onFormChange = viewModel::changeForm,
        onSubmitRequestClick = viewModel::submitRequest,
        onLandlordViewClick = onLandlordViewClick,
        modifier = modifier
    )
}

@Composable
internal fun TenantReportIssueContent(
    uiState: TenantReportIssueUiState,
    onBackClick: () -> Unit,
    onRetryClick: () -> Unit,
    onRetryItemsClick: () -> Unit,
    onFormChange: (TenantReportIssueForm) -> Unit,
    onSubmitRequestClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLandlordViewClick: (() -> Unit)? = null
) {
    val content = uiState as? TenantReportIssueUiState.Content
    val focusManager = LocalFocusManager.current
    val submitRequest = {
        // Closes the keyboard, which could hide the field errors.
        focusManager.clearFocus()
        onSubmitRequestClick()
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
                title = stringResource(R.string.tenant_report_issue_title),
                onBackClick = requestBack,
                actions = {
                    if (onLandlordViewClick != null) {
                        TextButton(onClick = onLandlordViewClick) {
                            Text(
                                stringResource(R.string.tenant_demo_landlord_view),
                                color = CardBackground
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (content != null && !isShortWindow) {
                SubmitAction(
                    content = content,
                    onSubmitRequestClick = submitRequest,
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
            TenantReportIssueUiState.Loading -> LoadingIndicator(contentModifier)

            TenantReportIssueUiState.NoLinkedRoom -> EmptyState(
                message = stringResource(R.string.tenant_maintenance_no_room),
                modifier = contentModifier
            )

            TenantReportIssueUiState.Error -> ErrorState(
                message = stringResource(R.string.tenant_report_issue_load_failed),
                onRetryClick = onRetryClick,
                modifier = contentModifier
            )

            is TenantReportIssueUiState.Content -> Column(
                modifier = contentModifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(AppSpacing.screen),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)
            ) {
                ReportCard(uiState, onFormChange, onRetryItemsClick)
                if (isShortWindow) SubmitAction(uiState, submitRequest)
            }
        }
    }
}

@Composable
private fun ReportCard(
    content: TenantReportIssueUiState.Content,
    onFormChange: (TenantReportIssueForm) -> Unit,
    onRetryItemsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val form = content.form
    val isEnabled = !content.isSaving && !content.isSaved
    val requesters =
        remember { TenantReportIssueField.entries.associateWith { BringIntoViewRequester() } }
    fun fieldModifier(field: TenantReportIssueField) =
        Modifier.bringIntoViewRequester(requesters.getValue(field))
    LaunchedEffect(content.rejectedSaves) {
        val firstInvalid = content.invalidFields.minOrNull() ?: return@LaunchedEffect
        // The error texts get their place in the next frame.
        withFrameNanos {}
        requesters.getValue(firstInvalid).bringIntoView()
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CardBackground, RoundedCornerShape(AppSizes.cardRadius))
            .padding(AppSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.compact)
    ) {
        RoomRow(content.room.number ?: stringResource(R.string.maintenance_unknown_room))
        Text(
            text = stringResource(R.string.tenant_report_issue_details),
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            modifier = Modifier.semantics { heading() }
        )
        ReportItemField(
            items = content.items,
            selectedItem = form.item,
            onItemChange = { onFormChange(form.copy(item = it)) },
            errorMessage = content.errorMessage(TenantReportIssueField.ITEM),
            enabled = isEnabled,
            modifier = fieldModifier(TenantReportIssueField.ITEM)
        )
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
                modifier = fieldModifier(TenantReportIssueField.OTHER_ITEM_NAME),
                placeholder = stringResource(R.string.report_issue_item_name_placeholder),
                errorMessage = content.errorMessage(TenantReportIssueField.OTHER_ITEM_NAME),
                enabled = isEnabled
            )
        }
        AppTextField(
            value = form.description,
            onValueChange = { onFormChange(form.copy(description = it)) },
            label = stringResource(R.string.maintenance_description),
            modifier = fieldModifier(TenantReportIssueField.DESCRIPTION),
            placeholder = stringResource(R.string.report_issue_description_placeholder),
            errorMessage = content.errorMessage(TenantReportIssueField.DESCRIPTION),
            enabled = isEnabled,
            singleLine = false,
            minLines = DESCRIPTION_MIN_LINES
        )
    }
}

/** The room the report is for. It can't be changed. */
@Composable
private fun RoomRow(roomNumber: String, modifier: Modifier = Modifier) {
    val label = @Composable {
        Text(
            text = stringResource(R.string.maintenance_room),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
    }
    val value = @Composable {
        Text(text = roomNumber, style = MaterialTheme.typography.labelLarge, color = Primary)
    }
    val rowModifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) {}
    if (LocalDensity.current.fontScale >= LARGE_FONT_SCALE) {
        Column(rowModifier, verticalArrangement = Arrangement.spacedBy(AppSpacing.small)) {
            label()
            value()
        }
    } else {
        Row(rowModifier, horizontalArrangement = Arrangement.SpaceBetween) {
            label()
            value()
        }
    }
}

/** The error under [field], or `null` when it has none. */
@Composable
@ReadOnlyComposable
private fun TenantReportIssueUiState.Content.errorMessage(field: TenantReportIssueField): String? {
    if (field !in invalidFields) return null
    return stringResource(
        when (field) {
            TenantReportIssueField.ITEM -> R.string.report_issue_item_required
            TenantReportIssueField.OTHER_ITEM_NAME -> R.string.report_issue_item_name_required
            TenantReportIssueField.DESCRIPTION -> R.string.report_issue_description_required
        }
    )
}

@Composable
private fun SubmitAction(
    content: TenantReportIssueUiState.Content,
    onSubmitRequestClick: () -> Unit,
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
            text = stringResource(R.string.tenant_report_issue_submit),
            onClick = onSubmitRequestClick,
            isLoading = content.isSaving
        )
    }
}

@Preview
@Composable
private fun TenantReportIssuePreview() {
    val fan = RoomItem(id = "fan", name = "Ceiling fan")
    RentalAppTheme {
        TenantReportIssueContent(
            uiState = TenantReportIssueUiState.Content(
                room = TenantRoomUi(id = "203", number = "P.203"),
                items = RoomItemsUi.Loaded(listOf(fan)),
                form = TenantReportIssueForm(
                    item = ReportedItem.InRoom(fan),
                    description = "Spins slowly and makes a loud noise"
                )
            ),
            onBackClick = {},
            onRetryClick = {},
            onRetryItemsClick = {},
            onFormChange = {},
            onSubmitRequestClick = {}
        )
    }
}
