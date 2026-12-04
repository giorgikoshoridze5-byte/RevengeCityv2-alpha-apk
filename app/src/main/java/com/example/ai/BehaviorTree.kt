package com.example.ai

import com.example.engine.WorldBuilding
import com.example.model.Vec3
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class BTStatus {
    SUCCESS,
    FAILURE,
    RUNNING
}

data class NpcTickContext(
    val npc: NpcActor,
    val dt: Float,
    val buildings: List<WorldBuilding>
)

interface BTNode {
    fun tick(ctx: NpcTickContext): BTStatus
}

class Selector(private vararg val children: BTNode) : BTNode {
    override fun tick(ctx: NpcTickContext): BTStatus {
        for (child in children) {
            val status = child.tick(ctx)
            if (status != BTStatus.FAILURE) return status
        }
        return BTStatus.FAILURE
    }
}

class Sequence(private vararg val children: BTNode) : BTNode {
    override fun tick(ctx: NpcTickContext): BTStatus {
        for (child in children) {
            val status = child.tick(ctx)
            if (status != BTStatus.SUCCESS) return status
        }
        return BTStatus.SUCCESS
    }
}

class ConditionNode(private val predicate: (NpcTickContext) -> Boolean) : BTNode {
    override fun tick(ctx: NpcTickContext): BTStatus =
        if (predicate(ctx)) BTStatus.SUCCESS else BTStatus.FAILURE
}

class ActionNode(private val action: (NpcTickContext) -> BTStatus) : BTNode {
    override fun tick(ctx: NpcTickContext): BTStatus = action(ctx)
}

class Inverter(private val child: BTNode) : BTNode {
    override fun tick(ctx: NpcTickContext): BTStatus = when (child.tick(ctx)) {
        BTStatus.SUCCESS -> BTStatus.FAILURE
        BTStatus.FAILURE -> BTStatus.SUCCESS
        BTStatus.RUNNING -> BTStatus.RUNNING
    }
}

enum class NpcArchetype(
    val displayName: String,
    val isStoryNpc: Boolean,
    val canFight: Boolean,
    val walkSpeed: Float,
    val runSpeed: Float
) {
    STORY_BROKER("Marcus 'The Broker'", true, false, 2.2f, 4.5f),
    STORY_MECHANIC("Elena 'Viper'", true, false, 2.4f, 4.8f),
    STORY_BOSS("Sgt. Vance", true, true, 2.5f, 5.8f),
    INFORMANT("Kai 'Whisper'", true, false, 2.3f, 5.2f),
    SYNDICATE_ENFORCER("Syndicate Enforcer", false, true, 2.4f, 5.6f),
    CIVILIAN("Citizen", false, false, 2.0f, 5.8f)
}

class NpcActor(
    val id: String,
    val archetype: NpcArchetype,
    val dialogueTreeId: String?,
    val blackboard: Blackboard,
    private val behaviorTree: BTNode,
    val outfitIndex: Int,
    initialPos: Vec3
) {
    var pos: Vec3 = initialPos
    var yawDeg: Float = 0f
    var walkCycle: Float = 0f
    var currentMoveSpeed: Float = 0f
    var respawnTimer: Float = 0f
    var pauseTimer: Float = 0f

    init {
        blackboard.selfPos = initialPos
    }

    fun update(dt: Float, buildings: List<WorldBuilding>) {
        if (blackboard.health <= 0f) {
            blackboard.currentState = NpcAiState.DEFEATED
            respawnTimer += dt
            if (respawnTimer > 28f && !archetype.isStoryNpc) {
                // Respawn non-story NPCs smoothly at home
                blackboard.health = blackboard.maxHealth
                blackboard.alertLevel = 0f
                blackboard.isHostileToPlayer = false
                pos = blackboard.homePos
                respawnTimer = 0f
            }
            return
        }

        blackboard.selfPos = pos
        blackboard.updateSchedulePhase()
        if (blackboard.attackCooldown > 0f) blackboard.attackCooldown -= dt
        if (blackboard.threatMemoryTimer > 0f) {
            blackboard.threatMemoryTimer -= dt
            if (blackboard.threatMemoryTimer <= 0f) {
                blackboard.lastThreatPos = null
                blackboard.alertLevel = (blackboard.alertLevel - 0.5f).coerceAtLeast(0f)
            }
        }

        behaviorTree.tick(NpcTickContext(this, dt, buildings))
    }

    fun moveToward(target: Vec3, speed: Float, dt: Float, buildings: List<WorldBuilding>): Boolean {
        val dx = target.x - pos.x
        val dz = target.z - pos.z
        val dist = sqrt(dx * dx + dz * dz)
        if (dist < 1.1f) {
            currentMoveSpeed = 0f
            return true
        }
        val nx = dx / dist
        val nz = dz / dist
        val nextX = pos.x + nx * speed * dt
        val nextZ = pos.z + nz * speed * dt
        yawDeg = Math.toDegrees(atan2(nx.toDouble(), nz.toDouble())).toFloat()

        // Simple obstacle slide
        var blocked = false
        for (b in buildings) {
            if (nextX in (b.pos.x - b.halfExtents.x - 0.7f)..(b.pos.x + b.halfExtents.x + 0.7f) &&
                nextZ in (b.pos.z - b.halfExtents.z - 0.7f)..(b.pos.z + b.halfExtents.z + 0.7f)
            ) {
                blocked = true
                break
            }
        }
        if (!blocked) {
            pos = Vec3(nextX, 0f, nextZ)
        } else {
            // Slide tangentially around building
            pos = Vec3(pos.x - nz * speed * 0.6f * dt, 0f, pos.z + nx * speed * 0.6f * dt)
        }
        currentMoveSpeed = speed
        walkCycle += speed * dt * 2.6f
        return false
    }

    fun faceTarget(target: Vec3) {
        val dx = target.x - pos.x
        val dz = target.z - pos.z
        if (dx * dx + dz * dz > 0.01f) {
            yawDeg = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
        }
    }
}

object NpcBrainFactory {

    fun createBrain(archetype: NpcArchetype): BTNode {
        // Branch 1: Dialogue Lock (Priority override for Story/Friendly NPCs)
        val dialogueBranch = Sequence(
            ConditionNode { it.npc.blackboard.isInDialogue },
            ActionNode { ctx ->
                ctx.npc.blackboard.currentState = NpcAiState.DIALOGUE
                ctx.npc.currentMoveSpeed = 0f
                ctx.npc.faceTarget(ctx.npc.blackboard.playerPos)
                BTStatus.RUNNING
            }
        )

        // Branch 2: Civilian Flee from danger
        val fleeBranch = Sequence(
            ConditionNode { ctx ->
                val bb = ctx.npc.blackboard
                (!ctx.npc.archetype.canFight && bb.alertLevel > 0.35f) ||
                    (ctx.npc.archetype.canFight && bb.health < bb.maxHealth * 0.2f && !ctx.npc.archetype.isStoryNpc)
            },
            ActionNode { ctx ->
                val bb = ctx.npc.blackboard
                bb.currentState = NpcAiState.FLEE
                val threat = bb.lastThreatPos ?: bb.playerPos
                val away = (ctx.npc.pos - threat).normalized()
                val fleeTarget = ctx.npc.pos + away * 24f
                ctx.npc.moveToward(fleeTarget, ctx.npc.archetype.runSpeed, ctx.dt, ctx.buildings)
                BTStatus.RUNNING
            }
        )

        // Branch 3: Reactive Combat (Engaging + Tactical Strafing)
        val combatBranch = Sequence(
            ConditionNode { ctx ->
                val bb = ctx.npc.blackboard
                ctx.npc.archetype.canFight &&
                    (bb.isHostileToPlayer || bb.playerWantedLevel > 0) &&
                    bb.distanceToPlayer < 44f
            },
            ActionNode { ctx ->
                val bb = ctx.npc.blackboard
                ctx.npc.faceTarget(bb.playerPos)
                val dist = bb.distanceToPlayer
                if (dist > 18f) {
                    // Close distance aggressively
                    bb.currentState = NpcAiState.COMBAT_ATTACK
                    ctx.npc.moveToward(bb.playerPos, ctx.npc.archetype.runSpeed, ctx.dt, ctx.buildings)
                } else {
                    // Tactical strafe around player while firing
                    bb.currentState = NpcAiState.COMBAT_STRAFE
                    bb.strafeSwitchTimer -= ctx.dt
                    if (bb.strafeSwitchTimer <= 0f) {
                        bb.strafeDirection = -bb.strafeDirection
                        bb.strafeSwitchTimer = 2.2f
                    }
                    val toPlayer = (bb.playerPos - ctx.npc.pos).normalized()
                    val strafeVec = Vec3(-toPlayer.z * bb.strafeDirection, 0f, toPlayer.x * bb.strafeDirection)
                    val target = ctx.npc.pos + strafeVec * 4f + (if (dist < 10f) toPlayer * -3f else Vec3())
                    ctx.npc.moveToward(target, ctx.npc.archetype.walkSpeed * 1.35f, ctx.dt, ctx.buildings)
                    ctx.npc.faceTarget(bb.playerPos)
                }
                if (bb.attackCooldown <= 0f && dist < 34f) {
                    bb.pendingShotFired = true
                    bb.attackCooldown = if (ctx.npc.archetype == NpcArchetype.STORY_BOSS) 0.75f else 1.25f
                }
                BTStatus.RUNNING
            }
        )

        // Branch 4: Suspicious / Investigate Last Known Threat
        val investigateBranch = Sequence(
            ConditionNode { ctx ->
                ctx.npc.archetype.canFight &&
                    ctx.npc.blackboard.alertLevel > 0.3f &&
                    ctx.npc.blackboard.lastThreatPos != null
            },
            ActionNode { ctx ->
                val bb = ctx.npc.blackboard
                bb.currentState = NpcAiState.SUSPICIOUS
                val target = bb.lastThreatPos!!
                val reached = ctx.npc.moveToward(target, ctx.npc.archetype.walkSpeed * 1.25f, ctx.dt, ctx.buildings)
                if (reached) {
                    bb.alertLevel = (bb.alertLevel - ctx.dt * 0.25f).coerceAtLeast(0f)
                }
                BTStatus.RUNNING
            }
        )

        // Branch 5: Daily Schedule, Patrol Loop & Natural Street Pauses
        val dailyScheduleBranch = ActionNode { ctx ->
            val npc = ctx.npc
            val bb = npc.blackboard
            if (npc.pauseTimer > 0f) {
                npc.pauseTimer -= ctx.dt
                npc.currentMoveSpeed = 0f
                if (bb.distanceToPlayer < 8f && !bb.isHostileToPlayer) {
                    npc.faceTarget(bb.playerPos)
                }
                bb.currentState = if (bb.schedulePhase == SchedulePhase.EVENING_SOCIAL) {
                    NpcAiState.SOCIALIZING
                } else {
                    NpcAiState.IDLE
                }
                return@ActionNode BTStatus.SUCCESS
            }

            val dest = bb.getScheduledDestination()
            val arrived = npc.moveToward(dest, npc.archetype.walkSpeed, ctx.dt, ctx.buildings)
            if (arrived) {
                npc.pauseTimer = if (npc.archetype.isStoryNpc) 4.0f else 2.2f + (npc.id.hashCode() and 3) * 0.8f
                bb.currentState = when (bb.schedulePhase) {
                    SchedulePhase.EVENING_SOCIAL -> NpcAiState.SOCIALIZING
                    SchedulePhase.DAY_WORK, SchedulePhase.NIGHT_PATROL -> {
                        if (bb.patrolWaypoints.isNotEmpty()) {
                            bb.patrolIndex = (bb.patrolIndex + 1) % bb.patrolWaypoints.size
                        }
                        NpcAiState.PATROL
                    }
                    SchedulePhase.MORNING_COMMUTE -> NpcAiState.IDLE
                }
            } else {
                bb.currentState = if (bb.schedulePhase == SchedulePhase.MORNING_COMMUTE) {
                    NpcAiState.SCHEDULE_TRAVEL
                } else {
                    NpcAiState.PATROL
                }
            }
            BTStatus.SUCCESS
        }

        return Selector(
            dialogueBranch,
            fleeBranch,
            combatBranch,
            investigateBranch,
            dailyScheduleBranch
        )
    }
}
