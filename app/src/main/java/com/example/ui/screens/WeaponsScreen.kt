package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PlayerProgress
import com.example.data.WeaponType
import com.example.ui.theme.ChakraPetchFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RajdhaniFamily
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalGold
import com.example.ui.theme.TacticalObsidian
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalTextMuted
import com.example.ui.theme.TacticalTextPrimary

@Composable
fun WeaponsScreen(
    progress: PlayerProgress,
    onEquipWeapon: (Int, WeaponType) -> Unit,
    onUnlockWeapon: (WeaponType) -> Unit,
    onBack: () -> Unit
) {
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
                    modifier = Modifier.size(48.dp).testTag("weapons_back_button")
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
                        text = "TACTICAL ARMORY (2-SLOT LOADOUT)",
                        fontFamily = ChakraPetchFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = TacticalTextPrimary
                    )
                    Text(
                        text = "SLOT 1: ${progress.slot1Weapon.displayName}   •   SLOT 2: ${progress.slot2Weapon.displayName}",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                        color = TacticalCyan
                    )
                }
            }

            Text(
                text = "CREDITS: ${progress.credits} CR",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = TacticalGold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyRow(
            contentPadding = PaddingValues(end = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(WeaponType.entries) { weapon ->
                val unlocked = weapon.id in progress.unlockedWeaponIds
                val inSlot1 = progress.slot1WeaponId == weapon.id
                val inSlot2 = progress.slot2WeaponId == weapon.id

                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .width(275.dp)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(TacticalSlate)
                        .border(
                            width = if (inSlot1 || inSlot2) 2.dp else 1.dp,
                            color = when {
                                inSlot1 -> TacticalAmber
                                inSlot2 -> TacticalCyan
                                else -> TacticalBorder
                            },
                            shape = RoundedCornerShape(14.dp)
                        )
                        .padding(14.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = weapon.category,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = TacticalAmber
                            )
                            if (inSlot1) {
                                Text("SLOT 1", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = TacticalAmber)
                            } else if (inSlot2) {
                                Text("SLOT 2", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = TacticalCyan)
                            }
                        }

                        Text(
                            text = weapon.displayName,
                            fontFamily = ChakraPetchFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = TacticalTextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = weapon.description,
                            fontFamily = RajdhaniFamily,
                            fontSize = 12.sp,
                            color = TacticalTextMuted,
                            maxLines = 2
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        WeaponStatBar("BOSS HS DMG", weapon.bossHeadshotDamage / 360f, "${weapon.bossHeadshotDamage}")
                        WeaponStatBar("FIRE RATE", (1200f / weapon.fireIntervalMs) / 15f, "${weapon.fireIntervalMs}ms")
                        WeaponStatBar("MAGAZINE", weapon.magSize / 40f, "${weapon.magSize}/${weapon.reserveMax}")
                        WeaponStatBar("RANGE", weapon.rangeMeters / 420f, "${weapon.rangeMeters.toInt()}m")
                    }

                    if (unlocked) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onEquipWeapon(1, weapon) },
                                enabled = !inSlot1,
                                colors = ButtonDefaults.buttonColors(containerColor = TacticalAmber, contentColor = TacticalObsidian),
                                modifier = Modifier.weight(1f).height(44.dp).testTag("equip_s1_${weapon.id}")
                            ) {
                                Text(if (inSlot1) "ACTIVE S1" else "SLOT 1", fontFamily = ChakraPetchFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { onEquipWeapon(2, weapon) },
                                enabled = !inSlot2,
                                modifier = Modifier.weight(1f).height(44.dp).testTag("equip_s2_${weapon.id}")
                            ) {
                                Text(if (inSlot2) "ACTIVE S2" else "SLOT 2", fontFamily = ChakraPetchFamily, fontSize = 12.sp, color = TacticalCyan)
                            }
                        }
                    } else {
                        val canAfford = progress.credits >= weapon.creditUnlockCost
                        Button(
                            onClick = { onUnlockWeapon(weapon) },
                            enabled = canAfford,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TacticalEmerald,
                                contentColor = TacticalObsidian
                            ),
                            modifier = Modifier.fillMaxWidth().height(44.dp).testTag("unlock_${weapon.id}")
                        ) {
                            Text(
                                text = "UNLOCK ${weapon.creditUnlockCost} CR (OR LVL ${weapon.unlockLevel})",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeaponStatBar(label: String, fraction: Float, valueText: String) {
    Column(modifier = Modifier.padding(vertical = 3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = TacticalTextMuted)
            Text(valueText, fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = TacticalTextPrimary)
        }
        Spacer(modifier = Modifier.height(2.dp))
        LinearProgressIndicator(
            progress = { fraction.coerceIn(0.08f, 1f) },
            color = TacticalCyan,
            trackColor = TacticalSurface,
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
        )
    }
}
