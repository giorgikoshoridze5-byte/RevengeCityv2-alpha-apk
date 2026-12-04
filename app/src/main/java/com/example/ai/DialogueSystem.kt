package com.example.ai

import com.example.model.DistrictId
import com.example.model.MissionInfo
import com.example.model.Vec3

data class DialogueChoice(
    val text: String,
    val nextNodeId: String?, // null closes dialogue
    val rewardCash: Int = 0,
    val unlockMissionId: String? = null,
    val startCombat: Boolean = false
)

data class DialogueNode(
    val id: String,
    val speakerId: String,
    val speakerName: String,
    val voiceProfile: VoiceProfile,
    val line: String,
    val choices: List<DialogueChoice>
)

data class DialogueTree(
    val id: String,
    val rootNodeId: String,
    val nodes: Map<String, DialogueNode>
)

enum class VoiceProfile(val pitch: Float, val rate: Float) {
    MARCUS_BROKER(0.76f, 0.92f),
    ELENA_VIPER(1.18f, 1.08f),
    SGT_VANCE(0.68f, 0.88f),
    KAI_WHISPER(1.04f, 1.15f),
    PLAYER_VEX(0.90f, 1.0f)
}

object DialogueRepository {

    val storyMissions: List<MissionInfo> = listOf(
        MissionInfo(
            id = "mission_harbor_run",
            title = "Dockside Smuggler Run",
            description = "Meet Elena 'Viper' at Harbor Docks and inspect the modular twin-turbo rig.",
            targetDistrict = DistrictId.HARBOR,
            targetPos = Vec3(-140f, 0f, 140f),
            rewardCash = 1800,
            rewardScore = 1200
        ),
        MissionInfo(
            id = "mission_foundry_showdown",
            title = "Revenge at the Foundry",
            description = "Confront Sgt. Vance in Industrial Foundry and dismantle the Syndicate barrels.",
            targetDistrict = DistrictId.FOUNDRY,
            targetPos = Vec3(145f, 0f, 145f),
            rewardCash = 3500,
            rewardScore = 2500
        ),
        MissionInfo(
            id = "mission_speedway_record",
            title = "Speedway Apex Trial",
            description = "Hit the Desert Speedway stunt ramps and reach 160+ km/h.",
            targetDistrict = DistrictId.DESERT_SPEEDWAY,
            targetPos = Vec3(150f, 0f, -120f),
            rewardCash = 2400,
            rewardScore = 1800
        )
    )

    val trees: Map<String, DialogueTree> = mapOf(
        "dlg_marcus" to DialogueTree(
            id = "dlg_marcus",
            rootNodeId = "n1",
            nodes = mapOf(
                "n1" to DialogueNode(
                    id = "n1",
                    speakerId = "npc_marcus",
                    speakerName = "Marcus 'The Broker'",
                    voiceProfile = VoiceProfile.MARCUS_BROKER,
                    line = "You came back to Revenge City with a price on your head, Vex. Half the Syndicate wants you buried under the Foundry.",
                    choices = listOf(
                        DialogueChoice("I'm here to take back what's mine.", "n2_revenge"),
                        DialogueChoice("Tell me who's running the Foundry now.", "n2_intel"),
                        DialogueChoice("Stay out of my way, Marcus.", null)
                    )
                ),
                "n2_revenge" to DialogueNode(
                    id = "n2_revenge",
                    speakerId = "npc_marcus",
                    speakerName = "Marcus 'The Broker'",
                    voiceProfile = VoiceProfile.MARCUS_BROKER,
                    line = "Bold words. First, hit the Harbor Docks and see Elena. She has modular parts that'll keep your car ahead of Vance's enforcers. Take this advance.",
                    choices = listOf(
                        DialogueChoice("Accept Dockside Contract (+$500)", null, rewardCash = 500, unlockMissionId = "mission_harbor_run"),
                        DialogueChoice("Any tips on Vance?", "n2_intel")
                    )
                ),
                "n2_intel" to DialogueNode(
                    id = "n2_intel",
                    speakerId = "npc_marcus",
                    speakerName = "Marcus 'The Broker'",
                    voiceProfile = VoiceProfile.MARCUS_BROKER,
                    line = "Sgt. Vance patrols the Industrial Foundry day and night. Hit his explosive fuel drums to break his armor, or outgun him with an Apex Carbine.",
                    choices = listOf(
                        DialogueChoice("Got it. Sending me to Harbor first?", "n2_revenge"),
                        DialogueChoice("Watch my back. I'm moving.", null, unlockMissionId = "mission_foundry_showdown")
                    )
                )
            )
        ),
        "dlg_elena" to DialogueTree(
            id = "dlg_elena",
            rootNodeId = "e1",
            nodes = mapOf(
                "e1" to DialogueNode(
                    id = "e1",
                    speakerId = "npc_elena",
                    speakerName = "Elena 'Viper'",
                    voiceProfile = VoiceProfile.ELENA_VIPER,
                    line = "About time you rolled into Harbor Docks! That Interceptor chassis is clean, but if you want real drift angle and nitro punch, swap the suspension.",
                    choices = listOf(
                        DialogueChoice("What setup works best for Desert Speedway?", "e2_tune"),
                        DialogueChoice("Thanks Elena, I'll check the Modular Garage.", null, rewardCash = 650, unlockMissionId = "mission_speedway_record")
                    )
                ),
                "e2_tune" to DialogueNode(
                    id = "e2_tune",
                    speakerId = "npc_elena",
                    speakerName = "Elena 'Viper'",
                    voiceProfile = VoiceProfile.ELENA_VIPER,
                    line = "Pair Track Slicks with the Twin-Turbo V8 and tighten your suspension stiffness. When you hit those desert ramps, hit Nitro right before takeoff!",
                    choices = listOf(
                        DialogueChoice("Lock in Speedway Trial (+$650)", null, rewardCash = 650, unlockMissionId = "mission_speedway_record"),
                        DialogueChoice("See you around.", null)
                    )
                )
            )
        ),
        "dlg_vance" to DialogueTree(
            id = "dlg_vance",
            rootNodeId = "v1",
            nodes = mapOf(
                "v1" to DialogueNode(
                    id = "v1",
                    speakerId = "npc_vance",
                    speakerName = "Sgt. Vance",
                    voiceProfile = VoiceProfile.SGT_VANCE,
                    line = "You've got nerve walking into my Foundry, Vex! Drop your weapons and surrender the city keys, or my squad opens fire!",
                    choices = listOf(
                        DialogueChoice("Never. Draw your weapon!", null, startCombat = true),
                        DialogueChoice("Let's settle this on the streets later.", null)
                    )
                )
            )
        ),
        "dlg_kai" to DialogueTree(
            id = "dlg_kai",
            rootNodeId = "k1",
            nodes = mapOf(
                "k1" to DialogueNode(
                    id = "k1",
                    speakerId = "npc_kai",
                    speakerName = "Kai 'Whisper'",
                    voiceProfile = VoiceProfile.KAI_WHISPER,
                    line = "Psst! Watch the NPC shifts after sunset—Syndicate patrols double in the Foundry, while Neon Downtown opens up for high-stakes street runs.",
                    choices = listOf(
                        DialogueChoice("Where are the loot crates hidden?", "k2_loot"),
                        DialogueChoice("Good intel. Here's my respect (+$250)", null, rewardCash = 250)
                    )
                ),
                "k2_loot" to DialogueNode(
                    id = "k2_loot",
                    speakerId = "npc_kai",
                    speakerName = "Kai 'Whisper'",
                    voiceProfile = VoiceProfile.KAI_WHISPER,
                    line = "Look for glowing cyan supply crates near Harbor Docks and behind Downtown blocks—they refill armor and drop $450 cash.",
                    choices = listOf(
                        DialogueChoice("Thanks, Kai (+$250)", null, rewardCash = 250)
                    )
                )
            )
        )
    )
}
