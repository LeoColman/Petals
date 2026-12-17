package br.com.colman.petals

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runAndroidComposeUiTest
import androidx.core.os.LocaleListCompat
import androidx.test.platform.app.InstrumentationRegistry
import br.com.colman.kotest.FunSpec
import br.com.colman.petals.R.string.settings
import br.com.colman.petals.R.string.strains
import br.com.colman.petals.navigation.Page
import br.com.colman.petals.use.repository.UseRepository
import kotlinx.coroutines.flow.first
import java.util.Locale

/**
 * Opens every page in every language the app has strings for, with a heavy user's history loaded so
 * the pages have numbers to format. A translation that breaks a page, such as a placeholder that
 * arrives malformed from Weblate, fails here instead of crashing for the people who read it.
 */
@OptIn(ExperimentalTestApi::class)
class EveryPageInEveryLanguageTest : FunSpec({

  val useRepository = koin.get<UseRepository>()
  var existingUseIds = emptySet<String>()

  // The import writes to the app's own database, so only the uses it added are removed afterwards.
  beforeSpec {
    existingUseIds = useRepository.all().first().map { use -> use.id }.toSet()
    importDemoUses()
  }

  afterSpec {
    useRepository.all().first().filterNot { use -> use.id in existingUseIds }.forEach(useRepository::delete)
  }

  translatedLanguages().forEach { language ->
    test("every page opens in $language") {
      runAndroidComposeUiTest<MainActivity> {
        // AppCompat reaches the system's per-app language only through a live activity, so the language
        // is switched once this one is up, and the system then recreates it in that language.
        setAppLanguage(LocaleListCompat.forLanguageTags(language))
        try {
          // Without this a language the system failed to apply would pass in English.
          val expected = Locale.forLanguageTag(language).language
          waitUntil(timeoutMillis = 10_000) {
            activity?.resources?.configuration?.locales?.get(0)?.language == expected
          }

          Page.entries.forEach { page ->
            onNodeWithTag(page.name).performClick()
            waitForIdle()
          }

          // Stats opens on today alone, which the history leaves empty, so a month is added to draw the charts.
          onNodeWithTag(Page.Stats.name).performClick()
          onNodeWithTag("Days 30").performClick()
          waitForIdle()

          onNodeWithContentDescription(activity!!.getString(settings)).performClick()
          waitForIdle()
          onNodeWithText(activity!!.getString(strains)).performClick()
          waitForIdle()
        } finally {
          // The system keeps an app's language across launches, so the specs that follow get the device's back.
          setAppLanguage(LocaleListCompat.getEmptyLocaleList())
        }
      }
    }
  }
})

/**
 * English plus the languages app/build.gradle.kts finds under src/main/res, so a language Weblate
 * adds is covered without anyone editing a list.
 */
private fun translatedLanguages(): List<String> {
  val fromBuild = checkNotNull(InstrumentationRegistry.getArguments().getString("translatedLanguages")) {
    "The translatedLanguages runner argument is missing; app/build.gradle.kts sets it in defaultConfig"
  }
  return listOf("en") + fromBuild.split(",")
}

private fun ComposeUiTest.setAppLanguage(locales: LocaleListCompat) {
  runOnUiThread { AppCompatDelegate.setApplicationLocales(locales) }
}
