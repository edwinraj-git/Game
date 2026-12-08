package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameSettings
import com.example.data.PlayerProgress
import com.example.data.isBossLevel
import com.example.ui.theme.ChakraPetchFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RajdhaniFamily
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalCrimson
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TacticalGold
import com.example.ui.theme.TacticalObsidian
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.TacticalTextMuted
import com.example.ui.theme.TacticalTextPrimary

@Composable
fun MainMenuScreen(
    progress: PlayerProgress,
    settings: GameSettings,
    onPlay: (Int) -> Unit,
    onOpenLevels: () -> Unit,
    onOpenWeapons: () -> Unit,
    onOpenSettings: () -> Unit,
    onExit: () -> Unit
) {
    val launchLevel = progress.selectedLevel.coerceAtMost(progress.highestUnlockedLevel)

    Box(modifier = Modifier.fillMaxSize().background(TacticalObsidian)) {
        Image(
            painter = painterResource(id = R.drawable.img_menu_backdrop),
            contentDescription = "Urban Strike tactical combat backdrop",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Asymmetric dark gradient overlay so left menu rail pops sharply
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to TacticalObsidian.copy(alpha = 0.94f),
                        0.48f to TacticalObsidian.copy(alpha = 0.78f),
                        1.0f to TacticalObsidian.copy(alpha = 0.42f)
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Column: Game Title + Primary 5-Button Navigation Rail
            Column(
                modifier = Modifier
                    .width(300.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "OFFLINE TACTICAL FPS • 500M SECTOR",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        color = TacticalCyan,
                        letterSpacing = 1.4.sp
                    )
                    Text(
                        text = "URBAN STRIKE",
                        fontFamily = ChakraPetchFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 36.sp,
                        color = TacticalTextPrimary,
                        letterSpacing = 2.sp
                    )
                    Box(
                        modifier = Modifier
                            .width(96.dp)
                            .height(3.dp)
                            .background(TacticalAmber)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MenuActionButton(
                        label = "PLAY • LEVEL $launchLevel",
                        subLabel = if (isBossLevel(launchLevel)) "BOSS OPERATION" else "DEPLOY NOW",
                        icon = Icons.Default.PlayArrow,
                        isPrimary = true,
                        accent = TacticalAmber,
                        testTag = "menu_play_button",
                        onClick = { onPlay(launchLevel) }
                    )
                    MenuActionButton(
                        label = "LEVELS",
                        subLabel = "UNLOCKED: ${progress.highestUnlockedLevel} (UNLIMITED)",
                        icon = Icons.Default.GridView,
                        isPrimary = false,
                        accent = TacticalCyan,
                        testTag = "menu_levels_button",
                        onClick = onOpenLevels
                    )
                    MenuActionButton(
                        label = "WEAPONS",
                        subLabel = "${progress.slot1Weapon.displayName} / ${progress.slot2Weapon.displayName}",
                        icon = Icons.Default.Security,
                        isPrimary = false,
                        accent = TacticalGold,
                        testTag = "menu_weapons_button",
                        onClick = onOpenWeapons
                    )
                    MenuActionButton(
                        label = "SETTINGS",
                        subLabel = "${settings.graphicsQuality.label} • ${settings.environmentTime.label}",
                        icon = Icons.Default.Settings,
                        isPrimary = false,
                        accent = TacticalTextPrimary,
                        testTag = "menu_settings_button",
                        onClick = onOpenSettings
                    )
                    MenuActionButton(
                        label = "EXIT",
                        subLabel = "CLOSE APPLICATION",
                        icon = Icons.AutoMirrored.Filled.ExitToApp,
                        isPrimary = false,
                        accent = TacticalCrimson,
                        testTag = "menu_exit_button",
                        onClick = onExit
                    )
                }
            }

            // Right Column: Operator Telemetry & Headshot Intel Card
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Bottom,
                modifier = Modifier.fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .width(290.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(TacticalSlate.copy(alpha = 0.84f))
                        .border(1.5.dp, TacticalBorder, RoundedCornerShape(14.dp))
                        .padding(16.dp)
                ) {
                    Text(
                        text = "COMBAT DOSSIER",
                        fontFamily = ChakraPetchFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = TacticalAmber
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    DossierRow("HIGHEST SECTOR", "LEVEL ${progress.highestUnlockedLevel}", TacticalCyan)
                    DossierRow("CREDITS", "${progress.credits} CR", TacticalGold)
                    DossierRow("TOTAL HEADSHOTS", "${progress.totalHeadshots}", TacticalAmber)
                    DossierRow("HOSTILES ELIMINATED", "${progress.totalKills}", TacticalTextPrimary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(TacticalCrimson.copy(alpha = 0.16f))
                            .border(1.dp, TacticalCrimson.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "RULE OF ENGAGEMENT: HEADSHOTS ONLY. Body armor deflects standard rounds.",
                            fontFamily = RajdhaniFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = TacticalTextPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuActionButton(
    label: String,
    subLabel: String,
    icon: ImageVector,
    isPrimary: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (isPrimary) accent else TacticalSlate.copy(alpha = 0.84f)
            )
            .border(
                width = if (isPrimary) 0.dp else 1.dp,
                color = if (isPrimary) Color.Transparent else TacticalBorder,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isPrimary) TacticalObsidian else accent,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = label,
                fontFamily = ChakraPetchFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = if (isPrimary) TacticalObsidian else TacticalTextPrimary
            )
            Text(
                text = subLabel,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                color = if (isPrimary) TacticalObsidian.copy(alpha = 0.78f) else TacticalTextMuted
            )
        }
    }
}

@Composable
private fun DossierRow(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = RajdhaniFamily,
            fontSize = 13.sp,
            color = TacticalTextMuted
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = color
        )
    }
}
