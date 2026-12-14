## Cart screen behavior and layout

- id: cart-screen-behavior-and-layout-20261214-025301
- type: architecture_decision
- status: active
- platform: android
- area: cart
- date: 2026-12-14
- verified: 2026-12-14

### Decision
- **Route:** `Cart`, its own type-safe destination, full screen on every size, opened from the cart button in the catalog's top bar.
- **Lines:** photo, title (2 lines), unit price, stepper, subtotal and delete. A line does not open the product detail in v1.0.0.
- **Summary:** units, total in pesos and the rate that priced them ("USD 1 = ARS 1,641.00 · Balanz", or "Reference rate: …"), no retry. Under 600 dp wide it is fixed under the lines; from 600 dp it is a panel beside them (tablets, phones in landscape, split screen), 360 dp wide or 40% of the window when that is less, so a window just past 600 dp still leaves each line room for its stepper. In a narrow panel the total goes under its label.
- **Removing:** `−` at one unit takes the product out. Deleting a line (its button, or `−` at one unit) is immediate and offers "Undo" in a long snackbar, which restores the line with its units and its place. "Clear" is a text button in the top bar, hidden when the cart is empty, and asks in a dialog.
- **Buy** is enabled and says "Buying arrives in the next version". Checkout is v1.1.0.
- **Empty cart:** a message and "Browse the catalog", which goes back.
- **Unavailable products** (discontinued in the catalog): the line stays, greyed, with "No longer available", no price and only delete; it is out of the total, and a notice above the lines counts these products.
- **The top bar's cart button:** its badge counts the units that can be bought. While a product is unavailable, a red warning badge shows on the icon's other corner, and TalkBack reads both in the button's label.
- **Adding** shows no snackbar: the badges change, and a live region reads the new count ("2 in the cart"). The stepper's buttons name the product ("Remove one unit of Backpack").

### Reason
A fixed 360 dp panel left the lines' text column (window − 560) dp wide, and the stepper needs 128 dp: between 600 and 687 dp the `+` button got no width at all (found in review; `CartScreenTest` checks the steppers and the total at 600 dp).

The design session put the warning next to the count, in one badge. At the end of the top bar that badge grew past the screen's edge (seen in the screenshots), so the warning got its own badge. `CartControlsTest` checks both stay on a Pixel 7's screen with "99+" and a warning.

### Decided by
The user, on 2026-12-13, in the cart's design session and the plan's review, accepting Claude's recommendations. The warning's own badge was Claude's fix after the screenshots.

### Files
- app/src/main/kotlin/com/rosenlabs/shelf/feature/cart/presentation/screen/CartScreen.kt
- app/src/main/kotlin/com/rosenlabs/shelf/feature/cart/presentation/screen/CartLines.kt
- app/src/main/kotlin/com/rosenlabs/shelf/feature/cart/presentation/screen/CartViewModel.kt
- app/src/main/kotlin/com/rosenlabs/shelf/feature/cart/presentation/controls/CartControls.kt
