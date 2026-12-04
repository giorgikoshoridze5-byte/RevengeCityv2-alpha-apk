package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

private data class LoadingSlide(
    val drawableRes: Int,
    val title: String,
    val tipHeadline: String,
    val tipBody: String
)

private val loadingSlides = listOf(
    LoadingSlide(
        drawableRes = R.drawable.img_loading_vex_1796412985519,
        title = "VEX • DOWNTOWN SECTOR",
        tipHeadline = "PROTAGONIST INTEL",
        tipBody = "Use the right-side camera touch zone to scan boulevards, talk with story brokers, or hijack nearby traffic."
    ),
    LoadingSlide(
        drawableRes = R.drawable.img_loading_docks_1796412985276,
        title = "HARBOR DOCKS • TUNER CORRIDOR",
        tipHeadline = "MODULAR VEHICLE PHYSICS",
        tipBody = "Swap chassis, twin-turbo engines, drift tires, and live suspension tuning anytime at Viper's Dockside Tuners."
    ),
    LoadingSlide(
        drawableRes = R.drawable.img_revenge_city_hero_1796411438348,
        title = "LIVING OPEN WORLD • 24H CYCLE",
        tipHeadline = "DYNAMIC AI & DAY-NIGHT SKY",
        tipBody = "Citizens follow daily street schedules while sunrise, golden hour, and neon nights transform every district. Tap the HUD clock to advance time."
    )
)

@Composable
fun LoadingScreen(
    destinationLabel: String,
    onLoadingComplete: () -> Unit,
    onCancelToTitle: () -> Unit
) {
    BackHandler { onCancelToTitle() }

    var progress by remember { mutableFloatStateOf(0f) }
    var slideIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        val totalMs = 3400L
        val stepMs = 40L
        val steps = (totalMs / stepMs).toInt()
        for (i in 1..steps) {
            delay(stepMs)
            val p = i.toFloat() / steps.toFloat()
            progress = p
            slideIndex = ((p * loadingSlides.size).toInt()).coerceIn(0, loadingSlides.lastIndex)
        }
        delay(180L)
        onLoadingComplete()
    }

    val slide = loadingSlides[slideIndex]
    val infinite = rememberInfiniteTransition(label = "kenBurns")
    val zoom by infinite.animateFloat(
        initialValue = 1.03f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(6500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "zoom"
    )
    val panX by infinite.animateFloat(
        initialValue = -18f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(
            animation = tween(7200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "panX"
    )

    val pct = (progress * 100f).toInt().coerceIn(0, 100)
    val statusLine = when {
        pct < 28 -> "Streaming Downtown Palm Boulevards..."
        pct < 56 -> "Deploying District Citizens & AI Schedules..."
        pct < 84 -> "Calibrating Modular Vehicle Physics..."
        else -> "Syncing Sun & Night Atmosphere..."
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        // Ken Burns Crossfading GTA-Style Artwork
        Crossfade(
            targetState = slide,
            animationSpec = tween(durationMillis = 650),
            label = "slideCrossfade"
        ) { current ->
            Image(
                painter = painterResource(id = current.drawableRes),
                contentDescription = current.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = zoom
                        scaleY = zoom
                        translationX = panX
                    }
            )
        }

        // Cinematic Vignette + Gradient Overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to ObsidianBg.copy(alpha = 0.62f),
                        0.45f to Color.Transparent,
                        1.0f to ObsidianBg.copy(alpha = 0.94f)
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 18.dp)
        ) {
            // Top-Left GTA V Story Mode Header Badge
            Column(modifier = Modifier.align(Alignment.TopStart)) {
                Surface(
                    color = CrimsonPrimary,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = "REVENGE CITY  •  STORY MODE",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = slide.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = ElectricAmber
                )
            }

            // Top-Right Skip / Enter early button once core state is ready
            if (pct >= 25) {
                OutlinedButton(
                    onClick = onLoadingComplete,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ObsidianBg.copy(alpha = 0.72f),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .height(48.dp)
                        .testTag("loading_enter_button")
                ) {
                    Text("ENTER CITY", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Enter City", tint = ElectricAmber)
                }
            }

            // Bottom Row: Tactical Tip (Left) + GTA-Style Spinner & Progress (Right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Surface(
                    color = ObsidianSurface.copy(alpha = 0.84f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .widthIn(max = 430.dp)
                        .border(1.dp, ElectricAmber.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text(
                            text = slide.tipHeadline,
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricAmber
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = slide.tipBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White
                        )
                    }
                }

                Spacer(Modifier.width(18.dp))

                // Bottom-Right GTA Loading Spinner & Bar
                Surface(
                    color = ObsidianBg.copy(alpha = 0.86f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .width(300.dp)
                        .border(1.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                progress = { progress },
                                color = ElectricAmber,
                                trackColor = Color.White.copy(alpha = 0.16f),
                                strokeWidth = 3.5.dp,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "LOADING ${destinationLabel.uppercase()}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                                Text(
                                    text = statusLine,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.titleMedium,
                                color = ElectricAmber,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            color = CrimsonPrimary,
                            trackColor = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                }
            }
        }
    }
}
