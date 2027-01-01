package br.com.colman.petals.statistics

import androidx.compose.ui.test.AndroidComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runAndroidComposeUiTest
import br.com.colman.kotest.FunSpec
import br.com.colman.petals.MainActivity
import br.com.colman.petals.navigation.Page

/**
 * Rotating the phone recreates the activity, so these recreate it directly and look at the periods
 * the page comes back with.
 */
@OptIn(ExperimentalTestApi::class)
class StatisticsPageTest : FunSpec({

  test("the selected periods survive the activity being recreated") {
    runAndroidComposeUiTest<MainActivity> {
      onNodeWithTag(Page.Stats.name).performClick()
      onNodeWithTag("Days 14").performClick()
      onNodeWithTag("Days 30").performClick()
      onNodeWithTag("Days 0").performClick()

      recreateActivity()

      onNodeWithTag("Days 0").assertIsOff()
      onNodeWithTag("Days 14").assertIsOn()
      onNodeWithTag("Days 30").assertIsOn()
    }
  }

  test("an empty selection survives the activity being recreated") {
    runAndroidComposeUiTest<MainActivity> {
      onNodeWithTag(Page.Stats.name).performClick()
      onNodeWithTag("Days 0").performClick()

      recreateActivity()

      onNodeWithTag("Days 0").assertIsOff()
    }
  }
})

@OptIn(ExperimentalTestApi::class)
private fun AndroidComposeUiTest<MainActivity>.recreateActivity() {
  val previous = activity!!
  runOnUiThread { previous.recreate() }
  waitUntil(timeoutMillis = 10_000) { activity != null && activity !== previous }
  waitForIdle()
}
