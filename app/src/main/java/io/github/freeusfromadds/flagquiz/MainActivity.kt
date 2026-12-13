package io.github.freeusfromadds.flagquiz

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.freeusfromadds.flagquiz.ui.FlagQuizTheme
import io.github.freeusfromadds.flagquiz.ui.HomeScreen
import io.github.freeusfromadds.flagquiz.ui.QuizScreen
import io.github.freeusfromadds.flagquiz.ui.ResultsScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FlagQuizTheme {
                val vm: QuizViewModel = viewModel()
                when (vm.screen) {
                    Screen.HOME -> HomeScreen(vm)
                    Screen.QUIZ -> {
                        BackHandler { vm.goHome() }
                        QuizScreen(vm)
                    }
                    Screen.RESULTS -> {
                        BackHandler { vm.goHome() }
                        ResultsScreen(vm)
                    }
                }
            }
        }
    }
}
