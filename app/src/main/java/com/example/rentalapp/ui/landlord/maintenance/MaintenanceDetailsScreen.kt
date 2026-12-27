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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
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
import com.example.rentalapp.data.model.MaintenanceStatus
import com.example.rentalapp.ui.components.AppDropdown
import com.example.rentalapp.ui.components.AppTextField
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.EmptyState
import com.example.rentalapp.ui.components.ErrorState
import com.example.rentalapp.ui.components.LoadingIndicator
import com.example.rentalapp.ui.components.PrimaryButton
import com.example.rentalapp.ui.components.labelRes
import com.example.rentalapp.ui.components.moduleRoomTitle
import com.example.rentalapp.ui.components.rememberFormBack
import com.example.rentalapp.ui.maintenance.LARGE_FONT_SCALE
import com.example.rentalapp.ui.theme.AppBackground
import com.example.rentalapp.ui.theme.AppSizes
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.CardBackground
import com.example.rentalapp.ui.theme.ErrorText
import com.example.rentalapp.ui.theme.RentalAppTheme
import com.example.rentalapp.ui.theme.TextPrimary
import java.time.Instant

private const val NOTES_MIN_LINES = 3

/**
 * One maintenance request, where the Landlord records how it was resolved.
 *
 * @param onUpdateSuccess called once the update is saved. The caller confirms it and leaves.
 */
@Composable
fun MaintenanceDetailsScreen(
    requestId: String,
    onBackClick: () -> Unit,
    onUpdateSuccess: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MaintenanceDetailsViewModel =
        hiltViewModel<MaintenanceDetailsViewModel, MaintenanceDetailsViewModel.Factory>(
            key = requestId
        ) { factory -> factory.create(requestId) }
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isSaved = (uiState as? MaintenanceDetailsUiState.Content)?.isSaved == true
    val currentOnUpdateSuccess by rememberUpdatedState(onUpdateSuccess)
    LaunchedEffect(isSaved) {
        if (isSaved) currentOnUpdateSuccess()
    }
    MaintenanceDetailsContent(
        uiState = uiState,
        onBackClick = onBackClick,
        onRetryClick = viewModel::retry,
        onStatusChange = viewModel::changeStatus,
        onActualCostChange = viewModel::changeActualCost,
        onResolutionNotesChange = viewModel::changeResolutionNotes,
        onUpdateRequestClick = viewModel::updateRequest,
        modifier = modifier
    )
}

@Composable
internal fun MaintenanceDetailsContent(
    uiState: MaintenanceDetailsUiState,
    onBackClick: () -> Unit,
    onRetryClick: () -> Unit,
    onStatusChange: (MaintenanceStatus) -> Unit,
    onActualCostChange: (String) -> Unit,
    onResolutionNotesChange: (String) -> Unit,
    onUpdateRequestClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val content = uiState as? MaintenanceDetailsUiState.Content
    val focusManager = LocalFocusManager.current
    val updateRequest = {
        // Closes the keyboard, which could hide the cost error.
        focusManager.clearFocus()
        onUpdateRequestClick()
    }
    // In landscape, a fixed button and the keyboard would leave no room for the field.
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
                title = (uiState as? MaintenanceDetailsUiState.Content)
                    ?.request?.roomNumber?.let { roomNumber ->
                        moduleRoomTitle(stringResource(R.string.nav_maintenance), roomNumber)
                    } ?: stringResource(R.string.maintenance_details_title),
                onBackClick = requestBack
            )
        },
        bottomBar = {
            if (content != null && !isShortWindow) {
                UpdateAction(
                    content = content,
                    onUpdateRequestClick = updateRequest,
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
            MaintenanceDetailsUiState.Loading -> LoadingIndicator(contentModifier)

            MaintenanceDetailsUiState.NotFound -> EmptyState(
                message = stringResource(R.string.maintenance_request_not_found),
                modifier = contentModifier
            )

            MaintenanceDetailsUiState.Error -> ErrorState(
                message = stringResource(R.string.maintenance_details_load_failed),
                onRetryClick = onRetryClick,
                modifier = contentModifier
            )

            is MaintenanceDetailsUiState.Content -> Column(
                modifier = contentModifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(AppSpacing.screen),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)
            ) {
                RequestInformationCard(uiState.request)
                ResolutionCard(
                    content = uiState,
                    onStatusChange = onStatusChange,
                    onActualCostChange = onActualCostChange,
                    onResolutionNotesChange = onResolutionNotesChange
                )
                if (isShortWindow) UpdateAction(uiState, updateRequest)
            }
        }
    }
}

@Composable
private fun ResolutionCard(
    content: MaintenanceDetailsUiState.Content,
    onStatusChange: (MaintenanceStatus) -> Unit,
    onActualCostChange: (String) -> Unit,
    onResolutionNotesChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val form = content.form
    val isEnabled = !content.isSaving && !content.isSaved
    SectionCard(stringResource(R.string.maintenance_resolution), modifier) {
        if (LocalDensity.current.fontScale >= LARGE_FONT_SCALE) {
            StatusField(form.status, onStatusChange, isEnabled)
            ActualCostField(content, onActualCostChange, isEnabled)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.compact)) {
                StatusField(form.status, onStatusChange, isEnabled, Modifier.weight(1f))
                ActualCostField(content, onActualCostChange, isEnabled, Modifier.weight(1f))
            }
        }
        AppTextField(
            value = form.resolutionNotes,
            onValueChange = onResolutionNotesChange,
            label = stringResource(R.string.maintenance_resolution_notes),
            placeholder = stringResource(R.string.maintenance_resolution_notes_placeholder),
            enabled = isEnabled,
            singleLine = false,
            minLines = NOTES_MIN_LINES
        )
    }
}

@Composable
private fun StatusField(
    status: MaintenanceStatus,
    onStatusChange: (MaintenanceStatus) -> Unit,
    isEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val resources = LocalResources.current
    AppDropdown(
        label = stringResource(R.string.status),
        options = MaintenanceStatus.entries,
        selectedOption = status,
        onOptionSelected = onStatusChange,
        modifier = modifier,
        optionLabel = { resources.getString(it.labelRes) },
        enabled = isEnabled
    )
}

@Composable
private fun ActualCostField(
    content: MaintenanceDetailsUiState.Content,
    onActualCostChange: (String) -> Unit,
    isEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    AppTextField(
        value = content.form.actualCost,
        onValueChange = onActualCostChange,
        label = stringResource(R.string.maintenance_actual_cost_label),
        modifier = modifier,
        placeholder = stringResource(R.string.not_specified),
        errorMessage = if (content.isActualCostInvalid) {
            stringResource(R.string.maintenance_cost_invalid)
        } else {
            null
        },
        enabled = isEnabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
    )
}

@Composable
private fun UpdateAction(
    content: MaintenanceDetailsUiState.Content,
    onUpdateRequestClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.medium)
    ) {
        if (content.saveError != null) {
            Text(
                text = when (content.saveError) {
                    DataError.NOT_FOUND -> stringResource(R.string.maintenance_request_not_found)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = ErrorText,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
        PrimaryButton(
            text = stringResource(R.string.maintenance_update_request),
            onClick = onUpdateRequestClick,
            enabled = content.hasUnsavedChanges,
            isLoading = content.isSaving
        )
    }
}

@Composable
internal fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CardBackground, RoundedCornerShape(AppSizes.cardRadius))
            .padding(AppSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.compact)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            modifier = Modifier.semantics { heading() }
        )
        content()
    }
}

@Preview
@Composable
private fun MaintenanceDetailsPreview() {
    RentalAppTheme {
        MaintenanceDetailsContent(
            uiState = MaintenanceDetailsUiState.Content(
                request = MaintenanceRequestInfoUi(
                    roomNumber = "P.201",
                    itemName = "Rice cooker",
                    itemCondition = ItemCondition.DAMAGED,
                    description = "Doesn't turn on",
                    estimatedCost = null,
                    createdAt = Instant.parse("2026-12-02T04:15:00Z")
                ),
                savedForm = MaintenanceUpdateForm(
                    status = MaintenanceStatus.COMPLETED,
                    actualCost = "80000",
                    resolutionNotes = "Replaced the power cord"
                )
            ),
            onBackClick = {},
            onRetryClick = {},
            onStatusChange = {},
            onActualCostChange = {},
            onResolutionNotesChange = {},
            onUpdateRequestClick = {}
        )
    }
}
