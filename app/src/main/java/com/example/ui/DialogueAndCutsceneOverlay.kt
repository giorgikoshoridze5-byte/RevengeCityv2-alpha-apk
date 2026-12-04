package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ai.ActiveVoiceLine
import com.example.ai.DialogueChoice
import com.example.engine.CutsceneUiState
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.TextSecondary

@Composable
fun CutsceneOverlay(
    cutscene: CutsceneUiState,
    voiceLine: ActiveVoiceLine?,
    onSkip: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Top cinematic letterbox bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .background(Color.Black)
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = cutscene.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = ElectricAmber
                )
                OutlinedButton(
                    onClick = onSkip,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("skip_cutscene_button")
                ) {
                    Icon(Icons.Filled.FastForward, contentDescription = "Skip Cutscene", tint = Color.White)
                    Spacer(Modifier.width(6.dp))
                    Text("SKIP", style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }
        }

        // Bottom cinematic letterbox bar with voiced subtitle
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.94f))
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 32.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (voiceLine?.isSpeaking == true) {
                    Icon(
                        Icons.Filled.GraphicEq,
                        contentDescription = "Voice Acting Active",
                        tint = NeonCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = cutscene.speakerName.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = NeonCyan
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = cutscene.subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White
            )
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { cutscene.progress.coerceIn(0f, 1f) },
                color = CrimsonPrimary,
                trackColor = ObsidianSurface,
                modifier = Modifier
                    .fillMaxWidth(0.6f)
                    .height(3.dp)
            )
        }
    }
}

@Composable
fun DialogueOverlay(
    dialogue: DialogueUiState,
    voiceLine: ActiveVoiceLine?,
    onSelectChoice: (DialogueChoice) -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            color = ObsidianBg.copy(alpha = 0.95f),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .border(1.5.dp, NeonCyan.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.GraphicEq,
                            contentDescription = "Voice Profile",
                            tint = if (voiceLine?.isSpeaking == true) NeonCyan else TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = dialogue.currentNode.speakerName,
                            style = MaterialTheme.typography.titleLarge,
                            color = ElectricAmber
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_dialogue_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "End Conversation", tint = Color.White)
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    text = "\"${dialogue.currentNode.line}\"",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White
                )
                Spacer(Modifier.height(14.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    dialogue.currentNode.choices.forEachIndexed { idx, choice ->
                        Button(
                            onClick = { onSelectChoice(choice) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ObsidianSurface,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .border(1.dp, OutlineSubtle, RoundedCornerShape(10.dp))
                                .testTag("dialogue_choice_$idx")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(choice.text, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                if (choice.startCombat) {
                                    Text("[COMBAT]", style = MaterialTheme.typography.labelSmall, color = CrimsonPrimary)
                                } else if (choice.rewardCash > 0) {
                                    Text("+$${choice.rewardCash}", style = MaterialTheme.typography.labelSmall, color = ElectricAmber)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
