package com.example.engine

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.ai.NpcActor
import com.example.ai.NpcAiState
import com.example.model.GameControlMode
import com.example.model.GraphicsQuality
import com.example.model.Vec3
import com.example.vehicle.ChassisModule
import com.example.vehicle.VehiclePhysicsController
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class CityRenderer(
    private val simulation: CitySimulation,
    private val onCutsceneTick: (Float) -> Unit,
    private val onHudFrameTick: (Int) -> Unit
) : GLSurfaceView.Renderer {

    private var program = 0
    private var uMVP = 0
    private var uModel = 0
    private var uNormal = 0
    private var uCamPos = 0
    private var uSunDir = 0
    private var uSunColor = 0
    private var uSkyColor = 0
    private var uGroundColor = 0
    private var uFogColor = 0
    private var uFogStart = 0
    private var uFogEnd = 0
    private var uColorTint = 0
    private var uNightFactor = 0
    private var uTime = 0
    private var uMaterialMode = 0
    private var elapsedRenderSec = 0f

    // Meshes
    private lateinit var unitCube: GpuMesh
    private lateinit var skyDome: GpuMesh
    private lateinit var shadowBlob: GpuMesh
    private lateinit var roadGround: GpuMesh
    private lateinit var oceanTile: GpuMesh

    private lateinit var skyCrimson: GpuMesh
    private lateinit var skyCyan: GpuMesh
    private lateinit var skyAmber: GpuMesh
    private lateinit var warehouseMesh: GpuMesh
    private lateinit var villaMesh: GpuMesh
    private lateinit var containerRed: GpuMesh
    private lateinit var containerCyan: GpuMesh
    private lateinit var treeMesh: GpuMesh
    private lateinit var palmTreeMesh: GpuMesh
    private lateinit var celestialDiscMesh: GpuMesh
    private lateinit var streetLampMesh: GpuMesh
    private lateinit var weaponPropMesh: GpuMesh
    private lateinit var rampMesh: GpuMesh
    private lateinit var barrelMesh: GpuMesh
    private lateinit var crateMesh: GpuMesh

    // Modular Vehicles: (paintShellMesh, trimGlassLightsMesh)
    private val carChassisMeshes = mutableMapOf<Int, Pair<GpuMesh, GpuMesh>>()
    private lateinit var wheelMesh: GpuMesh
    private lateinit var spoilerMesh: GpuMesh

    // Articulated Realistic Human Characters (indexed by outfit archetype)
    private data class CharacterRigMeshes(
        val head: GpuMesh,
        val torso: GpuMesh,
        val arm: GpuMesh,
        val leg: GpuMesh,
        val isMale: Boolean
    )
    private val characterRigs = mutableMapOf<Int, CharacterRigMeshes>()

    // Matrices
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val normalMatrix = FloatArray(9)

    private var smoothCamPos = Vec3(0f, 6f, -18f)
    private var smoothCamLook = Vec3(0f, 1f, 0f)

    private var lastFrameNs = System.nanoTime()
    private var fpsAccumTime = 0f
    private var fpsFrames = 0
    private var currentFps = 60
    private var hudPushTimer = 0f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)

        program = Shaders.compileProgram()
        uMVP = GLES30.glGetUniformLocation(program, "uMVPMatrix")
        uModel = GLES30.glGetUniformLocation(program, "uModelMatrix")
        uNormal = GLES30.glGetUniformLocation(program, "uNormalMatrix")
        uCamPos = GLES30.glGetUniformLocation(program, "uCameraPos")
        uSunDir = GLES30.glGetUniformLocation(program, "uSunDir")
        uSunColor = GLES30.glGetUniformLocation(program, "uSunColor")
        uSkyColor = GLES30.glGetUniformLocation(program, "uSkyColor")
        uGroundColor = GLES30.glGetUniformLocation(program, "uGroundColor")
        uFogColor = GLES30.glGetUniformLocation(program, "uFogColor")
        uFogStart = GLES30.glGetUniformLocation(program, "uFogStart")
        uFogEnd = GLES30.glGetUniformLocation(program, "uFogEnd")
        uColorTint = GLES30.glGetUniformLocation(program, "uColorTint")
        uNightFactor = GLES30.glGetUniformLocation(program, "uNightFactor")
        uTime = GLES30.glGetUniformLocation(program, "uTime")
        uMaterialMode = GLES30.glGetUniformLocation(program, "uMaterialMode")

        buildMeshes()
    }

    private fun buildMeshes() {
        unitCube = MeshFactory.buildUnitCube()
        skyDome = MeshFactory.buildSkyDome()
        shadowBlob = MeshFactory.buildShadowBlob()
        roadGround = MeshFactory.buildGroundTile(1040f, 0.11f, 0.12f, 0.15f)
        oceanTile = MeshFactory.buildGroundTile(240f, 0.04f, 0.22f, 0.38f)

        skyCrimson = MeshFactory.buildSkyscraper(11, 1.0f, 0.18f, 0.34f)
        skyCyan = MeshFactory.buildSkyscraper(14, 0.05f, 0.88f, 1.0f)
        skyAmber = MeshFactory.buildSkyscraper(9, 1.0f, 0.72f, 0.06f)
        warehouseMesh = MeshFactory.buildIndustrialWarehouse()
        villaMesh = MeshFactory.buildVilla()
        containerRed = MeshFactory.buildShippingContainer(0.75f, 0.16f, 0.18f)
        containerCyan = MeshFactory.buildShippingContainer(0.08f, 0.58f, 0.72f)
        treeMesh = MeshFactory.buildTree()
        palmTreeMesh = MeshFactory.buildPalmTree()
        celestialDiscMesh = MeshFactory.buildCelestialDisc()
        streetLampMesh = MeshFactory.buildStreetLamp()
        weaponPropMesh = MeshFactory.buildWeaponProp()
        rampMesh = MeshFactory.buildStuntRamp()
        barrelMesh = MeshFactory.buildExplosiveBarrel()
        crateMesh = MeshFactory.buildLootCrate()

        // Cars split into metallic paint shell + trim/glass/lights so paint never tints glass or headlights
        for (chassis in ChassisModule.entries) {
            carChassisMeshes[chassis.styleIndex] = MeshFactory.buildCarMeshes(chassis.styleIndex)
        }
        wheelMesh = MeshFactory.buildWheel()
        spoilerMesh = MeshFactory.buildSpoiler()

        // 0: Main Protagonist Vex — Rugged athletic man (short dark hair, beard stubble, leather jacket over grey tee, jeans, boots)
        characterRigs[0] = CharacterRigMeshes(
            head = MeshFactory.buildRealisticHead(0.86f, 0.69f, 0.57f, 0.11f, 0.10f, 0.10f, isMale = true, hasBeard = true, hairStyle = 1),
            torso = MeshFactory.buildRealisticTorso(0.16f, 0.17f, 0.21f, 0.56f, 0.58f, 0.62f, isMale = true),
            arm = MeshFactory.buildRealisticArm(0.16f, 0.17f, 0.21f, 0.86f, 0.69f, 0.57f, isMale = true),
            leg = MeshFactory.buildRealisticLeg(0.14f, 0.19f, 0.29f, 0.10f, 0.09f, 0.09f, isMale = true),
            isMale = true
        )
        // 1: Marcus 'The Broker' — Tailored charcoal suit, crisp shirt, neatly trimmed beard
        characterRigs[1] = CharacterRigMeshes(
            head = MeshFactory.buildRealisticHead(0.58f, 0.41f, 0.31f, 0.07f, 0.07f, 0.08f, isMale = true, hasBeard = true, hairStyle = 0),
            torso = MeshFactory.buildRealisticTorso(0.14f, 0.14f, 0.18f, 0.90f, 0.88f, 0.84f, isMale = true),
            arm = MeshFactory.buildRealisticArm(0.14f, 0.14f, 0.18f, 0.58f, 0.41f, 0.31f, isMale = true),
            leg = MeshFactory.buildRealisticLeg(0.12f, 0.12f, 0.15f, 0.08f, 0.07f, 0.07f, isMale = true),
            isMale = true
        )
        // 2: Elena 'Viper' — Mechanic jacket, ponytail, realistic facial features
        characterRigs[2] = CharacterRigMeshes(
            head = MeshFactory.buildRealisticHead(0.88f, 0.72f, 0.60f, 0.18f, 0.12f, 0.10f, isMale = false, hasBeard = false, hairStyle = 3),
            torso = MeshFactory.buildRealisticTorso(0.14f, 0.26f, 0.36f, 0.88f, 0.90f, 0.92f, isMale = false),
            arm = MeshFactory.buildRealisticArm(0.14f, 0.26f, 0.36f, 0.88f, 0.72f, 0.60f, isMale = false),
            leg = MeshFactory.buildRealisticLeg(0.16f, 0.22f, 0.32f, 0.18f, 0.18f, 0.22f, isMale = false),
            isMale = false
        )
        // 3: Sgt. Vance & Syndicate Enforcers — Tactical armored vest & rugged male build
        characterRigs[3] = CharacterRigMeshes(
            head = MeshFactory.buildRealisticHead(0.76f, 0.59f, 0.48f, 0.15f, 0.14f, 0.14f, isMale = true, hasBeard = true, hairStyle = 0),
            torso = MeshFactory.buildRealisticTorso(0.16f, 0.18f, 0.20f, 0.26f, 0.22f, 0.22f, isMale = true),
            arm = MeshFactory.buildRealisticArm(0.22f, 0.23f, 0.25f, 0.76f, 0.59f, 0.48f, isMale = true),
            leg = MeshFactory.buildRealisticLeg(0.14f, 0.15f, 0.17f, 0.08f, 0.08f, 0.09f, isMale = true),
            isMale = true
        )
        // 4: Kai 'Whisper' — Street cap & olive bomber jacket
        characterRigs[4] = CharacterRigMeshes(
            head = MeshFactory.buildRealisticHead(0.82f, 0.65f, 0.52f, 0.12f, 0.10f, 0.09f, isMale = true, hasBeard = false, hairStyle = 4),
            torso = MeshFactory.buildRealisticTorso(0.16f, 0.28f, 0.22f, 0.82f, 0.84f, 0.82f, isMale = true),
            arm = MeshFactory.buildRealisticArm(0.16f, 0.28f, 0.22f, 0.82f, 0.65f, 0.52f, isMale = true),
            leg = MeshFactory.buildRealisticLeg(0.15f, 0.16f, 0.20f, 0.84f, 0.84f, 0.86f, isMale = true),
            isMale = true
        )
        // 5..8: Diverse Real-Life City Civilians (Men & Women in street fashion)
        characterRigs[5] = CharacterRigMeshes(
            head = MeshFactory.buildRealisticHead(0.87f, 0.70f, 0.58f, 0.34f, 0.22f, 0.12f, isMale = true, hasBeard = false, hairStyle = 1),
            torso = MeshFactory.buildRealisticTorso(0.26f, 0.42f, 0.64f, 0.90f, 0.90f, 0.92f, isMale = true),
            arm = MeshFactory.buildRealisticArm(0.26f, 0.42f, 0.64f, 0.87f, 0.70f, 0.58f, isMale = true),
            leg = MeshFactory.buildRealisticLeg(0.22f, 0.24f, 0.30f, 0.88f, 0.88f, 0.88f, isMale = true),
            isMale = true
        )
        characterRigs[6] = CharacterRigMeshes(
            head = MeshFactory.buildRealisticHead(0.72f, 0.54f, 0.42f, 0.10f, 0.08f, 0.08f, isMale = false, hasBeard = false, hairStyle = 3),
            torso = MeshFactory.buildRealisticTorso(0.68f, 0.34f, 0.28f, 0.94f, 0.90f, 0.86f, isMale = false),
            arm = MeshFactory.buildRealisticArm(0.68f, 0.34f, 0.28f, 0.72f, 0.54f, 0.42f, isMale = false),
            leg = MeshFactory.buildRealisticLeg(0.16f, 0.18f, 0.24f, 0.18f, 0.16f, 0.16f, isMale = false),
            isMale = false
        )
        characterRigs[7] = CharacterRigMeshes(
            head = MeshFactory.buildRealisticHead(0.64f, 0.46f, 0.35f, 0.08f, 0.08f, 0.09f, isMale = true, hasBeard = true, hairStyle = 4),
            torso = MeshFactory.buildRealisticTorso(0.56f, 0.38f, 0.20f, 0.20f, 0.20f, 0.22f, isMale = true),
            arm = MeshFactory.buildRealisticArm(0.56f, 0.38f, 0.20f, 0.64f, 0.46f, 0.35f, isMale = true),
            leg = MeshFactory.buildRealisticLeg(0.14f, 0.14f, 0.16f, 0.22f, 0.18f, 0.14f, isMale = true),
            isMale = true
        )
        characterRigs[8] = CharacterRigMeshes(
            head = MeshFactory.buildRealisticHead(0.90f, 0.75f, 0.64f, 0.52f, 0.38f, 0.20f, isMale = false, hasBeard = false, hairStyle = 3),
            torso = MeshFactory.buildRealisticTorso(0.22f, 0.52f, 0.46f, 0.94f, 0.94f, 0.94f, isMale = false),
            arm = MeshFactory.buildRealisticArm(0.22f, 0.52f, 0.46f, 0.90f, 0.75f, 0.64f, isMale = false),
            leg = MeshFactory.buildRealisticLeg(0.18f, 0.24f, 0.36f, 0.92f, 0.90f, 0.88f, isMale = false),
            isMale = false
        )
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / maxOf(1, height).toFloat()
        Matrix.perspectiveM(projMatrix, 0, 58f, aspect, 0.5f, 680f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val nowNs = System.nanoTime()
        val rawDt = ((nowNs - lastFrameNs) / 1_000_000_000.0).toFloat().coerceIn(0.004f, 0.05f)
        lastFrameNs = nowNs
        elapsedRenderSec += rawDt

        // FPS Calculation
        fpsAccumTime += rawDt
        fpsFrames++
        if (fpsAccumTime >= 0.5f) {
            currentFps = (fpsFrames / fpsAccumTime).toInt()
            fpsAccumTime = 0f
            fpsFrames = 0
        }

        // Advance simulation & cutscenes
        if (simulation.cutsceneDirector.isPlaying) {
            onCutsceneTick(rawDt)
        } else {
            simulation.step(rawDt, currentFps)
        }

        hudPushTimer += rawDt
        if (hudPushTimer >= 0.08f) {
            hudPushTimer = 0f
            onHudFrameTick(currentFps)
        }

        renderScene()
    }

    private fun renderScene() {
        val quality: GraphicsQuality
        val timeHours: Float
        val camPos: Vec3
        val camLook: Vec3
        val playerPos: Vec3
        val playerYaw: Float
        val playerWalk: Float
        val playerSpeed: Float
        val controlMode: GameControlMode
        val outfitR: Float
        val outfitG: Float
        val outfitB: Float
        val activeMissionPos: Vec3?

        synchronized(simulation.lock) {
            quality = simulation.graphicsQuality
            timeHours = simulation.timeOfDayHours
            playerPos = simulation.playerPos
            playerYaw = simulation.playerYawDeg
            playerWalk = simulation.playerWalkCycle
            playerSpeed = simulation.playerMoveSpeed
            controlMode = simulation.controlMode
            outfitR = simulation.equippedOutfit.accentColor.first
            outfitG = simulation.equippedOutfit.accentColor.second
            outfitB = simulation.equippedOutfit.accentColor.third
            activeMissionPos = simulation.activeMission?.targetPos

            if (simulation.cutsceneDirector.isPlaying) {
                camPos = simulation.cutsceneDirector.currentCamPos
                camLook = simulation.cutsceneDirector.currentLookAt
                smoothCamPos = camPos
                smoothCamLook = camLook
            } else {
                val targetCamDist = if (controlMode == GameControlMode.DRIVING) {
                    8.5f + (simulation.activeVehicle.speedKmh / 90f).coerceAtMost(3.5f)
                } else 6.2f
                val targetCamHeight = if (controlMode == GameControlMode.DRIVING) 3.4f else 2.6f

                val yawForCam = if (controlMode == GameControlMode.DRIVING) {
                    simulation.activeVehicle.yawDeg + simulation.cameraYawDeg * 0.25f
                } else {
                    simulation.cameraYawDeg
                }
                val rad = Math.toRadians(yawForCam.toDouble()).toFloat()
                val desiredPos = Vec3(
                    playerPos.x - sin(rad) * targetCamDist,
                    playerPos.y + targetCamHeight,
                    playerPos.z - cos(rad) * targetCamDist
                )
                val desiredLook = playerPos + Vec3(0f, 1.35f, 0f)
                val lerpFactor = if (controlMode == GameControlMode.DRIVING) 0.16f else 0.24f
                smoothCamPos = smoothCamPos.lerp(desiredPos, lerpFactor)
                smoothCamLook = smoothCamLook.lerp(desiredLook, 0.30f)
                camPos = smoothCamPos
                camLook = smoothCamLook
            }
        }

        // Compute rich 4-phase Day/Night Cycle & orbiting Sun/Moon arc from timeOfDayHours
        val sunOrbitRad = ((timeHours - 6f) / 24f) * 6.28318f
        val sunHeight = sin(sunOrbitRad) // +1 at noon (12h), 0 at 6h/18h, -1 at midnight (0h)
        val sunHoriz = cos(sunOrbitRad)  // +1 at dawn (6h), -1 at dusk (18h)
        val dayT = (sunHeight * 0.5f + 0.5f).coerceIn(0f, 1f)
        val nightFactor = (1f - (sunHeight * 1.45f + 0.35f).coerceIn(0f, 1f)).coerceIn(0f, 1f)
        val twilightFactor = (1f - abs(sunHeight) * 2.8f).coerceIn(0f, 1f)

        val skyR = 0.05f + dayT * 0.32f + twilightFactor * 0.38f
        val skyG = 0.05f + dayT * 0.54f + twilightFactor * 0.16f
        val skyB = 0.14f + dayT * 0.72f + twilightFactor * 0.06f
        val fogR = 0.07f + dayT * 0.28f + twilightFactor * 0.32f
        val fogG = 0.06f + dayT * 0.42f + twilightFactor * 0.14f
        val fogB = 0.15f + dayT * 0.54f + twilightFactor * 0.08f

        val sunDirX = sunHoriz * 0.78f
        val sunDirY = if (sunHeight >= 0f) maxOf(0.12f, sunHeight) else maxOf(0.18f, -sunHeight * 0.65f)
        val sunDirZ = 0.42f

        val sunColR = 0.42f + dayT * 0.58f + twilightFactor * 0.24f
        val sunColG = 0.45f + dayT * 0.50f - twilightFactor * 0.06f
        val sunColB = 0.68f + dayT * 0.26f - twilightFactor * 0.28f

        GLES30.glClearColor(skyR, skyG, skyB, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        Matrix.setLookAtM(
            viewMatrix, 0,
            camPos.x, camPos.y, camPos.z,
            camLook.x, camLook.y, camLook.z,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES30.glUseProgram(program)
        GLES30.glUniform3f(uCamPos, camPos.x, camPos.y, camPos.z)
        GLES30.glUniform3f(uSunDir, sunDirX, sunDirY, sunDirZ)
        GLES30.glUniform3f(uSunColor, sunColR, sunColG, sunColB)
        GLES30.glUniform3f(uSkyColor, skyR * 1.15f, skyG * 1.15f, skyB * 1.2f)
        GLES30.glUniform3f(uGroundColor, 0.12f + dayT * 0.14f, 0.12f + dayT * 0.13f, 0.16f + dayT * 0.10f)
        GLES30.glUniform3f(uFogColor, fogR, fogG, fogB)
        GLES30.glUniform1f(uFogStart, quality.drawDistance * 0.44f)
        GLES30.glUniform1f(uFogEnd, quality.drawDistance)
        GLES30.glUniform1f(uNightFactor, nightFactor)
        GLES30.glUniform1f(uTime, elapsedRenderSec)
        GLES30.glUniform3f(uColorTint, 1f, 1f, 1f)

        // 0. Atmospheric Sky Gradient Dome + Orbiting Sun & Moon (drawn behind world)
        GLES30.glDepthMask(false)
        GLES30.glUniform1i(uMaterialMode, 0)
        val skyTintR = 0.28f + dayT * 0.62f + twilightFactor * 0.42f
        val skyTintG = 0.26f + dayT * 0.72f + twilightFactor * 0.14f
        val skyTintB = 0.48f + dayT * 0.56f
        drawMesh(skyDome, camPos.x, 0f, camPos.z, 0f, 1f, 1f, 1f, skyTintR, skyTintG, skyTintB)

        // Visible Sun during day/dawn/sunset, visible glowing Moon at night
        val skyDist = 380f
        if (sunHeight > -0.15f) {
            val sx = camPos.x + sunHoriz * skyDist * 0.85f
            val sy = (sunHeight * 240f).coerceAtLeast(-25f)
            val sz = camPos.z + 150f
            drawMesh(celestialDiscMesh, sx, sy, sz, 0f, 18f, 18f, 18f, 1.0f, 0.88f - twilightFactor * 0.35f, 0.52f - twilightFactor * 0.32f)
        }
        if (sunHeight < 0.15f) {
            val mx = camPos.x - sunHoriz * skyDist * 0.85f
            val my = (-sunHeight * 225f).coerceAtLeast(-25f)
            val mz = camPos.z + 150f
            drawMesh(celestialDiscMesh, mx, my, mz, 0f, 13f, 13f, 13f, 0.82f, 0.90f, 1.0f)
        }
        GLES30.glDepthMask(true)

        // 1. Ground & District Biomes (procedural asphalt roads, paver sidewalks, park grass & desert sand)
        GLES30.glUniform1i(uMaterialMode, 2)
        drawMesh(roadGround, 0f, -0.02f, 0f, 0f, 1f, 1f, 1f)
        GLES30.glUniform1i(uMaterialMode, 3)
        drawMesh(oceanTile, -430f, 0.02f, 430f, 0f, 1f, 1f, 1f)
        GLES30.glUniform1i(uMaterialMode, 0)

        val drawDistSq = quality.drawDistance * quality.drawDistance

        // Streetlights along main avenues
        drawStreetLamps(camPos, drawDistSq)

        // 2. Buildings, Landmarks & Living Wind-Swaying Trees (distance culled)
        for (b in WorldMap.buildings) {
            val dx = b.pos.x - camPos.x
            val dz = b.pos.z - camPos.z
            if (dx * dx + dz * dz > drawDistSq) continue
            val isSkyscraper = b.archetype == BuildingArchetype.SKYSCRAPER_CRIMSON ||
                b.archetype == BuildingArchetype.SKYSCRAPER_CYAN ||
                b.archetype == BuildingArchetype.SKYSCRAPER_AMBER
            GLES30.glUniform1i(uMaterialMode, if (isSkyscraper) 1 else 0)
            val mesh = when (b.archetype) {
                BuildingArchetype.SKYSCRAPER_CRIMSON -> skyCrimson
                BuildingArchetype.SKYSCRAPER_CYAN -> skyCyan
                BuildingArchetype.SKYSCRAPER_AMBER -> skyAmber
                BuildingArchetype.WAREHOUSE -> warehouseMesh
                BuildingArchetype.VILLA -> villaMesh
                BuildingArchetype.CONTAINER_RED -> containerRed
                BuildingArchetype.CONTAINER_CYAN -> containerCyan
                BuildingArchetype.TREE -> treeMesh
                BuildingArchetype.PALM_TREE -> palmTreeMesh
            }
            if (b.archetype == BuildingArchetype.TREE || b.archetype == BuildingArchetype.PALM_TREE) {
                val swayDeg = sin(elapsedRenderSec * 1.45f + b.pos.x * 0.19f + b.pos.z * 0.13f) * 2.1f
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, b.pos.x, b.pos.y, b.pos.z)
                Matrix.rotateM(modelMatrix, 0, b.yawDeg, 0f, 1f, 0f)
                Matrix.rotateM(modelMatrix, 0, swayDeg, 0f, 0f, 1f)
                Matrix.scaleM(modelMatrix, 0, b.scaleY, b.scaleY, b.scaleY)
                submitMesh(mesh, 1f, 1f, 1f)
            } else {
                drawMesh(mesh, b.pos.x, b.pos.y, b.pos.z, b.yawDeg, 1f, b.scaleY, 1f)
            }
        }
        GLES30.glUniform1i(uMaterialMode, 0)

        // 3. Stunt Ramps
        for (ramp in WorldMap.ramps) {
            val dx = ramp.pos.x - camPos.x
            val dz = ramp.pos.z - camPos.z
            if (dx * dx + dz * dz > drawDistSq) continue
            drawMesh(rampMesh, ramp.pos.x, ramp.pos.y, ramp.pos.z, ramp.yawDeg, 1f, 1f, 1f)
        }

        // 4. Garage Pads & Active Mission Beacon
        for (g in WorldMap.garages) {
            drawMesh(unitCube, g.pos.x, 0.05f, g.pos.z, 0f, 7f, 0.1f, 7f, 0.0f, 0.9f, 1.0f)
            drawMesh(unitCube, g.pos.x, 4.5f, g.pos.z, 0f, 0.45f, 9f, 0.45f, 0.0f, 0.9f, 1.0f)
        }
        activeMissionPos?.let { mPos ->
            drawMesh(unitCube, mPos.x, 9f, mPos.z, 45f, 0.7f, 18f, 0.7f, 1.0f, 0.72f, 0.08f)
        }

        synchronized(simulation.lock) {
            // 5. Interactive Props
            for (prop in simulation.props) {
                if (prop.isDestroyed) continue
                val dx = prop.pos.x - camPos.x
                val dz = prop.pos.z - camPos.z
                if (dx * dx + dz * dz > drawDistSq) continue
                when (prop.type) {
                    InteractivePropType.EXPLOSIVE_BARREL -> drawMesh(barrelMesh, prop.pos.x, prop.pos.y, prop.pos.z, 0f, 1f, 1f, 1f)
                    InteractivePropType.LOOT_CRATE -> drawMesh(crateMesh, prop.pos.x, prop.pos.y, prop.pos.z, 0f, 1f, 1f, 1f)
                    InteractivePropType.TRAFFIC_CONE -> drawMesh(unitCube, prop.pos.x, 0.35f, prop.pos.z, 0f, 0.4f, 0.7f, 0.4f, 1f, 0.42f, 0.05f)
                }
            }

            // 6. Modular Vehicles (Player Car + Traffic)
            drawVehicle(simulation.playerCar)
            if (quality.enableTraffic) {
                for (car in simulation.trafficCars) {
                    val dx = car.pos.x - camPos.x
                    val dz = car.pos.z - camPos.z
                    if (dx * dx + dz * dz <= drawDistSq) {
                        drawVehicle(car)
                    }
                }
            }

            // 7. Protagonist Vex (rugged male on foot)
            if (controlMode == GameControlMode.ON_FOOT) {
                drawCharacter(
                    rigIndex = 0,
                    pos = playerPos,
                    yawDeg = playerYaw,
                    walkCycle = playerWalk,
                    isMoving = playerSpeed > 0.2f,
                    isAiming = false,
                    isSocializing = false,
                    phaseSeed = 0f,
                    tintR = 0.88f + outfitR * 0.22f,
                    tintG = 0.88f + outfitG * 0.22f,
                    tintB = 0.88f + outfitB * 0.22f
                )
            }

            // 8. AI NPCs
            for (npc in simulation.npcs) {
                if (npc.blackboard.health <= 0f) continue
                val dx = npc.pos.x - camPos.x
                val dz = npc.pos.z - camPos.z
                if (dx * dx + dz * dz > drawDistSq) continue
                drawNpc(npc)
            }

            // 9. Particles & Combat Tracers
            for (p in simulation.particles) {
                drawMesh(unitCube, p.pos.x, p.pos.y, p.pos.z, 0f, p.size, p.size, p.size, p.r, p.g, p.b)
            }
            for (t in simulation.tracers) {
                val mid = (t.start + t.end) * 0.5f
                val d = t.end - t.start
                val len = d.length().coerceAtLeast(0.2f)
                val yaw = Math.toDegrees(atan2(d.x.toDouble(), d.z.toDouble())).toFloat()
                drawMesh(unitCube, mid.x, mid.y, mid.z, yaw, 0.12f, 0.12f, len, t.r, t.g, t.b)
            }
        }
    }

    private fun drawStreetLamps(camPos: Vec3, drawDistSq: Float) {
        val baseX = ((camPos.x / 60f).toInt()) * 60f
        val baseZ = ((camPos.z / 60f).toInt()) * 60f
        for (gx in -3..3) {
            val roadX = baseX + gx * 60f
            if (abs(roadX) > 360f) continue
            for (gz in -3..3) {
                val roadZ = baseZ + gz * 60f
                if (abs(roadZ) > 360f) continue
                val lx = roadX - 7.6f
                val lz = roadZ - 7.6f
                val dx = lx - camPos.x
                val dz = lz - camPos.z
                if (dx * dx + dz * dz <= drawDistSq) {
                    drawMesh(streetLampMesh, lx, 0f, lz, 0f, 1f, 1f, 1f)
                }
            }
        }
    }

    private fun drawVehicle(car: VehiclePhysicsController) {
        val build = car.build
        val (r, g, b) = if (car.isPlayerCar) {
            build.chassis.colorRgb
        } else {
            when ((car.id.hashCode() and 0x7FFFFFFF) % 7) {
                0 -> Triple(0.84f, 0.14f, 0.18f)
                1 -> Triple(0.12f, 0.34f, 0.78f)
                2 -> Triple(0.76f, 0.80f, 0.86f)
                3 -> Triple(0.92f, 0.44f, 0.10f)
                4 -> Triple(0.10f, 0.56f, 0.38f)
                5 -> Triple(0.24f, 0.26f, 0.30f)
                else -> Triple(0.90f, 0.70f, 0.14f)
            }
        }
        val (paintMesh, trimMesh) = carChassisMeshes[build.chassis.styleIndex] ?: carChassisMeshes[0]!!
        val rideOffset = build.suspension.rideHeightOffset

        // Ground shadow blob & player car neon underglow
        GLES30.glUniform1i(uMaterialMode, 0)
        drawMesh(shadowBlob, car.pos.x, 0.04f, car.pos.z, car.yawDeg, 2.35f, 1f, 4.75f)
        if (car.isPlayerCar) {
            drawMesh(unitCube, car.pos.x, 0.06f, car.pos.z, car.yawDeg, 1.75f, 0.04f, 3.65f, 0.0f, 0.88f, 1.0f)
        }

        // Car metallic clearcoat body + crisp glass/trim/lights with pitch/roll suspension dynamics
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, car.pos.x, car.pos.y + rideOffset, car.pos.z)
        Matrix.rotateM(modelMatrix, 0, car.yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, car.chassisPitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, car.chassisRollDeg, 0f, 0f, 1f)
        GLES30.glUniform1i(uMaterialMode, 6)
        submitMesh(paintMesh, r, g, b)
        GLES30.glUniform1i(uMaterialMode, 0)
        submitMesh(trimMesh, 1f, 1f, 1f)

        // Twin Nitro Exhaust Flames when boosting
        if (car.isNitroActive) {
            val flameLen = 0.75f + 0.25f * sin(elapsedRenderSec * 42f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, car.pos.x, car.pos.y + rideOffset, car.pos.z)
            Matrix.rotateM(modelMatrix, 0, car.yawDeg, 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, -0.55f, 0.34f, -2.28f - flameLen * 0.5f)
            Matrix.scaleM(modelMatrix, 0, 0.18f, 0.18f, flameLen)
            submitMesh(unitCube, 0.1f, 0.95f, 1.0f)

            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, car.pos.x, car.pos.y + rideOffset, car.pos.z)
            Matrix.rotateM(modelMatrix, 0, car.yawDeg, 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, 0.55f, 0.34f, -2.28f - flameLen * 0.5f)
            Matrix.scaleM(modelMatrix, 0, 0.18f, 0.18f, flameLen)
            submitMesh(unitCube, 0.1f, 0.95f, 1.0f)
        }

        if (build.aero.hasSpoiler) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, car.pos.x, car.pos.y + rideOffset, car.pos.z)
            Matrix.rotateM(modelMatrix, 0, car.yawDeg, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, car.chassisPitchDeg, 1f, 0f, 0f)
            Matrix.rotateM(modelMatrix, 0, car.chassisRollDeg, 0f, 0f, 1f)
            Matrix.translateM(modelMatrix, 0, 0f, 0.85f, -1.95f)
            submitMesh(spoilerMesh, 1f, 1f, 1f)
        }

        // 4 Independent Spinning & Steering Wheels
        val wheelOffsets = listOf(
            Triple(-0.98f, 0.38f, 1.38f),  // Front Left
            Triple(0.98f, 0.38f, 1.38f),   // Front Right
            Triple(-0.98f, 0.38f, -1.38f), // Rear Left
            Triple(0.98f, 0.38f, -1.38f)   // Rear Right
        )
        wheelOffsets.forEachIndexed { idx, (wx, wy, wz) ->
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, car.pos.x, car.pos.y, car.pos.z)
            Matrix.rotateM(modelMatrix, 0, car.yawDeg, 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, wx, wy, wz)
            if (idx < 2) {
                Matrix.rotateM(modelMatrix, 0, car.steerVisualDeg, 0f, 1f, 0f)
            }
            Matrix.rotateM(modelMatrix, 0, car.wheelSpinDeg, 1f, 0f, 0f)
            submitMesh(wheelMesh, 1f, 1f, 1f)
        }
    }

    private fun drawNpc(npc: NpcActor) {
        val isAiming = npc.blackboard.currentState == NpcAiState.COMBAT_ATTACK ||
            npc.blackboard.currentState == NpcAiState.COMBAT_STRAFE
        val isSocializing = npc.blackboard.currentState == NpcAiState.SOCIALIZING ||
            npc.blackboard.currentState == NpcAiState.DIALOGUE
        drawCharacter(
            rigIndex = npc.outfitIndex,
            pos = npc.pos,
            yawDeg = npc.yawDeg,
            walkCycle = npc.walkCycle,
            isMoving = npc.currentMoveSpeed > 0.2f,
            isAiming = isAiming,
            isSocializing = isSocializing,
            phaseSeed = (npc.id.hashCode() and 0xFF) * 0.13f,
            tintR = 1f,
            tintG = 1f,
            tintB = 1f
        )
    }

    private fun drawCharacter(
        rigIndex: Int,
        pos: Vec3,
        yawDeg: Float,
        walkCycle: Float,
        isMoving: Boolean,
        isAiming: Boolean,
        isSocializing: Boolean,
        phaseSeed: Float,
        tintR: Float,
        tintG: Float,
        tintB: Float
    ) {
        val rig = characterRigs[rigIndex] ?: characterRigs[5]!!
        val swing = if (isMoving) sin(walkCycle) * 30f else 0f
        val breatheY = if (isMoving) abs(sin(walkCycle)) * 0.03f else sin(elapsedRenderSec * 2.4f + phaseSeed) * 0.012f
        val headLookYaw = if (!isMoving && !isAiming) sin(elapsedRenderSec * 0.95f + phaseSeed) * 14f else 0f
        val socialArmWave = if (isSocializing && !isMoving && !isAiming) sin(elapsedRenderSec * 3.1f + phaseSeed) * 16f - 18f else 0f
        val shoulderX = if (rig.isMale) 0.28f else 0.24f
        val hipX = if (rig.isMale) 0.12f else 0.105f

        drawMesh(shadowBlob, pos.x, pos.y + 0.03f, pos.z, yawDeg, 0.70f, 1f, 0.70f)

        // Torso with lifelike breathing / stride bob
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, pos.x, pos.y + 0.66f + breatheY, pos.z)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        submitMesh(rig.torso, tintR, tintG, tintB)

        // Head with natural idle glance turn
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, pos.x, pos.y + 1.32f + breatheY, pos.z)
        Matrix.rotateM(modelMatrix, 0, yawDeg + headLookYaw, 0f, 1f, 0f)
        submitMesh(rig.head, 1f, 1f, 1f)

        // Left & Right Arms (swinging naturally or gesturing when conversing)
        val leftArmPitch = if (isMoving) -swing else socialArmWave * 0.5f
        val rightArmPitch = when {
            isAiming -> -82f
            isMoving -> swing
            isSocializing -> socialArmWave
            else -> sin(elapsedRenderSec * 1.4f + phaseSeed) * 3f
        }
        drawCharacterPart(rig.arm, pos, yawDeg, -shoulderX, 1.26f + breatheY, 0f, leftArmPitch, tintR, tintG, tintB)
        drawCharacterPart(rig.arm, pos, yawDeg, shoulderX, 1.26f + breatheY, 0f, rightArmPitch, tintR, tintG, tintB)
        if (isAiming || rigIndex == 0) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, pos.x, pos.y, pos.z)
            Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, shoulderX, 1.26f + breatheY, 0f)
            Matrix.rotateM(modelMatrix, 0, if (isAiming) -82f else -12f, 1f, 0f, 0f)
            Matrix.translateM(modelMatrix, 0, 0f, -0.52f, 0.04f)
            submitMesh(weaponPropMesh, 1f, 1f, 1f)
        }

        // Left & Right Legs
        drawCharacterPart(rig.leg, pos, yawDeg, -hipX, 0.68f, 0f, swing, 1f, 1f, 1f)
        drawCharacterPart(rig.leg, pos, yawDeg, hipX, 0.68f, 0f, -swing, 1f, 1f, 1f)
    }

    private fun drawCharacterPart(
        mesh: GpuMesh,
        rootPos: Vec3,
        yawDeg: Float,
        lx: Float, ly: Float, lz: Float,
        pitchDeg: Float,
        tintR: Float, tintG: Float, tintB: Float
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, rootPos.x, rootPos.y, rootPos.z)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.translateM(modelMatrix, 0, lx, ly, lz)
        Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
        submitMesh(mesh, tintR, tintG, tintB)
    }

    private fun drawMesh(
        mesh: GpuMesh,
        x: Float, y: Float, z: Float,
        yawDeg: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float = 1f, g: Float = 1f, b: Float = 1f
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (yawDeg != 0f) Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        if (sx != 1f || sy != 1f || sz != 1f) Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        submitMesh(mesh, r, g, b)
    }

    private fun submitMesh(mesh: GpuMesh, tintR: Float, tintG: Float, tintB: Float) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        // Extract upper-left 3x3 for normal matrix
        normalMatrix[0] = modelMatrix[0]; normalMatrix[1] = modelMatrix[1]; normalMatrix[2] = modelMatrix[2]
        normalMatrix[3] = modelMatrix[4]; normalMatrix[4] = modelMatrix[5]; normalMatrix[5] = modelMatrix[6]
        normalMatrix[6] = modelMatrix[8]; normalMatrix[7] = modelMatrix[9]; normalMatrix[8] = modelMatrix[10]

        GLES30.glUniformMatrix4fv(uMVP, 1, false, mvpMatrix, 0)
        GLES30.glUniformMatrix4fv(uModel, 1, false, modelMatrix, 0)
        GLES30.glUniformMatrix3fv(uNormal, 1, false, normalMatrix, 0)
        GLES30.glUniform3f(uColorTint, tintR, tintG, tintB)
        mesh.draw()
    }
}
