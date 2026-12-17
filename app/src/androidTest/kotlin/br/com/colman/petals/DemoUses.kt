package br.com.colman.petals

import androidx.test.platform.app.InstrumentationRegistry
import br.com.colman.petals.use.io.input.UseImporter
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/**
 * Imports the debug build's heavy user history into the app's own database, shifted so its last use
 * falls on last night: every page then has numbers to show, as in the store screenshots.
 */
fun importDemoUses() {
  val useImporter = koin.get<UseImporter>()
  val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets

  val millisFromLastUseToToday = ChronoUnit.MILLIS.between(
    LocalDateTime.parse("2024-05-31T22:36:48.184"),
    LocalDateTime.now().withHour(22).withMinute(36).minusDays(1)
  )

  useImporter.import(assets.open("HeavyUse.csv").readAllBytes().decodeToString()) {
    it.copy(date = it.date.plus(millisFromLastUseToToday, ChronoUnit.MILLIS))
  }.getOrThrow()
}
