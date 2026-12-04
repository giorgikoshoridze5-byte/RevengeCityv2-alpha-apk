package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SaveSlotEntity
import com.example.model.GraphicsQuality
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.TextSecondary

@Composable
fun TitleScreen(
    hasSavedGame: Boolean,
    latestSave: SaveSlotEntity?,
    quality: GraphicsQuality,
    onContinue: () -> Unit,
    onNewCampaign: () -> Unit,
    onOpenGarage: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        // Hero key art backdrop
        Image(
            painter = painterResource(id = R.drawable.img_revenge_city_hero_1796411438348),
            contentDescription = "Revenge City Neon Skyline",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Asymmetric dark gradient vignette for crisp text readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to ObsidianBg.copy(alpha = 0.94f),
                        0.48f to ObsidianBg.copy(alpha = 0.78f),
                        1.0f to ObsidianBg.copy(alpha = 0.30f)
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 28.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Column: Brand + Campaign Actions
            Column(
                modifier = Modifier
                    .weight(0.54f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    color = CrimsonPrimary.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.border(1.dp, CrimsonPrimary.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                ) {
                    Text(
                        text = stringResource(id = R.string.subtitle_tagline),
                        style = MaterialTheme.typography.labelSmall,
                        color = CrimsonPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "REVENGE CITY",
                    style = MaterialTheme.typography.displayLarge,
                    color = Color.White
                )

                Text(
                    text = "5 Open-World Districts • Modular 3D Vehicles • Behavior-Tree AI NPCs",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (hasSavedGame) {
                        Button(
                            onClick = onContinue,
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("continue_campaign_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Resume")
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(id = R.string.btn_continue),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    Button(
                        onClick = onNewCampaign,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (hasSavedGame) ObsidianSurface else CrimsonPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .border(
                                1.dp,
                                if (hasSavedGame) OutlineSubtle else CrimsonPrimary,
                                RoundedCornerShape(10.dp)
                            )
                            .testTag("new_campaign_button")
                    ) {
                        Icon(Icons.Filled.DirectionsCar, contentDescription = "New Campaign")
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(id = R.string.btn_new_game),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MenuTileButton(
                        icon = Icons.Filled.Build,
                        label = "GARAGE & GEAR",
                        accent = NeonCyan,
                        tag = "open_garage_button",
                        onClick = onOpenGarage
                    )
                    MenuTileButton(
                        icon = Icons.Filled.EmojiEvents,
                        label = "LEADERBOARDS",
                        accent = ElectricAmber,
                        tag = "open_leaderboard_button",
                        onClick = onOpenLeaderboard
                    )
                    MenuTileButton(
                        icon = Icons.Filled.Tune,
                        label = "SAVES & FPS",
                        accent = Color.White,
                        tag = "open_settings_button",
                        onClick = onOpenSettings
                    )
                }
            }

            // Right Column: Live Status / Device Optimization Card
            Column(
                modifier = Modifier
                    .weight(0.40f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.Bottom,
                horizontalAlignment = Alignment.End
            ) {
                Surface(
                    color = ObsidianSurface.copy(alpha = 0.84f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, OutlineSubtle, RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "ENGINE TELEMETRY",
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonCyan
                            )
                            Text(
                                text = quality.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricAmber
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = quality.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        if (latestSave != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Last Save: ${latestSave.districtName} • $${latestSave.cash} • ${latestSave.score} PTS",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuTileButton(
    icon: ImageVector,
    label: String,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .height(48.dp)
            .testTag(tag),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = ObsidianSurface.copy(alpha = 0.80f),
            contentColor = accent
        )
    ) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
}
