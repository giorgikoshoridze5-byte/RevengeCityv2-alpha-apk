package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LeaderboardEntryEntity
import com.example.data.SaveSlotEntity
import com.example.model.GraphicsQuality
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.EmeraldHud
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.TextSecondary

@Composable
fun LeaderboardScreen(
    entries: List<LeaderboardEntryEntity>,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("leaderboard_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Filled.EmojiEvents, contentDescription = "Rankings", tint = ElectricAmber)
                Spacer(Modifier.width(8.dp))
                Text("SYNDICATE LEADERBOARDS", style = MaterialTheme.typography.headlineMedium, color = Color.White)
            }
        }

        Spacer(Modifier.height(8.dp))

        // Honest Local-Mode Notice
        Surface(
            color = ObsidianSurface,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ElectricAmber.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Filled.CloudOff, contentDescription = "Local Mode", tint = ElectricAmber)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(id = R.string.local_save_notice),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            itemsIndexed(entries, key = { _, e -> e.playerTag }) { index, entry ->
                Surface(
                    color = if (entry.isLocalPlayer) ObsidianSurfaceElevated else ObsidianSurface,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (entry.isLocalPlayer) NeonCyan else OutlineSubtle,
                            RoundedCornerShape(10.dp)
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "#${index + 1}",
                                style = MaterialTheme.typography.titleLarge,
                                color = if (index == 0) ElectricAmber else NeonCyan,
                                modifier = Modifier.width(42.dp)
                            )
                            Column {
                                Text(entry.playerTag, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text(
                                    text = "${entry.districtTag} • ${entry.missionsCleared} Missions • Top ${entry.topSpeedKmh} km/h",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text("${entry.totalScore} PTS", style = MaterialTheme.typography.titleLarge, color = EmeraldHud)
                            Text("Stunt: ${entry.stuntScore}", style = MaterialTheme.typography.labelSmall, color = ElectricAmber)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SavesAndSettingsScreen(
    saveSlots: List<SaveSlotEntity>,
    quality: GraphicsQuality,
    voiceEnabled: Boolean,
    hapticsEnabled: Boolean,
    touchSensitivity: Float,
    onSelectQuality: (GraphicsQuality) -> Unit,
    onToggleVoice: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onTouchSensitivityChanged: (Float) -> Unit,
    onSaveSlot: (Int, String) -> Unit,
    onLoadSlot: (SaveSlotEntity) -> Unit,
    onDeleteSlot: (Int) -> Unit,
    onReplayFoundryCutscene: () -> Unit,
    onReturnToTitle: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Spacer(Modifier.width(8.dp))
                Text("DEVICE OPTIMIZATION & SAVE SLOTS", style = MaterialTheme.typography.headlineMedium, color = Color.White)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onReplayFoundryCutscene,
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Filled.Movie, contentDescription = "Cutscene", tint = ElectricAmber)
                    Spacer(Modifier.width(6.dp))
                    Text("FOUNDRY CUTSCENE", style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
                OutlinedButton(
                    onClick = onReturnToTitle,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("return_title_button")
                ) {
                    Text("TITLE MENU", style = MaterialTheme.typography.labelSmall, color = CrimsonPrimary)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Left Pane: Graphics Optimization & Controls
            Surface(
                color = ObsidianSurface,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(0.52f)
                    .fillMaxHeight()
                    .border(1.dp, OutlineSubtle, RoundedCornerShape(14.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("GRAPHICS QUALITY PRESET", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                    for (q in GraphicsQuality.entries) {
                        val active = q == quality
                        Surface(
                            onClick = { onSelectQuality(q) },
                            color = if (active) NeonCyan.copy(alpha = 0.18f) else ObsidianBg,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, if (active) NeonCyan else OutlineSubtle, RoundedCornerShape(10.dp))
                                .testTag("quality_${q.name.lowercase()}")
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(q.label, style = MaterialTheme.typography.titleMedium, color = if (active) NeonCyan else Color.White)
                                Text(q.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("NPC Voice Acting (TTS)", style = MaterialTheme.typography.bodyLarge, color = Color.White)
                        Switch(checked = voiceEnabled, onCheckedChange = onToggleVoice)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Combat & Drift Haptics", style = MaterialTheme.typography.bodyLarge, color = Color.White)
                        Switch(checked = hapticsEnabled, onCheckedChange = onToggleHaptics)
                    }

                    Text("Camera Touch Sensitivity (${String.format("%.2f", touchSensitivity)}x)", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    Slider(
                        value = touchSensitivity,
                        onValueChange = onTouchSensitivityChanged,
                        valueRange = 0.5f..1.8f,
                        colors = SliderDefaults.colors(thumbColor = CrimsonPrimary, activeTrackColor = CrimsonPrimary)
                    )
                }
            }

            // Right Pane: Local Room Save Slots
            Surface(
                color = ObsidianSurface,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(0.48f)
                    .fillMaxHeight()
                    .border(1.dp, OutlineSubtle, RoundedCornerShape(14.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("DEVICE SAVE SLOTS (ROOM DB)", style = MaterialTheme.typography.labelLarge, color = ElectricAmber)
                    Text(
                        text = stringResource(id = R.string.local_save_notice),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )

                    for (slotId in 1..3) {
                        val existing = saveSlots.firstOrNull { it.slotId == slotId }
                        Surface(
                            color = ObsidianBg,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, OutlineSubtle, RoundedCornerShape(10.dp))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Slot $slotId", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text(
                                        text = if (existing != null) "${existing.districtName} • $${existing.cash} • ${existing.score} PTS" else "Empty Slot",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = { onSaveSlot(slotId, "Slot $slotId") },
                                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("save_slot_$slotId")
                                    ) {
                                        Icon(Icons.Filled.Save, contentDescription = "Save")
                                        Spacer(Modifier.width(4.dp))
                                        Text("SAVE", style = MaterialTheme.typography.labelSmall)
                                    }
                                    if (existing != null) {
                                        OutlinedButton(
                                            onClick = { onLoadSlot(existing) },
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("load_slot_$slotId")
                                        ) {
                                            Text("LOAD", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                                        }
                                        IconButton(
                                            onClick = { onDeleteSlot(slotId) },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete Save", tint = TextSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
