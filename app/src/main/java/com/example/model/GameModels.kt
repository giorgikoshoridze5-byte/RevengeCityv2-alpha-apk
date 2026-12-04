package com.example.model

import kotlin.math.sqrt

data class Vec3(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f
) {
    operator fun plus(other: Vec3) = Vec3(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: Vec3) = Vec3(x - other.x, y - other.y, z - other.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun lengthXZ(): Float = sqrt(x * x + z * z)
    fun normalized(): Vec3 {
        val len = length()
        return if (len > 0.0001f) Vec3(x / len, y / len, z / len) else Vec3(0f, 0f, 1f)
    }
    fun lerp(target: Vec3, t: Float): Vec3 {
        val c = t.coerceIn(0f, 1f)
        return Vec3(
            x + (target.x - x) * c,
            y + (target.y - y) * c,
            z + (target.z - z) * c
        )
    }
}

enum class DistrictId(val displayName: String, val accentHex: Long) {
    DOWNTOWN("Neon Downtown", 0xFFFF2E54),
    HARBOR("Harbor Docks", 0xFF00E5FF),
    FOUNDRY("Industrial Foundry", 0xFFFFB800),
    REDWOOD("Redwood Heights", 0xFF22E58B),
    DESERT_SPEEDWAY("Desert Speedway", 0xFFFF7A00)
}

enum class GraphicsQuality(
    val label: String,
    val description: String,
    val renderScale: Float,
    val drawDistance: Float,
    val maxParticles: Int,
    val enableDynamicLights: Boolean,
    val enableTraffic: Boolean,
    val targetFps: Int
) {
    LOW(
        label = "Low (Battery Saver)",
        description = "0.65x scale • Short LOD • Reduced FX • 30 FPS",
        renderScale = 0.65f,
        drawDistance = 115f,
        maxParticles = 35,
        enableDynamicLights = false,
        enableTraffic = false,
        targetFps = 30
    ),
    MEDIUM(
        label = "Medium (Balanced)",
        description = "0.85x scale • Medium LOD • Standard FX • 45 FPS",
        renderScale = 0.85f,
        drawDistance = 165f,
        maxParticles = 70,
        enableDynamicLights = true,
        enableTraffic = true,
        targetFps = 45
    ),
    HIGH(
        label = "High (Performance)",
        description = "1.0x native • Long LOD • Full shadows & traffic • 60 FPS",
        renderScale = 1.0f,
        drawDistance = 230f,
        maxParticles = 120,
        enableDynamicLights = true,
        enableTraffic = true,
        targetFps = 60
    ),
    ULTRA(
        label = "Ultra (Flagship)",
        description = "1.0x native • Max horizon • Dense FX & reflections • 60 FPS",
        renderScale = 1.0f,
        drawDistance = 300f,
        maxParticles = 180,
        enableDynamicLights = true,
        enableTraffic = true,
        targetFps = 60
    )
}

enum class WeaponType(
    val id: String,
    val displayName: String,
    val damage: Float,
    val fireRateMs: Long,
    val range: Float,
    val spread: Float,
    val price: Int,
    val colorRgb: Triple<Float, Float, Float>
) {
    FISTS("fists", "Tactical Strike", 18f, 380L, 2.8f, 0f, 0, Triple(0.9f, 0.9f, 0.9f)),
    PISTOL("pistol", "Kestrel 9mm", 32f, 320L, 48f, 0.02f, 0, Triple(1f, 0.82f, 0.2f)),
    SMG("smg", "Viper SMG", 20f, 115L, 42f, 0.065f, 1200, Triple(0f, 0.9f, 1f)),
    SHOTGUN("shotgun", "Breacher 12G", 68f, 760L, 22f, 0.14f, 2200, Triple(1f, 0.35f, 0.1f)),
    CARBINE("carbine", "Apex Plasma Rifle", 44f, 160L, 65f, 0.018f, 4500, Triple(1f, 0.18f, 0.35f))
}

enum class OutfitStyle(
    val id: String,
    val displayName: String,
    val jacketColor: Triple<Float, Float, Float>,
    val accentColor: Triple<Float, Float, Float>,
    val price: Int
) {
    CRIMSON_REBEL("crimson_rebel", "Crimson Leather", Triple(0.14f, 0.14f, 0.17f), Triple(0.95f, 0.16f, 0.30f), 0),
    CYBER_VIPER("cyber_viper", "Neon Viper", Triple(0.08f, 0.16f, 0.22f), Triple(0.0f, 0.90f, 1.0f), 900),
    GOLD_SYNDICATE("gold_syndicate", "Syndicate Gold", Triple(0.12f, 0.11f, 0.13f), Triple(1.0f, 0.72f, 0.05f), 2000),
    STEALTH_OPS("stealth_ops", "Obsidian Recon", Triple(0.07f, 0.08f, 0.10f), Triple(0.15f, 0.90f, 0.55f), 1500)
}

enum class ItemCategory {
    WEAPON,
    VEHICLE_PART,
    CONSUMABLE,
    OUTFIT
}

data class InventoryItem(
    val id: String,
    val name: String,
    val description: String,
    val category: ItemCategory,
    val quantity: Int = 1,
    val isEquipped: Boolean = false,
    val valueCredits: Int = 250,
    val statSummary: String = "",
    val refId: String = ""
)

data class MissionInfo(
    val id: String,
    val title: String,
    val description: String,
    val targetDistrict: DistrictId,
    val targetPos: Vec3,
    val rewardCash: Int,
    val rewardScore: Int,
    val isCompleted: Boolean = false
)

enum class GameControlMode {
    ON_FOOT,
    DRIVING
}

data class RadarBlip(
    val x: Float,
    val z: Float,
    val type: BlipType,
    val label: String = ""
)

enum class BlipType {
    VEHICLE,
    STORY_NPC,
    ENEMY,
    CIVILIAN,
    MISSION,
    GARAGE,
    CRATE
}

data class HudSnapshot(
    val controlMode: GameControlMode = GameControlMode.ON_FOOT,
    val district: DistrictId = DistrictId.DOWNTOWN,
    val health: Float = 100f,
    val maxHealth: Float = 100f,
    val armor: Float = 50f,
    val maxArmor: Float = 100f,
    val cash: Int = 1500,
    val score: Int = 0,
    val wantedLevel: Int = 0,
    val speedKmh: Int = 0,
    val rpmNormalized: Float = 0f,
    val nitroNormalized: Float = 1f,
    val isDrifting: Boolean = false,
    val isAirborne: Boolean = false,
    val equippedWeapon: WeaponType = WeaponType.PISTOL,
    val timeOfDayHours: Float = 18.5f,
    val fps: Int = 60,
    val playerPos: Vec3 = Vec3(0f, 0f, 0f),
    val playerYaw: Float = 0f,
    val nearbyInteractPrompt: String? = null,
    val nearbyEnterVehiclePrompt: Boolean = false,
    val nearbyNpcId: String? = null,
    val nearbyGarage: Boolean = false,
    val activeMission: MissionInfo? = null,
    val completedMissionsCount: Int = 0,
    val topSpeedReachedKmh: Int = 0,
    val totalStuntScore: Int = 0,
    val radarBlips: List<RadarBlip> = emptyList(),
    val statusBanner: String? = null
)
