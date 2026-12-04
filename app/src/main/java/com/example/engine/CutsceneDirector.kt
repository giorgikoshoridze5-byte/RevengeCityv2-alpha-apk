package com.example.engine

import com.example.ai.VoiceProfile
import com.example.model.Vec3

data class CutsceneBeat(
    val durationSec: Float,
    val camStartPos: Vec3,
    val camEndPos: Vec3,
    val lookAtStart: Vec3,
    val lookAtEnd: Vec3,
    val speakerName: String,
    val line: String,
    val voiceProfile: VoiceProfile
)

data class CutsceneScript(
    val id: String,
    val title: String,
    val beats: List<CutsceneBeat>
)

data class CutsceneUiState(
    val isPlaying: Boolean = false,
    val title: String = "",
    val speakerName: String = "",
    val subtitle: String = "",
    val progress: Float = 0f
)

object CutsceneLibrary {

    val openingIntro = CutsceneScript(
        id = "cs_intro",
        title = "CHAPTER I — RETURN TO REVENGE CITY",
        beats = listOf(
            CutsceneBeat(
                durationSec = 4.6f,
                camStartPos = Vec3(-65f, 44f, 88f),
                camEndPos = Vec3(-18f, 22f, 48f),
                lookAtStart = Vec3(0f, 12f, 0f),
                lookAtEnd = Vec3(0f, 3f, 0f),
                speakerName = "Vex (Narrator)",
                line = "Five years after the Foundry betrayal, Neon Downtown still burns under Syndicate control.",
                voiceProfile = VoiceProfile.PLAYER_VEX
            ),
            CutsceneBeat(
                durationSec = 4.5f,
                camStartPos = Vec3(14f, 4.5f, 16f),
                camEndPos = Vec3(-10f, 3.0f, 12f),
                lookAtStart = Vec3(4f, 1.0f, 2f),
                lookAtEnd = Vec3(0f, 1.4f, 0f),
                speakerName = "Marcus 'The Broker'",
                line = "Your Interceptor GT is fueled and waiting, Vex. Talk to me at the plaza or hit the streets.",
                voiceProfile = VoiceProfile.MARCUS_BROKER
            ),
            CutsceneBeat(
                durationSec = 4.0f,
                camStartPos = Vec3(-8f, 3.2f, -10f),
                camEndPos = Vec3(0f, 3.8f, -12f),
                lookAtStart = Vec3(0f, 1.5f, 0f),
                lookAtEnd = Vec3(0f, 1.5f, 4f),
                speakerName = "Vex",
                line = "Time to dismantle Vance's empire—one district at a time.",
                voiceProfile = VoiceProfile.PLAYER_VEX
            )
        )
    )

    val foundryConfrontation = CutsceneScript(
        id = "cs_foundry",
        title = "CHAPTER II — FOUNDRY RECKONING",
        beats = listOf(
            CutsceneBeat(
                durationSec = 4.5f,
                camStartPos = Vec3(120f, 18f, 110f),
                camEndPos = Vec3(138f, 5f, 132f),
                lookAtStart = Vec3(145f, 2f, 145f),
                lookAtEnd = Vec3(145f, 2f, 145f),
                speakerName = "Sgt. Vance",
                line = "You actually drove into my Foundry? Enforcers, lock down every exit!",
                voiceProfile = VoiceProfile.SGT_VANCE
            )
        )
    )
}

class CutsceneDirector {
    private var activeScript: CutsceneScript? = null
    private var beatIndex: Int = 0
    private var beatTimer: Float = 0f
    private var lastSpokenBeatIndex: Int = -1

    var currentCamPos: Vec3 = Vec3(0f, 10f, -20f)
        private set
    var currentLookAt: Vec3 = Vec3(0f, 1f, 0f)
        private set

    val isPlaying: Boolean get() = activeScript != null

    fun start(script: CutsceneScript) {
        activeScript = script
        beatIndex = 0
        beatTimer = 0f
        lastSpokenBeatIndex = -1
        if (script.beats.isNotEmpty()) {
            currentCamPos = script.beats[0].camStartPos
            currentLookAt = script.beats[0].lookAtStart
        }
    }

    fun skip() {
        activeScript = null
        beatIndex = 0
        beatTimer = 0f
        lastSpokenBeatIndex = -1
    }

    /**
     * Advances cutscene camera & returns (CutsceneUiState, newlyTriggeredBeatOrNull)
     */
    fun update(dt: Float): Pair<CutsceneUiState, CutsceneBeat?> {
        val script = activeScript ?: return CutsceneUiState(isPlaying = false) to null
        if (beatIndex >= script.beats.size) {
            skip()
            return CutsceneUiState(isPlaying = false) to null
        }

        val beat = script.beats[beatIndex]
        var triggeredBeat: CutsceneBeat? = null
        if (lastSpokenBeatIndex != beatIndex) {
            lastSpokenBeatIndex = beatIndex
            triggeredBeat = beat
        }

        beatTimer += dt
        val rawT = (beatTimer / beat.durationSec).coerceIn(0f, 1f)
        // Smoothstep easing for cinematic camera glide
        val smoothT = rawT * rawT * (3f - 2f * rawT)
        currentCamPos = beat.camStartPos.lerp(beat.camEndPos, smoothT)
        currentLookAt = beat.lookAtStart.lerp(beat.lookAtEnd, smoothT)

        val totalProgress = (beatIndex + rawT) / script.beats.size.toFloat()

        if (beatTimer >= beat.durationSec) {
            beatIndex++
            beatTimer = 0f
            if (beatIndex >= script.beats.size) {
                skip()
                return CutsceneUiState(isPlaying = false) to triggeredBeat
            }
        }

        return CutsceneUiState(
            isPlaying = true,
            title = script.title,
            speakerName = beat.speakerName,
            subtitle = beat.line,
            progress = totalProgress
        ) to triggeredBeat
    }
}
