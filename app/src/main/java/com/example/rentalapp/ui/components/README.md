# Shared UI components

Owner: Nam. Reusable UI for every screen. Do not copy these into a module.

| File | Component | Use |
| --- | --- | --- |
| `AppTopBar.kt` | `AppTopBar` | Blue 64dp header: title, optional back arrow, action slot |
| `AppBottomBar.kt` | `LandlordBottomBar`, `TenantBottomBar` | Role tabs with callback, no NavController |
| `AppButtons.kt` | `PrimaryButton`, `SecondaryButton`, `DestructiveButton` | Shared buttons; all support `enabled` and `isLoading` |
| `AppTextField.kt` | `AppTextField` | Label above the field, error below, 56dp high |
| `AppDropdown.kt` | `AppDropdown` | Read-only field plus menu |
| `ScreenPlaceholder.kt` | `ScreenPlaceholder` | Temporary; not an application screen |

Rules:

- Pass navigation callbacks, not a `NavController`.
- Take colors, text styles and sizes from `ui/theme`; do not hard-code them.
- Put user-facing text in `strings.xml`.
- Add a `@Preview` when you change a component.

Not built yet: `StatusBadge`, `InfoCard`, `SummaryCard`, `ListItemRow`,
`FilterChipRow`, `ConfirmationDialog`, `EmptyState`, `LoadingIndicator`,
`ErrorState`.
