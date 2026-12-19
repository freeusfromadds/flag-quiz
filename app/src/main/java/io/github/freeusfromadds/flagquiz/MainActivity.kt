package io.github.freeusfromadds.flagquiz

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.freeusfromadds.flagquiz.ui.FlagQuizTheme
import io.github.freeusfromadds.flagquiz.ui.HomeScreen
import io.github.freeusfromadds.flagquiz.ui.QuizScreen
import io.github.freeusfromadds.flagquiz.ui.ResultsScreen
import io.github.freeusfromadds.flagquiz.ui.SettingsScreen
import io.github.freeusfromadds.flagquiz.ui.TipScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: QuizViewModel = viewModel()
            val dark = when (vm.theme) {
                ThemeChoice.SYSTEM -> isSystemInDarkTheme()
                ThemeChoice.LIGHT -> false
                ThemeChoice.DARK -> true
            }
            // Status bar and navigation bar icons follow the app's theme, not just the phone's.
            LaunchedEffect(dark) {
                val style = if (dark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            FlagQuizTheme(dark = dark) {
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
                    Screen.SETTINGS -> {
                        BackHandler { vm.goHome() }
                        SettingsScreen(vm)
                    }
                    Screen.TIPS -> {
                        BackHandler { vm.goHome() }
                        TipScreen(vm)
                    }
                }
            }
        }
    }
}
