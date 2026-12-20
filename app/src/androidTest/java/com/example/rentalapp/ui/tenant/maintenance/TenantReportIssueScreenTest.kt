package com.example.rentalapp.ui.tenant.maintenance

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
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
import com.example.rentalapp.data.model.MaintenanceStatus
import com.example.rentalapp.data.model.RoomItem
import com.example.rentalapp.data.repository.InMemoryMaintenanceRepository
import com.example.rentalapp.data.repository.SampleRoomItemRepository
import com.example.rentalapp.data.repository.SampleRoomNumberRepository
import com.example.rentalapp.data.repository.TenantRoomRepository
import com.example.rentalapp.ui.maintenance.ReportedItem
import com.example.rentalapp.ui.maintenance.RoomItemsUi
import com.example.rentalapp.ui.theme.RentalAppTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TenantReportIssueScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val repository = InMemoryMaintenanceRepository(initialRequests = emptyList())
    private var backClicks = 0
    private var retryClicks = 0
    private var itemRetryClicks = 0
    private var submittedRequests = 0

    @Test
    fun fillingTheFormSubmitsAPendingRequestForTheTenantsRoom() {
        showWithViewModel()
        composeRule.onNodeWithText("P.203").assertIsDisplayed()

        choose("Select an item", "Ceiling fan")
        type("Describe the problem", "Makes a loud noise")
        clickSubmitRequest()
        composeRule.waitForIdle()

        assertEquals(1, submittedRequests)
        assertEquals(0, backClicks)
        val saved = storedRequests().single()
        assertEquals(MaintenanceStatus.PENDING, saved.status)
        assertEquals("room-203", saved.roomId)
        assertEquals("Ceiling fan", saved.itemName)
        assertEquals(null, saved.itemCondition)
        assertEquals(null, saved.estimatedCost)
        assertEquals("Makes a loud noise", saved.description)
    }

    @Test
    fun submittingAnEmptyFormShowsTheFieldErrors() {
        showWithViewModel()

        clickSubmitRequest()

        listOf("Item or category is required", "Description is required").forEach {
            composeRule.onNodeWithText(it).performScrollTo().assertIsDisplayed()
        }
        assertEquals(0, submittedRequests)
        assertTrue(storedRequests().isEmpty())
    }

    @Test
    fun onlyTheTenantsRoomItemsCanBeChosen() {
        showWithViewModel()

        composeRule.onNodeWithText("Select an item").performClick()

        composeRule.onNodeWithText("Ceiling fan").assertIsDisplayed()
        composeRule.onNodeWithText("Other").assertIsDisplayed()
        composeRule.onNodeWithText("Rice cooker").assertDoesNotExist()
    }

    @Test
    fun anotherItemNeedsAName() {
        showWithViewModel()
        composeRule.onNodeWithText("Item name").assertDoesNotExist()
        choose("Select an item", "Other")

        clickSubmitRequest()
        composeRule.onNodeWithText("Item name is required").performScrollTo().assertIsDisplayed()

        type("e.g. Window latch", "Door lock")
        composeRule.onNodeWithText("Item name is required").assertDoesNotExist()
    }

    @Test
    fun leavingWithUnsavedInputAsksFirst() {
        showWithViewModel()
        type("Describe the problem", "Makes a loud noise")

        composeRule.onNodeWithContentDescription("Go back").performClick()
        composeRule.onNodeWithText("Keep Editing").performClick()
        assertEquals(0, backClicks)
        composeRule.onNodeWithText("Makes a loud noise").assertExists()

        composeRule.onNodeWithContentDescription("Go back").performClick()
        composeRule.onNodeWithText("Discard").performClick()
        assertEquals(1, backClicks)
        assertTrue(storedRequests().isEmpty())
    }

    @Test
    fun leavingAnUntouchedFormDoesNotAsk() {
        show(TenantReportIssueUiState.Content(room))

        composeRule.onNodeWithContentDescription("Go back").performClick()

        assertEquals(1, backClicks)
    }

    @Test
    fun nothingCanBeChangedWhileSaving() {
        show(filled.copy(isSaving = true))

        composeRule.onNodeWithText("Submit Request").assertDoesNotExist()
        listOf("Ceiling fan", "Makes a loud noise").forEach {
            composeRule.onNodeWithText(it).assertIsNotEnabled()
        }
        composeRule.onNodeWithContentDescription("Go back").performClick()
        assertEquals(0, backClicks)
    }

    @Test
    fun aFailedSubmitKeepsTheInputAndCanBeRepeated() {
        show(filled.copy(saveError = DataError.NOT_FOUND))

        composeRule.onNodeWithText("Could not save. Please try again.").assertIsDisplayed()
        composeRule.onNodeWithText("Makes a loud noise").assertExists()
        composeRule.onNodeWithText("Submit Request").assertIsEnabled()
    }

    @Test
    fun itemsThatFailToLoadCanBeRetried() {
        show(TenantReportIssueUiState.Content(room, items = RoomItemsUi.Error))

        composeRule.onNodeWithText("Could not load this room's items.").assertIsDisplayed()
        composeRule.onNodeWithText("Try Again").performClick()

        assertEquals(1, itemRetryClicks)
    }

    @Test
    fun loadingShowsAnIndicator() {
        show(TenantReportIssueUiState.Loading)

        composeRule.onNodeWithContentDescription("Loading").assertIsDisplayed()
        composeRule.onNodeWithText("Submit Request").assertDoesNotExist()
    }

    @Test
    fun errorCanBeRetried() {
        show(TenantReportIssueUiState.Error)

        composeRule.onNodeWithText("Could not load your room.").assertIsDisplayed()
        composeRule.onNodeWithText("Try Again").performClick()

        assertEquals(1, retryClicks)
    }

    @Test
    fun withoutALinkedRoomThereIsNoForm() {
        show(TenantReportIssueUiState.NoLinkedRoom)

        composeRule.onNodeWithText("No room is linked to your account yet.").assertIsDisplayed()
        composeRule.onNodeWithText("Submit Request").assertDoesNotExist()
    }

    @Test
    fun largestTextStillReachesEveryField() {
        show(filled, fontScale = 2f)

        listOf("P.203", "Ceiling fan", "Makes a loud noise").forEach {
            composeRule.onNodeWithText(it).performScrollTo().assertIsDisplayed()
        }
        composeRule.onNodeWithText("Submit Request").assertIsDisplayed()
    }

    @Test
    fun inAShortWindowARejectedSubmitScrollsToTheFirstError() {
        val shortWindow = object : WindowInfo {
            override val isWindowFocused = true
            override val containerSize = IntSize(width = 800, height = 400)
        }
        showWithViewModel(fontScale = 2f, windowInfo = shortWindow)
        type("Describe the problem", "Makes a loud noise")

        composeRule.onNodeWithText("Submit Request").performScrollTo().performClick()

        composeRule.onNodeWithText("Item or category is required").assertIsDisplayed()
    }

    private fun choose(placeholder: String, option: String) {
        composeRule.onNodeWithText(placeholder).performScrollTo().performClick()
        composeRule.onNodeWithText(option).performClick()
    }

    private fun type(placeholder: String, text: String) {
        composeRule.onNodeWithText(placeholder).performScrollTo().performTextInput(text)
    }

    /** Doesn't tap a position, because the opening keyboard still moves the button. */
    private fun clickSubmitRequest() {
        composeRule.onNodeWithText("Submit Request")
            .performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun storedRequests() = runBlocking { repository.observeRequests().first() }

    private fun showWithViewModel(fontScale: Float = 1f, windowInfo: WindowInfo? = null) {
        val tenantRoom = object : TenantRoomRepository {
            override fun observeTenantRoomId() = flowOf<String?>("room-203")
        }
        val viewModel = TenantReportIssueViewModel(
            SavedStateHandle(),
            repository,
            tenantRoom,
            SampleRoomNumberRepository(),
            SampleRoomItemRepository()
        )
        composeRule.setContent {
            CompositionLocalProvider(
                LocalWindowInfo provides (windowInfo ?: LocalWindowInfo.current),
                LocalDensity provides Density(LocalDensity.current.density, fontScale)
            ) {
                RentalAppTheme {
                    TenantReportIssueScreen(
                        onBackClick = { backClicks++ },
                        onSubmitSuccess = { submittedRequests++ },
                        viewModel = viewModel
                    )
                }
            }
        }
    }

    private fun show(uiState: TenantReportIssueUiState, fontScale: Float = 1f) {
        composeRule.setContent {
            val density = Density(LocalDensity.current.density, fontScale)
            CompositionLocalProvider(LocalDensity provides density) {
                RentalAppTheme {
                    TenantReportIssueContent(
                        uiState = uiState,
                        onBackClick = { backClicks++ },
                        onRetryClick = { retryClicks++ },
                        onRetryItemsClick = { itemRetryClicks++ },
                        onFormChange = {},
                        onSubmitRequestClick = {}
                    )
                }
            }
        }
    }

    private val room = TenantRoomUi(id = "room-203", number = "P.203")

    private val fan = RoomItem(id = "fan", name = "Ceiling fan")

    private val filled = TenantReportIssueUiState.Content(
        room = room,
        items = RoomItemsUi.Loaded(listOf(fan)),
        form = TenantReportIssueForm(
            item = ReportedItem.InRoom(fan),
            description = "Makes a loud noise"
        )
    )
}
