package com.example.rentalapp.ui.landlord.maintenance

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.SavedStateHandle
import com.example.rentalapp.data.model.DataError
import com.example.rentalapp.data.model.ItemCondition
import com.example.rentalapp.data.model.MaintenanceRequest
import com.example.rentalapp.data.model.MaintenanceStatus
import com.example.rentalapp.data.repository.InMemoryMaintenanceRepository
import com.example.rentalapp.data.repository.SampleRoomNumberRepository
import com.example.rentalapp.ui.theme.RentalAppTheme
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MaintenanceDetailsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val repository = InMemoryMaintenanceRepository(initialRequests = listOf(cooker))
    private var backClicks = 0
    private var retryClicks = 0
    private var updates = 0

    @Test
    fun updatingTheStatusAndCostSavesThemAndReportsSuccess() {
        showWithViewModel()
        composeRule.onNodeWithText("Update Request").assertIsNotEnabled()

        composeRule.onNodeWithText("Pending").performScrollTo().performClick()
        composeRule.onNodeWithText("Completed").performClick()
        costField().performScrollTo().performTextInput("80000")
        clickUpdateRequest()
        composeRule.waitForIdle()

        assertEquals(1, updates)
        assertEquals(0, backClicks)
        val saved = storedRequest()
        assertEquals(MaintenanceStatus.COMPLETED, saved.status)
        assertEquals(80_000L, saved.actualCost)
    }

    @Test
    fun anInvalidCostShowsAFieldErrorAndSavesNothing() {
        showWithViewModel()

        costField().performScrollTo().performTextInput("-5")
        clickUpdateRequest()

        composeRule.onNodeWithText("Enter a valid amount of 0 or more")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("-5").assertExists()
        assertEquals(0, updates)
        assertEquals(cooker, storedRequest())
    }

    @Test
    fun leavingWithUnsavedEditsAsksFirst() {
        showWithViewModel()
        costField().performScrollTo().performTextInput("80000")

        composeRule.onNodeWithContentDescription("Go back").performClick()
        composeRule.onNodeWithText("Keep Editing").performClick()
        assertEquals(0, backClicks)
        composeRule.onNodeWithText("80000").assertExists()

        composeRule.onNodeWithContentDescription("Go back").performClick()
        composeRule.onNodeWithText("Discard").performClick()
        assertEquals(1, backClicks)
        assertEquals(cooker, storedRequest())
    }

    @Test
    fun theRequestInformationIsShown() {
        show(content)

        composeRule.onNodeWithText("Room").assertTextContains("P.201")
        composeRule.onNodeWithText("Item / Category").assertTextContains("Rice cooker")
        composeRule.onNodeWithText("Condition").assertTextContains("Damaged")
        composeRule.onNodeWithText("Description").assertTextContains("Doesn't turn on")
        composeRule.onNodeWithText("Estimated cost").assertTextContains("50,000 VND")
        composeRule.onNodeWithText("Created date").assertTextContains("02/12/2026")
    }

    @Test
    fun missingDetailsAreNotSpecified() {
        val request =
            content.request.copy(roomNumber = null, itemCondition = null, estimatedCost = null)
        show(content.copy(request = request))

        composeRule.onNodeWithText("Room").assertTextContains("Unknown room")
        composeRule.onNodeWithText("Condition").assertTextContains("Not specified")
        composeRule.onNodeWithText("Estimated cost").assertTextContains("Not specified")
    }

    @Test
    fun nothingCanBeChangedWhileSaving() {
        show(content.copy(form = editedForm, isSaving = true))

        composeRule.onNodeWithText("Update Request").assertDoesNotExist()
        composeRule.onNodeWithText("80000").assertIsNotEnabled()
        composeRule.onNodeWithText("New cord").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Go back").performClick()
        assertEquals(0, backClicks)
    }

    @Test
    fun aFailedSaveKeepsTheInputAndCanBeRepeated() {
        show(content.copy(form = editedForm, saveError = DataError.NOT_FOUND))

        composeRule.onNodeWithText("This maintenance request no longer exists.").assertIsDisplayed()
        composeRule.onNodeWithText("80000").assertExists()
        composeRule.onNodeWithText("Update Request").assertIsEnabled()
    }

    @Test
    fun loadingShowsAnIndicator() {
        show(MaintenanceDetailsUiState.Loading)

        composeRule.onNodeWithContentDescription("Loading").assertIsDisplayed()
        composeRule.onNodeWithText("Update Request").assertDoesNotExist()
    }

    @Test
    fun errorCanBeRetried() {
        show(MaintenanceDetailsUiState.Error)

        composeRule.onNodeWithText("Could not load this maintenance request.").assertIsDisplayed()
        composeRule.onNodeWithText("Try Again").performClick()

        assertEquals(1, retryClicks)
    }

    @Test
    fun aMissingRequestOffersOnlyTheWayBack() {
        show(MaintenanceDetailsUiState.NotFound)

        composeRule.onNodeWithText("This maintenance request no longer exists.").assertIsDisplayed()
        composeRule.onNodeWithText("Try Again").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Go back").performClick()

        assertEquals(1, backClicks)
    }

    @Test
    fun largestTextStillReachesEveryField() {
        show(content.copy(form = editedForm), fontScale = 2f)

        composeRule.onNodeWithText("Created date").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("80000").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("New cord").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Update Request").assertIsDisplayed()
    }

    @Test
    fun inAShortWindowTheButtonScrollsWithTheForm() {
        val shortWindow = object : WindowInfo {
            override val isWindowFocused = true
            override val containerSize = IntSize(width = 800, height = 400)
        }
        composeRule.setContent {
            CompositionLocalProvider(
                LocalWindowInfo provides shortWindow,
                LocalDensity provides Density(1f)
            ) {
                RentalAppTheme { Details(content.copy(form = editedForm)) }
            }
        }

        composeRule.onNodeWithText("Update Request").performScrollTo().assertIsDisplayed()
    }

    /** Doesn't tap a position, because the opening keyboard still moves the button. */
    private fun clickUpdateRequest() {
        composeRule.onNodeWithText(
            "Update Request"
        ).performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun costField() = composeRule.onNode(hasSetTextAction() and hasText("Not specified"))

    private fun storedRequest() = runBlocking { repository.observeRequests().first().single() }

    private fun showWithViewModel() {
        val viewModel =
            MaintenanceDetailsViewModel(
                cooker.id,
                SavedStateHandle(),
                repository,
                SampleRoomNumberRepository()
            )
        composeRule.setContent {
            RentalAppTheme {
                MaintenanceDetailsScreen(
                    requestId = cooker.id,
                    onBackClick = { backClicks++ },
                    onUpdateSuccess = { updates++ },
                    viewModel = viewModel
                )
            }
        }
    }

    private fun show(uiState: MaintenanceDetailsUiState, fontScale: Float = 1f) {
        composeRule.setContent {
            val density = Density(LocalDensity.current.density, fontScale)
            CompositionLocalProvider(LocalDensity provides density) {
                RentalAppTheme { Details(uiState) }
            }
        }
    }

    @Composable
    private fun Details(uiState: MaintenanceDetailsUiState) {
        MaintenanceDetailsContent(
            uiState = uiState,
            onBackClick = { backClicks++ },
            onRetryClick = { retryClicks++ },
            onStatusChange = {},
            onActualCostChange = {},
            onResolutionNotesChange = {},
            onUpdateRequestClick = {}
        )
    }

    private val content = MaintenanceDetailsUiState.Content(
        request = MaintenanceRequestInfoUi(
            roomNumber = "P.201",
            itemName = "Rice cooker",
            itemCondition = ItemCondition.DAMAGED,
            description = "Doesn't turn on",
            estimatedCost = 50_000,
            createdAt = Instant.parse("2026-12-02T12:00:00Z")
        ),
        savedForm = MaintenanceUpdateForm(MaintenanceStatus.PENDING, "", "")
    )

    private val editedForm =
        MaintenanceUpdateForm(MaintenanceStatus.COMPLETED, "80000", "New cord")
}

private val cooker = MaintenanceRequest(
    id = "cooker",
    roomId = "room-201",
    itemId = null,
    itemName = "Rice cooker",
    itemCondition = ItemCondition.DAMAGED,
    description = "Doesn't turn on",
    createdAt = Instant.parse("2026-12-02T12:00:00Z")
)
