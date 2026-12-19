package io.github.freeusfromadds.flagquiz.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.freeusfromadds.flagquiz.ADVANCE_DELAYS_MS
import io.github.freeusfromadds.flagquiz.MIN_COUNTRIES
import io.github.freeusfromadds.flagquiz.QuizViewModel
import io.github.freeusfromadds.flagquiz.ThemeChoice
import io.github.freeusfromadds.flagquiz.core.Countries
import io.github.freeusfromadds.flagquiz.core.Region

@Composable
fun SettingsScreen(vm: QuizViewModel) {
    val expanded = remember { mutableStateMapOf<Region, Boolean>() }
    val selected = vm.pool.size

    Scaffold { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item {
                Row(
                    Modifier.widthIn(max = 520.dp).fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = vm::goHome) { Text("← Back") }
                    Text("Settings", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                }
            }

            item {
                Section("Appearance") {
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        ThemeChoice.entries.forEachIndexed { i, choice ->
                            SegmentedButton(
                                selected = vm.theme == choice,
                                onClick = { vm.setThemeChoice(choice) },
                                shape = SegmentedButtonDefaults.itemShape(i, ThemeChoice.entries.size),
                            ) { Text(choice.label) }
                        }
                    }
                }
            }

            item {
                Section("Next flag after a correct answer") {
                    val ms = vm.advanceDelayMs
                    Text(
                        if (ms == null) "When I tap Next" else "After %.1f seconds".format(ms / 1000.0),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Slider(
                        value = vm.advanceDelayIndex.toFloat(),
                        onValueChange = { vm.setAdvanceDelay(Math.round(it)) },
                        valueRange = 0f..ADVANCE_DELAYS_MS.lastIndex.toFloat(),
                        steps = ADVANCE_DELAYS_MS.size - 2,
                    )
                    Row(Modifier.fillMaxWidth()) {
                        Text("Faster", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                        Text("Tap to continue", style = MaterialTheme.typography.labelSmall)
                    }
                    Text(
                        "Wrong answers always wait for you to tap Next.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                Section("Countries in the quiz") {
                    Text(
                        "$selected of ${Countries.all.size} selected" +
                            if (selected < MIN_COUNTRIES) ". Choose at least $MIN_COUNTRIES to play." else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (selected < MIN_COUNTRIES) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { vm.setIncluded(Countries.all.map { it.code }, true) }) { Text("Select all") }
                        OutlinedButton(onClick = { vm.setIncluded(Countries.all.map { it.code }, false) }) { Text("Clear all") }
                    }
                }
            }

            for (region in Region.entries) {
                val countries = Countries.inRegion(region)
                val codes = countries.map { it.code }
                val on = codes.count { it !in vm.excluded }
                val isOpen = expanded[region] == true

                item(key = region.name) {
                    Column(Modifier.widthIn(max = 520.dp).fillMaxWidth()) {
                        HorizontalDivider()
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { expanded[region] = !isOpen }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TriStateCheckbox(
                                state = when (on) {
                                    0 -> ToggleableState.Off
                                    codes.size -> ToggleableState.On
                                    else -> ToggleableState.Indeterminate
                                },
                                onClick = { vm.setIncluded(codes, on < codes.size) },
                            )
                            Text(region.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text("$on / ${codes.size}", style = MaterialTheme.typography.labelLarge)
                            Text(if (isOpen) "  ▲" else "  ▼", style = MaterialTheme.typography.labelLarge)
                            Spacer(Modifier.width(8.dp))
                        }
                    }
                }

                if (isOpen) {
                    items(countries, key = { it.code }) { c ->
                        val included = c.code !in vm.excluded
                        Row(
                            Modifier
                                .widthIn(max = 520.dp)
                                .fillMaxWidth()
                                .clickable { vm.setIncluded(listOf(c.code), !included) }
                                .padding(start = 32.dp, end = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = included, onCheckedChange = { vm.setIncluded(listOf(c.code), it) })
                            FlagImage(c.code, Modifier.size(width = 36.dp, height = 24.dp), contentDescription = null)
                            Spacer(Modifier.width(12.dp))
                            Text(c.name, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(32.dp)) }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(
        Modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        content()
    }
}
