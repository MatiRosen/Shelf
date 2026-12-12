---
name: journey
description: Run Shelf's end-to-end journeys on a device or emulator. Claude drives the real app with the Android CLI, step by step, following an XML journey in journeys/, and writes a report with screenshots. Use when the user asks to run a journey, smoke test or end-to-end check of the app, or to write a new journey.
---

# Journeys

A journey is a user flow written in plain language that Claude runs on the real app. It complements the Compose UI
tests: those check each screen in isolation and on the JVM, while a journey checks the whole installed app (navigation,
network, the database across restarts).

Journeys live in `journeys/<name>.xml`. Load the `android:android-cli` skill first: it defines the journey format and
the rules for running one, and those rules apply here as written.

## Format

```xml
<journey name="Add a product to the cart">
  <description>A product added from the catalog shows up in the cart with the right total.</description>
  <actions>
    <action>Verify that the catalog shows a list of products with prices in pesos</action>
    <action>Tap the add-to-cart button of the first product</action>
    <action>Open the cart</action>
    <action>Verify that the cart has 1 item and the total equals that product's price</action>
  </actions>
</journey>
```

Write the actions so a person could follow them, and refer to what is visible on screen. Each journey checks one
behavior.

## Run

1. Check a device: `adb devices`. If there is none, list the emulators with `android emulator list` and start one with
   `android emulator start <name>`.
2. Build and install the app: `./gradlew installDebug`. Launch it with
   `adb shell am start -n com.rosenlabs.shelf/.MainActivity`.
3. For journeys that need a clean state, clear the data first: `adb shell pm clear com.rosenlabs.shelf`.
4. For offline steps, turn the network off with `adb shell cmd connectivity airplane-mode enable`, and turn it back on
   with `disable` when the journey ends, even if it fails.
5. Run the actions in order, as the `android:android-cli` skill describes:
   - inspect the screen with `android layout`, and look at screenshots when that is not enough;
   - never assume a step worked: check it.
6. Write the report to `build/journeys/<name>-<yyyy-MM-dd>.md`, with screenshots in the same folder. `build/` is not
   committed. Use the report format of the `android:android-cli` skill.

## After the run

- Report each journey as pass or fail, with the step that failed and what the screen showed.
- Do not fix the app during a run. A failure is a finding: describe it and propose a test-first fix. When possible,
  propose a Compose UI test that would have caught it, so the bug cannot come back.
- If the journey itself is wrong (the app is right and the steps are not), say so and propose the corrected XML.
