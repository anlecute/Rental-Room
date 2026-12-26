# Shared UI components

Owner: Nam. Reusable UI for every screen. Do not copy these into a module.

| File | Component | Use |
| --- | --- | --- |
| `AppTopBar.kt` | `AppTopBar` | Blue 64dp header: title, optional back arrow, action slot |
| `AppBottomBar.kt` | `LandlordBottomBar`, `TenantBottomBar` | Role tabs with callback, no NavController |
| `AppButtons.kt` | `PrimaryButton`, `SecondaryButton`, `DestructiveButton` | Shared buttons; all support `enabled` and `isLoading` |
| `AppTextField.kt` | `AppTextField` | Label above the field, error below, 56dp high; `minLines` for a taller one |
| `AppDropdown.kt` | `AppDropdown` | Read-only field plus menu |
| `StatusBadge.kt` | `StatusBadge` | Status pill; `StatusTone` sets the colors |
| `ScreenStates.kt` | `LoadingIndicator`, `EmptyState`, `ErrorState` | Full-size screen states; `ErrorState` has a Try Again button |
| `DiscardChanges.kt` | `rememberFormBack` | Back action of a form; asks "Discard changes?" when there are unsaved edits |
| `MoneyFormat.kt` | `formatVnd` | Formats a `Long` as `3,574,500 VND` |
| `DateFormat.kt` | `formatDate` | Formats an `Instant` as `dd/MM/yyyy` |
| `ScreenPlaceholder.kt` | `ScreenPlaceholder` | Temporary; not an application screen |

Rules:

- Pass navigation callbacks, not a `NavController`.
- Take colors, text styles and sizes from `ui/theme`; do not hard-code them.
- Put user-facing text in `strings.xml`.
- Add a `@Preview` when you change a component.

[SharedCards.kt](SharedCards.kt) contains `InfoCard` for titled sections, `SummaryCard`
for overview metrics, `ListItemRow` for clickable list content, `FilterChipRow` for
scrollable filters, and `ConfirmationDialog` for actions that require confirmation.
