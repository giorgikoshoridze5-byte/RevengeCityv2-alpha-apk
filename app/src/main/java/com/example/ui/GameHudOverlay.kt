package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.BlipType
import com.example.model.GameControlMode
import com.example.model.GraphicsQuality
import com.example.model.HudSnapshot
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.EmeraldHud
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.TextSecondary
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun GameHudOverlay(
    hud: HudSnapshot,
    quality: GraphicsQuality,
    onMoveAnalog: (dx: Float, dy: Float, sprint: Boolean) -> Unit,
    onRotateCamera: (deltaYaw: Float) -> Unit,
    onJump: () -> Unit,
    onFire: () -> Unit,
    onCycleWeapon: () -> Unit,
    onToggleVehicle: () -> Unit,
    onContextualInteract: () -> Unit,
    onDrivingInput: (throttle: Float?, brake: Float?, steer: Float?, handbrake: Boolean?, nitro: Boolean?) -> Unit,
    onAdvanceTime: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        // Right-side invisible camera drag surface for smooth 3D look-around when on foot
        if (hud.controlMode == GameControlMode.ON_FOOT) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.55f)
                    .align(Alignment.CenterEnd)
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            onRotateCamera(dragAmount.x)
                        }
                    }
            )
        }

        // TOP HUD ROW: Minimap + Bars | District & Mission | Economy + Menu
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Left: Circular Tactical Radar + HP/Armor + Wanted Stars
            Row(verticalAlignment = Alignment.CenterVertically) {
                TacticalRadarMinimap(hud = hud)
                Spacer(Modifier.width(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    StatusBarPill("HP", hud.health / hud.maxHealth, CrimsonPrimary)
                    StatusBarPill("AR", hud.armor / hud.maxArmor, NeonCyan)
                    if (hud.wantedLevel > 0) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            repeat(hud.wantedLevel) {
                                Icon(
                                    Icons.Filled.Star,
                                    contentDescription = "Wanted star",
                                    tint = ElectricAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Center: District, 24h Clock + Phase (tap to advance +6h), Mission & Live Status Toast
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    onClick = onAdvanceTime,
                    color = ObsidianBg.copy(alpha = 0.76f),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .border(1.dp, Color(hud.district.accentHex).copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                        .testTag("hud_time_cycle_button")
                ) {
                    val hr = hud.timeOfDayHours.toInt().toString().padStart(2, '0')
                    val min = ((hud.timeOfDayHours % 1f) * 60f).toInt().toString().padStart(2, '0')
                    val phase = when {
                        hud.timeOfDayHours in 5.5f..8.5f -> "DAWN"
                        hud.timeOfDayHours in 8.5f..17.0f -> "DAY"
                        hud.timeOfDayHours in 17.0f..20.5f -> "DUSK"
                        else -> "NIGHT"
                    }
                    Text(
                        text = "${hud.district.displayName.uppercase()}  •  $hr:$min $phase ↻",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                hud.activeMission?.let { m ->
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        color = ObsidianSurface.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "OBJ: ${m.title} (${m.targetDistrict.displayName})",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricAmber,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                hud.statusBanner?.let { banner ->
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        color = CrimsonPrimary.copy(alpha = 0.90f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = banner,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Right: Cash, Score, FPS & Quick Menu
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = ObsidianBg.copy(alpha = 0.75f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.border(1.dp, OutlineSubtle, RoundedCornerShape(10.dp))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), horizontalAlignment = Alignment.End) {
                        Text("$${hud.cash}", style = MaterialTheme.typography.labelLarge, color = EmeraldHud)
                        Text("${hud.score} PTS • ${hud.fps} FPS (${quality.name})", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }

                HudCircleIconButton(
                    icon = Icons.Filled.Inventory2,
                    contentDesc = "Inventory & Modular Garage",
                    tint = NeonCyan,
                    tag = "hud_inventory_button",
                    onClick = onOpenInventory
                )
                HudCircleIconButton(
                    icon = Icons.Filled.Pause,
                    contentDesc = "Saves & Optimization Menu",
                    tint = Color.White,
                    tag = "hud_pause_button",
                    onClick = onOpenMenu
                )
            }
        }

        // CONTEXTUAL INTERACT PROMPT (Talk to NPC / Open Garage)
        hud.nearbyInteractPrompt?.let { prompt ->
            Surface(
                onClick = onContextualInteract,
                color = ElectricAmber,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp)
                    .height(48.dp)
                    .testTag("hud_interact_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Icon(
                        if (hud.nearbyGarage) Icons.Filled.Build else Icons.Filled.RecordVoiceOver,
                        contentDescription = prompt,
                        tint = ObsidianBg
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(prompt.uppercase(), style = MaterialTheme.typography.labelLarge, color = ObsidianBg)
                }
            }
        }

        // BOTTOM CONTROLS: Switch cleanly between ON-FOOT and DRIVING ergonomics
        if (hud.controlMode == GameControlMode.ON_FOOT) {
            OnFootControlsLayer(
                hud = hud,
                onMoveAnalog = onMoveAnalog,
                onJump = onJump,
                onFire = onFire,
                onCycleWeapon = onCycleWeapon,
                onToggleVehicle = onToggleVehicle
            )
        } else {
            DrivingControlsLayer(
                hud = hud,
                onDrivingInput = onDrivingInput,
                onToggleVehicle = onToggleVehicle
            )
        }
    }
}

@Composable
private fun TacticalRadarMinimap(hud: HudSnapshot) {
    Surface(
        shape = CircleShape,
        color = ObsidianBg.copy(alpha = 0.80f),
        modifier = Modifier
            .size(92.dp)
            .border(2.dp, NeonCyan.copy(alpha = 0.65f), CircleShape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val radius = size.minDimension * 0.48f
            val rangeMeters = 120f

            // Radar rings
            drawCircle(NeonCyan.copy(alpha = 0.18f), radius * 0.5f, Offset(cx, cy), style = Stroke(1.5f))
            drawLine(NeonCyan.copy(alpha = 0.14f), Offset(cx, 4f), Offset(cx, size.height - 4f), 1f)
            drawLine(NeonCyan.copy(alpha = 0.14f), Offset(4f, cy), Offset(size.width - 4f, cy), 1f)

            // Blips relative to player
            val yawRad = Math.toRadians((-hud.playerYaw).toDouble())
            val cosY = cos(yawRad).toFloat()
            val sinY = sin(yawRad).toFloat()

            for (blip in hud.radarBlips) {
                val dx = blip.x - hud.playerPos.x
                val dz = blip.z - hud.playerPos.z
                // Rotate into player-up radar space
                val rx = (dx * cosY - dz * sinY) / rangeMeters
                val rz = (dx * sinY + dz * cosY) / rangeMeters
                val distNorm = sqrt(rx * rx + rz * rz)
                val clamped = if (distNorm > 0.92f) 0.92f / distNorm else 1f
                val bx = cx + rx * clamped * radius
                val by = cy - rz * clamped * radius

                val color = when (blip.type) {
                    BlipType.VEHICLE -> NeonCyan
                    BlipType.STORY_NPC -> Color.White
                    BlipType.ENEMY -> CrimsonPrimary
                    BlipType.MISSION -> ElectricAmber
                    BlipType.GARAGE -> EmeraldHud
                    else -> Color.Gray
                }
                val blipSize = if (blip.type == BlipType.MISSION) 5.5f else 4f
                drawCircle(color, blipSize, Offset(bx, by))
            }

            // Player center marker
            drawCircle(Color.White, 5f, Offset(cx, cy))
        }
    }
}

@Composable
private fun StatusBarPill(label: String, fraction: Float, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = color, modifier = Modifier.width(22.dp))
        LinearProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            color = color,
            trackColor = ObsidianBg.copy(alpha = 0.7f),
            modifier = Modifier
                .width(96.dp)
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
private fun OnFootControlsLayer(
    hud: HudSnapshot,
    onMoveAnalog: (dx: Float, dy: Float, sprint: Boolean) -> Unit,
    onJump: () -> Unit,
    onFire: () -> Unit,
    onCycleWeapon: () -> Unit,
    onToggleVehicle: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Left Virtual Analog Thumbstick
        VirtualThumbstick(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 10.dp, bottom = 8.dp),
            onVectorChanged = onMoveAnalog
        )

        // Right Action Cluster
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 6.dp, bottom = 6.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Weapon pill
            Surface(
                onClick = onCycleWeapon,
                color = ObsidianBg.copy(alpha = 0.80f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .height(48.dp)
                    .border(1.dp, OutlineSubtle, RoundedCornerShape(10.dp))
                    .testTag("hud_weapon_cycle_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Icon(Icons.Filled.SwapHoriz, contentDescription = "Switch Weapon", tint = ElectricAmber, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(hud.equippedWeapon.displayName.uppercase(), style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (hud.nearbyEnterVehiclePrompt) {
                    ActionRoundButton(
                        icon = Icons.Filled.DirectionsCar,
                        label = "DRIVE",
                        color = NeonCyan,
                        sizeDp = 56,
                        tag = "hud_enter_car_button",
                        onClick = onToggleVehicle
                    )
                }
                ActionRoundButton(
                    icon = Icons.Filled.VerticalAlignTop,
                    label = "JUMP",
                    color = Color.White,
                    sizeDp = 56,
                    tag = "hud_jump_button",
                    onClick = onJump
                )
                ActionRoundButton(
                    icon = Icons.Filled.GpsFixed,
                    label = "FIRE",
                    color = CrimsonPrimary,
                    sizeDp = 72,
                    tag = "hud_fire_button",
                    onClick = onFire
                )
            }
        }
    }
}

@Composable
private fun DrivingControlsLayer(
    hud: HudSnapshot,
    onDrivingInput: (throttle: Float?, brake: Float?, steer: Float?, handbrake: Boolean?, nitro: Boolean?) -> Unit,
    onToggleVehicle: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Left: Ergonomic Steering Left / Right Touch Pads
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HoldablePadButton(
                label = "LEFT",
                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                color = NeonCyan,
                widthDp = 78,
                heightDp = 68,
                tag = "drive_steer_left"
            ) { pressed ->
                onDrivingInput(null, null, if (pressed) -1f else 0f, null, null)
            }
            HoldablePadButton(
                label = "RIGHT",
                icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                color = NeonCyan,
                widthDp = 78,
                heightDp = 68,
                tag = "drive_steer_right"
            ) { pressed ->
                onDrivingInput(null, null, if (pressed) 1f else 0f, null, null)
            }
        }

        // Bottom Center-Right: Speedometer + Nitro + Exit Car
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = ObsidianBg.copy(alpha = 0.82f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.border(1.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${hud.speedKmh} KM/H", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    LinearProgressIndicator(
                        progress = { hud.nitroNormalized },
                        color = ElectricAmber,
                        trackColor = ObsidianSurface,
                        modifier = Modifier
                            .width(88.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                    val tagText = when {
                        hud.isAirborne -> "AIRBORNE"
                        hud.isDrifting -> "DRIFTING"
                        else -> "NITRO"
                    }
                    Text(tagText, style = MaterialTheme.typography.labelSmall, color = ElectricAmber)
                }
            }

            ActionRoundButton(
                icon = Icons.Filled.ExitToApp,
                label = "EXIT",
                color = Color.White,
                sizeDp = 52,
                tag = "hud_exit_car_button",
                onClick = onToggleVehicle
            )
        }

        // Right: Nitro + Drift + Brake/Rev + Gas Pedals
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 6.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HoldablePadButton(
                    label = "NITRO",
                    icon = Icons.Filled.Bolt,
                    color = ElectricAmber,
                    widthDp = 64,
                    heightDp = 52,
                    tag = "drive_nitro"
                ) { pressed ->
                    onDrivingInput(null, null, null, null, pressed)
                }
                HoldablePadButton(
                    label = "DRIFT",
                    icon = null,
                    color = NeonCyan,
                    widthDp = 64,
                    heightDp = 52,
                    tag = "drive_handbrake"
                ) { pressed ->
                    onDrivingInput(null, null, null, pressed, null)
                }
            }

            HoldablePadButton(
                label = "BRAKE",
                icon = null,
                color = CrimsonPrimary,
                widthDp = 68,
                heightDp = 76,
                tag = "drive_brake"
            ) { pressed ->
                onDrivingInput(null, if (pressed) 1f else 0f, null, null, null)
            }

            HoldablePadButton(
                label = "GAS",
                icon = null,
                color = EmeraldHud,
                widthDp = 74,
                heightDp = 104,
                tag = "drive_gas"
            ) { pressed ->
                onDrivingInput(if (pressed) 1f else 0f, null, null, null, null)
            }
        }
    }
}

@Composable
private fun VirtualThumbstick(
    modifier: Modifier = Modifier,
    onVectorChanged: (dx: Float, dy: Float, sprint: Boolean) -> Unit
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val maxRadiusPx = 92f

    Box(
        modifier = modifier
            .size(134.dp)
            .clip(CircleShape)
            .background(ObsidianBg.copy(alpha = 0.45f))
            .border(2.dp, Color.White.copy(alpha = 0.28f), CircleShape)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onVectorChanged(0f, 0f, false)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onVectorChanged(0f, 0f, false)
                    }
                ) { change, dragAmount ->
                    change.consume()
                    val next = knobOffset + dragAmount
                    val len = sqrt(next.x * next.x + next.y * next.y)
                    knobOffset = if (len > maxRadiusPx) {
                        Offset(next.x / len * maxRadiusPx, next.y / len * maxRadiusPx)
                    } else {
                        next
                    }
                    val nx = (knobOffset.x / maxRadiusPx).coerceIn(-1f, 1f)
                    val ny = (knobOffset.y / maxRadiusPx).coerceIn(-1f, 1f)
                    val sprint = (len / maxRadiusPx) > 0.78f
                    onVectorChanged(nx, ny, sprint)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            drawCircle(
                color = NeonCyan.copy(alpha = 0.78f),
                radius = 24.dp.toPx(),
                center = center + knobOffset
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.9f),
                radius = 24.dp.toPx(),
                center = center + knobOffset,
                style = Stroke(2.dp.toPx())
            )
        }
    }
}

@Composable
private fun HoldablePadButton(
    label: String,
    icon: ImageVector?,
    color: Color,
    widthDp: Int,
    heightDp: Int,
    tag: String,
    onPressedChanged: (Boolean) -> Unit
) {
    var isDown by remember { mutableStateOf(false) }
    Surface(
        color = if (isDown) color.copy(alpha = 0.55f) else ObsidianBg.copy(alpha = 0.72f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .width(widthDp.dp)
            .height(heightDp.dp)
            .border(1.5.dp, color.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
            .testTag(tag)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val anyPressed = event.changes.any { it.pressed }
                        if (anyPressed != isDown) {
                            isDown = anyPressed
                            onPressedChanged(anyPressed)
                        }
                        if (event.type == PointerEventType.Release || !anyPressed) {
                            if (isDown) {
                                isDown = false
                                onPressedChanged(false)
                            }
                        }
                    }
                }
            }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(26.dp))
            }
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
        }
    }
}

@Composable
private fun ActionRoundButton(
    icon: ImageVector,
    label: String,
    color: Color,
    sizeDp: Int,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = ObsidianBg.copy(alpha = 0.78f),
        modifier = Modifier
            .size(sizeDp.dp)
            .border(2.dp, color, CircleShape)
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size((sizeDp * 0.4f).dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
        }
    }
}

@Composable
private fun HudCircleIconButton(
    icon: ImageVector,
    contentDesc: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = ObsidianBg.copy(alpha = 0.78f),
        modifier = Modifier
            .size(48.dp)
            .border(1.dp, OutlineSubtle, CircleShape)
            .testTag(tag)
    ) {
        IconButton(onClick = onClick, modifier = Modifier.fillMaxSize()) {
            Icon(icon, contentDescription = contentDesc, tint = tint)
        }
    }
}
