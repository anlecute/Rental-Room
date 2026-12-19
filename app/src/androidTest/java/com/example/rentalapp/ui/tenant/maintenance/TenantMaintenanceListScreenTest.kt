package com.example.rentalapp.ui.tenant.maintenance

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import com.example.rentalapp.data.model.MaintenanceStatus
import com.example.rentalapp.ui.components.TenantTab
import com.example.rentalapp.ui.maintenance.MaintenanceCost
import com.example.rentalapp.ui.maintenance.MaintenanceRequestRowUi
import com.example.rentalapp.ui.maintenance.MaintenanceTotalCost
import com.example.rentalapp.ui.theme.RentalAppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class TenantMaintenanceListScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val selectedTabs = mutableListOf<TenantTab>()
    private var reportIssueClicks = 0
    private var retryClicks = 0

    @Test
    fun listShowsEachRequestWithItsDescriptionStatusAndCost() {
        show(content)

        composeRule.onNodeWithText("Room key")
            .assertTextContains("Lost 1 key")
            .assertTextContains("Est. 60,000 VND")
            .assertTextContains("Pending")
        composeRule.onNodeWithText("Mini fridge")
            .assertTextContains("Door doesn't close")
            .assertTextContains("80,000 VND")
            .assertTextContains("Completed")
        composeRule.onNodeWithText("Ceiling fan")
            .assertTextContains("Spins slowly")
            .assertTextContains("Not specified")
        composeRule.onNodeWithText("Total Repair Cost").assertIsDisplayed()
        composeRule.onNodeWithText("140,000 VND").assertIsDisplayed()
        composeRule.onNodeWithText("Includes estimates").assertIsDisplayed()
        composeRule.onNodeWithText("1 cost not specified").assertIsDisplayed()
    }

    @Test
    fun rowsDoNotShowARoomAndCannotBeOpened() {
        show(content)

        composeRule.onNodeWithText("Room key").assertHasNoClickAction()
        composeRule.onNodeWithText("·", substring = true).assertDoesNotExist()
    }

    @Test
    fun reportIssueAndTabsTriggerTheirCallbacks() {
        show(content)

        composeRule.onNodeWithText("Report Issue").performClick()
        composeRule.onNodeWithText("Home").performClick()

        assertEquals(1, reportIssueClicks)
        assertEquals(listOf(TenantTab.HOME), selectedTabs)
    }

    @Test
    fun emptyListStillOffersReportIssue() {
        show(TenantMaintenanceListUiState.Empty)

        composeRule.onNodeWithText("No maintenance requests yet.").assertIsDisplayed()
        composeRule.onNodeWithText("Report Issue").performClick()

        assertEquals(1, reportIssueClicks)
    }

    @Test
    fun withoutALinkedRoomThereIsNothingToReport() {
        show(TenantMaintenanceListUiState.NoLinkedRoom)

        composeRule.onNodeWithText("No room is linked to your account yet.").assertIsDisplayed()
        composeRule.onNodeWithText("Report Issue").assertDoesNotExist()
    }

    @Test
    fun errorCanBeRetried() {
        show(TenantMaintenanceListUiState.Error)

        composeRule.onNodeWithText("Could not load maintenance requests.").assertIsDisplayed()
        composeRule.onNodeWithText("Try Again").performClick()

        assertEquals(1, retryClicks)
    }

    @Test
    fun loadingShowsAnIndicator() {
        show(TenantMaintenanceListUiState.Loading)

        composeRule.onNodeWithContentDescription("Loading").assertIsDisplayed()
    }

    @Test
    fun largestTextStillShowsTheTotal() {
        show(content, fontScale = 2f)

        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasText("Total Repair Cost"))

        composeRule.onNodeWithText("140,000 VND").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("1 cost not specified").assertIsDisplayed()
    }

    private fun show(uiState: TenantMaintenanceListUiState, fontScale: Float = 1f) {
        composeRule.setContent {
            val density = Density(LocalDensity.current.density, fontScale)
            CompositionLocalProvider(LocalDensity provides density) {
                RentalAppTheme {
                    TenantMaintenanceListContent(
                        uiState = uiState,
                        onReportIssueClick = { reportIssueClicks++ },
                        onRetryClick = { retryClicks++ },
                        onTabSelected = { selectedTabs += it }
                    )
                }
            }
        }
    }

    private val content = TenantMaintenanceListUiState.Content(
        requests = listOf(
            MaintenanceRequestRowUi(
                id = "key",
                itemName = "Room key",
                description = "Lost 1 key",
                status = MaintenanceStatus.PENDING,
                cost = MaintenanceCost(60_000, isEstimate = true)
            ),
            MaintenanceRequestRowUi(
                id = "fridge",
                itemName = "Mini fridge",
                description = "Door doesn't close",
                status = MaintenanceStatus.COMPLETED,
                cost = MaintenanceCost(80_000, isEstimate = false)
            ),
            MaintenanceRequestRowUi(
                id = "fan",
                itemName = "Ceiling fan",
                description = "Spins slowly",
                status = MaintenanceStatus.PENDING,
                cost = null
            )
        ),
        totalCost = MaintenanceTotalCost(
            amount = 140_000,
            includesEstimates = true,
            unspecifiedCount = 1
        )
    )
}
