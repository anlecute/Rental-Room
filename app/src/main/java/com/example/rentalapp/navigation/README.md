# Navigation

[Page.kt](Page.kt) declares destinations and their argument names.
[RentalWorkspace.kt](../ui/landlord/rooms/RentalWorkspace.kt) owns the Compose
NavHost and starts on Dashboard. Landlord tabs return to the dashboard stack.
Tenant tabs share the selected room and rental IDs and return to Tenant Home.
Opening a child pushes a destination. Back pops it. Form callbacks handle unsaved edits.

Only IDs and the ISO reading period travel in routes. Pass callbacks to screen components.
Tenant View is a local demo and provides no account authentication.
