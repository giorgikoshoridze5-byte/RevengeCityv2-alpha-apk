package com.example.engine

import com.example.model.DistrictId
import com.example.model.Vec3
import kotlin.math.abs

enum class BuildingArchetype {
    SKYSCRAPER_CRIMSON,
    SKYSCRAPER_CYAN,
    SKYSCRAPER_AMBER,
    WAREHOUSE,
    VILLA,
    CONTAINER_RED,
    CONTAINER_CYAN,
    TREE,
    PALM_TREE
}

data class WorldBuilding(
    val id: String,
    val pos: Vec3,
    val halfExtents: Vec3, // collision AABB half-sizes
    val yawDeg: Float,
    val archetype: BuildingArchetype,
    val scaleY: Float = 1f
)

data class StuntRamp(
    val id: String,
    val pos: Vec3,
    val yawDeg: Float,
    val halfWidth: Float = 3.25f,
    val halfLength: Float = 4.75f,
    val maxHeight: Float = 2.8f
)

enum class InteractivePropType {
    EXPLOSIVE_BARREL,
    LOOT_CRATE,
    TRAFFIC_CONE
}

data class InteractiveProp(
    val id: String,
    var pos: Vec3,
    var vel: Vec3 = Vec3(),
    val type: InteractivePropType,
    var isDestroyed: Boolean = false,
    var respawnTimer: Float = 0f
)

data class GarageStation(
    val id: String,
    val name: String,
    val pos: Vec3,
    val district: DistrictId
)

object WorldMap {
    const val WORLD_HALF_SIZE = 450f

    val buildings: List<WorldBuilding> by lazy { generateBuildings() }
    val ramps: List<StuntRamp> by lazy { generateRamps() }
    val garages: List<GarageStation> = listOf(
        GarageStation("garage_downtown", "Apex Downtown Customs", Vec3(26f, 0f, -24f), DistrictId.DOWNTOWN),
        GarageStation("garage_harbor", "Viper's Dockside Tuners", Vec3(-140f, 0f, 140f), DistrictId.HARBOR),
        GarageStation("garage_speedway", "Speedway Pit & Nitro", Vec3(165f, 0f, -155f), DistrictId.DESERT_SPEEDWAY)
    )

    fun createInitialProps(): MutableList<InteractiveProp> {
        val list = mutableListOf<InteractiveProp>()
        var idx = 0
        val barrelCoords = listOf(
            Vec3(12f, 0f, 18f), Vec3(14f, 0f, 19.5f), Vec3(-18f, 0f, -16f),
            Vec3(128f, 0f, 118f), Vec3(130f, 0f, 120f), Vec3(145f, 0f, 138f),
            Vec3(160f, 0f, 145f), Vec3(-125f, 0f, 125f), Vec3(140f, 0f, -120f),
            Vec3(210f, 0f, 165f), Vec3(-210f, 0f, 185f), Vec3(220f, 0f, -170f)
        )
        for (p in barrelCoords) {
            list.add(InteractiveProp("barrel_${idx++}", p, type = InteractivePropType.EXPLOSIVE_BARREL))
        }
        val crateCoords = listOf(
            Vec3(8f, 0f, -12f), Vec3(-38f, 0f, 34f), Vec3(-155f, 0f, 165f),
            Vec3(148f, 0f, 152f), Vec3(-148f, 0f, -148f), Vec3(180f, 0f, -135f),
            Vec3(0f, 0f, 95f), Vec3(-95f, 0f, 0f),
            Vec3(-240f, 0f, 220f), Vec3(245f, 0f, 210f), Vec3(-230f, 0f, -220f), Vec3(260f, 0f, -240f)
        )
        for (p in crateCoords) {
            list.add(InteractiveProp("crate_${idx++}", p, type = InteractivePropType.LOOT_CRATE))
        }
        for (i in -6..6) {
            if (i == 0) continue
            list.add(InteractiveProp("cone_${idx++}", Vec3(i * 24f, 0f, 6.2f), type = InteractivePropType.TRAFFIC_CONE))
        }
        return list
    }

    fun getDistrictAt(pos: Vec3): DistrictId {
        return when {
            abs(pos.x) < 110f && abs(pos.z) < 110f -> DistrictId.DOWNTOWN
            pos.x < -75f && pos.z >= 75f -> DistrictId.HARBOR
            pos.x >= 75f && pos.z >= 75f -> DistrictId.FOUNDRY
            pos.x < -75f && pos.z < -75f -> DistrictId.REDWOOD
            pos.x >= 75f && pos.z < -75f -> DistrictId.DESERT_SPEEDWAY
            pos.z > 110f -> if (pos.x < 0f) DistrictId.HARBOR else DistrictId.FOUNDRY
            pos.z < -110f -> if (pos.x < 0f) DistrictId.REDWOOD else DistrictId.DESERT_SPEEDWAY
            pos.x < 0f -> DistrictId.HARBOR
            else -> DistrictId.DESERT_SPEEDWAY
        }
    }

    fun isRoadAt(x: Float, z: Float): Boolean {
        // Primary grid boulevards every 60m + outer ring highway at ±300m
        val ringDist = maxOf(abs(x), abs(z))
        if (ringDist in 292f..308f) return true
        val modX = abs((x + 600f) % 60f - 30f)
        val modZ = abs((z + 600f) % 60f - 30f)
        return modX > 23.2f || modZ > 23.2f
    }

    fun getRampHeightAt(x: Float, z: Float): Float {
        for (ramp in ramps) {
            val dx = x - ramp.pos.x
            val dz = z - ramp.pos.z
            val rad = Math.toRadians((-ramp.yawDeg).toDouble())
            val cos = kotlin.math.cos(rad).toFloat()
            val sin = kotlin.math.sin(rad).toFloat()
            val localX = dx * cos - dz * sin
            val localZ = dx * sin + dz * cos
            if (abs(localX) <= ramp.halfWidth && abs(localZ) <= ramp.halfLength) {
                val t = ((localZ + ramp.halfLength) / (ramp.halfLength * 2f)).coerceIn(0f, 1f)
                return t * ramp.maxHeight
            }
        }
        return 0f
    }

    private fun generateRamps(): List<StuntRamp> = listOf(
        StuntRamp("ramp_dt_1", Vec3(0f, 0f, -54f), 0f),
        StuntRamp("ramp_dt_2", Vec3(54f, 0f, 0f), 90f),
        StuntRamp("ramp_harbor", Vec3(-135f, 0f, 118f), 180f),
        StuntRamp("ramp_speedway_1", Vec3(150f, 0f, -120f), 0f),
        StuntRamp("ramp_speedway_2", Vec3(180f, 0f, -180f), 90f),
        StuntRamp("ramp_speedway_3", Vec3(240f, 0f, -240f), 0f),
        StuntRamp("ramp_foundry", Vec3(120f, 0f, 150f), 270f),
        StuntRamp("ramp_ring_north", Vec3(0f, 0f, -300f), 90f)
    )

    private fun generateBuildings(): List<WorldBuilding> {
        val list = mutableListOf<WorldBuilding>()
        var id = 0
        // 1. Expansive Neon Downtown Skyscrapers (-108..108, avoiding roads and central spawn plaza)
        val downtownBlocks = listOf(-102f, -72f, -42f, -18f, 18f, 42f, 72f, 102f)
        for (bx in downtownBlocks) {
            for (bz in downtownBlocks) {
                if (abs(bx) < 22f && abs(bz) < 22f) continue // Keep central spawn plaza open!
                if (abs(bx - 26f) < 12f && abs(bz + 24f) < 12f) continue // Keep garage clear
                if (isRoadAt(bx, bz)) continue
                val arch = when ((id) % 3) {
                    0 -> BuildingArchetype.SKYSCRAPER_CRIMSON
                    1 -> BuildingArchetype.SKYSCRAPER_CYAN
                    else -> BuildingArchetype.SKYSCRAPER_AMBER
                }
                val scaleY = 0.72f + ((id * 37) % 12) * 0.08f
                list.add(WorldBuilding("b_${id++}", Vec3(bx, 0f, bz), Vec3(6.6f, 20f * scaleY, 6.6f), 0f, arch, scaleY))
            }
        }

        // 2. Expanded Harbor Docks (x < -115, z > 115) - Shipping Containers & Port Warehouses
        for (ix in 0..4) {
            for (iz in 0..4) {
                val x = -118f - ix * 42f
                val z = 118f + iz * 42f
                if (abs(x + 140f) < 16f && abs(z - 140f) < 16f) continue
                if (isRoadAt(x, z)) continue
                val arch = if ((ix + iz) % 2 == 0) BuildingArchetype.CONTAINER_CYAN else BuildingArchetype.CONTAINER_RED
                list.add(WorldBuilding("b_${id++}", Vec3(x, 0f, z), Vec3(1.6f, 1.5f, 3.8f), if (ix % 2 == 0) 0f else 90f, arch))
            }
        }

        // 3. Expanded Industrial Foundry (x > 115, z > 115) - Warehouses & Smokestacks
        for (ix in 0..3) {
            for (iz in 0..3) {
                val x = 122f + ix * 54f
                val z = 122f + iz * 54f
                if (isRoadAt(x, z)) continue
                list.add(WorldBuilding("b_${id++}", Vec3(x, 0f, z), Vec3(9.2f, 5f, 7.2f), (ix * 90f) % 180f, BuildingArchetype.WAREHOUSE))
            }
        }

        // 4. Expanded Redwood Heights (x < -115, z < -115) - Luxury Villas & Deep Forest Trees
        for (ix in 0..5) {
            for (iz in 0..5) {
                val x = -118f - ix * 38f
                val z = -118f - iz * 38f
                if (isRoadAt(x, z)) continue
                if ((ix + iz) % 2 == 0 && ix < 4 && iz < 4) {
                    list.add(WorldBuilding("b_${id++}", Vec3(x, 0f, z), Vec3(6.2f, 3f, 5.2f), 0f, BuildingArchetype.VILLA))
                } else {
                    val treeScale = 0.94f + ((ix * 3 + iz) % 4) * 0.14f
                    list.add(WorldBuilding("b_${id++}", Vec3(x, 0f, z), Vec3(0.6f, 4f, 0.6f), ((ix * 47 + iz * 29) % 360).toFloat(), BuildingArchetype.TREE, treeScale))
                }
            }
        }

        // 5. Expanded Desert Speedway (x > 115, z < -115) - Grandstands & Speedway Towers
        for (ix in 0..3) {
            val x = 132f + ix * 56f
            val z = -132f - ix * 44f
            if (!isRoadAt(x, z)) {
                list.add(WorldBuilding("b_${id++}", Vec3(x, 0f, z), Vec3(6.8f, 12f, 6.8f), 0f, BuildingArchetype.SKYSCRAPER_AMBER, 0.55f))
            }
        }

        // 6. Living Boulevard Palm Trees & Urban Plaza Shade Trees across the expanded grid
        val sidewalkOffsets = listOf(-142f, -82f, -40f, -20f, 20f, 40f, 82f, 142f)
        for (sx in sidewalkOffsets) {
            for (sz in listOf(-141f, -81f, -21f, 21f, 81f, 141f)) {
                if (abs(sx) < 15f && abs(sz) < 15f) continue
                if (abs(sx - 26f) < 10f && abs(sz + 24f) < 10f) continue
                if (isRoadAt(sx, sz)) continue
                val alreadyOccupied = list.any { abs(it.pos.x - sx) < 7.5f && abs(it.pos.z - sz) < 7.5f }
                if (!alreadyOccupied) {
                    val yaw = ((id * 53) % 360).toFloat()
                    val scale = 0.95f + (id % 3) * 0.10f
                    list.add(WorldBuilding("palm_${id++}", Vec3(sx, 0f, sz), Vec3(0.42f, 4.5f, 0.42f), yaw, BuildingArchetype.PALM_TREE, scale))
                }
            }
        }

        // Downtown Plaza Corners + Harbor Promenade Palms + Speedway Oasis Trees + Outer Ring Greenery
        val accentTrees = listOf(
            Pair(Vec3(-14f, 0f, -15f), BuildingArchetype.PALM_TREE),
            Pair(Vec3(15f, 0f, -15f), BuildingArchetype.PALM_TREE),
            Pair(Vec3(-15f, 0f, 16f), BuildingArchetype.TREE),
            Pair(Vec3(16f, 0f, 16f), BuildingArchetype.TREE),
            Pair(Vec3(-84f, 0f, 96f), BuildingArchetype.PALM_TREE),
            Pair(Vec3(-98f, 0f, 124f), BuildingArchetype.PALM_TREE),
            Pair(Vec3(-124f, 0f, 98f), BuildingArchetype.PALM_TREE),
            Pair(Vec3(-154f, 0f, 98f), BuildingArchetype.PALM_TREE),
            Pair(Vec3(-164f, 0f, 162f), BuildingArchetype.PALM_TREE),
            Pair(Vec3(-204f, 0f, 142f), BuildingArchetype.PALM_TREE),
            Pair(Vec3(-242f, 0f, 164f), BuildingArchetype.PALM_TREE),
            Pair(Vec3(96f, 0f, -96f), BuildingArchetype.PALM_TREE),
            Pair(Vec3(138f, 0f, -96f), BuildingArchetype.PALM_TREE),
            Pair(Vec3(96f, 0f, -142f), BuildingArchetype.PALM_TREE),
            Pair(Vec3(142f, 0f, -162f), BuildingArchetype.PALM_TREE),
            Pair(Vec3(198f, 0f, -152f), BuildingArchetype.PALM_TREE),
            Pair(Vec3(244f, 0f, -196f), BuildingArchetype.PALM_TREE),
            Pair(Vec3(-82f, 0f, -44f), BuildingArchetype.TREE),
            Pair(Vec3(-82f, 0f, -76f), BuildingArchetype.TREE),
            Pair(Vec3(-46f, 0f, -82f), BuildingArchetype.TREE),
            Pair(Vec3(-220f, 0f, -78f), BuildingArchetype.TREE),
            Pair(Vec3(-250f, 0f, -104f), BuildingArchetype.TREE)
        )
        for ((pos, arch) in accentTrees) {
            if (isRoadAt(pos.x, pos.z)) continue
            val occupied = list.any { abs(it.pos.x - pos.x) < 4.5f && abs(it.pos.z - pos.z) < 4.5f }
            if (!occupied) {
                val yaw = ((id * 67) % 360).toFloat()
                list.add(WorldBuilding("tree_${id++}", pos, Vec3(0.48f, 4.2f, 0.48f), yaw, arch, 1.0f))
            }
        }

        return list
    }
}
