package com.rosenlabs.shelf.feature.cart.presentation.controls

import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/**
 * Keeps TalkBack on a cart control that its own tap swaps for another: "Add" becomes a stepper, and the last "−" brings
 * "Add" back. The button TalkBack was on leaves the screen with the tap, and TalkBack would lose its place. Instead,
 * the control that takes its place gets the input focus, which TalkBack follows, a moment after it appears.
 *
 * Only while TalkBack is on (touch exploration): a focused control also scrolls itself into view and closes the
 * keyboard, which nobody else needs. A change made elsewhere, such as the cart screen emptying the cart, moves nothing.
 */
class SwapFocus internal constructor(private val talkBackOn: Boolean) {

    private val requester = FocusRequester()
    private var swapExpected = false

    /** Tells it that the tap being handled swaps the control. */
    fun expectSwap() {
        swapExpected = talkBackOn
    }

    /**
     * For the control that takes the place of the one tapped. A button takes the focus only from a keyboard, not after
     * a touch: this lets its own focus take it after a touch too, so a keyboard still stops on it once.
     */
    fun target(): Modifier =
        if (talkBackOn) Modifier.focusRequester(requester).focusProperties { canFocus = true } else Modifier

    internal suspend fun onSwapped() {
        if (!swapExpected) return
        swapExpected = false
        // Compose tells TalkBack that a node took the focus when it compares the screen with its last snapshot, taken
        // every 100 ms, and a node missing from it gets no event. The control just appeared: wait for a snapshot.
        delay(SNAPSHOT_WAIT)
        requester.requestFocus()
    }

    private companion object {
        val SNAPSHOT_WAIT = 250.milliseconds
    }
}

/** A [SwapFocus] for a control shown in one of two forms, such as "in the cart" or not. */
@Composable
fun rememberSwapFocus(form: Boolean): SwapFocus {
    val talkBackOn = touchExplorationEnabled()
    val focus = remember(talkBackOn) { SwapFocus(talkBackOn) }
    LaunchedEffect(focus, form) { focus.onSwapped() }
    return focus
}

/** Whether TalkBack, or another service that explores by touch, is on. It follows the user turning it on or off. */
@Composable
private fun touchExplorationEnabled(): Boolean {
    val inPreview = LocalInspectionMode.current
    val manager = LocalContext.current.getSystemService(AccessibilityManager::class.java)
    if (inPreview || manager == null) return false
    var enabled by remember(manager) { mutableStateOf(manager.isTouchExplorationEnabled) }
    DisposableEffect(manager) {
        val listener = AccessibilityManager.TouchExplorationStateChangeListener { enabled = it }
        manager.addTouchExplorationStateChangeListener(listener)
        onDispose { manager.removeTouchExplorationStateChangeListener(listener) }
    }
    return enabled
}
