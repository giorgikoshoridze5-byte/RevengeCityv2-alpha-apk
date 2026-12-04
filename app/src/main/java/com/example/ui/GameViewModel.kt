package com.example.ui

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.ActiveVoiceLine
import com.example.ai.DialogueChoice
import com.example.ai.DialogueNode
import com.example.ai.DialogueRepository
import com.example.ai.DialogueTree
import com.example.ai.VoiceActingManager
import com.example.data.GameDatabase
import com.example.data.GameRepository
import com.example.data.LeaderboardEntryEntity
import com.example.data.SaveSlotEntity
import com.example.engine.CitySimulation
import com.example.engine.CutsceneLibrary
import com.example.engine.CutsceneUiState
import com.example.engine.PlayerInputState
import com.example.model.GraphicsQuality
import com.example.model.HudSnapshot
import com.example.model.InventoryItem
import com.example.model.ItemCategory
import com.example.model.OutfitStyle
import com.example.model.Vec3
import com.example.model.WeaponType
import com.example.vehicle.AeroModule
import com.example.vehicle.ChassisModule
import com.example.vehicle.EngineModule
import com.example.vehicle.SuspensionModule
import com.example.vehicle.TireModule
import com.example.vehicle.VehicleBuild
import com.example.vehicle.VehicleTuning
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppScreen {
    TITLE,
    LOADING,
    GAMEPLAY,
    INVENTORY_GARAGE,
    LEADERBOARD,
    SAVES_SETTINGS
}

data class DialogueUiState(
    val tree: DialogueTree,
    val currentNode: DialogueNode,
    val npcId: String
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GameRepository(GameDatabase.getInstance(application))
    val voiceManager = VoiceActingManager(application)
    val simulation = CitySimulation()

    private val _currentScreen = MutableStateFlow(AppScreen.TITLE)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _loadingDestinationLabel = MutableStateFlow("Downtown")
    val loadingDestinationLabel: StateFlow<String> = _loadingDestinationLabel.asStateFlow()

    private var hasActiveSession = false

    private val _hudState = MutableStateFlow(HudSnapshot())
    val hudState: StateFlow<HudSnapshot> = _hudState.asStateFlow()

    private val _cutsceneState = MutableStateFlow(CutsceneUiState())
    val cutsceneState: StateFlow<CutsceneUiState> = _cutsceneState.asStateFlow()

    private val _dialogueState = MutableStateFlow<DialogueUiState?>(null)
    val dialogueState: StateFlow<DialogueUiState?> = _dialogueState.asStateFlow()

    val activeVoiceLine: StateFlow<ActiveVoiceLine?> = voiceManager.activeVoiceLine

    private val _quality = MutableStateFlow(GraphicsQuality.HIGH)
    val quality: StateFlow<GraphicsQuality> = _quality.asStateFlow()

    private val _voiceEnabled = MutableStateFlow(true)
    val voiceEnabled: StateFlow<Boolean> = _voiceEnabled.asStateFlow()

    private val _hapticsEnabled = MutableStateFlow(true)
    val hapticsEnabled: StateFlow<Boolean> = _hapticsEnabled.asStateFlow()

    private val _touchSensitivity = MutableStateFlow(1.0f)
    val touchSensitivity: StateFlow<Float> = _touchSensitivity.asStateFlow()

    private val _vehicleBuild = MutableStateFlow(VehicleBuild())
    val vehicleBuild: StateFlow<VehicleBuild> = _vehicleBuild.asStateFlow()

    // Owned item IDs + consumables count
    private val _unlockedIds = MutableStateFlow(
        setOf(
            WeaponType.FISTS.id,
            WeaponType.PISTOL.id,
            OutfitStyle.CRIMSON_REBEL.id,
            ChassisModule.INTERCEPTOR_COUPE.id,
            EngineModule.STREET_V6.id,
            SuspensionModule.STOCK_STREET.id,
            TireModule.ALL_SEASON.id,
            AeroModule.CARBON_WING.id
        )
    )
    private val _medkitCount = MutableStateFlow(2)
    private val _armorPlateCount = MutableStateFlow(2)
    private val _nitroCellCount = MutableStateFlow(1)

    private val _inventoryItems = MutableStateFlow<List<InventoryItem>>(emptyList())
    val inventoryItems: StateFlow<List<InventoryItem>> = _inventoryItems.asStateFlow()

    val saveSlots: StateFlow<List<SaveSlotEntity>> = repository.saveSlots
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val leaderboard: StateFlow<List<LeaderboardEntryEntity>> = repository.leaderboard
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureSeededLeaderboard()
        }
        simulation.onHapticPulse = { triggerHapticPulse() }
        simulation.onMissionCompleted = { mission ->
            viewModelScope.launch(Dispatchers.IO) {
                autoSaveAndLeaderboard()
            }
            simulation.setStatusBanner("CLEARED: ${mission.title} (+$${mission.rewardCash})", 4f)
        }
        rebuildInventoryList()
    }

    fun navigateTo(screen: AppScreen) {
        if (screen == AppScreen.GAMEPLAY) hasActiveSession = true
        if (screen == AppScreen.TITLE) hasActiveSession = false
        _currentScreen.value = screen
        if (screen == AppScreen.INVENTORY_GARAGE) {
            rebuildInventoryList()
        }
    }

    fun navigateBackToContext() {
        _currentScreen.value = if (hasActiveSession) AppScreen.GAMEPLAY else AppScreen.TITLE
    }

    fun startNewCampaign() {
        synchronized(simulation.lock) {
            simulation.playerPos = Vec3(0f, 0f, -6f)
            simulation.playerCar.pos = Vec3(5.5f, 0f, 2f)
            simulation.playerCar.vel = Vec3()
            simulation.health = 100f
            simulation.armor = 60f
            simulation.cash = 1800
            simulation.score = 0
            simulation.wantedLevel = 0
            simulation.completedMissionIds.clear()
            simulation.activeMission = DialogueRepository.storyMissions.firstOrNull()
            simulation.cutsceneDirector.start(CutsceneLibrary.openingIntro)
        }
        hasActiveSession = true
        _loadingDestinationLabel.value = "Revenge City"
        _currentScreen.value = AppScreen.LOADING
    }

    fun continueOrResumeLastSave() {
        viewModelScope.launch(Dispatchers.IO) {
            val slot = repository.loadSlot(0) ?: saveSlots.value.firstOrNull()
            if (slot != null) {
                applySaveSlot(slot)
                hasActiveSession = true
                _loadingDestinationLabel.value = slot.districtName
                _currentScreen.value = AppScreen.LOADING
            } else {
                startNewCampaign()
            }
        }
    }

    fun finishLoadingAndEnterCity() {
        hasActiveSession = true
        _currentScreen.value = AppScreen.GAMEPLAY
    }

    fun saveToSlot(slotId: Int, slotName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val snap = simulation.getHudSnapshot(60)
            val build = _vehicleBuild.value
            val entity = SaveSlotEntity(
                slotId = slotId,
                slotName = slotName,
                districtName = snap.district.displayName,
                cash = snap.cash,
                score = snap.score,
                health = snap.health,
                armor = snap.armor,
                posX = snap.playerPos.x,
                posZ = snap.playerPos.z,
                weaponId = snap.equippedWeapon.id,
                outfitId = simulation.equippedOutfit.id,
                chassisId = build.chassis.id,
                engineId = build.engine.id,
                suspensionId = build.suspension.id,
                tireId = build.tires.id,
                aeroId = build.aero.id,
                unlockedIdsCsv = _unlockedIds.value.joinToString(","),
                completedMissionsCsv = simulation.completedMissionIds.joinToString(","),
                topSpeedKmh = snap.topSpeedReachedKmh,
                stuntScore = snap.totalStuntScore,
                savedAtMs = System.currentTimeMillis()
            )
            repository.saveGame(entity)
            repository.updatePlayerLeaderboard(
                totalScore = snap.score,
                topSpeedKmh = snap.topSpeedReachedKmh,
                stuntScore = snap.totalStuntScore,
                missionsCleared = snap.completedMissionsCount,
                districtName = snap.district.displayName
            )
            simulation.setStatusBanner("Saved to $slotName!")
        }
    }

    fun loadFromSlot(slot: SaveSlotEntity) {
        applySaveSlot(slot)
        _loadingDestinationLabel.value = slot.districtName
        _currentScreen.value = AppScreen.LOADING
        simulation.setStatusBanner("Loaded: ${slot.slotName}")
    }

    fun deleteSlot(slotId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteSlot(slotId)
        }
    }

    private fun applySaveSlot(slot: SaveSlotEntity) {
        val build = VehicleBuild(
            chassis = ChassisModule.entries.firstOrNull { it.id == slot.chassisId } ?: ChassisModule.INTERCEPTOR_COUPE,
            engine = EngineModule.entries.firstOrNull { it.id == slot.engineId } ?: EngineModule.STREET_V6,
            suspension = SuspensionModule.entries.firstOrNull { it.id == slot.suspensionId } ?: SuspensionModule.STOCK_STREET,
            tires = TireModule.entries.firstOrNull { it.id == slot.tireId } ?: TireModule.ALL_SEASON,
            aero = AeroModule.entries.firstOrNull { it.id == slot.aeroId } ?: AeroModule.CARBON_WING
        )
        _vehicleBuild.value = build
        if (slot.unlockedIdsCsv.isNotBlank()) {
            _unlockedIds.value = slot.unlockedIdsCsv.split(",").filter { it.isNotBlank() }.toSet()
        }
        synchronized(simulation.lock) {
            simulation.cash = slot.cash
            simulation.score = slot.score
            simulation.health = slot.health
            simulation.armor = slot.armor
            simulation.playerPos = Vec3(slot.posX, 0f, slot.posZ)
            simulation.playerCar.pos = Vec3(slot.posX + 4f, 0f, slot.posZ + 2f)
            simulation.playerCar.build = build
            simulation.equippedWeapon = WeaponType.entries.firstOrNull { it.id == slot.weaponId } ?: WeaponType.PISTOL
            simulation.equippedOutfit = OutfitStyle.entries.firstOrNull { it.id == slot.outfitId } ?: OutfitStyle.CRIMSON_REBEL
            simulation.topSpeedReachedKmh = slot.topSpeedKmh
            simulation.totalStuntScore = slot.stuntScore
            simulation.completedMissionIds.clear()
            if (slot.completedMissionsCsv.isNotBlank()) {
                simulation.completedMissionIds.addAll(slot.completedMissionsCsv.split(",").filter { it.isNotBlank() })
            }
            simulation.activeMission = DialogueRepository.storyMissions.firstOrNull {
                it.id !in simulation.completedMissionIds
            }
        }
        rebuildInventoryList()
    }

    private suspend fun autoSaveAndLeaderboard() {
        val snap = simulation.getHudSnapshot(60)
        repository.updatePlayerLeaderboard(
            totalScore = snap.score,
            topSpeedKmh = snap.topSpeedReachedKmh,
            stuntScore = snap.totalStuntScore,
            missionsCleared = snap.completedMissionsCount,
            districtName = snap.district.displayName
        )
    }

    fun tickCutsceneFromGL(dt: Float) {
        val (uiState, beat) = simulation.cutsceneDirector.update(dt)
        _cutsceneState.value = uiState
        if (beat != null) {
            voiceManager.speak(beat.speakerName, beat.line, beat.voiceProfile)
        }
    }

    fun skipCutscene() {
        simulation.cutsceneDirector.skip()
        voiceManager.stop()
        _cutsceneState.value = CutsceneUiState(isPlaying = false)
    }

    fun replayFoundryCutscene() {
        simulation.cutsceneDirector.start(CutsceneLibrary.foundryConfrontation)
        _currentScreen.value = AppScreen.GAMEPLAY
    }

    fun pushHudFromGL(fps: Int) {
        _hudState.value = simulation.getHudSnapshot(fps)
    }

    // Input controls
    fun updateOnFootMove(dx: Float, dy: Float, sprint: Boolean) {
        val cur = simulation.inputState
        simulation.inputState = cur.copy(moveX = dx, moveY = dy, sprint = sprint)
    }

    fun rotateCamera(deltaYaw: Float) {
        simulation.cameraYawDeg = (simulation.cameraYawDeg - deltaYaw * 0.35f * _touchSensitivity.value) % 360f
    }

    fun updateDrivingInput(throttle: Float? = null, brake: Float? = null, steer: Float? = null, handbrake: Boolean? = null, nitro: Boolean? = null) {
        val cur = simulation.inputState
        simulation.inputState = cur.copy(
            throttle = throttle ?: cur.throttle,
            brake = brake ?: cur.brake,
            steer = steer ?: cur.steer,
            handbrake = handbrake ?: cur.handbrake,
            nitro = nitro ?: cur.nitro
        )
    }

    fun triggerJump() = simulation.jump()
    fun triggerFire() = simulation.fireWeapon()
    fun triggerToggleVehicle() = simulation.toggleVehicle()
    fun advanceTimeOfDay() = simulation.advanceTimeOfDay(6f)

    fun triggerContextualInteract() {
        val snap = _hudState.value
        if (snap.nearbyNpcId != null) {
            startDialogueWithNpc(snap.nearbyNpcId)
        } else if (snap.nearbyGarage) {
            navigateTo(AppScreen.INVENTORY_GARAGE)
        }
    }

    fun cycleWeapon() {
        val ownedWeapons = WeaponType.entries.filter { it.id in _unlockedIds.value }
        if (ownedWeapons.isEmpty()) return
        synchronized(simulation.lock) {
            val idx = ownedWeapons.indexOf(simulation.equippedWeapon)
            simulation.equippedWeapon = ownedWeapons[(idx + 1) % ownedWeapons.size]
            simulation.setStatusBanner("Equipped: ${simulation.equippedWeapon.displayName}", 1.8f)
        }
        rebuildInventoryList()
    }

    fun startDialogueWithNpc(npcId: String) {
        val npc = synchronized(simulation.lock) {
            simulation.npcs.firstOrNull { it.id == npcId }
        } ?: return
        val treeId = npc.dialogueTreeId ?: return
        val tree = DialogueRepository.trees[treeId] ?: return
        val root = tree.nodes[tree.rootNodeId] ?: return

        synchronized(simulation.lock) {
            npc.blackboard.isInDialogue = true
        }
        _dialogueState.value = DialogueUiState(tree, root, npcId)
        voiceManager.speak(root.speakerName, root.line, root.voiceProfile)
    }

    fun selectDialogueChoice(choice: DialogueChoice) {
        val active = _dialogueState.value ?: return
        synchronized(simulation.lock) {
            if (choice.rewardCash > 0) {
                simulation.cash += choice.rewardCash
                simulation.score += choice.rewardCash / 2
            }
            if (choice.unlockMissionId != null) {
                val mission = DialogueRepository.storyMissions.firstOrNull { it.id == choice.unlockMissionId }
                if (mission != null) {
                    simulation.activeMission = mission
                    simulation.setStatusBanner("NEW CONTRACT: ${mission.title}", 3.5f)
                }
            }
            if (choice.startCombat) {
                val npc = simulation.npcs.firstOrNull { it.id == active.npcId }
                npc?.blackboard?.isHostileToPlayer = true
                npc?.blackboard?.alertLevel = 1f
                simulation.wantedLevel = (simulation.wantedLevel + 2).coerceAtMost(5)
            }
        }

        val nextId = choice.nextNodeId
        if (nextId == null) {
            closeDialogue()
        } else {
            val nextNode = active.tree.nodes[nextId]
            if (nextNode == null) {
                closeDialogue()
            } else {
                _dialogueState.value = active.copy(currentNode = nextNode)
                voiceManager.speak(nextNode.speakerName, nextNode.line, nextNode.voiceProfile)
            }
        }
    }

    fun closeDialogue() {
        val active = _dialogueState.value
        if (active != null) {
            synchronized(simulation.lock) {
                simulation.npcs.firstOrNull { it.id == active.npcId }?.blackboard?.isInDialogue = false
            }
        }
        voiceManager.stop()
        _dialogueState.value = null
    }

    // Inventory & Modular Car Garage Actions
    fun equipOrBuyItem(item: InventoryItem) {
        val owned = item.id in _unlockedIds.value || item.category == ItemCategory.CONSUMABLE
        if (!owned) {
            val bought = synchronized(simulation.lock) {
                if (simulation.cash >= item.valueCredits) {
                    simulation.cash -= item.valueCredits
                    true
                } else false
            }
            if (!bought) {
                simulation.setStatusBanner("Not enough credits! Need $${item.valueCredits}")
                return
            }
            _unlockedIds.value = _unlockedIds.value + item.id
        }

        when (item.category) {
            ItemCategory.WEAPON -> {
                val w = WeaponType.entries.firstOrNull { it.id == item.id } ?: return
                synchronized(simulation.lock) { simulation.equippedWeapon = w }
            }
            ItemCategory.OUTFIT -> {
                val o = OutfitStyle.entries.firstOrNull { it.id == item.id } ?: return
                synchronized(simulation.lock) { simulation.equippedOutfit = o }
            }
            ItemCategory.VEHICLE_PART -> {
                applyCarModuleById(item.id)
            }
            ItemCategory.CONSUMABLE -> {
                useOrBuyConsumable(item.id)
            }
        }
        rebuildInventoryList()
    }

    private fun useOrBuyConsumable(id: String) {
        when (id) {
            "cons_medkit" -> {
                if (_medkitCount.value > 0) {
                    _medkitCount.value -= 1
                    synchronized(simulation.lock) {
                        simulation.health = (simulation.health + 50f).coerceAtMost(simulation.maxHealth)
                    }
                    simulation.setStatusBanner("Used Medkit (+50 HP)")
                } else {
                    val paid = synchronized(simulation.lock) {
                        if (simulation.cash >= 250) { simulation.cash -= 250; true } else false
                    }
                    if (paid) _medkitCount.value += 1
                }
            }
            "cons_armor" -> {
                if (_armorPlateCount.value > 0) {
                    _armorPlateCount.value -= 1
                    synchronized(simulation.lock) {
                        simulation.armor = (simulation.armor + 50f).coerceAtMost(simulation.maxArmor)
                    }
                    simulation.setStatusBanner("Equipped Kevlar Plate (+50 Armor)")
                } else {
                    val paid = synchronized(simulation.lock) {
                        if (simulation.cash >= 350) { simulation.cash -= 350; true } else false
                    }
                    if (paid) _armorPlateCount.value += 1
                }
            }
            "cons_nitro" -> {
                if (_nitroCellCount.value > 0) {
                    _nitroCellCount.value -= 1
                    synchronized(simulation.lock) {
                        simulation.playerCar.nitroCharge = 1.0f
                    }
                    simulation.setStatusBanner("Nitro Cell Refilled (100%)")
                } else {
                    val paid = synchronized(simulation.lock) {
                        if (simulation.cash >= 300) { simulation.cash -= 300; true } else false
                    }
                    if (paid) _nitroCellCount.value += 1
                }
            }
        }
    }

    private fun applyCarModuleById(id: String) {
        val current = _vehicleBuild.value
        val updated = when {
            ChassisModule.entries.any { it.id == id } ->
                current.copy(chassis = ChassisModule.entries.first { it.id == id })
            EngineModule.entries.any { it.id == id } ->
                current.copy(engine = EngineModule.entries.first { it.id == id })
            SuspensionModule.entries.any { it.id == id } ->
                current.copy(suspension = SuspensionModule.entries.first { it.id == id })
            TireModule.entries.any { it.id == id } ->
                current.copy(tires = TireModule.entries.first { it.id == id })
            AeroModule.entries.any { it.id == id } ->
                current.copy(aero = AeroModule.entries.first { it.id == id })
            else -> current
        }
        _vehicleBuild.value = updated
        synchronized(simulation.lock) {
            simulation.playerCar.build = updated
        }
    }

    fun updateVehicleTuning(tuning: VehicleTuning) {
        val updated = _vehicleBuild.value.copy(tuning = tuning)
        _vehicleBuild.value = updated
        synchronized(simulation.lock) {
            simulation.playerCar.build = updated
        }
    }

    fun setGraphicsQuality(q: GraphicsQuality) {
        _quality.value = q
        synchronized(simulation.lock) {
            simulation.graphicsQuality = q
        }
    }

    fun setVoiceEnabled(enabled: Boolean) {
        _voiceEnabled.value = enabled
        voiceManager.voiceEnabled = enabled
        if (!enabled) voiceManager.stop()
    }

    fun setHapticsEnabled(enabled: Boolean) {
        _hapticsEnabled.value = enabled
    }

    fun setTouchSensitivity(sens: Float) {
        _touchSensitivity.value = sens.coerceIn(0.5f, 1.8f)
    }

    fun rebuildInventoryList() {
        val unlocked = _unlockedIds.value
        val curWeapon = simulation.equippedWeapon
        val curOutfit = simulation.equippedOutfit
        val build = _vehicleBuild.value

        val list = mutableListOf<InventoryItem>()

        // Weapons
        for (w in WeaponType.entries) {
            list.add(
                InventoryItem(
                    id = w.id,
                    name = w.displayName,
                    description = "DMG ${w.damage.toInt()} • Range ${w.range.toInt()}m",
                    category = ItemCategory.WEAPON,
                    quantity = if (w.id in unlocked) 1 else 0,
                    isEquipped = w == curWeapon,
                    valueCredits = w.price,
                    statSummary = if (w.id in unlocked) "OWNED" else "$${w.price}"
                )
            )
        }

        // Consumables
        list.add(InventoryItem("cons_medkit", "Nano-Medkit", "Restores +50 HP instantly", ItemCategory.CONSUMABLE, _medkitCount.value, false, 250, "x${_medkitCount.value}"))
        list.add(InventoryItem("cons_armor", "Syndicate Armor Plate", "Adds +50 Tactical Armor", ItemCategory.CONSUMABLE, _armorPlateCount.value, false, 350, "x${_armorPlateCount.value}"))
        list.add(InventoryItem("cons_nitro", "Pressurized Nitro Cell", "Refills vehicle Nitro to 100%", ItemCategory.CONSUMABLE, _nitroCellCount.value, false, 300, "x${_nitroCellCount.value}"))

        // Outfits
        for (o in OutfitStyle.entries) {
            list.add(
                InventoryItem(
                    id = o.id,
                    name = o.displayName,
                    description = "Custom 3D character jacket & neon collar",
                    category = ItemCategory.OUTFIT,
                    quantity = if (o.id in unlocked) 1 else 0,
                    isEquipped = o == curOutfit,
                    valueCredits = o.price,
                    statSummary = if (o.id in unlocked) "OWNED" else "$${o.price}"
                )
            )
        }

        // Modular Vehicle Parts
        for (c in ChassisModule.entries) {
            list.add(InventoryItem(c.id, c.displayName, c.description, ItemCategory.VEHICLE_PART, if (c.id in unlocked) 1 else 0, build.chassis == c, c.price, "CHASSIS"))
        }
        for (e in EngineModule.entries) {
            list.add(InventoryItem(e.id, e.displayName, "Top ${e.maxSpeedKmh.toInt()} km/h • ${e.torqueNm.toInt()} Nm", ItemCategory.VEHICLE_PART, if (e.id in unlocked) 1 else 0, build.engine == e, e.price, "ENGINE"))
        }
        for (s in SuspensionModule.entries) {
            list.add(InventoryItem(s.id, s.displayName, "Roll stiffness ${s.rollStiffness}x", ItemCategory.VEHICLE_PART, if (s.id in unlocked) 1 else 0, build.suspension == s, s.price, "SUSPENSION"))
        }
        for (t in TireModule.entries) {
            list.add(InventoryItem(t.id, t.displayName, "Grip ${t.lateralGrip}x • Drift ${t.driftSlipFactor}x", ItemCategory.VEHICLE_PART, if (t.id in unlocked) 1 else 0, build.tires == t, t.price, "TIRES"))
        }
        for (a in AeroModule.entries) {
            list.add(InventoryItem(a.id, a.displayName, "Nitro thrust ${a.nitroThrustBonus}x", ItemCategory.VEHICLE_PART, if (a.id in unlocked) 1 else 0, build.aero == a, a.price, "AERO"))
        }

        _inventoryItems.value = list
    }

    private fun triggerHapticPulse() {
        if (!_hapticsEnabled.value) return
        try {
            val ctx = getApplication<Application>()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(22L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val v = ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(VibrationEffect.createOneShot(22L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v?.vibrate(22L)
                }
            }
        } catch (_: Exception) {}
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager.shutdown()
    }
}
