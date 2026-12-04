package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.RevengeCityGLSurfaceView
import com.example.ui.AppScreen
import com.example.ui.CutsceneOverlay
import com.example.ui.DialogueOverlay
import com.example.ui.GameHudOverlay
import com.example.ui.GameViewModel
import com.example.ui.InventoryGarageScreen
import com.example.ui.LeaderboardScreen
import com.example.ui.LoadingScreen
import com.example.ui.SavesAndSettingsScreen
import com.example.ui.TitleScreen
import com.example.ui.theme.RevengeCityTheme

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureImmersiveLandscape()

        setContent {
            RevengeCityTheme {
                RevengeCityRoot(viewModel = viewModel)
            }
        }
    }

    private fun configureImmersiveLandscape() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}

@Composable
private fun RevengeCityRoot(viewModel: GameViewModel) {
    val screen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val hud by viewModel.hudState.collectAsStateWithLifecycle()
    val cutscene by viewModel.cutsceneState.collectAsStateWithLifecycle()
    val dialogue by viewModel.dialogueState.collectAsStateWithLifecycle()
    val voiceLine by viewModel.activeVoiceLine.collectAsStateWithLifecycle()
    val quality by viewModel.quality.collectAsStateWithLifecycle()
    val voiceEnabled by viewModel.voiceEnabled.collectAsStateWithLifecycle()
    val hapticsEnabled by viewModel.hapticsEnabled.collectAsStateWithLifecycle()
    val touchSens by viewModel.touchSensitivity.collectAsStateWithLifecycle()
    val vehicleBuild by viewModel.vehicleBuild.collectAsStateWithLifecycle()
    val inventoryItems by viewModel.inventoryItems.collectAsStateWithLifecycle()
    val saveSlots by viewModel.saveSlots.collectAsStateWithLifecycle()
    val leaderboard by viewModel.leaderboard.collectAsStateWithLifecycle()
    val loadingDestination by viewModel.loadingDestinationLabel.collectAsStateWithLifecycle()

    when (screen) {
        AppScreen.TITLE -> {
            TitleScreen(
                hasSavedGame = saveSlots.isNotEmpty(),
                latestSave = saveSlots.firstOrNull(),
                quality = quality,
                onContinue = { viewModel.continueOrResumeLastSave() },
                onNewCampaign = { viewModel.startNewCampaign() },
                onOpenGarage = { viewModel.navigateTo(AppScreen.INVENTORY_GARAGE) },
                onOpenLeaderboard = { viewModel.navigateTo(AppScreen.LEADERBOARD) },
                onOpenSettings = { viewModel.navigateTo(AppScreen.SAVES_SETTINGS) }
            )
        }

        AppScreen.LOADING -> {
            LoadingScreen(
                destinationLabel = loadingDestination,
                onLoadingComplete = { viewModel.finishLoadingAndEnterCity() },
                onCancelToTitle = { viewModel.navigateTo(AppScreen.TITLE) }
            )
        }

        AppScreen.GAMEPLAY -> {
            BackHandler {
                if (dialogue != null) {
                    viewModel.closeDialogue()
                } else if (cutscene.isPlaying) {
                    viewModel.skipCutscene()
                } else {
                    viewModel.navigateTo(AppScreen.SAVES_SETTINGS)
                }
            }

            val context = LocalContext.current
            val glView = remember {
                RevengeCityGLSurfaceView(
                    context = context,
                    simulation = viewModel.simulation,
                    onCutsceneTick = { dt -> viewModel.tickCutsceneFromGL(dt) },
                    onHudFrameTick = { fps -> viewModel.pushHudFromGL(fps) }
                )
            }

            LaunchedEffect(quality) {
                glView.applyQualityScale(quality)
            }

            Box(modifier = Modifier.fillMaxSize()) {
                AndroidView(
                    factory = { glView },
                    modifier = Modifier.fillMaxSize()
                )

                when {
                    cutscene.isPlaying -> {
                        CutsceneOverlay(
                            cutscene = cutscene,
                            voiceLine = voiceLine,
                            onSkip = { viewModel.skipCutscene() }
                        )
                    }
                    dialogue != null -> {
                        DialogueOverlay(
                            dialogue = dialogue!!,
                            voiceLine = voiceLine,
                            onSelectChoice = { viewModel.selectDialogueChoice(it) },
                            onClose = { viewModel.closeDialogue() }
                        )
                    }
                    else -> {
                        GameHudOverlay(
                            hud = hud,
                            quality = quality,
                            onMoveAnalog = { dx, dy, sprint -> viewModel.updateOnFootMove(dx, dy, sprint) },
                            onRotateCamera = { delta -> viewModel.rotateCamera(delta) },
                            onJump = { viewModel.triggerJump() },
                            onFire = { viewModel.triggerFire() },
                            onCycleWeapon = { viewModel.cycleWeapon() },
                            onToggleVehicle = { viewModel.triggerToggleVehicle() },
                            onContextualInteract = { viewModel.triggerContextualInteract() },
                            onDrivingInput = { t, b, s, hb, n -> viewModel.updateDrivingInput(t, b, s, hb, n) },
                            onAdvanceTime = { viewModel.advanceTimeOfDay() },
                            onOpenInventory = { viewModel.navigateTo(AppScreen.INVENTORY_GARAGE) },
                            onOpenMenu = { viewModel.navigateTo(AppScreen.SAVES_SETTINGS) }
                        )
                    }
                }
            }
        }

        AppScreen.INVENTORY_GARAGE -> {
            InventoryGarageScreen(
                items = inventoryItems,
                cash = hud.cash,
                vehicleBuild = vehicleBuild,
                onEquipOrBuy = { viewModel.equipOrBuyItem(it) },
                onUpdateTuning = { viewModel.updateVehicleTuning(it) },
                onBack = { viewModel.navigateBackToContext() }
            )
        }

        AppScreen.LEADERBOARD -> {
            LeaderboardScreen(
                entries = leaderboard,
                onBack = { viewModel.navigateTo(AppScreen.TITLE) }
            )
        }

        AppScreen.SAVES_SETTINGS -> {
            SavesAndSettingsScreen(
                saveSlots = saveSlots,
                quality = quality,
                voiceEnabled = voiceEnabled,
                hapticsEnabled = hapticsEnabled,
                touchSensitivity = touchSens,
                onSelectQuality = { viewModel.setGraphicsQuality(it) },
                onToggleVoice = { viewModel.setVoiceEnabled(it) },
                onToggleHaptics = { viewModel.setHapticsEnabled(it) },
                onTouchSensitivityChanged = { viewModel.setTouchSensitivity(it) },
                onSaveSlot = { id, name -> viewModel.saveToSlot(id, name) },
                onLoadSlot = { viewModel.loadFromSlot(it) },
                onDeleteSlot = { viewModel.deleteSlot(it) },
                onReplayFoundryCutscene = { viewModel.replayFoundryCutscene() },
                onReturnToTitle = { viewModel.navigateTo(AppScreen.TITLE) },
                onBack = { viewModel.navigateBackToContext() }
            )
        }
    }
}
