Closes #

## Summary

<!-- What changed and why, in a few lines. -->

## Module

<!-- Rooms & contracts / Dashboard / Inventory / Utilities / Bills / Maintenance / Shared / Tooling -->

## Screenshots / recording

<!-- Required for UI changes. Delete this section otherwise. -->

## Testing

<!-- Which tests were added or updated, and how you checked it manually. -->

## Checklist

- [ ] Branch is named `<issue#>-short-slug` (or `chore/<slug>` for tooling/docs work without an issue), and this PR links its issue (`Closes #N`) if there is one
- [ ] Follows the architecture (UI → ViewModel → repository; no repository calls from composables)
- [ ] Unit tests added/updated for ViewModel, repository and logic; UI test for the main flow
- [ ] `./gradlew ktlintCheck detekt lint testDebugUnitTest :lint-rules:test` passes, and each new suppression has a comment explaining why
- [ ] No disk, database or network work on the main thread
- [ ] Follows the naming conventions in the README
- [ ] No hard-coded user-facing strings, colors or dimensions outside `ui/theme`
- [ ] Changes to shared code (`ui/components`, `ui/theme`, `navigation`, `data`) agreed with the owner
