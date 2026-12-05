package com.reoky.raidframer.ui.dialog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertTrue

/*
 * The overlay windows are small, so a dialog with a lot of copy used to push its button
 * row straight off the bottom of the card. These tests pin the guarantees RFDialog now
 * makes: the header and the button row stay inside the window, the body between them
 * scrolls, and short content still hugs itself instead of stretching to fill the window.
 *
 * Text is queried with `useUnmergedTree = true`: the scrim is `clickable`, so in the
 * merged tree it swallows every plain Text descendant and reports its own full-window
 * bounds, which would make these assertions vacuous.
 */
@OptIn(ExperimentalTestApi::class)
class RFDialogLayoutTest {

  private val longBody = buildString {
    repeat(40) { i ->
      append("Paragraph $i of the distance help text. ")
      append("These extra words exist purely to push the dialog body well past the height ")
      append("of a small overlay window so the layout has to cope with it. ")
    }
  }

  /** Tall content: the ✕ and the OK button must both stay inside the window. */
  @Test
  fun tallContentKeepsHeaderAndButtonsInsideTheWindow() {
    runComposeUiTest {
      setContent {
        Box(Modifier.requiredSize(420.dp, 320.dp).testTag("window")) {
          RFDialog(
            title = "Distance & Info Filtering",
            onDismissRequest = {},
            text = longBody,
            confirmLabel = "OK",
            showCloseButton = true
          )
        }
      }
      waitForIdle()

      val window = onNodeWithTag("window").getUnclippedBoundsInRoot()
      val ok = onNodeWithText("OK", useUnmergedTree = true).getUnclippedBoundsInRoot()
      val close = onNodeWithText("✕", useUnmergedTree = true).getUnclippedBoundsInRoot()

      assertTrue(
        ok.top >= window.top && ok.bottom <= window.bottom,
        "OK button escaped the window: button=$ok window=$window"
      )
      assertTrue(
        close.top >= window.top && close.bottom <= window.bottom,
        "Close button escaped the window: button=$close window=$window"
      )
      assertTrue(ok.bottom > ok.top, "OK button has no size: $ok")
    }
  }

  /** The body between the header and the button row has to be scrollable. */
  @Test
  fun tallContentBodyIsScrollable() {
    runComposeUiTest {
      setContent {
        Box(Modifier.requiredSize(420.dp, 320.dp)) {
          RFDialog(
            title = "Distance & Info Filtering",
            onDismissRequest = {},
            text = longBody,
            confirmLabel = "OK"
          )
        }
      }
      waitForIdle()

      onNode(hasScrollAction()).assertExists()
    }
  }

  /**
   * Short content must not stretch the card to fill the window — the card is centred, so
   * the title sits well below the top edge rather than hugging it.
   */
  @Test
  fun shortContentKeepsTheCardCompact() {
    runComposeUiTest {
      setContent {
        Box(Modifier.requiredSize(420.dp, 320.dp).testTag("window")) {
          RFDialog(
            title = "Abort Session?",
            onDismissRequest = {},
            text = "This will discard all recorded data from this session without saving.",
            confirmLabel = "Abort",
            dismissLabel = "Cancel"
          )
        }
      }
      waitForIdle()

      val window = onNodeWithTag("window").getUnclippedBoundsInRoot()
      val title = onNodeWithText("Abort Session?", useUnmergedTree = true).getUnclippedBoundsInRoot()

      assertTrue(
        title.top > window.top + 40.dp,
        "Card stretched to fill the window instead of hugging its content: title=$title window=$window"
      )
      assertTrue(
        title.bottom <= window.bottom,
        "Title escaped the window: title=$title window=$window"
      )
    }
  }
}
