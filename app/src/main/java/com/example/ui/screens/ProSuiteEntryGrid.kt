package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsMartialArts
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdvancedDojoStats
import com.example.data.KoreanTermCatalog
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.DojoEmerald
import com.example.ui.theme.DojoNavy
import com.example.ui.theme.KineticCobalt
import com.example.ui.theme.MonoFontFamily

@Composable
fun ProSuiteEntryGrid(
    advancedStats: AdvancedDojoStats,
    unlockedBadgesCount: Int,
    onOpenSparring: () -> Unit,
    onOpenReflex: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenTerminology: () -> Unit,
    onOpenAiTactics: () -> Unit = {},
    onOpenTargetMap: () -> Unit = {},
    onOpenStrikeMeter: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Pro Dojang Suite",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = ChampionshipGold.copy(alpha = 0.16f),
            ) {
                Text(
                    text = "7 PRO TOOLS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp,
                    ),
                    color = ChampionshipGold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ProToolCard(
                title = "Sparring Timer",
                subtitle = "WT 3-rd scoreboard",
                badgeText = "LIVE",
                icon = Icons.Rounded.SportsMartialArts,
                gradient = listOf(Color(0xFF0C4A6E), Color(0xFF1E3A8A)),
                accent = KineticCobalt,
                onClick = onOpenSparring,
                tag = "pro_sparring_card",
                modifier = Modifier.weight(1f),
            )
            ProToolCard(
                title = "Reflex Coach",
                subtitle = if (advancedStats.bestReactionMs > 0) "PR ${advancedStats.bestReactionMs}ms" else "Reaction speed ms",
                badgeText = "DRILL",
                icon = Icons.Rounded.Speed,
                gradient = listOf(Color(0xFF5A1025), Color(0xFF881337)),
                accent = Color(0xFFFDA4AF),
                onClick = onOpenReflex,
                tag = "pro_reflex_card",
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ProToolCard(
                title = "Analytics Studio",
                subtitle = "Heatmap · Radar",
                badgeText = "$unlockedBadgesCount/8",
                icon = Icons.Rounded.AutoGraph,
                gradient = listOf(Color(0xFF064E3B), Color(0xFF0F766E)),
                accent = DojoEmerald,
                onClick = onOpenAnalytics,
                tag = "pro_analytics_card",
                modifier = Modifier.weight(1f),
            )
            ProToolCard(
                title = "Korean Studio",
                subtitle = "${advancedStats.masteredTermIds.size}/${KoreanTermCatalog.terms.size} mastered",
                badgeText = "AUDIO",
                icon = Icons.Rounded.Translate,
                gradient = listOf(Color(0xFF3B0764), Color(0xFF581C87)),
                accent = ChampionshipGold,
                onClick = onOpenTerminology,
                tag = "pro_korean_card",
                modifier = Modifier.weight(1f),
            )
        }

        // Featured Gemini AI Sparring Corner Coach Entry Banner
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = DojoNavy,
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(listOf(KineticCobalt, ChampionshipGold)),
                    shape = RoundedCornerShape(20.dp),
                )
                .clickable(onClick = onOpenAiTactics)
                .testTag("pro_ai_tactics_card"),
        ) {
            Row(
                modifier = Modifier
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF0B1528), Color(0xFF1E1B4B), Color(0xFF4C1D95))
                        )
                    )
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = KineticCobalt.copy(alpha = 0.24f),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(22.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "AI Corner Tactics",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = KineticCobalt.copy(alpha = 0.28f),
                            ) {
                                Text(
                                    text = "GEMINI",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp,
                                    ),
                                    color = Color(0xFFBAE6FD),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = "Custom counter-attacks by opponent stance & style",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1),
                            maxLines = 1,
                        )
                    }
                }
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Open AI tactics", tint = Color.White)
            }
        }

        // Interactive 3D Human Body Target Map Entry Banner
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = DojoNavy,
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(listOf(DojoEmerald, KineticCobalt)),
                    shape = RoundedCornerShape(20.dp),
                )
                .clickable(onClick = onOpenTargetMap)
                .testTag("pro_target_map_card"),
        ) {
            Row(
                modifier = Modifier
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF071A2F), Color(0xFF0B2E46), Color(0xFF064E3B))
                        )
                    )
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = DojoEmerald.copy(alpha = 0.22f),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.GpsFixed, contentDescription = null, tint = DojoEmerald, modifier = Modifier.size(22.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "3D Target Map",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = DojoEmerald.copy(alpha = 0.25f),
                            ) {
                                Text(
                                    text = "360° 3D",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp,
                                    ),
                                    color = Color(0xFFA7F3D0),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = "Optimal WT scoring zones & vulnerability points",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1),
                            maxLines = 1,
                        )
                    }
                }
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Open 3D target map", tint = Color.White)
            }
        }

        // Real-Time Accelerometer Strike Power & Speed Meter Banner
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = DojoNavy,
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(listOf(CrimsonStrike, ChampionshipGold)),
                    shape = RoundedCornerShape(20.dp),
                )
                .clickable(onClick = onOpenStrikeMeter)
                .testTag("pro_strike_meter_card"),
        ) {
            Row(
                modifier = Modifier
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF1F0A14), Color(0xFF450A1E), Color(0xFF78350F))
                        )
                    )
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = CrimsonStrike.copy(alpha = 0.25f),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Sensors, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(22.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "Strike Power Meter",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = CrimsonStrike.copy(alpha = 0.30f),
                            ) {
                                Text(
                                    text = "SENSORS",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp,
                                    ),
                                    color = Color(0xFFFECDD3),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = if (advancedStats.bestPeakG > 0f) {
                                "PR ${"%.1f".format(advancedStats.bestPeakG)}G · ${"%.0f".format(advancedStats.bestStrikeSpeedKmh)} km/h · Heavy bag impact"
                            } else {
                                "Measure kick speed & G-force power on heavy bag"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1),
                            maxLines = 1,
                        )
                    }
                }
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Open strike power meter", tint = Color.White)
            }
        }
    }
}

@Composable
private fun ProToolCard(
    title: String,
    subtitle: String,
    badgeText: String,
    icon: ImageVector,
    gradient: List<Color>,
    accent: Color,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = DojoNavy,
        tonalElevation = 3.dp,
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .border(
                width = 1.dp,
                color = accent.copy(alpha = 0.4f),
                shape = RoundedCornerShape(20.dp),
            )
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Column(
            modifier = Modifier
                .background(Brush.linearGradient(gradient))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.25f),
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun AnalyticsStudioBannerCard(
    unlockedBadgesCount: Int,
    totalCalories: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = DojoNavy,
        tonalElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(listOf(DojoEmerald, KineticCobalt)),
                shape = RoundedCornerShape(20.dp),
            )
            .clickable(onClick = onClick)
            .testTag("progress_open_analytics_button"),
    ) {
        Row(
            modifier = Modifier
                .background(Brush.linearGradient(listOf(DojoNavy, Color(0xFF064E3B))))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Surface(
                    shape = CircleShape,
                    color = DojoEmerald.copy(alpha = 0.22f),
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.AutoGraph, contentDescription = null, tint = DojoEmerald, modifier = Modifier.size(22.dp))
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Analytics Studio & Trophies",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                    Text(
                        text = "12-wk heatmap · Skill radar · $totalCalories kcal · $unlockedBadgesCount/8 badges",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1),
                        maxLines = 1,
                    )
                }
            }
            Icon(
                Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "Open analytics studio",
                tint = Color.White,
            )
        }
    }
}
