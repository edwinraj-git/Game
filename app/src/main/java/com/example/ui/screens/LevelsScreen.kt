package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PlayerProgress
import com.example.data.enemyCountForLevel
import com.example.data.isBossLevel
import com.example.ui.theme.ChakraPetchFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RajdhaniFamily
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalCrimson
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalObsidian
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalTextMuted
import com.example.ui.theme.TacticalTextPrimary

@Composable
fun LevelsScreen(
    progress: PlayerProgress,
    onSelectAndPlay: (Int) -> Unit,
    onBack: () -> Unit
) {
    var visibleLevels by remember(progress.highestUnlockedLevel) {
        mutableIntStateOf((progress.highestUnlockedLevel + 11).coerceAtLeast(18))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TacticalObsidian)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp).testTag("levels_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TacticalTextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "SECTOR DEPLOYMENT (UNLIMITED)",
                        fontFamily = ChakraPetchFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = TacticalTextPrimary
                    )
                    Text(
                        text = "Every 3rd Sector features a Warden Juggernaut Boss Operation",
                        fontFamily = RajdhaniFamily,
                        fontSize = 13.sp,
                        color = TacticalTextMuted
                    )
                }
            }

            OutlinedButton(onClick = { visibleLevels += 18 }) {
                Text("PREVIEW +18 SECTORS", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 155.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(visibleLevels) { idx ->
                val level = idx + 1
                val unlocked = level <= progress.highestUnlockedLevel
                val cleared = level < progress.highestUnlockedLevel
                val boss = isBossLevel(level)
                val enemies = enemyCountForLevel(level)

                val borderColor = when {
                    !unlocked -> TacticalBorder.copy(alpha = 0.5f)
                    boss -> TacticalCrimson
                    cleared -> TacticalEmerald
                    else -> TacticalAmber
                }

                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .height(104.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (unlocked) TacticalSlate else TacticalSurface.copy(alpha = 0.55f))
                        .border(1.5.dp, borderColor, RoundedCornerShape(12.dp))
                        .clickable(enabled = unlocked) { onSelectAndPlay(level) }
                        .padding(12.dp)
                        .testTag("level_card_$level")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "LEVEL $level",
                            fontFamily = ChakraPetchFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = if (unlocked) TacticalTextPrimary else TacticalTextMuted
                        )
                        if (!unlocked) {
                            Icon(Icons.Default.Lock, contentDescription = "Locked", tint = TacticalTextMuted, modifier = Modifier.size(16.dp))
                        } else if (boss) {
                            Icon(Icons.Default.Warning, contentDescription = "Boss level", tint = TacticalCrimson, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Play level", tint = TacticalAmber, modifier = Modifier.size(18.dp))
                        }
                    }

                    Text(
                        text = if (boss) "BOSS + ${enemies - 1} GUARD(S)" else "$enemies HOSTILES",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        color = if (boss) TacticalCrimson else TacticalCyan
                    )

                    Text(
                        text = when {
                            !unlocked -> "LOCKED"
                            cleared -> "CLEARED • REPLAY"
                            else -> "ACTIVE DEPLOY"
                        },
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = when {
                            !unlocked -> TacticalTextMuted
                            cleared -> TacticalEmerald
                            else -> TacticalAmber
                        }
                    )
                }
            }
        }
    }
}
