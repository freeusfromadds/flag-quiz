package io.github.freeusfromadds.flagquiz.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.freeusfromadds.flagquiz.QuizViewModel
import io.github.freeusfromadds.flagquiz.core.Colours
import io.github.freeusfromadds.flagquiz.core.Country
import io.github.freeusfromadds.flagquiz.core.Mode

@Composable
fun QuizScreen(vm: QuizViewModel) {
    // Reading roundVersion makes this screen redraw whenever the round changes.
    @Suppress("UNUSED_VARIABLE") val version = vm.roundVersion
    val round = vm.round ?: return
    val question = round.current ?: return
    val feedback = vm.feedback

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 520.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = vm::goHome) { Text("✕ Quit") }
                    Spacer(Modifier.weight(1f))
                    Text(
                        "${round.index + 1} / ${round.total}   ✓ ${round.correct}   🔥 ${round.streak}",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                LinearProgressIndicator(
                    progress = { round.index.toFloat() / round.total },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                )
                Spacer(Modifier.height(16.dp))

                if (round.mode == Mode.COLOURS && feedback == null) {
                    ColourPie(Colours.of(question.country.code), Modifier.fillMaxWidth())
                } else {
                    FlagImage(question.country.code, Modifier.fillMaxWidth())
                }

                Spacer(Modifier.height(24.dp))

                if (round.mode == Mode.TYPE) {
                    TypeAnswer(vm, question.country.code)
                } else {
                    for (option in question.options) {
                        OptionButton(
                            country = option,
                            isAnswer = option.code == question.country.code,
                            chosen = feedback?.chosen?.code == option.code,
                            revealed = feedback != null,
                            onClick = { vm.choose(option) },
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                }

                feedback?.guessed?.let { other ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 12.dp),
                    ) {
                        FlagImage(other.code, Modifier.size(width = 60.dp, height = 40.dp), contentDescription = null)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "That's ${other.name}",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }

                feedback?.message?.let {
                    Text(
                        it,
                        color = if (feedback.correct) correctText else wrongText,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }

                if (feedback != null && (!feedback.correct || vm.advanceDelayMs == null)) {
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = vm::next, modifier = Modifier.fillMaxWidth()) { Text("Next") }
                }
            }
        }
    }
}

@Composable
private fun OptionButton(
    country: Country,
    isAnswer: Boolean,
    chosen: Boolean,
    revealed: Boolean,
    onClick: () -> Unit,
) {
    val color: Color? = when {
        revealed && isAnswer -> CorrectGreen
        revealed && chosen -> WrongRed
        else -> null
    }
    val modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
    if (color != null) {
        Button(
            onClick = {},
            modifier = modifier,
            colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White),
        ) { Text(country.name, style = MaterialTheme.typography.titleMedium) }
    } else {
        OutlinedButton(onClick = onClick, enabled = !revealed, modifier = modifier) {
            Text(country.name, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun TypeAnswer(vm: QuizViewModel, questionCode: String) {
    // Cleared for each new flag.
    var text by rememberSaveable(questionCode) { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val answered = vm.feedback != null
    LaunchedEffect(questionCode) { focus.requestFocus() }

    OutlinedTextField(
        value = text,
        onValueChange = { if (!answered) text = it },
        label = { Text("Country name") },
        singleLine = true,
        isError = vm.feedback?.correct == false,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = {
            if (answered) vm.next() else vm.submitTyped(text)
        }),
        modifier = Modifier.fillMaxWidth().focusRequester(focus),
    )
    Spacer(Modifier.height(12.dp))
    if (!answered) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = vm::giveUp, modifier = Modifier.weight(1f)) { Text("I don't know") }
            Button(
                onClick = { vm.submitTyped(text) },
                enabled = text.isNotBlank(),
                modifier = Modifier.weight(1f),
            ) { Text("Check") }
        }
    } else if (vm.feedback?.correct == true && vm.feedback?.message == null) {
        Text("Correct!", color = correctText, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
fun ResultsScreen(vm: QuizViewModel) {
    val round = vm.round ?: return
    val percent = if (round.total == 0) 0 else round.correct * 100 / round.total

    Scaffold { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 520.dp).weight(1f)) {
                Text("Round finished", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("${round.correct} of ${round.total} correct ($percent%)", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Best streak this round: ${round.bestStreak}" + if (vm.newBest) "  (new record!)" else "",
                    style = MaterialTheme.typography.bodyLarge,
                )
                Spacer(Modifier.height(16.dp))

                if (round.missed.isNotEmpty()) {
                    Text("Flags to practise", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(round.missed, key = { it.code }) { c ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FlagImage(c.code, Modifier.size(width = 60.dp, height = 40.dp), contentDescription = null)
                                Spacer(Modifier.width(12.dp))
                                Text(c.name, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                } else {
                    Text("Perfect round! 🎉", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.weight(1f))
                }

                Spacer(Modifier.height(16.dp))
                if (round.missed.isNotEmpty()) {
                    Button(
                        onClick = { vm.start(round.mode, round.missed.toList()) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Practise the ${round.missed.size} missed flags") }
                    Spacer(Modifier.height(8.dp))
                }
                OutlinedButton(onClick = { vm.start(round.mode) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Play again")
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = vm::goHome, modifier = Modifier.fillMaxWidth()) { Text("Home") }
            }
        }
    }
}
