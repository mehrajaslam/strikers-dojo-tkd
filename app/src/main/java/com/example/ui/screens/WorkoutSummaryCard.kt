package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.formatDurationColon
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.DojoEmerald
import com.example.ui.theme.DojoNavy
import com.example.ui.theme.DojoNavyDeep
import com.example.ui.theme.DojoSlate
import com.example.ui.theme.KineticCobalt
import com.example.ui.theme.MonoFontFamily

data class ShareableWorkoutSummary(
    val title: String,
    val beltName: String,
    val beltColorHex: Long,
    val athleteName: String,
    val durationSeconds: Int,
    val exercisesCompleted: Int,
    val repsCompleted: Int,
    val streakDays: Int,
    val subtitle: String,
    val estimatedCalories: Int = 0,
)

fun shareWorkoutSummary(context: Context, summary: ShareableWorkoutSummary) {
    val shareText = buildString {
        appendLine("STRIKERS DOJO TKD")
        appendLine("${summary.title} — ${summary.beltName}")
        appendLine()
        appendLine("Athlete: ${summary.athleteName}")
        appendLine("Duration: ${formatDurationColon(summary.durationSeconds)}")
        appendLine("Exercises: ${summary.exercisesCompleted}")
        appendLine("Total Reps: ${summary.repsCompleted}")
        if (summary.estimatedCalories > 0) {
            appendLine("Est. Calories Burned: ~${summary.estimatedCalories} kcal")
        }
        appendLine("Streak: ${summary.streakDays} day(s)")
        appendLine()
        append("Trained at home with Strikers Dojo Tkd.")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Strikers Dojo Tkd · ${summary.title}")
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    val chooser = Intent.createChooser(intent, "Share workout summary")
    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(chooser)
}

@Composable
fun WorkoutSummaryCard(
    summary: ShareableWorkoutSummary,
    modifier: Modifier = Modifier,
) {
    val beltColor = Color(summary.beltColorHex)
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = DojoNavy,
        tonalElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(listOf(KineticCobalt.copy(alpha = 0.65f), CrimsonStrike.copy(alpha = 0.65f))),
                shape = RoundedCornerShape(24.dp),
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(DojoNavyDeep, DojoNavy, DojoSlate)
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
            ) {
                // Brand top bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TaegeukBadge(size = 24.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "STRIKERS DOJO TKD",
                            style = MaterialTheme.typography.labelLarge.copy(
                                letterSpacing = 1.4.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = Color.White,
                        )
                    }
                    Surface(
                        color = DojoEmerald.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = DojoEmerald,
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "COMPLETED",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = DojoEmerald,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Belt ribbon pill + Title
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(width = 26.dp, height = 8.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(beltColor)
                            .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(99.dp))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = summary.beltName.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                        color = KineticCobalt,
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = summary.title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White,
                )
                Text(
                    text = "${summary.athleteName} · ${summary.subtitle}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF94A3B8),
                )

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                Spacer(modifier = Modifier.height(16.dp))

                // Stat Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    SummaryStatTile(
                        icon = Icons.Rounded.Schedule,
                        tint = KineticCobalt,
                        value = formatDurationColon(summary.durationSeconds),
                        label = "TIME",
                    )
                    SummaryStatTile(
                        icon = Icons.Rounded.Bolt,
                        tint = ChampionshipGold,
                        value = "${summary.repsCompleted}",
                        label = "REPS",
                    )
                    SummaryStatTile(
                        icon = Icons.Rounded.LocalFireDepartment,
                        tint = CrimsonStrike,
                        value = "${summary.streakDays}d",
                        label = "STREAK",
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    color = Color.White.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Moves Completed",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1),
                            )
                            Text(
                                text = "${summary.exercisesCompleted}",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = Color.White,
                            )
                        }
                        if (summary.estimatedCalories > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = ChampionshipGold,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "Est. Calories Burned",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFCBD5E1),
                                    )
                                }
                                Text(
                                    text = "~${summary.estimatedCalories} kcal",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = ChampionshipGold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatTile(
    icon: ImageVector,
    tint: Color,
    value: String,
    label: String,
) {
    Column(horizontalAlignment = Alignment.Start) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color(0xFF94A3B8),
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = Color.White,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareSummarySheet(
    summary: ShareableWorkoutSummary,
    onDismiss: () -> Unit,
    onExportPdf: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Share Workout Summary",
                style = MaterialTheme.typography.headlineMedium,
            )
            WorkoutSummaryCard(summary = summary)
            Button(
                onClick = { shareWorkoutSummary(context, summary) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CrimsonStrike,
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("share_summary_confirm_button"),
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Share Result", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
            if (onExportPdf != null) {
                OutlinedButton(
                    onClick = {
                        onExportPdf()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("share_summary_export_pdf_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PictureAsPdf,
                        contentDescription = null,
                        tint = KineticCobalt,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Export PDF Report",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = KineticCobalt,
                    )
                }
            }
        }
    }
}
