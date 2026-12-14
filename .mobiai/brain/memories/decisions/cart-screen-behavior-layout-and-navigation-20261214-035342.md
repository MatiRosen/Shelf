## Cart screen behavior, layout and navigation

- id: cart-screen-behavior-layout-and-navigation-20261214-035342
- type: architecture_decision
- status: active
- platform: android
- area: cart
- date: 2026-12-14
- verified: 2026-12-14
- supersedes: cart-screen-behavior-and-layout-20261214-025301

### Decision
- **Route:** `Cart`, its own type-safe destination, full screen on every size, opened from the cart button in the catalog's top bar. The catalog and the cart switch with no transition, also during a back gesture (the predictive transitions are `None` too).
- **Lines:** photo, title (2 lines), unit price, stepper, subtotal and delete. The stepper's buttons take the surface's color, like the catalog card's. A line does not open the product detail in v1.0.0.
- **Summary:** it reads top to bottom on every size: "Total (4 units)", the total in pesos, the rate that priced it ("USD 1 = ARS 1,641.00 · Balanz", or "Reference rate: …", no retry) and the buy button. Under 600 dp wide it is fixed under the lines; from 600 dp it is a panel beside them (tablets, phones in landscape, split screen), 360 dp wide or 40% of the window when that is less, so a window just past 600 dp still leaves each line room for its stepper.
- **Removing:** `−` at one unit takes the product out. Deleting a line (its button, or `−` at one unit) is immediate and offers "Undo" in a long snackbar, which restores the line with its units and its place. The snackbar shows at the bottom of the lines' area, above the summary on a phone and beside the panel on a tablet, so the total and Buy stay in sight and usable; while it shows, the list ends its height higher, so a long cart's last line can scroll out from under it. With no lines left it shows at the screen's bottom. "Clear" is a text button in the top bar, hidden when the cart is empty, and asks in a dialog.
- **Buy** is enabled and says "Buying arrives in the next version". Checkout is v1.1.0.
- **Empty cart:** a message and "Browse the catalog", which goes back.
- **Unavailable products** (discontinued in the catalog): the line stays, greyed, with "No longer available", no price and only delete; it is out of the total, and a notice above the lines counts these products.
- **The top bar's cart button:** its badge counts the units that can be bought. While a product is unavailable, a red warning badge shows in the button's bottom-start corner, and TalkBack reads both in the button's label. Past 99 the count reads "99+". The badges sit over the icon button, which would clip them, and stay within its 48 dp: the count moves toward the start as far as it needs and always ends above the warning, so both stay on the screen, apart, at any font size.
- **Adding** shows no snackbar: the badges change, and a live region reads the new count ("2 in the cart"). The stepper's buttons name the product ("Remove one unit of Backpack").

### Reason
A fixed 360 dp panel left the lines' text column (window − 560) dp wide, and the stepper needs 128 dp: between 600 and 687 dp the `+` button got no width at all (found in review; `CartScreenTest` checks the steppers and the total at 600 dp).

The summary first put the total beside its label and moved it under the label when the panel was narrow, so it showed in two places; on a tablet the units' label was squeezed to 8 px. The user asked for a redesign after trying the app. `CartScreenTest` checks the total sits under its label on a phone and on a tablet.

Navigation Compose cross-fades destinations for 700 ms by default, so the cart and the catalog showed over each other; the user asked to remove it. A back gesture still shrank the cart, through NavHost's separate predictive transitions (see the navigation knowledge note). `ShelfAppTest` checks the catalog is back within 160 ms of tapping back, and the cart keeps its full size halfway through a gesture.

The undo snackbar first sat over the summary for its ten seconds, hiding the total and blocking Buy; the user asked for a fix. `CartScreenTest` checks it covers no part of the summary on a phone and a tablet, and Buy takes a tap meanwhile.

The design session put the warning next to the count, in one badge. At the end of the top bar that badge grew past the screen's edge (seen in the screenshots), so the warning got its own badge. `CartControlsTest` checks both stay on a Pixel 7's screen, apart, with "99+" and a warning, at 100%, 130% and 200% font. Placed where Material puts it, "99+" went 6 dp past the screen at 130% font (found by a review).

### Decided by
The user, on 2026-12-13, in the cart's design session and the plan's review, accepting Claude's recommendations; and on 2026-12-14, after trying the app, the stacked summary, no transition and the snackbar off the summary. The warning's own badge was Claude's fix after the screenshots.

### Files
- app/src/main/kotlin/com/rosenlabs/shelf/feature/cart/presentation/screen/CartScreen.kt
- app/src/main/kotlin/com/rosenlabs/shelf/feature/cart/presentation/screen/CartLines.kt
- app/src/main/kotlin/com/rosenlabs/shelf/feature/cart/presentation/screen/CartViewModel.kt
- app/src/main/kotlin/com/rosenlabs/shelf/feature/cart/presentation/controls/CartButton.kt
- app/src/main/kotlin/com/rosenlabs/shelf/ShelfNavHost.kt
