package com.example.rentalapp.ui.landlord.maintenance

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
import com.example.rentalapp.data.model.ItemCondition
import com.example.rentalapp.data.model.MaintenanceStatus
import com.example.rentalapp.data.model.RoomItem
import com.example.rentalapp.data.repository.InMemoryMaintenanceRepository
import com.example.rentalapp.data.repository.SampleRoomItemRepository
import com.example.rentalapp.data.repository.SampleRoomNumberRepository
import com.example.rentalapp.ui.maintenance.ReportedItem
import com.example.rentalapp.ui.maintenance.RoomItemsUi
import com.example.rentalapp.ui.theme.RentalAppTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LandlordReportIssueScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val repository = InMemoryMaintenanceRepository(initialRequests = emptyList())
    private var backClicks = 0
    private var retryClicks = 0
    private var itemRetryClicks = 0
    private var savedReports = 0

    @Test
    fun fillingTheFormSavesAPendingReportAndReportsSuccess() {
        showWithViewModel()

        choose("Select a room", "P.203")
        choose("Select an item", "Ceiling fan")
        choose("Select", "Damaged")
        type("Not specified", "50000")
        type("Describe the problem", "Makes a loud noise")
        clickSaveReport()
        composeRule.waitForIdle()

        assertEquals(1, savedReports)
        assertEquals(0, backClicks)
        val saved = storedRequests().single()
        assertEquals(MaintenanceStatus.PENDING, saved.status)
        assertEquals("room-203", saved.roomId)
        assertEquals("Ceiling fan", saved.itemName)
        assertEquals(ItemCondition.DAMAGED, saved.itemCondition)
        assertEquals(50_000L, saved.estimatedCost)
        assertEquals("Makes a loud noise", saved.description)
    }

    @Test
    fun savingAnEmptyFormShowsTheFieldErrors() {
        showWithViewModel()

        clickSaveReport()

        listOf(
            "Room is required",
            "Item or category is required",
            "Condition is required",
            "Description is required"
        ).forEach { composeRule.onNodeWithText(it).performScrollTo().assertIsDisplayed() }
        assertEquals(0, savedReports)
        assertTrue(storedRequests().isEmpty())
    }

    @Test
    fun theItemsBelongToTheChosenRoom() {
        showWithViewModel()
        composeRule.onNodeWithText("Select a room first").assertIsNotEnabled()

        choose("Select a room", "P.201")
        composeRule.onNodeWithText("Select an item").performClick()

        composeRule.onNodeWithText("Rice cooker").assertIsDisplayed()
        composeRule.onNodeWithText("Ceiling fan").assertDoesNotExist()
    }

    @Test
    fun anotherItemNeedsAName() {
        showWithViewModel()
        composeRule.onNodeWithText("Item name").assertDoesNotExist()
        choose("Select a room", "P.203")
        choose("Select an item", "Other")

        clickSaveReport()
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
        show(LandlordReportIssueUiState.Content(rooms))

        composeRule.onNodeWithContentDescription("Go back").performClick()

        assertEquals(1, backClicks)
    }

    @Test
    fun nothingCanBeChangedWhileSaving() {
        show(filled.copy(isSaving = true))

        composeRule.onNodeWithText("Save Report").assertDoesNotExist()
        listOf("P.203", "Ceiling fan", "Damaged", "50000", "Makes a loud noise").forEach {
            composeRule.onNodeWithText(it).assertIsNotEnabled()
        }
        composeRule.onNodeWithContentDescription("Go back").performClick()
        assertEquals(0, backClicks)
    }

    @Test
    fun aFailedSaveKeepsTheInputAndCanBeRepeated() {
        show(filled.copy(saveError = DataError.NOT_FOUND))

        composeRule.onNodeWithText("Could not save. Please try again.").assertIsDisplayed()
        composeRule.onNodeWithText("Makes a loud noise").assertExists()
        composeRule.onNodeWithText("Save Report").assertIsEnabled()
    }

    @Test
    fun itemsThatFailToLoadCanBeRetried() {
        show(
            LandlordReportIssueUiState.Content(
                rooms = rooms,
                items = RoomItemsUi.Error,
                form = ReportIssueForm(roomId = "room-203")
            )
        )

        composeRule.onNodeWithText("Could not load this room's items.").assertIsDisplayed()
        composeRule.onNodeWithText("Try Again").performClick()

        assertEquals(1, itemRetryClicks)
    }

    @Test
    fun loadingShowsAnIndicator() {
        show(LandlordReportIssueUiState.Loading)

        composeRule.onNodeWithContentDescription("Loading").assertIsDisplayed()
        composeRule.onNodeWithText("Save Report").assertDoesNotExist()
    }

    @Test
    fun errorCanBeRetried() {
        show(LandlordReportIssueUiState.Error)

        composeRule.onNodeWithText("Could not load the rooms.").assertIsDisplayed()
        composeRule.onNodeWithText("Try Again").performClick()

        assertEquals(1, retryClicks)
    }

    @Test
    fun withoutRoomsThereIsNoForm() {
        show(LandlordReportIssueUiState.NoRooms)

        composeRule.onNodeWithText("Add a room before you report an issue.").assertIsDisplayed()
        composeRule.onNodeWithText("Save Report").assertDoesNotExist()
    }

    @Test
    fun largestTextStillReachesEveryField() {
        show(filled, fontScale = 2f)

        listOf("P.203", "Ceiling fan", "Damaged", "50000", "Makes a loud noise").forEach {
            composeRule.onNodeWithText(it).performScrollTo().assertIsDisplayed()
        }
        composeRule.onNodeWithText("Save Report").assertIsDisplayed()
    }

    @Test
    fun inAShortWindowARejectedSaveScrollsToTheFirstError() {
        val shortWindow = object : WindowInfo {
            override val isWindowFocused = true
            override val containerSize = IntSize(width = 800, height = 400)
        }
        showWithViewModel(fontScale = 2f, windowInfo = shortWindow)

        composeRule.onNodeWithText("Save Report").performScrollTo().performClick()

        composeRule.onNodeWithText("Room is required").assertIsDisplayed()
    }

    private fun choose(placeholder: String, option: String) {
        composeRule.onNodeWithText(placeholder).performScrollTo().performClick()
        composeRule.onNodeWithText(option).performClick()
    }

    private fun type(placeholder: String, text: String) {
        composeRule.onNodeWithText(placeholder).performScrollTo().performTextInput(text)
    }

    /** Doesn't tap a position, because the opening keyboard still moves the button. */
    private fun clickSaveReport() {
        composeRule.onNodeWithText("Save Report").performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun storedRequests() = runBlocking { repository.observeRequests().first() }

    private fun showWithViewModel(fontScale: Float = 1f, windowInfo: WindowInfo? = null) {
        val viewModel = LandlordReportIssueViewModel(
            SavedStateHandle(),
            repository,
            SampleRoomNumberRepository(),
            SampleRoomItemRepository()
        )
        composeRule.setContent {
            CompositionLocalProvider(
                LocalWindowInfo provides (windowInfo ?: LocalWindowInfo.current),
                LocalDensity provides Density(LocalDensity.current.density, fontScale)
            ) {
                RentalAppTheme {
                    LandlordReportIssueScreen(
                        onBackClick = { backClicks++ },
                        onSaveSuccess = { savedReports++ },
                        viewModel = viewModel
                    )
                }
            }
        }
    }

    private fun show(uiState: LandlordReportIssueUiState, fontScale: Float = 1f) {
        composeRule.setContent {
            val density = Density(LocalDensity.current.density, fontScale)
            CompositionLocalProvider(LocalDensity provides density) {
                RentalAppTheme {
                    LandlordReportIssueContent(
                        uiState = uiState,
                        onBackClick = { backClicks++ },
                        onRetryClick = { retryClicks++ },
                        onRetryItemsClick = { itemRetryClicks++ },
                        onFormChange = {},
                        onSaveReportClick = {}
                    )
                }
            }
        }
    }

    private val rooms = listOf(RoomOptionUi(id = "room-203", number = "P.203"))

    private val fan = RoomItem(id = "fan", name = "Ceiling fan")

    private val filled = LandlordReportIssueUiState.Content(
        rooms = rooms,
        items = RoomItemsUi.Loaded(listOf(fan)),
        form = ReportIssueForm(
            roomId = "room-203",
            item = ReportedItem.InRoom(fan),
            condition = ItemCondition.DAMAGED,
            estimatedCost = "50000",
            description = "Makes a loud noise"
        )
    )
}
