package com.example.rentalapp.ui.landlord.maintenance

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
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
import com.example.rentalapp.ui.components.LandlordTab
import com.example.rentalapp.ui.maintenance.MaintenanceCost
import com.example.rentalapp.ui.maintenance.MaintenanceRequestRowUi
import com.example.rentalapp.ui.maintenance.MaintenanceTotalCost
import com.example.rentalapp.ui.theme.RentalAppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LandlordMaintenanceListScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val clickedRequests = mutableListOf<String>()
    private val selectedTabs = mutableListOf<LandlordTab>()
    private var reportIssueClicks = 0
    private var retryClicks = 0

    @Test
    fun listShowsEachRequestWithItsRoomStatusAndCost() {
        show(content)

        composeRule.onNodeWithText("Room key")
            .assertTextContains("P.203 · Lost 1 key")
            .assertTextContains("Est. 60,000 VND")
            .assertTextContains("Pending")
        composeRule.onNodeWithText("Mini fridge")
            .assertTextContains("P.101 · Door doesn't close")
            .assertTextContains("80,000 VND")
            .assertTextContains("Completed")
        composeRule.onNodeWithText("Rice cooker")
            .assertTextContains("Unknown room · Doesn't turn on")
            .assertTextContains("Not specified")
        composeRule.onNodeWithText("Total Repair Cost").assertIsDisplayed()
        composeRule.onNodeWithText("140,000 VND").assertIsDisplayed()
        composeRule.onNodeWithText("Includes estimates").assertIsDisplayed()
        composeRule.onNodeWithText("1 cost not specified").assertIsDisplayed()
    }

    @Test
    fun totalOfActualCostsHasNoScopeNote() {
        val total = MaintenanceTotalCost(80_000, includesEstimates = false, unspecifiedCount = 0)
        show(content.copy(totalCost = total))

        composeRule.onNodeWithText("Total Repair Cost").assertIsDisplayed()
        composeRule.onNodeWithText("Includes estimates").assertDoesNotExist()
        composeRule.onNodeWithText("not specified", substring = true).assertDoesNotExist()
    }

    @Test
    fun largeTextKeepsTheNameCostAndStatusVisible() {
        val fridge = content.requests.first { it.id == "fridge" }
        val expensive = fridge.copy(cost = MaintenanceCost(1_234_567_890, isEstimate = false))
        show(content.copy(requests = listOf(expensive), totalCost = null), fontScale = 1.3f)

        val name = composeRule.onNodeWithText("Mini fridge", useUnmergedTree = true)
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val cost = composeRule.onNodeWithText("1,234,567,890 VND", useUnmergedTree = true)
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        assertTrue("The cost is below the name", cost.top >= name.bottom)
        composeRule.onNodeWithText("Completed", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun largestTextStillShowsTheTotalAndWhatItCovers() {
        show(content, fontScale = 2f)

        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasText("Total Repair Cost"))

        composeRule.onNodeWithText("140,000 VND").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Includes estimates").assertIsDisplayed()
        composeRule.onNodeWithText("1 cost not specified").assertIsDisplayed()
    }

    @Test
    fun tappingARequestOpensIt() {
        show(content)

        composeRule.onNodeWithText("Mini fridge").performClick()

        assertEquals(listOf("fridge"), clickedRequests)
    }

    @Test
    fun reportIssueAndTabsTriggerTheirCallbacks() {
        show(content)

        composeRule.onNodeWithText("Report Issue").performClick()
        composeRule.onNodeWithText("Rooms").performClick()

        assertEquals(1, reportIssueClicks)
        assertEquals(listOf(LandlordTab.ROOMS), selectedTabs)
    }

    @Test
    fun emptyListStillOffersReportIssue() {
        show(LandlordMaintenanceListUiState.Empty)

        composeRule.onNodeWithText("No maintenance requests yet.").assertIsDisplayed()
        composeRule.onNodeWithText("Report Issue").performClick()

        assertEquals(1, reportIssueClicks)
    }

    @Test
    fun errorCanBeRetried() {
        show(LandlordMaintenanceListUiState.Error)

        composeRule.onNodeWithText("Could not load maintenance requests.").assertIsDisplayed()
        composeRule.onNodeWithText("Try Again").performClick()

        assertEquals(1, retryClicks)
    }

    @Test
    fun loadingShowsAnIndicator() {
        show(LandlordMaintenanceListUiState.Loading)

        composeRule.onNodeWithContentDescription("Loading").assertIsDisplayed()
    }

    private fun show(uiState: LandlordMaintenanceListUiState, fontScale: Float = 1f) {
        composeRule.setContent {
            val density = Density(LocalDensity.current.density, fontScale)
            CompositionLocalProvider(LocalDensity provides density) {
                RentalAppTheme {
                    LandlordMaintenanceListContent(
                        uiState = uiState,
                        onRequestClick = { clickedRequests += it },
                        onReportIssueClick = { reportIssueClicks++ },
                        onRetryClick = { retryClicks++ },
                        onTabSelected = { selectedTabs += it }
                    )
                }
            }
        }
    }

    private val content = LandlordMaintenanceListUiState.Content(
        requests = listOf(
            MaintenanceRequestRowUi(
                id = "key",
                itemName = "Room key",
                roomNumber = "P.203",
                description = "Lost 1 key",
                status = MaintenanceStatus.PENDING,
                cost = MaintenanceCost(60_000, isEstimate = true)
            ),
            MaintenanceRequestRowUi(
                id = "fridge",
                itemName = "Mini fridge",
                roomNumber = "P.101",
                description = "Door doesn't close",
                status = MaintenanceStatus.COMPLETED,
                cost = MaintenanceCost(80_000, isEstimate = false)
            ),
            MaintenanceRequestRowUi(
                id = "cooker",
                itemName = "Rice cooker",
                roomNumber = null,
                description = "Doesn't turn on",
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
