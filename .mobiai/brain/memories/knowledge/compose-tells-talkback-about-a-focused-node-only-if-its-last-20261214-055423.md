## Compose tells TalkBack about a focused node only if its last accessibility snapshot holds that node

- id: compose-tells-talkback-about-a-focused-node-only-if-its-last-20261214-055423
- type: knowledge
- status: active
- platform: android
- area: accessibility
- date: 2026-12-14
- verified: 2026-12-14

TalkBack moves to the node that takes the input focus only when the app sends a TYPE_VIEW_FOCUSED event that names it. Compose (ui-android 1.13.1, AndroidComposeViewAccessibilityDelegateCompat.sendSemanticsPropertyChangeEvents) sends that event when it compares the semantics tree with its previous snapshot, taken about every 100 ms (SendRecurringAccessibilityEventsIntervalMillis), and it skips any node missing from that snapshot. So a node that gets the focus in the frame it appears never produces the event: TalkBack stays where it was. On the phone emulator with TalkBack, focusing the new cart control right away moved TalkBack only once in several tries.

Requesting the focus 250 ms after the node appears works every time (SwapFocus).

In a Robolectric test:
- The only TYPE_VIEW_FOCUSED events the shadow AccessibilityManager records may come from the ComposeView itself (virtual id -1), which moves nothing. Read the event's virtual id with the hidden AccessibilityRecord.getSourceNodeId (high 32 bits) and compare it with the semantics node id.
- Advance both clocks: Compose's mainClock for effects, and the main looper (ShadowLooper.idleFor) for Compose's accessibility loop.
- Enable the shadow AccessibilityManager and give it an enabled service, or Compose sends nothing.
- assertIsFocused alone passes without the fix.

### Files
- app/src/main/kotlin/com/rosenlabs/shelf/feature/cart/presentation/controls/SwapFocus.kt
- app/src/test/kotlin/com/rosenlabs/shelf/feature/cart/presentation/controls/CartControlsTest.kt
