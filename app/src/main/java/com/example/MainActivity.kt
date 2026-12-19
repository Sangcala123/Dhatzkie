package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import com.example.game.AppScreen
import com.example.game.ArmoryScreen
import com.example.game.GameScreen
import com.example.game.LobbyScreen
import com.example.game.SettingsScreen
import com.example.game.SoundEngine
import com.example.game.StatsRepository
import com.example.game.StatsScreen
import com.example.ui.theme.RosPinasarapTheme

class MainActivity : ComponentActivity() {
    private lateinit var soundEngine: SoundEngine
    private lateinit var repository: StatsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        soundEngine = SoundEngine()
        repository = StatsRepository(applicationContext)

        setContent {
            RosPinasarapTheme {
                var currentScreen by remember { mutableStateOf(AppScreen.LOBBY) }
                var stats by remember { mutableStateOf(repository.loadCareerStats()) }
                var settings by remember { mutableStateOf(repository.loadSettings()) }
                var selectedMode by remember { mutableStateOf(repository.loadSelectedMode()) }
                var selectedSkin by remember { mutableStateOf(repository.loadSelectedSkin()) }
                var selectedPerk by remember { mutableStateOf(repository.loadSelectedPerk()) }

                soundEngine.enabled = settings.soundEnabled

                when (currentScreen) {
                    AppScreen.LOBBY -> LobbyScreen(
                        stats = stats,
                        selectedMode = selectedMode,
                        selectedSkin = selectedSkin,
                        selectedPerk = selectedPerk,
                        settings = settings,
                        onSelectMode = {
                            selectedMode = it
                            repository.saveSelectedMode(it)
                        },
                        onToggleSound = {
                            val updated = settings.copy(soundEnabled = !settings.soundEnabled)
                            settings = updated
                            soundEngine.enabled = updated.soundEnabled
                            repository.saveSettings(updated)
                        },
                        onOpenArmory = { currentScreen = AppScreen.ARMORY },
                        onOpenStats = { currentScreen = AppScreen.STATS },
                        onOpenSettings = { currentScreen = AppScreen.SETTINGS },
                        onDropIn = { currentScreen = AppScreen.GAME },
                    )

                    AppScreen.ARMORY -> ArmoryScreen(
                        selectedSkin = selectedSkin,
                        selectedPerk = selectedPerk,
                        onSelectSkin = {
                            selectedSkin = it
                            repository.saveSelectedSkin(it)
                        },
                        onSelectPerk = {
                            selectedPerk = it
                            repository.saveSelectedPerk(it)
                        },
                        onBack = { currentScreen = AppScreen.LOBBY },
                    )

                    AppScreen.STATS -> StatsScreen(
                        stats = stats,
                        onBack = { currentScreen = AppScreen.LOBBY },
                    )

                    AppScreen.SETTINGS -> SettingsScreen(
                        settings = settings,
                        onUpdateSettings = {
                            settings = it
                            soundEngine.enabled = it.soundEnabled
                            repository.saveSettings(it)
                        },
                        onResetStats = {
                            stats = repository.resetCareerStats()
                        },
                        onBack = { currentScreen = AppScreen.LOBBY },
                    )

                    AppScreen.GAME -> GameScreen(
                        mode = selectedMode,
                        skin = selectedSkin,
                        perk = selectedPerk,
                        settings = settings,
                        soundEngine = soundEngine,
                        onMatchFinished = { record ->
                            stats = repository.recordMatch(record)
                        },
                        onExitToLobby = { currentScreen = AppScreen.LOBBY },
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        soundEngine.release()
        super.onDestroy()
    }
}
