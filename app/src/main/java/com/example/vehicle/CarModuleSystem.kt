package com.example.vehicle

/**
 * Modular Vehicle Part System inspired by Unreal Engine Chaos/Modular Vehicle architecture,
 * engineered in Kotlin for mobile performance and instant part swapping.
 */

enum class ChassisModule(
    val id: String,
    val displayName: String,
    val styleIndex: Int,
    val massKg: Float,
    val baseGrip: Float,
    val colorRgb: Triple<Float, Float, Float>,
    val price: Int,
    val description: String
) {
    INTERCEPTOR_COUPE(
        id = "chassis_coupe",
        displayName = "Interceptor GT Coupe",
        styleIndex = 0,
        massKg = 1380f,
        baseGrip = 1.0f,
        colorRgb = Triple(0.88f, 0.12f, 0.24f),
        price = 0,
        description = "Balanced street-spec chassis with crisp turn-in."
    ),
    APEX_SUPERCAR(
        id = "chassis_supercar",
        displayName = "Apex VX Hyper",
        styleIndex = 1,
        massKg = 1190f,
        baseGrip = 1.15f,
        colorRgb = Triple(0.05f, 0.78f, 0.95f),
        price = 3200,
        description = "Carbon monocoque built for ultra-high speed & apex grip."
    ),
    IRONCLAD_MUSCLE(
        id = "chassis_muscle",
        displayName = "Ironclad V8 Muscle",
        styleIndex = 2,
        massKg = 1620f,
        baseGrip = 0.92f,
        colorRgb = Triple(0.95f, 0.62f, 0.06f),
        price = 1800,
        description = "Heavy-duty frame with aggressive rear-wheel power slides."
    ),
    BAJA_OFFROADER(
        id = "chassis_offroad",
        displayName = "Nomad Baja Raid",
        styleIndex = 3,
        massKg = 1750f,
        baseGrip = 1.05f,
        colorRgb = Triple(0.18f, 0.78f, 0.45f),
        price = 2400,
        description = "High-clearance armored frame for desert jumps & urban ramming."
    )
}

enum class EngineModule(
    val id: String,
    val displayName: String,
    val torqueNm: Float,
    val maxSpeedKmh: Float,
    val accelMultiplier: Float,
    val price: Int
) {
    STREET_V6("eng_v6", "Street 3.5L V6", 390f, 155f, 1.0f, 0),
    TWIN_TURBO_V8("eng_v8", "Twin-Turbo 4.8L V8", 540f, 195f, 1.25f, 1400),
    APEX_V12("eng_v12", "Apex 6.5L V12", 680f, 235f, 1.48f, 2900),
    HYPER_EV("eng_ev", "Quad-Motor Hyper EV", 780f, 225f, 1.72f, 3600)
}

enum class SuspensionModule(
    val id: String,
    val displayName: String,
    val rideHeightOffset: Float,
    val rollStiffness: Float,
    val bumpDamping: Float,
    val price: Int
) {
    STOCK_STREET("susp_stock", "Stock Street Dampers", 0.0f, 1.0f, 1.0f, 0),
    SPORT_LOWERED("susp_sport", "Track Lowered (-6cm)", -0.06f, 1.38f, 1.25f, 950),
    DRIFT_COILOVERS("susp_drift", "Angle-Kit Drift Coilovers", -0.03f, 1.18f, 0.95f, 1250),
    RALLY_LIFT("susp_rally", "Long-Travel Rally (+12cm)", 0.14f, 0.85f, 1.45f, 1100)
}

enum class TireModule(
    val id: String,
    val displayName: String,
    val lateralGrip: Float,
    val driftSlipFactor: Float,
    val offroadTraction: Float,
    val price: Int
) {
    ALL_SEASON("tire_street", "Urban All-Season", 1.0f, 1.0f, 0.85f, 0),
    SLICK_RACING("tire_slick", "Pirelli Track Slicks", 1.32f, 0.72f, 0.70f, 1300),
    DRIFT_COMPOUND("tire_drift", "Pro Drift Compound", 0.86f, 1.48f, 0.80f, 1150),
    OFFROAD_KNOBBY("tire_offroad", "Baja Knobby All-Terrain", 1.02f, 1.08f, 1.30f, 1050)
}

enum class AeroModule(
    val id: String,
    val displayName: String,
    val hasSpoiler: Boolean,
    val downforceGripBonus: Float,
    val nitroThrustBonus: Float,
    val price: Int
) {
    CLEAN_STOCK("aero_stock", "Factory Aero", false, 0.0f, 1.0f, 0),
    CARBON_WING("aero_wing", "GT Carbon Rear Wing", true, 0.16f, 1.12f, 850),
    DUAL_NITRO_WING("aero_nitro", "Dual-Stage Nitro + Wing", true, 0.22f, 1.45f, 2100)
}

data class VehicleTuning(
    val steeringSensitivity: Float = 1.0f,   // 0.6 .. 1.5
    val brakeBiasFront: Float = 0.6f,        // 0.3 .. 0.85
    val driftAssist: Float = 0.7f,           // 0.0 .. 1.0
    val suspensionStiffness: Float = 1.0f    // 0.7 .. 1.4
)

data class VehicleBuild(
    val chassis: ChassisModule = ChassisModule.INTERCEPTOR_COUPE,
    val engine: EngineModule = EngineModule.STREET_V6,
    val suspension: SuspensionModule = SuspensionModule.STOCK_STREET,
    val tires: TireModule = TireModule.ALL_SEASON,
    val aero: AeroModule = AeroModule.CARBON_WING,
    val tuning: VehicleTuning = VehicleTuning()
) {
    fun computeSpecs(): ComputedVehicleSpecs {
        val topSpeed = engine.maxSpeedKmh * (if (chassis == ChassisModule.APEX_SUPERCAR) 1.06f else 1.0f)
        val accelScore = (engine.accelMultiplier * (1400f / chassis.massKg)).coerceIn(0.5f, 2.0f)
        val gripScore = (chassis.baseGrip * tires.lateralGrip + aero.downforceGripBonus).coerceIn(0.6f, 1.8f)
        val driftScore = (tires.driftSlipFactor * (0.7f + tuning.driftAssist * 0.5f)).coerceIn(0.5f, 1.8f)
        return ComputedVehicleSpecs(
            topSpeedKmh = topSpeed,
            accelerationRating = (accelScore / 1.8f).coerceIn(0.15f, 1f),
            handlingRating = (gripScore / 1.65f).coerceIn(0.15f, 1f),
            driftRating = (driftScore / 1.65f).coerceIn(0.15f, 1f),
            nitroPower = aero.nitroThrustBonus
        )
    }
}

data class ComputedVehicleSpecs(
    val topSpeedKmh: Float,
    val accelerationRating: Float,
    val handlingRating: Float,
    val driftRating: Float,
    val nitroPower: Float
)
