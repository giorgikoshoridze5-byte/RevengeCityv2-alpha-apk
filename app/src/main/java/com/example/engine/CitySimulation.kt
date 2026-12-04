package com.example.engine

import com.example.ai.Blackboard
import com.example.ai.DialogueRepository
import com.example.ai.NpcActor
import com.example.ai.NpcAiState
import com.example.ai.NpcArchetype
import com.example.ai.NpcBrainFactory
import com.example.model.BlipType
import com.example.model.DistrictId
import com.example.model.GameControlMode
import com.example.model.GraphicsQuality
import com.example.model.HudSnapshot
import com.example.model.MissionInfo
import com.example.model.OutfitStyle
import com.example.model.RadarBlip
import com.example.model.Vec3
import com.example.model.WeaponType
import com.example.vehicle.ChassisModule
import com.example.vehicle.VehicleBuild
import com.example.vehicle.VehicleInput
import com.example.vehicle.VehiclePhysicsController
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Particle3D(
    var pos: Vec3,
    var vel: Vec3,
    var life: Float,
    var maxLife: Float,
    var size: Float,
    var r: Float,
    var g: Float,
    var b: Float
)

data class TracerBeam(
    val start: Vec3,
    val end: Vec3,
    var life: Float,
    val r: Float,
    val g: Float,
    val b: Float
)

data class PlayerInputState(
    val moveX: Float = 0f,
    val moveY: Float = 0f,
    val sprint: Boolean = false,
    val steer: Float = 0f,
    val throttle: Float = 0f,
    val brake: Float = 0f,
    val handbrake: Boolean = false,
    val nitro: Boolean = false
)

class CitySimulation {

    val lock = Any()

    // Player On-Foot State
    var playerPos: Vec3 = Vec3(0f, 0f, -6f)
    var playerVelY: Float = 0f
    var playerYawDeg: Float = 0f
    var playerWalkCycle: Float = 0f
    var playerMoveSpeed: Float = 0f
    var cameraYawDeg: Float = 0f
    var cameraPitchDeg: Float = 18f

    // Player Stats
    var controlMode: GameControlMode = GameControlMode.ON_FOOT
    var health: Float = 100f
    var maxHealth: Float = 100f
    var armor: Float = 60f
    var maxArmor: Float = 100f
    var cash: Int = 1800
    var score: Int = 0
    var wantedLevel: Int = 0
    var wantedDecayTimer: Float = 0f
    var equippedWeapon: WeaponType = WeaponType.PISTOL
    var equippedOutfit: OutfitStyle = OutfitStyle.CRIMSON_REBEL
    var lastFireTimeMs: Long = 0L

    var topSpeedReachedKmh: Int = 0
    var totalStuntScore: Int = 0
    var completedMissionIds = mutableSetOf<String>()
    var activeMission: MissionInfo? = DialogueRepository.storyMissions.firstOrNull()

    // World Clock (starts at cinematic dusk 18.5h)
    var timeOfDayHours: Float = 18.5f
    var graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH

    // Vehicles
    val playerCar = VehiclePhysicsController(
        id = "car_player",
        initialPos = Vec3(5.5f, 0f, 2f),
        initialYawDeg = 20f,
        build = VehicleBuild(),
        isPlayerCar = true
    )

    val trafficCars = mutableListOf(
        VehiclePhysicsController(
            "car_traffic_1", Vec3(-30f, 0f, 30f), 90f,
            VehicleBuild(chassis = ChassisModule.IRONCLAD_MUSCLE), isPlayerCar = false
        ),
        VehiclePhysicsController(
            "car_traffic_2", Vec3(30f, 0f, -60f), 0f,
            VehicleBuild(chassis = ChassisModule.APEX_SUPERCAR), isPlayerCar = false
        ),
        VehiclePhysicsController(
            "car_traffic_3", Vec3(-90f, 0f, 90f), 180f,
            VehicleBuild(chassis = ChassisModule.BAJA_OFFROADER), isPlayerCar = false
        ),
        VehiclePhysicsController(
            "car_traffic_4", Vec3(120f, 0f, -120f), 270f,
            VehicleBuild(chassis = ChassisModule.INTERCEPTOR_COUPE), isPlayerCar = false
        ),
        VehiclePhysicsController(
            "car_traffic_5", Vec3(-30f, 0f, -90f), 0f,
            VehicleBuild(chassis = ChassisModule.APEX_SUPERCAR), isPlayerCar = false
        ),
        VehiclePhysicsController(
            "car_traffic_6", Vec3(90f, 0f, 30f), 270f,
            VehicleBuild(chassis = ChassisModule.IRONCLAD_MUSCLE), isPlayerCar = false
        ),
        VehiclePhysicsController(
            "car_traffic_7", Vec3(-150f, 0f, 30f), 90f,
            VehicleBuild(chassis = ChassisModule.INTERCEPTOR_COUPE), isPlayerCar = false
        ),
        VehiclePhysicsController(
            "car_traffic_8", Vec3(30f, 0f, 150f), 180f,
            VehicleBuild(chassis = ChassisModule.BAJA_OFFROADER), isPlayerCar = false
        ),
        VehiclePhysicsController(
            "car_traffic_9", Vec3(-210f, 0f, -150f), 0f,
            VehicleBuild(chassis = ChassisModule.BAJA_OFFROADER), isPlayerCar = false
        ),
        VehiclePhysicsController(
            "car_traffic_10", Vec3(210f, 0f, -210f), 270f,
            VehicleBuild(chassis = ChassisModule.APEX_SUPERCAR), isPlayerCar = false
        ),
        VehiclePhysicsController(
            "car_traffic_11", Vec3(150f, 0f, 90f), 90f,
            VehicleBuild(chassis = ChassisModule.IRONCLAD_MUSCLE), isPlayerCar = false
        ),
        VehiclePhysicsController(
            "car_traffic_12", Vec3(-90f, 0f, -210f), 180f,
            VehicleBuild(chassis = ChassisModule.INTERCEPTOR_COUPE), isPlayerCar = false
        ),
        VehiclePhysicsController(
            "car_traffic_13", Vec3(300f, 0f, -90f), 0f,
            VehicleBuild(chassis = ChassisModule.APEX_SUPERCAR), isPlayerCar = false
        ),
        VehiclePhysicsController(
            "car_traffic_14", Vec3(-300f, 0f, 90f), 180f,
            VehicleBuild(chassis = ChassisModule.IRONCLAD_MUSCLE), isPlayerCar = false
        )
    )

    var activeVehicle: VehiclePhysicsController = playerCar

    // Props, NPCs, FX
    val props: MutableList<InteractiveProp> = WorldMap.createInitialProps()
    val npcs: MutableList<NpcActor> = createWorldNpcs()
    val particles = mutableListOf<Particle3D>()
    val tracers = mutableListOf<TracerBeam>()
    val cutsceneDirector = CutsceneDirector()

    var inputState = PlayerInputState()
    private var statusBanner: String? = null
    private var statusBannerTimer: Float = 0f
    private var ambientChatterCooldown: Float = 10f

    var onHapticPulse: (() -> Unit)? = null
    var onMissionCompleted: ((MissionInfo) -> Unit)? = null

    fun setStatusBanner(msg: String, duration: Float = 3.2f) {
        synchronized(lock) {
            statusBanner = msg
            statusBannerTimer = duration
        }
    }

    fun advanceTimeOfDay(hours: Float = 6f) {
        synchronized(lock) {
            timeOfDayHours = (timeOfDayHours + hours) % 24f
            val phase = when {
                timeOfDayHours in 5.5f..8.5f -> "DAWN"
                timeOfDayHours in 8.5f..17.0f -> "DAYLIGHT"
                timeOfDayHours in 17.0f..20.5f -> "GOLDEN DUSK"
                else -> "NIGHTFALL"
            }
            statusBanner = "TIME ADVANCED: $phase"
            statusBannerTimer = 2.0f
        }
    }

    fun step(dt: Float, fps: Int) {
        val safeDt = dt.coerceIn(0.001f, 0.05f)
        synchronized(lock) {
            // Visible 24h Day/Night cycle (1 in-game hour = 4 real seconds -> 96s full cycle)
            timeOfDayHours = (timeOfDayHours + safeDt / 4.0f) % 24f

            if (statusBannerTimer > 0f) {
                statusBannerTimer -= safeDt
                if (statusBannerTimer <= 0f) statusBanner = null
            }
            if (ambientChatterCooldown > 0f) {
                ambientChatterCooldown -= safeDt
            }

            if (wantedLevel > 0) {
                wantedDecayTimer += safeDt
                if (wantedDecayTimer > 16f) {
                    wantedLevel = (wantedLevel - 1).coerceAtLeast(0)
                    wantedDecayTimer = 0f
                }
            }

            // Update Player
            if (controlMode == GameControlMode.DRIVING) {
                val stuntEarned = activeVehicle.step(
                    safeDt,
                    VehicleInput(
                        throttle = inputState.throttle,
                        brake = inputState.brake,
                        steer = inputState.steer,
                        handbrake = inputState.handbrake,
                        nitro = inputState.nitro
                    ),
                    WorldMap.buildings
                )
                if (stuntEarned > 0) {
                    totalStuntScore += stuntEarned
                    score += stuntEarned
                    cash += stuntEarned / 4
                    statusBanner = "STUNT AIR! +$stuntEarned PTS (+$${stuntEarned / 4})"
                    statusBannerTimer = 2.8f
                }
                val kmh = activeVehicle.speedKmh.toInt()
                if (kmh > topSpeedReachedKmh) topSpeedReachedKmh = kmh
                playerPos = activeVehicle.pos
                playerYawDeg = activeVehicle.yawDeg

                // Drift score & sparks
                if (activeVehicle.isDrifting) {
                    score += (safeDt * 45f).toInt()
                    if (particles.size < graphicsQuality.maxParticles) {
                        spawnParticle(
                            activeVehicle.pos + Vec3(0f, 0.2f, 0f),
                            Vec3((Math.random().toFloat() - 0.5f) * 3f, 1.5f, (Math.random().toFloat() - 0.5f) * 3f),
                            0.35f, 0.25f, 0.85f, 0.85f, 0.9f
                        )
                    }
                }
            } else {
                stepOnFoot(safeDt)
            }

            // Update Traffic Cars when enabled by quality profile
            if (graphicsQuality.enableTraffic) {
                for (tCar in trafficCars) {
                    if (tCar === activeVehicle && controlMode == GameControlMode.DRIVING) continue
                    val trafficInput = VehicleInput(throttle = 0.34f, steer = 0f)
                    tCar.step(safeDt, trafficInput, WorldMap.buildings)
                    // Wrap traffic cleanly inside expanded city ring road (±320m)
                    if (abs(tCar.pos.x) > 320f || abs(tCar.pos.z) > 320f) {
                        tCar.yawDeg = (tCar.yawDeg + 90f) % 360f
                        tCar.pos = Vec3(
                            tCar.pos.x.coerceIn(-305f, 305f),
                            0f,
                            tCar.pos.z.coerceIn(-305f, 305f)
                        )
                    }
                }
            }

            // Interactive Prop collisions (barrels, crates, cones)
            stepProps(safeDt)

            // Update NPC Behavior Trees
            for (npc in npcs) {
                npc.blackboard.timeOfDayHours = timeOfDayHours
                npc.blackboard.playerPos = playerPos
                npc.blackboard.playerWantedLevel = wantedLevel
                npc.blackboard.distanceToPlayer = (npc.pos - playerPos).lengthXZ()
                npc.update(safeDt, WorldMap.buildings)

                if (npc.blackboard.pendingShotFired) {
                    npc.blackboard.pendingShotFired = false
                    val muzzle = npc.pos + Vec3(0f, 1.35f, 0f)
                    val target = playerPos + Vec3(0f, 1.15f, 0f)
                    tracers.add(TracerBeam(muzzle, target, 0.14f, 1f, 0.22f, 0.25f))
                    applyDamageToPlayer(if (npc.archetype == NpcArchetype.STORY_BOSS) 9f else 5f)
                }
            }

            // Ambient street chatter when passing friendly citizens in Downtown/Harbor
            if (ambientChatterCooldown <= 0f && statusBanner == null && controlMode == GameControlMode.ON_FOOT) {
                val nearbyCitizen = npcs.firstOrNull {
                    it.archetype == NpcArchetype.CIVILIAN &&
                        it.blackboard.health > 0f &&
                        it.blackboard.distanceToPlayer < 6.5f &&
                        it.blackboard.alertLevel < 0.2f
                }
                if (nearbyCitizen != null) {
                    val lines = listOf(
                        "Citizen: \"Palms along the boulevard look crisp today.\"",
                        "Citizen: \"Heard Vance locked down the Foundry gates.\"",
                        "Citizen: \"Elena's garage down at Harbor builds rockets.\"",
                        "Citizen: \"Watch the cross-traffic near Downtown Plaza!\""
                    )
                    statusBanner = lines[kotlin.math.abs(nearbyCitizen.id.hashCode()) % lines.size]
                    statusBannerTimer = 2.6f
                    ambientChatterCooldown = 22f
                }
            }

            // Update Mission Objective Check
            checkMissionCompletion()

            // Update Particles & Tracers
            val pIt = particles.iterator()
            while (pIt.hasNext()) {
                val p = pIt.next()
                p.life -= safeDt
                if (p.life <= 0f) {
                    pIt.remove()
                } else {
                    p.pos = p.pos + p.vel * safeDt
                    p.vel = p.vel.copy(y = p.vel.y - 9.8f * safeDt)
                }
            }
            val tIt = tracers.iterator()
            while (tIt.hasNext()) {
                val t = tIt.next()
                t.life -= safeDt
                if (t.life <= 0f) tIt.remove()
            }
        }
    }

    private fun stepOnFoot(dt: Float) {
        val mag = sqrt(inputState.moveX * inputState.moveX + inputState.moveY * inputState.moveY)
        if (mag > 0.08f) {
            val camRad = Math.toRadians(cameraYawDeg.toDouble()).toFloat()
            val forward = Vec3(sin(camRad), 0f, cos(camRad))
            val right = Vec3(-cos(camRad), 0f, sin(camRad))
            val wish = (forward * (-inputState.moveY) + right * inputState.moveX).normalized()
            val speed = if (inputState.sprint) 10.5f else 5.8f
            playerMoveSpeed = speed * mag.coerceAtMost(1f)
            playerYawDeg = Math.toDegrees(atan2(wish.x.toDouble(), wish.z.toDouble())).toFloat()

            val nextX = (playerPos.x + wish.x * playerMoveSpeed * dt).coerceIn(-WorldMap.WORLD_HALF_SIZE, WorldMap.WORLD_HALF_SIZE)
            val nextZ = (playerPos.z + wish.z * playerMoveSpeed * dt).coerceIn(-WorldMap.WORLD_HALF_SIZE, WorldMap.WORLD_HALF_SIZE)
            var resolved = Vec3(nextX, playerPos.y, nextZ)
            for (b in WorldMap.buildings) {
                if (resolved.x in (b.pos.x - b.halfExtents.x - 0.6f)..(b.pos.x + b.halfExtents.x + 0.6f) &&
                    resolved.z in (b.pos.z - b.halfExtents.z - 0.6f)..(b.pos.z + b.halfExtents.z + 0.6f)
                ) {
                    resolved = playerPos
                    break
                }
            }
            playerPos = resolved
            playerWalkCycle += playerMoveSpeed * dt * 2.4f
        } else {
            playerMoveSpeed = 0f
        }

        val groundY = WorldMap.getRampHeightAt(playerPos.x, playerPos.z)
        playerVelY -= 21f * dt
        var nextY = playerPos.y + playerVelY * dt
        if (nextY <= groundY) {
            nextY = groundY
            playerVelY = 0f
        }
        playerPos = playerPos.copy(y = nextY)
    }

    fun jump() {
        synchronized(lock) {
            if (controlMode == GameControlMode.ON_FOOT) {
                val groundY = WorldMap.getRampHeightAt(playerPos.x, playerPos.z)
                if (playerPos.y <= groundY + 0.08f) {
                    playerVelY = 8.4f
                }
            }
        }
    }

    fun fireWeapon() {
        val now = System.currentTimeMillis()
        synchronized(lock) {
            if (controlMode != GameControlMode.ON_FOOT) return
            if (now - lastFireTimeMs < equippedWeapon.fireRateMs) return
            lastFireTimeMs = now

            val yawRad = Math.toRadians(playerYawDeg.toDouble()).toFloat()
            val dir = Vec3(sin(yawRad), 0f, cos(yawRad))
            val origin = playerPos + Vec3(0f, 1.35f, 0f)
            var hitPoint = origin + dir * equippedWeapon.range

            // Check NPCs along fire cone
            var bestNpc: NpcActor? = null
            var bestDist = equippedWeapon.range
            for (npc in npcs) {
                if (npc.blackboard.health <= 0f) continue
                val toNpc = npc.pos - playerPos
                val dist = toNpc.lengthXZ()
                if (dist > bestDist || dist < 0.2f) continue
                val dot = (toNpc.x * dir.x + toNpc.z * dir.z) / dist
                if (dot > 0.88f) {
                    bestDist = dist
                    bestNpc = npc
                }
            }

            // Check explosive barrels
            var hitBarrel: InteractiveProp? = null
            for (prop in props) {
                if (prop.isDestroyed || prop.type != InteractivePropType.EXPLOSIVE_BARREL) continue
                val toProp = prop.pos - playerPos
                val dist = toProp.lengthXZ()
                if (dist > bestDist || dist < 0.2f) continue
                val dot = (toProp.x * dir.x + toProp.z * dir.z) / dist
                if (dot > 0.90f) {
                    bestDist = dist
                    hitBarrel = prop
                    bestNpc = null
                }
            }

            if (hitBarrel != null) {
                hitPoint = hitBarrel.pos + Vec3(0f, 0.7f, 0f)
                detonateBarrel(hitBarrel)
            } else if (bestNpc != null) {
                hitPoint = bestNpc.pos + Vec3(0f, 1.2f, 0f)
                bestNpc.blackboard.health -= equippedWeapon.damage
                bestNpc.blackboard.alertLevel = 1f
                bestNpc.blackboard.lastThreatPos = playerPos
                bestNpc.blackboard.threatMemoryTimer = 14f
                bestNpc.blackboard.isHostileToPlayer = bestNpc.archetype.canFight
                if (!bestNpc.archetype.canFight) {
                    wantedLevel = (wantedLevel + 1).coerceAtMost(5)
                    wantedDecayTimer = 0f
                }
                if (bestNpc.blackboard.health <= 0f) {
                    val reward = if (bestNpc.archetype == NpcArchetype.STORY_BOSS) 1500 else 250
                    cash += reward
                    score += reward
                    statusBanner = "${bestNpc.archetype.displayName} neutralized! +$$reward"
                    statusBannerTimer = 2.6f
                }
                spawnBurst(hitPoint, 8, 1f, 0.2f, 0.25f)
            }

            if (equippedWeapon != WeaponType.FISTS) {
                val (r, g, b) = equippedWeapon.colorRgb
                tracers.add(TracerBeam(origin, hitPoint, 0.11f, r, g, b))
                alertNearbyNpcs(playerPos, 35f)
            }
            onHapticPulse?.invoke()
        }
    }

    private fun detonateBarrel(barrel: InteractiveProp) {
        barrel.isDestroyed = true
        barrel.respawnTimer = 25f
        spawnBurst(barrel.pos + Vec3(0f, 0.8f, 0f), 26, 1f, 0.48f, 0.08f)
        score += 150
        wantedLevel = (wantedLevel + 1).coerceAtMost(5)
        wantedDecayTimer = 0f
        onHapticPulse?.invoke()
        // Splash damage to nearby NPCs
        for (npc in npcs) {
            if (npc.blackboard.health > 0f && (npc.pos - barrel.pos).lengthXZ() < 9.5f) {
                npc.blackboard.health -= 85f
                npc.blackboard.alertLevel = 1f
                npc.blackboard.lastThreatPos = barrel.pos
                npc.blackboard.threatMemoryTimer = 15f
                if (npc.blackboard.health <= 0f) {
                    cash += 300
                    score += 300
                }
            }
        }
        statusBanner = "FUEL BARREL DETONATED! +150 PTS"
        statusBannerTimer = 2.2f
    }

    private fun alertNearbyNpcs(pos: Vec3, radius: Float) {
        for (npc in npcs) {
            if ((npc.pos - pos).lengthXZ() < radius) {
                npc.blackboard.alertLevel = maxOf(npc.blackboard.alertLevel, 0.75f)
                npc.blackboard.lastThreatPos = pos
                npc.blackboard.threatMemoryTimer = 10f
            }
        }
    }

    private fun stepProps(dt: Float) {
        val playerRadius = if (controlMode == GameControlMode.DRIVING) 2.1f else 0.9f
        for (prop in props) {
            if (prop.isDestroyed) {
                prop.respawnTimer -= dt
                if (prop.respawnTimer <= 0f) prop.isDestroyed = false
                continue
            }
            val dist = (prop.pos - playerPos).lengthXZ()
            if (dist < playerRadius + 0.6f) {
                when (prop.type) {
                    InteractivePropType.EXPLOSIVE_BARREL -> {
                        if (controlMode == GameControlMode.DRIVING && activeVehicle.speedKmh > 25f) {
                            detonateBarrel(prop)
                        }
                    }
                    InteractivePropType.LOOT_CRATE -> {
                        prop.isDestroyed = true
                        prop.respawnTimer = 45f
                        cash += 450
                        score += 200
                        armor = (armor + 25f).coerceAtMost(maxArmor)
                        statusBanner = "CRATE LOOTED: +$450 & +25 ARMOR"
                        statusBannerTimer = 2.6f
                    }
                    InteractivePropType.TRAFFIC_CONE -> {
                        if (controlMode == GameControlMode.DRIVING) {
                            prop.isDestroyed = true
                            prop.respawnTimer = 18f
                            score += 25
                            spawnBurst(prop.pos + Vec3(0f, 0.4f, 0f), 6, 1f, 0.5f, 0.05f)
                        }
                    }
                }
            }
        }
    }

    fun toggleVehicle(): Boolean {
        synchronized(lock) {
            if (controlMode == GameControlMode.DRIVING) {
                controlMode = GameControlMode.ON_FOOT
                val yawRad = Math.toRadians(activeVehicle.yawDeg.toDouble()).toFloat()
                playerPos = activeVehicle.pos + Vec3(-cos(yawRad) * 2.4f, 0f, sin(yawRad) * 2.4f)
                return true
            } else {
                val nearest = findNearestVehicle(6.5f) ?: return false
                activeVehicle = nearest
                controlMode = GameControlMode.DRIVING
                return true
            }
        }
    }

    fun findNearestVehicle(maxDist: Float): VehiclePhysicsController? {
        var best: VehiclePhysicsController? = null
        var bestD = maxDist
        val allCars = listOf(playerCar) + trafficCars
        for (car in allCars) {
            val d = (car.pos - playerPos).lengthXZ()
            if (d < bestD) {
                bestD = d
                best = car
            }
        }
        return best
    }

    fun findNearestTalkableNpc(maxDist: Float = 5.5f): NpcActor? {
        var best: NpcActor? = null
        var bestD = maxDist
        for (npc in npcs) {
            if (npc.dialogueTreeId != null && npc.blackboard.health > 0f) {
                val d = (npc.pos - playerPos).lengthXZ()
                if (d < bestD) {
                    bestD = d
                    best = npc
                }
            }
        }
        return best
    }

    fun findNearestGarage(maxDist: Float = 9.5f): GarageStation? {
        return WorldMap.garages.firstOrNull { (it.pos - playerPos).lengthXZ() <= maxDist }
    }

    private fun checkMissionCompletion() {
        val mission = activeMission ?: return
        val dist = (playerPos - mission.targetPos).lengthXZ()
        val completed = when (mission.id) {
            "mission_harbor_run" -> dist < 12f
            "mission_foundry_showdown" -> {
                val vance = npcs.firstOrNull { it.id == "npc_vance" }
                (vance != null && vance.blackboard.health <= 0f) || (dist < 10f && score >= 500)
            }
            "mission_speedway_record" -> dist < 18f && controlMode == GameControlMode.DRIVING && activeVehicle.speedKmh >= 135f
            else -> false
        }
        if (completed) {
            completedMissionIds.add(mission.id)
            cash += mission.rewardCash
            score += mission.rewardScore
            statusBanner = "MISSION CLEARED: ${mission.title} (+$${mission.rewardCash})"
            statusBannerTimer = 4.0f
            val finished = mission
            activeMission = DialogueRepository.storyMissions.firstOrNull { it.id !in completedMissionIds }
            onMissionCompleted?.invoke(finished)
        }
    }

    private fun applyDamageToPlayer(dmg: Float) {
        if (armor > 0f) {
            val absorbed = minOf(armor, dmg * 0.7f)
            armor -= absorbed
            health -= (dmg - absorbed)
        } else {
            health -= dmg
        }
        if (health <= 0f) {
            // Respawn at Downtown Medical Plaza keeping inventory & score
            health = maxHealth
            armor = 40f
            wantedLevel = 0
            controlMode = GameControlMode.ON_FOOT
            playerPos = Vec3(0f, 0f, -6f)
            playerCar.pos = Vec3(5.5f, 0f, 2f)
            playerCar.vel = Vec3()
            statusBanner = "RESPAWNED AT DOWNTOWN PLAZA — HEALTH RESTORED"
            statusBannerTimer = 3.5f
        }
    }

    private fun spawnParticle(pos: Vec3, vel: Vec3, life: Float, size: Float, r: Float, g: Float, b: Float) {
        particles.add(Particle3D(pos, vel, life, life, size, r, g, b))
    }

    private fun spawnBurst(origin: Vec3, count: Int, r: Float, g: Float, b: Float) {
        val allowed = minOf(count, (graphicsQuality.maxParticles - particles.size).coerceAtLeast(0))
        for (i in 0 until allowed) {
            val ang = (i.toFloat() / maxOf(1, allowed)) * 6.28f
            val spd = 3f + (i % 4) * 2.2f
            spawnParticle(
                origin,
                Vec3(cos(ang) * spd, 4f + (i % 3) * 2.5f, sin(ang) * spd),
                0.55f,
                0.35f + (i % 2) * 0.25f,
                r, g, b
            )
        }
    }

    fun getHudSnapshot(fps: Int): HudSnapshot {
        synchronized(lock) {
            val district = WorldMap.getDistrictAt(playerPos)
            val nearNpc = if (controlMode == GameControlMode.ON_FOOT) findNearestTalkableNpc() else null
            val nearCar = if (controlMode == GameControlMode.ON_FOOT) findNearestVehicle(6.5f) else null
            val nearGarage = findNearestGarage()
            val prompt = when {
                nearNpc != null -> "Talk: ${nearNpc.archetype.displayName}"
                nearGarage != null -> "Open ${nearGarage.name}"
                else -> null
            }

            val blips = mutableListOf<RadarBlip>()
            blips.add(RadarBlip(playerCar.pos.x, playerCar.pos.z, BlipType.VEHICLE, "Your Ride"))
            for (g in WorldMap.garages) blips.add(RadarBlip(g.pos.x, g.pos.z, BlipType.GARAGE, g.name))
            activeMission?.let { blips.add(RadarBlip(it.targetPos.x, it.targetPos.z, BlipType.MISSION, it.title)) }
            for (npc in npcs) {
                if (npc.blackboard.health <= 0f) continue
                val type = when {
                    npc.archetype.isStoryNpc -> BlipType.STORY_NPC
                    npc.blackboard.isHostileToPlayer || npc.archetype.canFight -> BlipType.ENEMY
                    else -> BlipType.CIVILIAN
                }
                blips.add(RadarBlip(npc.pos.x, npc.pos.z, type, npc.archetype.displayName))
            }

            val kmh = if (controlMode == GameControlMode.DRIVING) activeVehicle.speedKmh.toInt() else 0
            val maxKmh = activeVehicle.build.computeSpecs().topSpeedKmh

            return HudSnapshot(
                controlMode = controlMode,
                district = district,
                health = health,
                maxHealth = maxHealth,
                armor = armor,
                maxArmor = maxArmor,
                cash = cash,
                score = score,
                wantedLevel = wantedLevel,
                speedKmh = kmh,
                rpmNormalized = (kmh / maxKmh.coerceAtLeast(100f)).coerceIn(0.08f, 1f),
                nitroNormalized = activeVehicle.nitroCharge,
                isDrifting = controlMode == GameControlMode.DRIVING && activeVehicle.isDrifting,
                isAirborne = controlMode == GameControlMode.DRIVING && activeVehicle.isAirborne,
                equippedWeapon = equippedWeapon,
                timeOfDayHours = timeOfDayHours,
                fps = fps,
                playerPos = playerPos,
                playerYaw = playerYawDeg,
                nearbyInteractPrompt = prompt,
                nearbyEnterVehiclePrompt = nearCar != null,
                nearbyNpcId = nearNpc?.id,
                nearbyGarage = nearGarage != null,
                activeMission = activeMission,
                completedMissionsCount = completedMissionIds.size,
                topSpeedReachedKmh = topSpeedReachedKmh,
                totalStuntScore = totalStuntScore,
                radarBlips = blips,
                statusBanner = statusBanner
            )
        }
    }

    private fun createWorldNpcs(): MutableList<NpcActor> {
        val list = mutableListOf<NpcActor>()

        // Story NPC 1: Marcus 'The Broker' (Downtown Plaza)
        list.add(
            NpcActor(
                id = "npc_marcus",
                archetype = NpcArchetype.STORY_BROKER,
                dialogueTreeId = "dlg_marcus",
                outfitIndex = 1,
                initialPos = Vec3(-6f, 0f, 8f),
                blackboard = Blackboard().apply {
                    homePos = Vec3(-12f, 0f, 14f)
                    workPos = Vec3(-6f, 0f, 8f)
                    eveningPos = Vec3(0f, 0f, 12f)
                    patrolWaypoints = listOf(Vec3(-6f, 0f, 8f), Vec3(4f, 0f, 8f))
                },
                behaviorTree = NpcBrainFactory.createBrain(NpcArchetype.STORY_BROKER)
            )
        )

        // Story NPC 2: Elena 'Viper' (Harbor Docks Garage)
        list.add(
            NpcActor(
                id = "npc_elena",
                archetype = NpcArchetype.STORY_MECHANIC,
                dialogueTreeId = "dlg_elena",
                outfitIndex = 2,
                initialPos = Vec3(-134f, 0f, 138f),
                blackboard = Blackboard().apply {
                    homePos = Vec3(-148f, 0f, 148f)
                    workPos = Vec3(-134f, 0f, 138f)
                    eveningPos = Vec3(-128f, 0f, 132f)
                    patrolWaypoints = listOf(Vec3(-134f, 0f, 138f), Vec3(-142f, 0f, 134f))
                },
                behaviorTree = NpcBrainFactory.createBrain(NpcArchetype.STORY_MECHANIC)
            )
        )

        // Story NPC 3: Sgt. Vance (Foundry Boss)
        list.add(
            NpcActor(
                id = "npc_vance",
                archetype = NpcArchetype.STORY_BOSS,
                dialogueTreeId = "dlg_vance",
                outfitIndex = 3,
                initialPos = Vec3(145f, 0f, 145f),
                blackboard = Blackboard().apply {
                    maxHealth = 260f
                    health = 260f
                    homePos = Vec3(145f, 0f, 145f)
                    workPos = Vec3(140f, 0f, 135f)
                    eveningPos = Vec3(150f, 0f, 145f)
                    patrolWaypoints = listOf(Vec3(135f, 0f, 145f), Vec3(155f, 0f, 145f), Vec3(145f, 0f, 160f))
                },
                behaviorTree = NpcBrainFactory.createBrain(NpcArchetype.STORY_BOSS)
            )
        )

        // Story NPC 4: Kai 'Whisper' (Redwood Border)
        list.add(
            NpcActor(
                id = "npc_kai",
                archetype = NpcArchetype.INFORMANT,
                dialogueTreeId = "dlg_kai",
                outfitIndex = 4,
                initialPos = Vec3(-32f, 0f, -26f),
                blackboard = Blackboard().apply {
                    homePos = Vec3(-45f, 0f, -35f)
                    workPos = Vec3(-32f, 0f, -26f)
                    eveningPos = Vec3(-22f, 0f, -18f)
                },
                behaviorTree = NpcBrainFactory.createBrain(NpcArchetype.INFORMANT)
            )
        )

        // Syndicate Enforcers patrolling Foundry & Docks
        val enforcerSpawns = listOf(
            Vec3(125f, 0f, 125f), Vec3(158f, 0f, 132f),
            Vec3(-118f, 0f, 118f), Vec3(36f, 0f, 44f)
        )
        enforcerSpawns.forEachIndexed { idx, p ->
            list.add(
                NpcActor(
                    id = "npc_enf_$idx",
                    archetype = NpcArchetype.SYNDICATE_ENFORCER,
                    dialogueTreeId = null,
                    outfitIndex = 3,
                    initialPos = p,
                    blackboard = Blackboard().apply {
                        maxHealth = 110f
                        health = 110f
                        isHostileToPlayer = idx < 2 // Foundry guards are hostile on sight
                        homePos = p
                        workPos = p + Vec3(10f, 0f, 0f)
                        eveningPos = p + Vec3(0f, 0f, 10f)
                        patrolWaypoints = listOf(p, p + Vec3(14f, 0f, 0f), p + Vec3(14f, 0f, 14f))
                    },
                    behaviorTree = NpcBrainFactory.createBrain(NpcArchetype.SYNDICATE_ENFORCER)
                )
            )
        }

        // Dense lively City Civilians across Downtown, Harbor, Redwood, and Speedway
        val civSpawns = listOf(
            // Downtown Plaza & Boulevard walkers
            Vec3(-16f, 0f, 8f), Vec3(-14f, 0f, 9.5f), // Socializing pair near Marcus
            Vec3(18f, 0f, 10f), Vec3(19.5f, 0f, 11.2f), // Socializing pair across plaza
            Vec3(-24f, 0f, -14f), Vec3(12f, 0f, -26f),
            Vec3(-28f, 0f, 24f), Vec3(32f, 0f, 22f),
            Vec3(-48f, 0f, -8f), Vec3(48f, 0f, 10f),
            Vec3(-8f, 0f, -42f), Vec3(10f, 0f, 44f),
            // Harbor Boardwalk & Docks
            Vec3(-104f, 0f, 96f), Vec3(-124f, 0f, 124f),
            Vec3(-146f, 0f, 118f), Vec3(-156f, 0f, 146f),
            Vec3(-196f, 0f, 142f), Vec3(-224f, 0f, 198f),
            // Redwood Heights & Desert Speedway & Outer Ring
            Vec3(-115f, 0f, -110f), Vec3(-135f, 0f, -125f),
            Vec3(-196f, 0f, -148f), Vec3(-232f, 0f, -184f),
            Vec3(120f, 0f, -115f), Vec3(148f, 0f, -140f),
            Vec3(198f, 0f, -172f), Vec3(240f, 0f, -210f),
            Vec3(144f, 0f, 96f), Vec3(204f, 0f, 148f)
        )
        civSpawns.forEachIndexed { idx, p ->
            val stride = 14f + (idx % 3) * 6f
            val dir = if (idx % 2 == 0) 1f else -1f
            list.add(
                NpcActor(
                    id = "npc_civ_$idx",
                    archetype = NpcArchetype.CIVILIAN,
                    dialogueTreeId = null,
                    outfitIndex = 5 + (idx % 4), // Realistic outfits 5..8
                    initialPos = p,
                    blackboard = Blackboard().apply {
                        homePos = p
                        workPos = p + Vec3(stride * dir, 0f, 4f * dir)
                        eveningPos = p + Vec3(-6f * dir, 0f, 8f)
                        patrolWaypoints = listOf(
                            p,
                            p + Vec3(stride * dir, 0f, 0f),
                            p + Vec3(stride * dir, 0f, stride * dir),
                            p + Vec3(0f, 0f, stride * dir)
                        )
                    },
                    behaviorTree = NpcBrainFactory.createBrain(NpcArchetype.CIVILIAN)
                )
            )
        }

        return list
    }
}
