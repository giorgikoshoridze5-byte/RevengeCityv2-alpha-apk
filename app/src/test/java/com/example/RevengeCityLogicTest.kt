package com.example

import com.example.ai.Blackboard
import com.example.ai.NpcActor
import com.example.ai.NpcAiState
import com.example.ai.NpcArchetype
import com.example.ai.NpcBrainFactory
import com.example.ai.SchedulePhase
import com.example.engine.WorldMap
import com.example.model.DistrictId
import com.example.model.Vec3
import com.example.vehicle.AeroModule
import com.example.vehicle.ChassisModule
import com.example.vehicle.EngineModule
import com.example.vehicle.TireModule
import com.example.vehicle.VehicleBuild
import com.example.vehicle.VehicleInput
import com.example.vehicle.VehiclePhysicsController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RevengeCityLogicTest {

    @Test
    fun modularCarParts_improveSpecsWhenUpgraded() {
        val stock = VehicleBuild().computeSpecs()
        val hyper = VehicleBuild(
            chassis = ChassisModule.APEX_SUPERCAR,
            engine = EngineModule.APEX_V12,
            tires = TireModule.SLICK_RACING,
            aero = AeroModule.DUAL_NITRO_WING
        ).computeSpecs()

        assertTrue(hyper.topSpeedKmh > stock.topSpeedKmh)
        assertTrue(hyper.accelerationRating > stock.accelerationRating)
        assertTrue(hyper.handlingRating > stock.handlingRating)
    }

    @Test
    fun vehiclePhysics_acceleratesSteersAndConsumesNitro() {
        val car = VehiclePhysicsController("test", Vec3(0f, 0f, 0f))
        val startNitro = car.nitroCharge
        repeat(40) {
            car.step(0.016f, VehicleInput(throttle = 1f, steer = 0.5f, nitro = true), emptyList())
        }
        assertTrue("Car should accelerate forward", car.speedKmh > 25f)
        assertTrue("Car should turn when steering", kotlin.math.abs(car.yawDeg) > 1f)
        assertTrue("Nitro should be consumed", car.nitroCharge < startNitro)
    }

    @Test
    fun npcBehaviorTree_handlesScheduleDialogueAndCombat() {
        val bb = Blackboard().apply {
            homePos = Vec3(0f, 0f, 0f)
            workPos = Vec3(20f, 0f, 0f)
            eveningPos = Vec3(0f, 0f, 20f)
            patrolWaypoints = listOf(Vec3(20f, 0f, 0f), Vec3(20f, 0f, 20f))
            timeOfDayHours = 19f
        }
        val enforcer = NpcActor(
            id = "test_enf",
            archetype = NpcArchetype.SYNDICATE_ENFORCER,
            dialogueTreeId = null,
            blackboard = bb,
            behaviorTree = NpcBrainFactory.createBrain(NpcArchetype.SYNDICATE_ENFORCER),
            outfitIndex = 3,
            initialPos = Vec3(0f, 0f, 0f)
        )

        enforcer.update(0.016f, emptyList())
        assertEquals(SchedulePhase.EVENING_SOCIAL, bb.schedulePhase)

        // Trigger reactive combat
        bb.isHostileToPlayer = true
        bb.playerPos = Vec3(10f, 0f, 0f)
        bb.distanceToPlayer = 10f
        enforcer.update(0.016f, emptyList())
        assertEquals(NpcAiState.COMBAT_STRAFE, bb.currentState)
    }

    @Test
    fun worldMap_resolvesAllFiveDistricts() {
        assertEquals(DistrictId.DOWNTOWN, WorldMap.getDistrictAt(Vec3(0f, 0f, 0f)))
        assertEquals(DistrictId.HARBOR, WorldMap.getDistrictAt(Vec3(-140f, 0f, 140f)))
        assertEquals(DistrictId.FOUNDRY, WorldMap.getDistrictAt(Vec3(140f, 0f, 140f)))
        assertEquals(DistrictId.REDWOOD, WorldMap.getDistrictAt(Vec3(-140f, 0f, -140f)))
        assertEquals(DistrictId.DESERT_SPEEDWAY, WorldMap.getDistrictAt(Vec3(140f, 0f, -140f)))
    }

    @Test
    fun livingWorld_hasTreesNpcsAndDayNightCycle() {
        val trees = WorldMap.buildings.filter {
            it.archetype == com.example.engine.BuildingArchetype.TREE ||
                it.archetype == com.example.engine.BuildingArchetype.PALM_TREE
        }
        assertTrue("World should have abundant trees & palms", trees.size >= 25)
        assertTrue("World should have palm trees", trees.any { it.archetype == com.example.engine.BuildingArchetype.PALM_TREE })

        val sim = com.example.engine.CitySimulation()
        assertTrue("World should have expanded 900m+ footprint", WorldMap.WORLD_HALF_SIZE >= 450f)
        assertTrue("Outer ring highway should exist at 300m", WorldMap.isRoadAt(300f, 0f))
        assertTrue("World should have lively traffic fleet", sim.trafficCars.size >= 12)
        assertTrue("World should have 25+ lively NPCs", sim.npcs.size >= 25)
        val startHour = sim.timeOfDayHours
        sim.advanceTimeOfDay(6f)
        assertTrue("Day/night clock should advance cleanly", kotlin.math.abs(sim.timeOfDayHours - ((startHour + 6f) % 24f)) < 0.01f)
    }
}
