package com.example.ai

import com.example.model.Vec3

enum class SchedulePhase(val label: String) {
    MORNING_COMMUTE("Morning Shift"),
    DAY_WORK("District Duty"),
    EVENING_SOCIAL("Neon Plaza"),
    NIGHT_PATROL("Night Watch")
}

enum class NpcAiState(val label: String) {
    IDLE("Idle"),
    SCHEDULE_TRAVEL("Commuting"),
    PATROL("Patrolling"),
    SOCIALIZING("Socializing"),
    DIALOGUE("Talking"),
    SUSPICIOUS("Investigating"),
    COMBAT_ATTACK("Engaging Threat"),
    COMBAT_STRAFE("Tactical Cover"),
    FLEE("Fleeing"),
    DEFEATED("Neutralized")
}

/**
 * Typed Blackboard storing world perceptions, daily schedule anchors,
 * threat memory, and combat cooldowns for an individual NPC.
 */
class Blackboard {
    var timeOfDayHours: Float = 12f
    var homePos: Vec3 = Vec3()
    var workPos: Vec3 = Vec3()
    var eveningPos: Vec3 = Vec3()
    var patrolWaypoints: List<Vec3> = emptyList()
    var patrolIndex: Int = 0

    var selfPos: Vec3 = Vec3()
    var playerPos: Vec3 = Vec3()
    var distanceToPlayer: Float = 999f
    var playerWantedLevel: Int = 0

    var health: Float = 100f
    var maxHealth: Float = 100f
    var alertLevel: Float = 0f // 0..1
    var lastThreatPos: Vec3? = null
    var threatMemoryTimer: Float = 0f
    var attackCooldown: Float = 0f
    var strafeDirection: Float = 1f
    var strafeSwitchTimer: Float = 0f

    var isInDialogue: Boolean = false
    var isHostileToPlayer: Boolean = false
    var currentState: NpcAiState = NpcAiState.IDLE
    var schedulePhase: SchedulePhase = SchedulePhase.DAY_WORK
    var pendingShotFired: Boolean = false

    fun updateSchedulePhase() {
        schedulePhase = when {
            timeOfDayHours in 6f..10.5f -> SchedulePhase.MORNING_COMMUTE
            timeOfDayHours in 10.5f..17.5f -> SchedulePhase.DAY_WORK
            timeOfDayHours in 17.5f..22f -> SchedulePhase.EVENING_SOCIAL
            else -> SchedulePhase.NIGHT_PATROL
        }
    }

    fun getScheduledDestination(): Vec3 {
        return when (schedulePhase) {
            SchedulePhase.MORNING_COMMUTE -> workPos
            SchedulePhase.DAY_WORK -> if (patrolWaypoints.isNotEmpty()) patrolWaypoints[patrolIndex % patrolWaypoints.size] else workPos
            SchedulePhase.EVENING_SOCIAL -> eveningPos
            SchedulePhase.NIGHT_PATROL -> if (isHostileToPlayer && patrolWaypoints.isNotEmpty()) {
                patrolWaypoints[patrolIndex % patrolWaypoints.size]
            } else {
                homePos
            }
        }
    }
}
