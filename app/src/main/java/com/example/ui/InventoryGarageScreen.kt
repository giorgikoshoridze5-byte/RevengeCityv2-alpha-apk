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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.InventoryItem
import com.example.model.ItemCategory
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.EmeraldHud
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.TextSecondary
import com.example.vehicle.VehicleBuild
import com.example.vehicle.VehicleTuning

@Composable
fun InventoryGarageScreen(
    items: List<InventoryItem>,
    cash: Int,
    vehicleBuild: VehicleBuild,
    onEquipOrBuy: (InventoryItem) -> Unit,
    onUpdateTuning: (VehicleTuning) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var selectedTab by remember { mutableStateOf(ItemCategory.VEHICLE_PART) }
    val filteredItems = remember(items, selectedTab) {
        items.filter { it.category == selectedTab }
    }
    val specs = vehicleBuild.computeSpecs()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("garage_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Spacer(Modifier.width(8.dp))
                Text("ARSENAL & MODULAR GARAGE", style = MaterialTheme.typography.headlineMedium, color = Color.White)
            }

            Surface(
                color = ObsidianSurface,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.border(1.dp, EmeraldHud.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            ) {
                Text(
                    text = "CREDITS: $$cash",
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldHud,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Split-Pane Landscape Layout
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // LEFT PANE: Category Tabs + Item Grid/List
            Column(
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight()
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CategoryTab("CAR PARTS", ItemCategory.VEHICLE_PART, selectedTab) { selectedTab = it }
                    CategoryTab("WEAPONS", ItemCategory.WEAPON, selectedTab) { selectedTab = it }
                    CategoryTab("OUTFITS", ItemCategory.OUTFIT, selectedTab) { selectedTab = it }
                    CategoryTab("GEAR", ItemCategory.CONSUMABLE, selectedTab) { selectedTab = it }
                }

                Spacer(Modifier.height(10.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredItems, key = { it.id }) { item ->
                        InventoryItemCard(
                            item = item,
                            canAfford = cash >= item.valueCredits,
                            onAction = { onEquipOrBuy(item) }
                        )
                    }
                }
            }

            // RIGHT PANE: Modular Vehicle Telemetry & Live Handling Tuning
            Surface(
                color = ObsidianSurface,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight()
                    .border(1.dp, OutlineSubtle, RoundedCornerShape(14.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.DirectionsCar, contentDescription = "Active Rig", tint = NeonCyan)
                        Spacer(Modifier.width(8.dp))
                        Text(vehicleBuild.chassis.displayName, style = MaterialTheme.typography.titleLarge, color = Color.White)
                    }
                    Text(
                        text = "${vehicleBuild.engine.displayName} • ${vehicleBuild.tires.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan
                    )

                    Spacer(Modifier.height(10.dp))

                    TelemetryBar("TOP SPEED (${specs.topSpeedKmh.toInt()} KM/H)", (specs.topSpeedKmh / 260f).coerceIn(0.1f, 1f), CrimsonPrimary)
                    TelemetryBar("ACCELERATION", specs.accelerationRating, ElectricAmber)
                    TelemetryBar("HANDLING & GRIP", specs.handlingRating, NeonCyan)
                    TelemetryBar("DRIFT ANGLE", specs.driftRating, EmeraldHud)

                    Spacer(Modifier.height(12.dp))
                    Text("LIVE HANDLING TUNING", style = MaterialTheme.typography.labelLarge, color = ElectricAmber)
                    Spacer(Modifier.height(6.dp))

                    TuningSlider(
                        label = "Steering Sensitivity (${String.format("%.2f", vehicleBuild.tuning.steeringSensitivity)}x)",
                        value = vehicleBuild.tuning.steeringSensitivity,
                        range = 0.6f..1.5f
                    ) { onUpdateTuning(vehicleBuild.tuning.copy(steeringSensitivity = it)) }

                    TuningSlider(
                        label = "Brake Bias Front (${(vehicleBuild.tuning.brakeBiasFront * 100).toInt()}%)",
                        value = vehicleBuild.tuning.brakeBiasFront,
                        range = 0.3f..0.85f
                    ) { onUpdateTuning(vehicleBuild.tuning.copy(brakeBiasFront = it)) }

                    TuningSlider(
                        label = "Drift Assist (${(vehicleBuild.tuning.driftAssist * 100).toInt()}%)",
                        value = vehicleBuild.tuning.driftAssist,
                        range = 0f..1f
                    ) { onUpdateTuning(vehicleBuild.tuning.copy(driftAssist = it)) }

                    TuningSlider(
                        label = "Suspension Stiffness (${String.format("%.2f", vehicleBuild.tuning.suspensionStiffness)}x)",
                        value = vehicleBuild.tuning.suspensionStiffness,
                        range = 0.7f..1.4f
                    ) { onUpdateTuning(vehicleBuild.tuning.copy(suspensionStiffness = it)) }
                }
            }
        }
    }
}

@Composable
private fun CategoryTab(
    label: String,
    category: ItemCategory,
    selected: ItemCategory,
    onSelect: (ItemCategory) -> Unit
) {
    FilterChip(
        selected = selected == category,
        onClick = { onSelect(category) },
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = CrimsonPrimary,
            selectedLabelColor = Color.White,
            containerColor = ObsidianSurface,
            labelColor = TextSecondary
        ),
        modifier = Modifier
            .height(48.dp)
            .testTag("tab_${category.name.lowercase()}")
    )
}

@Composable
private fun InventoryItemCard(
    item: InventoryItem,
    canAfford: Boolean,
    onAction: () -> Unit
) {
    val owned = item.quantity > 0
    Surface(
        color = if (item.isEquipped) ObsidianSurfaceElevated else ObsidianSurface,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (item.isEquipped) NeonCyan else OutlineSubtle,
                RoundedCornerShape(10.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(item.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    if (item.statSummary.isNotBlank()) {
                        Text(item.statSummary, style = MaterialTheme.typography.labelSmall, color = ElectricAmber)
                    }
                }
                Text(item.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }

            Spacer(Modifier.width(10.dp))

            val btnLabel = when {
                item.isEquipped -> "EQUIPPED"
                item.category == ItemCategory.CONSUMABLE && owned -> "USE (${item.quantity})"
                owned -> "EQUIP"
                else -> "BUY $${item.valueCredits}"
            }

            Button(
                onClick = onAction,
                enabled = !item.isEquipped && (owned || canAfford),
                colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                        item.isEquipped -> EmeraldHud.copy(alpha = 0.25f)
                        owned -> NeonCyan
                        else -> CrimsonPrimary
                    },
                    contentColor = if (owned && !item.isEquipped) ObsidianBg else Color.White
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("item_action_${item.id}")
            ) {
                if (item.isEquipped) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = "Equipped", tint = EmeraldHud)
                    Spacer(Modifier.width(4.dp))
                } else if (!owned) {
                    Icon(Icons.Filled.ShoppingCart, contentDescription = "Buy")
                    Spacer(Modifier.width(4.dp))
                }
                Text(btnLabel, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun TelemetryBar(label: String, value: Float, color: Color) {
    Column(modifier = Modifier.padding(vertical = 3.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Spacer(Modifier.height(2.dp))
        LinearProgressIndicator(
            progress = { value.coerceIn(0f, 1f) },
            color = color,
            trackColor = ObsidianBg,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        )
    }
}

@Composable
private fun TuningSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = NeonCyan,
                activeTrackColor = NeonCyan,
                inactiveTrackColor = ObsidianBg
            )
        )
    }
}
