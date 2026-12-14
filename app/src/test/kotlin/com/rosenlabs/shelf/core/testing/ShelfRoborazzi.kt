package com.rosenlabs.shelf.core.testing

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.roundToIntRect
import com.dropbox.differ.SimpleImageComparator
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziATFAccessibilityCheckOptions
import com.github.takahirom.roborazzi.RoborazziATFAccessibilityChecker
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.github.takahirom.roborazzi.checkRoboAccessibility
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckPreset
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityViewCheckResult
import com.google.android.apps.common.testing.accessibility.framework.checks.SpeakableTextPresentCheck
import com.google.android.apps.common.testing.accessibility.framework.replacements.Rect
import org.hamcrest.Description
import org.hamcrest.TypeSafeMatcher
import java.util.Locale
import kotlin.math.abs

/** The language and the light or dark theme of a screenshot, applied with Robolectric's runtime qualifiers. */
enum class ScreenshotTheme(val qualifiers: String, val locale: Locale) {
    LIGHT_ES("+es-notnight", Locale.forLanguageTag("es-AR")),
    LIGHT_EN("+en-notnight", Locale.US),
    DARK_ES("+es-night", Locale.forLanguageTag("es-AR")),
    DARK_EN("+en-night", Locale.US),
    ;

    /** `light_es`, the end of the image's file name. */
    val suffix: String get() = name.lowercase(Locale.ROOT)
}

/** Roborazzi settings shared by every screenshot test. */
@OptIn(ExperimentalRoborazziApi::class)
object ShelfRoborazzi {

    /** Tolerates antialiasing only: a colour distance of 0.007 and a shift of one pixel. */
    val options = RoborazziOptions(
        compareOptions = RoborazziOptions.CompareOptions(
            imageComparator = SimpleImageComparator(maxDistance = 0.007F, hShift = 1, vShift = 1),
            changeThreshold = 0F,
        ),
    )

    /**
     * Google's Accessibility Test Framework checks. Any error fails the test, except a missing label on one of the
     * elements in [cutByScreenEdge] (see [CutByScreenEdge]).
     */
    fun accessibility(cutByScreenEdge: List<IntRect>) = RoborazziATFAccessibilityCheckOptions(
        checker = RoborazziATFAccessibilityChecker(
            preset = AccessibilityCheckPreset.LATEST,
            suppressions = CutByScreenEdge(cutByScreenEdge),
        ),
        failureLevel = RoborazziATFAccessibilityChecker.CheckLevel.Error,
    )

    fun path(name: String) = "src/test/screenshots/$name.png"
}

/** Captures the screen as `src/test/screenshots/<name>.png` and runs the accessibility checks on it. */
@OptIn(ExperimentalRoborazziApi::class)
fun ComposeContentTestRule.captureScreen(name: String) {
    onRoot().captureRoboImage(ShelfRoborazzi.path(name), roborazziOptions = ShelfRoborazzi.options)
    onRoot().checkRoboAccessibility(
        roborazziATFAccessibilityCheckOptions = ShelfRoborazzi.accessibility(cutByScreenEdge()),
    )
}

/**
 * Like [captureScreen], for a screen with a dialog open: a dialog is a window of its own, so this captures every
 * window, the dialog over the screen, and runs the accessibility checks on each.
 */
@OptIn(ExperimentalRoborazziApi::class)
fun ComposeContentTestRule.captureScreenWithDialog(name: String) {
    captureScreenRoboImage(ShelfRoborazzi.path(name), roborazziOptions = ShelfRoborazzi.options)
    val windows = onAllNodes(isRoot())
    repeat(windows.fetchSemanticsNodes().size) { index ->
        windows[index].checkRoboAccessibility(
            roborazziATFAccessibilityCheckOptions = ShelfRoborazzi.accessibility(cutByScreenEdge()),
        )
    }
}

/** The window bounds of every node the screen's edge cuts off: what is visible is smaller than its layout. */
private fun ComposeContentTestRule.cutByScreenEdge(): List<IntRect> =
    onAllNodes(SemanticsMatcher("any node") { true }).fetchSemanticsNodes()
        .filter { it.boundsInWindow.width < it.size.width - 1 || it.boundsInWindow.height < it.size.height - 1 }
        .map { it.boundsInWindow.roundToIntRect() }

/**
 * Matches a missing-label finding on an element the screen's edge cuts off. Compose leaves the off-screen children
 * of a node out of the accessibility tree, so a product card cut by the bottom of the screen loses its title and
 * price there, and the check sees a button without a label. The same card passes once it is fully on screen.
 */
private class CutByScreenEdge(private val cut: List<IntRect>) : TypeSafeMatcher<AccessibilityViewCheckResult>() {

    override fun matchesSafely(result: AccessibilityViewCheckResult): Boolean {
        val bounds = result.element?.boundsInScreen ?: return false
        return result.sourceCheckClass == SpeakableTextPresentCheck::class.java && cut.any { it.isAbout(bounds) }
    }

    override fun describeTo(description: Description) {
        description.appendText("a missing label on an element the screen's edge cuts off")
    }

    /** The same rectangle, give or take the pixel lost when Compose's float bounds are rounded. */
    private fun IntRect.isAbout(other: Rect) = abs(left - other.left) <= 1 && abs(top - other.top) <= 1 &&
        abs(right - other.right) <= 1 && abs(bottom - other.bottom) <= 1
}
