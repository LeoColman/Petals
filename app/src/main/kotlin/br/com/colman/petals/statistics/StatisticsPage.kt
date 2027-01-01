package br.com.colman.petals.statistics

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import br.com.colman.petals.settings.SettingsRepository
import br.com.colman.petals.statistics.card.AverageUseCard
import br.com.colman.petals.statistics.component.MultiPeriodSelect
import br.com.colman.petals.statistics.component.Period
import br.com.colman.petals.statistics.component.Period.Zero
import br.com.colman.petals.statistics.graph.AllTimeGraph
import br.com.colman.petals.statistics.graph.UsePerDayOfWeekGraph
import br.com.colman.petals.statistics.graph.UsePerHourGraph
import br.com.colman.petals.use.repository.Use
import br.com.colman.petals.use.repository.UseRepository

@Composable
fun StatisticsPage(useRepository: UseRepository, settingsRepository: SettingsRepository) {
  var selectedPeriods by rememberSaveable(stateSaver = PeriodsSaver) { mutableStateOf(listOf<Period>(Zero)) }
  val uses by useRepository.all().collectAsState(emptyList())
  val usesInPeriod = selectedPeriods.associateWith(uses)
  val dateFormat = settingsRepository.dateFormat.collectAsState(settingsRepository.dateFormatList.first())

  Column(Modifier.verticalScroll(rememberScrollState()).testTag("StatisticsMainColumn")) {
    MultiPeriodSelect(selectedPeriods) { selectedPeriods = it }
    if (selectedPeriods.isEmpty()) return

    UsePerHourGraph(usesInPeriod)
    UsePerDayOfWeekGraph(usesInPeriod)
    if (uses.isNotEmpty()) {
      AllTimeGraph(uses, dateFormat.value)
    }
    usesInPeriod.forEach { (period, uses) ->
      AverageUseCard(uses, period.toDateRange())
    }
  }
}

// Not a listSaver, because that one drops an empty list and unticking every period would bring today back.
private val PeriodsSaver = Saver<List<Period>, IntArray>(
  save = { periods -> periods.map(Period::days).toIntArray() },
  restore = { days -> days.map(::Period) }
)

private fun List<Period>.associateWith(uses: List<Use>) = associateWith { period ->
  uses.filter { it.localDate in period.toDateRange() }
}.toSortedMap()
