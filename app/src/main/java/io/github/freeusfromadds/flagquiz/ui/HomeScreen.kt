package io.github.freeusfromadds.flagquiz.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.freeusfromadds.flagquiz.QuizViewModel
import io.github.freeusfromadds.flagquiz.R
import io.github.freeusfromadds.flagquiz.ThemeChoice
import io.github.freeusfromadds.flagquiz.core.Countries
import io.github.freeusfromadds.flagquiz.core.Mode

private data class ModeInfo(val mode: Mode, val title: String, val description: String)

private val modes = listOf(
    ModeInfo(Mode.EASY, "Pick the country", "See a flag, choose from 3 countries."),
    ModeInfo(Mode.HARD, "Look-alikes", "The 3 choices have similar flags. Ireland or Côte d'Ivoire?"),
    ModeInfo(Mode.TYPE, "Type the name", "No choices. Small typos are forgiven."),
    ModeInfo(Mode.COLOURS, "Colour mix", "Only the flag's colours and how much of each. Which flag is it?"),
)

@Composable
fun HomeScreen(vm: QuizViewModel) {
    val context = LocalContext.current
    val coffeeUrl = stringResource(R.string.coffee_url)
    val flagCount = Countries.pool(vm.includeOtherTerritories).size

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "$flagCount flags. Every flag once per round.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))

                for (info in modes) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { vm.start(info.mode) },
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(info.title, style = MaterialTheme.typography.titleLarge)
                            Text(info.description, style = MaterialTheme.typography.bodyMedium)
                            val best = vm.bestStreak(info.mode)
                            if (best > 0) {
                                Text(
                                    "Best streak: $best",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { vm.setIncludeOthers(!vm.includeOtherTerritories) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Include other territories", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            Countries.otherTerritories.joinToString { it.name },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = vm.includeOtherTerritories, onCheckedChange = vm::setIncludeOthers)
                }

                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Appearance", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    SingleChoiceSegmentedButtonRow {
                        ThemeChoice.entries.forEachIndexed { i, choice ->
                            SegmentedButton(
                                selected = vm.theme == choice,
                                onClick = { vm.setThemeChoice(choice) },
                                shape = SegmentedButtonDefaults.itemShape(i, ThemeChoice.entries.size),
                            ) { Text(choice.label) }
                        }
                    }
                }

                if (coffeeUrl.isNotBlank()) {
                    Spacer(Modifier.height(24.dp))
                    TextButton(
                        onClick = {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(coffeeUrl)))
                            } catch (_: ActivityNotFoundException) {
                                // No browser installed; nothing to do.
                            }
                        },
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Text(
                            "☕ Buy me a coffee",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
