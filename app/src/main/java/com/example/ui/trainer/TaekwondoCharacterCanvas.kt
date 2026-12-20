package com.example.ui.trainer

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AnimationTechnique
import com.example.data.ExerciseSide
import com.example.ui.theme.BeltBlack
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.KineticCobalt
import com.example.ui.theme.MatCrimsonBorder
import com.example.ui.theme.MatRoyalBlue
import com.example.ui.theme.MatRoyalBlueDark
import com.example.ui.theme.MatRoyalBlueLight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class ArticulatedPose(
    val hipX: Float = 0f,
    val hipY: Float = 0f,
    val torsoLean: Float = 0f,
    val headOffsetX: Float = 0f,
    val headTilt: Float = 0f,
    val leadUpperLeg: Float = 16f,
    val leadLowerLeg: Float = 10f,
    val rearUpperLeg: Float = -18f,
    val rearLowerLeg: Float = -24f,
    val leadUpperArm: Float = 36f,
    val leadLowerArm: Float = 115f,
    val rearUpperArm: Float = -12f,
    val rearLowerArm: Float = 90f,
    val beltFlutter: Float = 0f,
    val impactPoint: Offset? = null,
    val trailArc: Boolean = false,
    val phaseName: String = "GUARD",
)

private data class TargetGuideSpec(
    val padOffset: Offset, // normalized relative to hip (x, y)
    val pathStart: Offset, // normalized chamber origin relative to hip
    val pathControl: Offset, // normalized bezier control relative to hip
    val isHigh: Boolean = false,
)

private fun targetGuideFor(technique: AnimationTechnique): TargetGuideSpec? = when (technique) {
    AnimationTechnique.BACK_KICK -> TargetGuideSpec(
        padOffset = Offset(0.68f, -0.14f),
        pathStart = Offset(0.05f, 0.08f),
        pathControl = Offset(0.32f, -0.02f),
    )
    AnimationTechnique.SIDE_KICK -> TargetGuideSpec(
        padOffset = Offset(0.72f, -0.22f),
        pathStart = Offset(0.10f, -0.08f),
        pathControl = Offset(0.40f, -0.22f),
    )
    AnimationTechnique.ROUNDHOUSE_KICK -> TargetGuideSpec(
        padOffset = Offset(0.70f, -0.14f),
        pathStart = Offset(0.12f, 0.25f),
        pathControl = Offset(0.44f, 0.14f),
    )
    AnimationTechnique.FRONT_KICK -> TargetGuideSpec(
        padOffset = Offset(0.66f, -0.12f),
        pathStart = Offset(0.10f, 0.28f),
        pathControl = Offset(0.34f, 0.04f),
    )
    AnimationTechnique.AXE_KICK -> TargetGuideSpec(
        padOffset = Offset(0.56f, 0.08f),
        pathStart = Offset(0.28f, -0.82f),
        pathControl = Offset(0.52f, -0.45f),
        isHigh = true,
    )
    AnimationTechnique.CRESCENT_KICK -> TargetGuideSpec(
        padOffset = Offset(0.60f, -0.28f),
        pathStart = Offset(0.08f, 0.30f),
        pathControl = Offset(0.48f, 0.08f),
        isHigh = true,
    )
    AnimationTechnique.STRAIGHT_PUNCH -> TargetGuideSpec(
        padOffset = Offset(0.60f, -0.34f),
        pathStart = Offset(0.04f, -0.30f),
        pathControl = Offset(0.32f, -0.32f),
    )
    AnimationTechnique.HOOK_PUNCH -> TargetGuideSpec(
        padOffset = Offset(0.54f, -0.36f),
        pathStart = Offset(0.08f, -0.16f),
        pathControl = Offset(0.40f, -0.46f),
    )
    AnimationTechnique.KNIFE_HAND_STRIKE -> TargetGuideSpec(
        padOffset = Offset(0.60f, -0.38f),
        pathStart = Offset(-0.08f, -0.50f),
        pathControl = Offset(0.30f, -0.46f),
    )
    AnimationTechnique.LOW_BLOCK -> TargetGuideSpec(
        padOffset = Offset(0.44f, 0.08f),
        pathStart = Offset(-0.02f, -0.38f),
        pathControl = Offset(0.24f, -0.18f),
    )
    AnimationTechnique.HIGH_BLOCK -> TargetGuideSpec(
        padOffset = Offset(0.34f, -0.68f),
        pathStart = Offset(0.04f, -0.12f),
        pathControl = Offset(0.18f, -0.46f),
        isHigh = true,
    )
    AnimationTechnique.MIDDLE_BLOCK -> TargetGuideSpec(
        padOffset = Offset(0.44f, -0.34f),
        pathStart = Offset(-0.16f, -0.16f),
        pathControl = Offset(0.18f, -0.36f),
    )
    AnimationTechnique.GUARD_BOUNCE, AnimationTechnique.SPLIT_STRETCH -> null
}

private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

private fun lerpPose(a: ArticulatedPose, b: ArticulatedPose, t: Float): ArticulatedPose {
    val ease = t * t * (3f - 2f * t)
    return ArticulatedPose(
        hipX = lerp(a.hipX, b.hipX, ease),
        hipY = lerp(a.hipY, b.hipY, ease),
        torsoLean = lerp(a.torsoLean, b.torsoLean, ease),
        headOffsetX = lerp(a.headOffsetX, b.headOffsetX, ease),
        headTilt = lerp(a.headTilt, b.headTilt, ease),
        leadUpperLeg = lerp(a.leadUpperLeg, b.leadUpperLeg, ease),
        leadLowerLeg = lerp(a.leadLowerLeg, b.leadLowerLeg, ease),
        rearUpperLeg = lerp(a.rearUpperLeg, b.rearUpperLeg, ease),
        rearLowerLeg = lerp(a.rearLowerLeg, b.rearLowerLeg, ease),
        leadUpperArm = lerp(a.leadUpperArm, b.leadUpperArm, ease),
        leadLowerArm = lerp(a.leadLowerArm, b.leadLowerArm, ease),
        rearUpperArm = lerp(a.rearUpperArm, b.rearUpperArm, ease),
        rearLowerArm = lerp(a.rearLowerArm, b.rearLowerArm, ease),
        beltFlutter = lerp(a.beltFlutter, b.beltFlutter, ease),
        impactPoint = if (t > 0.65f) b.impactPoint else a.impactPoint,
        trailArc = b.trailArc && t > 0.2f,
        phaseName = if (t < 0.5f) a.phaseName else b.phaseName,
    )
}

private fun poseForPhase(technique: AnimationTechnique, cycleT: Float): ArticulatedPose {
    val guard = ArticulatedPose(
        torsoLean = 6f,
        leadUpperLeg = 18f, leadLowerLeg = 6f,
        rearUpperLeg = -20f, rearLowerLeg = -28f,
        leadUpperArm = 36f, leadLowerArm = 122f,
        rearUpperArm = -8f, rearLowerArm = 104f,
        beltFlutter = 4f,
        phaseName = "GUARD",
    )

    return when (technique) {
        AnimationTechnique.BACK_KICK -> {
            val pivot = guard.copy(
                torsoLean = -14f, headOffsetX = -4f,
                leadUpperLeg = 8f, leadLowerLeg = 2f,
                rearUpperLeg = -28f, rearLowerLeg = -55f,
                leadUpperArm = 24f, leadLowerArm = 125f,
                rearUpperArm = -34f, rearLowerArm = 90f,
                beltFlutter = 18f,
                phaseName = "PIVOT & SPOT",
            )
            val chamber = ArticulatedPose(
                hipX = -0.04f, hipY = -0.02f, torsoLean = -34f, headOffsetX = -6f,
                leadUpperLeg = 4f, leadLowerLeg = 0f,
                rearUpperLeg = 28f, rearLowerLeg = -112f,
                leadUpperArm = -16f, leadLowerArm = 88f,
                rearUpperArm = 55f, rearLowerArm = 128f,
                beltFlutter = 32f,
                phaseName = "CHAMBER",
            )
            val strike = ArticulatedPose(
                hipX = -0.06f, hipY = -0.03f, torsoLean = -52f, headOffsetX = -8f, headTilt = -12f,
                leadUpperLeg = 6f, leadLowerLeg = 0f,
                rearUpperLeg = 108f, rearLowerLeg = 106f,
                leadUpperArm = -38f, leadLowerArm = 48f,
                rearUpperArm = 72f, rearLowerArm = 132f,
                beltFlutter = 48f,
                impactPoint = Offset(0.54f, -0.18f),
                trailArc = true,
                phaseName = "HEEL THRUST!",
            )
            interpolateKeyframes(listOf(guard, pivot, chamber, strike, chamber.copy(phaseName = "RE-CHAMBER"), guard), cycleT)
        }

        AnimationTechnique.SIDE_KICK -> {
            val chamber = ArticulatedPose(
                hipX = -0.03f, hipY = -0.02f, torsoLean = -28f,
                leadUpperLeg = 96f, leadLowerLeg = -16f,
                rearUpperLeg = -4f, rearLowerLeg = 0f,
                leadUpperArm = 42f, leadLowerArm = 130f,
                rearUpperArm = -22f, rearLowerArm = 98f,
                beltFlutter = 26f,
                phaseName = "CHAMBER",
            )
            val strike = ArticulatedPose(
                hipX = -0.05f, hipY = -0.03f, torsoLean = -58f,
                leadUpperLeg = 114f, leadLowerLeg = 112f,
                rearUpperLeg = 4f, rearLowerLeg = 0f,
                leadUpperArm = 78f, leadLowerArm = 148f,
                rearUpperArm = -24f, rearLowerArm = 105f,
                beltFlutter = 42f,
                impactPoint = Offset(0.58f, -0.25f),
                trailArc = true,
                phaseName = "BLADE KICK!",
            )
            interpolateKeyframes(listOf(guard, chamber, strike, chamber.copy(phaseName = "RETRACT"), guard), cycleT)
        }

        AnimationTechnique.ROUNDHOUSE_KICK -> {
            val pivot = guard.copy(
                torsoLean = -18f,
                leadUpperLeg = 72f, leadLowerLeg = -30f,
                rearUpperLeg = -4f, rearLowerLeg = 0f,
                beltFlutter = 22f,
                phaseName = "HIP TURN",
            )
            val snap = ArticulatedPose(
                hipX = -0.02f, hipY = -0.02f, torsoLean = -34f,
                leadUpperLeg = 102f, leadLowerLeg = 98f,
                rearUpperLeg = -4f, rearLowerLeg = 0f,
                leadUpperArm = 18f, leadLowerArm = 105f,
                rearUpperArm = -38f, rearLowerArm = 85f,
                beltFlutter = 46f,
                impactPoint = Offset(0.56f, -0.14f),
                trailArc = true,
                phaseName = "WHIP SNAP!",
            )
            interpolateKeyframes(listOf(guard, pivot, snap, pivot.copy(phaseName = "RECOIL"), guard), cycleT)
        }

        AnimationTechnique.FRONT_KICK -> {
            val chamber = guard.copy(
                torsoLean = -6f,
                leadUpperLeg = 88f, leadLowerLeg = 6f,
                rearUpperLeg = -8f, rearLowerLeg = -6f,
                beltFlutter = 18f,
                phaseName = "KNEE LIFT",
            )
            val snap = ArticulatedPose(
                torsoLean = -16f,
                leadUpperLeg = 96f, leadLowerLeg = 102f,
                rearUpperLeg = -6f, rearLowerLeg = -2f,
                leadUpperArm = 26f, leadLowerArm = 128f,
                rearUpperArm = -16f, rearLowerArm = 112f,
                beltFlutter = 32f,
                impactPoint = Offset(0.52f, -0.10f),
                trailArc = true,
                phaseName = "SNAP!",
            )
            interpolateKeyframes(listOf(guard, chamber, snap, chamber.copy(phaseName = "RETRACT"), guard), cycleT)
        }

        AnimationTechnique.AXE_KICK -> {
            val rise = ArticulatedPose(
                torsoLean = -18f,
                leadUpperLeg = 138f, leadLowerLeg = 144f,
                rearUpperLeg = -6f, rearLowerLeg = 0f,
                leadUpperArm = -16f, leadLowerArm = 84f,
                rearUpperArm = 24f, rearLowerArm = 118f,
                beltFlutter = 26f,
                trailArc = true,
                phaseName = "RISE HIGH",
            )
            val drop = ArticulatedPose(
                torsoLean = 12f,
                leadUpperLeg = 72f, leadLowerLeg = 66f,
                rearUpperLeg = -10f, rearLowerLeg = -4f,
                leadUpperArm = 24f, leadLowerArm = 112f,
                rearUpperArm = -14f, rearLowerArm = 102f,
                beltFlutter = 40f,
                impactPoint = Offset(0.42f, 0.22f),
                trailArc = true,
                phaseName = "HEEL DROP!",
            )
            interpolateKeyframes(listOf(guard, rise, drop, guard), cycleT)
        }

        AnimationTechnique.CRESCENT_KICK -> {
            val sweep = ArticulatedPose(
                torsoLean = -14f,
                leadUpperLeg = 118f, leadLowerLeg = 122f,
                rearUpperLeg = -6f, rearLowerLeg = 0f,
                leadUpperArm = 36f, leadLowerArm = 130f,
                rearUpperArm = -22f, rearLowerArm = 102f,
                beltFlutter = 38f,
                impactPoint = Offset(0.46f, -0.26f),
                trailArc = true,
                phaseName = "ARC SWEEP!",
            )
            interpolateKeyframes(listOf(guard, guard.copy(leadUpperLeg = 45f, leadLowerLeg = 38f, phaseName = "SWING"), sweep, guard), cycleT)
        }

        AnimationTechnique.STRAIGHT_PUNCH -> {
            val punch = ArticulatedPose(
                torsoLean = 12f,
                leadUpperLeg = 24f, leadLowerLeg = 12f,
                rearUpperLeg = -24f, rearLowerLeg = -18f,
                leadUpperArm = 90f, leadLowerArm = 92f,
                rearUpperArm = -34f, rearLowerArm = 62f,
                beltFlutter = 16f,
                impactPoint = Offset(0.46f, -0.34f),
                trailArc = true,
                phaseName = "JIREUGI!",
            )
            interpolateKeyframes(listOf(guard, guard.copy(torsoLean = -2f, phaseName = "LOAD"), punch, guard), cycleT)
        }

        AnimationTechnique.HOOK_PUNCH -> {
            val load = guard.copy(
                torsoLean = -10f,
                leadUpperArm = 66f, leadLowerArm = 124f,
                phaseName = "WIND UP",
            )
            val hook = ArticulatedPose(
                torsoLean = 18f,
                leadUpperLeg = 26f, leadLowerLeg = 14f,
                rearUpperLeg = -22f, rearLowerLeg = -16f,
                leadUpperArm = 94f, leadLowerArm = 152f,
                rearUpperArm = -10f, rearLowerArm = 112f,
                beltFlutter = 26f,
                impactPoint = Offset(0.40f, -0.36f),
                trailArc = true,
                phaseName = "HOOK!",
            )
            interpolateKeyframes(listOf(guard, load, hook, guard), cycleT)
        }

        AnimationTechnique.LOW_BLOCK -> {
            val chamber = guard.copy(
                leadUpperArm = -22f, leadLowerArm = 118f,
                rearUpperArm = 50f, rearLowerArm = 100f,
                phaseName = "CHAMBER",
            )
            val block = ArticulatedPose(
                torsoLean = 10f,
                leadUpperLeg = 26f, leadLowerLeg = 10f,
                rearUpperLeg = -28f, rearLowerLeg = -12f,
                leadUpperArm = 36f, leadLowerArm = 26f,
                rearUpperArm = -34f, rearLowerArm = 64f,
                beltFlutter = 14f,
                impactPoint = Offset(0.28f, 0.05f),
                phaseName = "LOW BLOCK!",
            )
            interpolateKeyframes(listOf(guard, chamber, block, guard), cycleT)
        }

        AnimationTechnique.HIGH_BLOCK -> {
            val chamber = guard.copy(
                leadUpperArm = 22f, leadLowerArm = 46f,
                rearUpperArm = -24f, rearLowerArm = 115f,
                phaseName = "CHAMBER",
            )
            val block = ArticulatedPose(
                torsoLean = 4f,
                leadUpperLeg = 24f, leadLowerLeg = 8f,
                rearUpperLeg = -26f, rearLowerLeg = -10f,
                leadUpperArm = 142f, leadLowerArm = 186f,
                rearUpperArm = -36f, rearLowerArm = 62f,
                beltFlutter = 14f,
                impactPoint = Offset(0.18f, -0.62f),
                phaseName = "HIGH BLOCK!",
            )
            interpolateKeyframes(listOf(guard, chamber, block, guard), cycleT)
        }

        AnimationTechnique.MIDDLE_BLOCK -> {
            val chamber = guard.copy(
                leadUpperArm = -42f, leadLowerArm = -10f,
                rearUpperArm = 44f, rearLowerArm = 110f,
                phaseName = "LOAD",
            )
            val block = ArticulatedPose(
                torsoLean = 8f,
                leadUpperLeg = 24f, leadLowerLeg = 10f,
                rearUpperLeg = -24f, rearLowerLeg = -12f,
                leadUpperArm = 54f, leadLowerArm = 132f,
                rearUpperArm = -32f, rearLowerArm = 64f,
                beltFlutter = 14f,
                impactPoint = Offset(0.30f, -0.34f),
                phaseName = "MID BLOCK!",
            )
            interpolateKeyframes(listOf(guard, chamber, block, guard), cycleT)
        }

        AnimationTechnique.KNIFE_HAND_STRIKE -> {
            val chamber = guard.copy(
                leadUpperArm = -34f, leadLowerArm = 132f,
                phaseName = "DRAW BACK",
            )
            val strike = ArticulatedPose(
                torsoLean = 12f,
                leadUpperLeg = 24f, leadLowerLeg = 10f,
                rearUpperLeg = -24f, rearLowerLeg = -14f,
                leadUpperArm = 98f, leadLowerArm = 108f,
                rearUpperArm = -36f, rearLowerArm = 68f,
                beltFlutter = 22f,
                impactPoint = Offset(0.46f, -0.38f),
                trailArc = true,
                phaseName = "SONNAL!",
            )
            interpolateKeyframes(listOf(guard, chamber, strike, guard), cycleT)
        }

        AnimationTechnique.GUARD_BOUNCE -> {
            val up = guard.copy(hipY = -0.055f, leadLowerLeg = 24f, rearLowerLeg = -38f, beltFlutter = 14f, phaseName = "BOUNCE")
            val down = guard.copy(hipY = 0.025f, leadUpperLeg = 26f, leadLowerLeg = 2f, rearUpperLeg = -28f, rearLowerLeg = -14f, beltFlutter = -6f, phaseName = "READY")
            interpolateKeyframes(listOf(up, down, up, down), cycleT)
        }

        AnimationTechnique.SPLIT_STRETCH -> {
            val mid = ArticulatedPose(
                hipY = 0.14f, torsoLean = 8f,
                leadUpperLeg = 48f, leadLowerLeg = 28f,
                rearUpperLeg = -48f, rearLowerLeg = -28f,
                leadUpperArm = 24f, leadLowerArm = 84f,
                rearUpperArm = -24f, rearLowerArm = 84f,
                beltFlutter = 2f,
                phaseName = "BREATHE",
            )
            val deep = mid.copy(
                hipY = 0.24f, torsoLean = 16f,
                leadUpperLeg = 64f, leadLowerLeg = 42f,
                rearUpperLeg = -64f, rearLowerLeg = -42f,
                phaseName = "HOLD STRETCH",
            )
            interpolateKeyframes(listOf(mid, deep, mid), cycleT)
        }
    }
}

private fun interpolateKeyframes(frames: List<ArticulatedPose>, t: Float): ArticulatedPose {
    if (frames.size < 2) return frames.first()
    val clamped = t.coerceIn(0f, 0.9999f)
    val scaled = clamped * (frames.size - 1)
    val idx = scaled.toInt().coerceIn(0, frames.size - 2)
    val localT = scaled - idx
    return lerpPose(frames[idx], frames[idx + 1], localT)
}

@Composable
fun AnimatedTaekwondoTrainer(
    technique: AnimationTechnique,
    side: ExerciseSide,
    beltColor: Color,
    isPlaying: Boolean,
    cycleDurationMs: Int = 1800,
    modifier: Modifier = Modifier,
    showPhaseBadge: Boolean = true,
    showTargetGuides: Boolean = true,
) {
    val transition = rememberInfiniteTransition(label = "tkd_anim")
    val animatedT by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = cycleDurationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "tkd_cycle",
    )

    val activeT = if (isPlaying) animatedT else 0.56f
    val pose = poseForPhase(technique, activeT)
    val mirror = side == ExerciseSide.LEFT
    val guideSpec = if (showTargetGuides) targetGuideFor(technique) else null

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawDojoArenaBackdrop()
            drawArticulatedFighter(
                pose = pose,
                beltColor = beltColor,
                mirror = mirror,
                scaleFactor = 1f,
                isThumbnail = false,
                guideSpec = guideSpec,
                cycleT = activeT,
            )
        }

        if (showPhaseBadge) {
            Surface(
                color = if (pose.impactPoint != null) CrimsonStrike else Color(0xCC0B1528),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
            ) {
                Text(
                    text = if (isPlaying) pose.phaseName else "PEAK FORM",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    ),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
        }
    }
}

@Composable
fun TechniqueThumbnailCanvas(
    technique: AnimationTechnique,
    side: ExerciseSide,
    beltColor: Color = BeltBlack,
    modifier: Modifier = Modifier,
) {
    val peakT = when (technique) {
        AnimationTechnique.GUARD_BOUNCE -> 0.1f
        AnimationTechnique.SPLIT_STRETCH -> 0.5f
        else -> 0.56f
    }
    val pose = poseForPhase(technique, peakT)
    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFE7EEF6), Color(0xFFCBD9EC), MatRoyalBlueDark)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val matTop = size.height * 0.76f
            drawRect(
                color = MatRoyalBlue,
                topLeft = Offset(0f, matTop),
                size = Size(size.width, size.height - matTop),
            )
            drawLine(
                color = MatRoyalBlueLight.copy(alpha = 0.55f),
                start = Offset(0f, matTop + 2f),
                end = Offset(size.width, matTop + 2f),
                strokeWidth = 2f,
            )
            drawArticulatedFighter(
                pose = pose,
                beltColor = beltColor,
                mirror = side == ExerciseSide.LEFT,
                scaleFactor = 0.92f,
                isThumbnail = true,
                guideSpec = null,
                cycleT = peakT,
            )
        }
    }
}

private fun DrawScope.drawDojoArenaBackdrop() {
    val w = size.width
    val h = size.height
    val horizon = h * 0.62f

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFE6ECF4), Color(0xFFF3F6FA), Color(0xFFD9E3F0)),
            startY = 0f,
            endY = horizon,
        ),
        size = Size(w, horizon),
    )

    drawRect(
        color = Color(0xFFCBD5E1),
        topLeft = Offset(0f, horizon - h * 0.03f),
        size = Size(w, h * 0.03f),
    )
    drawTaegeukCrest(center = Offset(w * 0.5f, h * 0.24f), radius = w.coerceAtMost(h) * 0.11f)

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(MatRoyalBlueDark, MatRoyalBlue, MatRoyalBlueLight),
            startY = horizon,
            endY = h,
        ),
        topLeft = Offset(0f, horizon),
        size = Size(w, h - horizon),
    )

    val leftStrip = Path().apply {
        moveTo(0f, horizon)
        lineTo(w * 0.08f, horizon)
        lineTo(0f, h * 0.85f)
        close()
    }
    val rightStrip = Path().apply {
        moveTo(w, horizon)
        lineTo(w * 0.92f, horizon)
        lineTo(w, h * 0.85f)
        close()
    }
    drawPath(leftStrip, color = MatCrimsonBorder.copy(alpha = 0.72f))
    drawPath(rightStrip, color = MatCrimsonBorder.copy(alpha = 0.72f))

    val gridColor = Color.White.copy(alpha = 0.14f)
    for (i in 1..4) {
        val t = i / 5f
        val y = horizon + (h - horizon) * (t * t * 0.85f + t * 0.15f)
        drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.5f)
    }
    for (j in -3..3) {
        val topX = w * 0.5f + j * w * 0.09f
        val botX = w * 0.5f + j * w * 0.28f
        drawLine(gridColor, Offset(topX, horizon), Offset(botX, h), strokeWidth = 1.5f)
    }
}

private fun DrawScope.drawTaegeukCrest(center: Offset, radius: Float) {
    drawCircle(color = Color(0x200B1528), radius = radius * 1.18f, center = center)
    drawArc(
        color = CrimsonStrike.copy(alpha = 0.16f),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(center.x - radius, center.y - radius),
        size = Size(radius * 2f, radius * 2f),
    )
    drawArc(
        color = KineticCobalt.copy(alpha = 0.16f),
        startAngle = 0f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(center.x - radius, center.y - radius),
        size = Size(radius * 2f, radius * 2f),
    )
    drawCircle(
        color = Color(0x180B1528),
        radius = radius * 1.05f,
        center = center,
        style = Stroke(width = 2f),
    )
}

private fun DrawScope.drawTargetPadAndGuides(
    hip: Offset,
    unit: Float,
    spec: TargetGuideSpec,
    isImpacting: Boolean,
    cycleT: Float,
) {
    val startPt = Offset(hip.x + spec.pathStart.x * unit * 2.7f, hip.y + spec.pathStart.y * unit * 2.4f)
    val ctrlPt = Offset(hip.x + spec.pathControl.x * unit * 2.7f, hip.y + spec.pathControl.y * unit * 2.4f)
    val endPt = Offset(hip.x + spec.padOffset.x * unit * 2.7f, hip.y + spec.padOffset.y * unit * 2.4f)

    // Recoil spring when struck
    val recoilX = if (isImpacting) unit * 0.24f else 0f
    val recoilTilt = if (isImpacting) 18f else -8f
    val padCenter = Offset(endPt.x + recoilX, endPt.y)

    // Dashed strike trajectory path + directional arrowhead
    val strikePath = Path().apply {
        moveTo(startPt.x, startPt.y)
        quadraticTo(ctrlPt.x, ctrlPt.y, endPt.x - unit * 0.16f, endPt.y)
    }
    drawPath(
        path = strikePath,
        color = if (isImpacting) CrimsonStrike.copy(alpha = 0.9f) else KineticCobalt.copy(alpha = 0.72f),
        style = Stroke(
            width = if (isImpacting) 5f else 3.5f,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), -cycleT * 48f),
        ),
    )

    // Origin chamber ring
    drawCircle(
        color = KineticCobalt.copy(alpha = 0.55f),
        radius = unit * 0.14f,
        center = startPt,
        style = Stroke(width = 2.5f),
    )

    // Arrowhead pointing into the target pad
    val dirX = endPt.x - ctrlPt.x
    val dirY = endPt.y - ctrlPt.y
    val dirLen = kotlin.math.sqrt(dirX * dirX + dirY * dirY).coerceAtLeast(1f)
    val ux = dirX / dirLen
    val uy = dirY / dirLen
    val tip = Offset(endPt.x - ux * unit * 0.14f, endPt.y - uy * unit * 0.14f)
    val arrowSize = unit * 0.18f
    val arrow = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(tip.x - ux * arrowSize - uy * arrowSize * 0.6f, tip.y - uy * arrowSize + ux * arrowSize * 0.6f)
        lineTo(tip.x - ux * arrowSize + uy * arrowSize * 0.6f, tip.y - uy * arrowSize - ux * arrowSize * 0.6f)
        close()
    }
    drawPath(arrow, color = if (isImpacting) CrimsonStrike else KineticCobalt)

    // Subtle ground stand line under target pad
    val standBottom = size.height * 0.78f
    drawLine(
        color = Color(0xFF475569).copy(alpha = 0.5f),
        start = Offset(padCenter.x + unit * 0.22f, padCenter.y + unit * 0.55f),
        end = Offset(padCenter.x + unit * 0.22f, standBottom),
        strokeWidth = unit * 0.08f,
        cap = StrokeCap.Round,
    )
    drawOval(
        color = Color(0x330B1528),
        topLeft = Offset(padCenter.x - unit * 0.14f, standBottom - unit * 0.08f),
        size = Size(unit * 0.72f, unit * 0.16f),
    )

    // Realistic Taekwondo kicking target pad with recoil rotation
    rotate(degrees = recoilTilt, pivot = padCenter) {
        val padW = unit * 0.44f
        val padH = unit * 1.15f
        val padTopLeft = Offset(padCenter.x - padW / 2f, padCenter.y - padH / 2f)

        // Outer pad body
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = if (isImpacting) {
                    listOf(CrimsonStrike, Color(0xFF9F1239))
                } else {
                    listOf(Color(0xFF1E293B), Color(0xFF0F172A))
                }
            ),
            topLeft = padTopLeft,
            size = Size(padW, padH),
            cornerRadius = CornerRadius(unit * 0.16f, unit * 0.16f),
        )
        drawRoundRect(
            color = if (isImpacting) ChampionshipGold else KineticCobalt,
            topLeft = padTopLeft,
            size = Size(padW, padH),
            cornerRadius = CornerRadius(unit * 0.16f, unit * 0.16f),
            style = Stroke(width = 3.5f),
        )

        // Bullseye target face on the striking edge
        val bullCenter = Offset(padCenter.x - padW * 0.22f, padCenter.y)
        drawOval(
            color = if (isImpacting) ChampionshipGold else CrimsonStrike,
            topLeft = Offset(bullCenter.x - unit * 0.09f, bullCenter.y - unit * 0.26f),
            size = Size(unit * 0.18f, unit * 0.52f),
        )
        drawOval(
            color = Color.White,
            topLeft = Offset(bullCenter.x - unit * 0.045f, bullCenter.y - unit * 0.13f),
            size = Size(unit * 0.09f, unit * 0.26f),
        )
    }

    // Impact guide reticle & expanding shockwave rings
    if (isImpacting) {
        drawCircle(
            color = ChampionshipGold.copy(alpha = 0.28f),
            radius = unit * 0.54f,
            center = Offset(endPt.x - unit * 0.08f, endPt.y),
        )
        drawCircle(
            color = CrimsonStrike,
            radius = unit * 0.34f,
            center = Offset(endPt.x - unit * 0.08f, endPt.y),
            style = Stroke(width = 3.5f),
        )
        // Crosshair ticks
        val r = unit * 0.44f
        val c = Offset(endPt.x - unit * 0.08f, endPt.y)
        drawLine(ChampionshipGold, Offset(c.x - r, c.y), Offset(c.x - r * 0.62f, c.y), strokeWidth = 3f)
        drawLine(ChampionshipGold, Offset(c.x + r * 0.62f, c.y), Offset(c.x + r, c.y), strokeWidth = 3f)
        drawLine(ChampionshipGold, Offset(c.x, c.y - r), Offset(c.x, c.y - r * 0.62f), strokeWidth = 3f)
        drawLine(ChampionshipGold, Offset(c.x, c.y + r * 0.62f), Offset(c.x, c.y + r), strokeWidth = 3f)
    }
}

private fun DrawScope.drawArticulatedFighter(
    pose: ArticulatedPose,
    beltColor: Color,
    mirror: Boolean,
    scaleFactor: Float,
    isThumbnail: Boolean,
    guideSpec: TargetGuideSpec?,
    cycleT: Float,
) {
    val unit = size.height.coerceAtMost(size.width * 1.1f) * 0.22f * scaleFactor
    val groundY = if (isThumbnail) size.height * 0.86f else size.height * 0.78f
    // Shift fighter slightly left when target pad guide is visible for perfect framing
    val centerX = if (!isThumbnail && guideSpec != null) size.width * 0.38f else size.width * 0.46f

    val hip = Offset(
        x = centerX + pose.hipX * unit * 2.2f,
        y = groundY - unit * 1.62f + pose.hipY * unit * 2.0f,
    )

    val rad = (PI / 180.0).toFloat()
    fun limbEnd(start: Offset, length: Float, angleDeg: Float): Offset {
        val a = angleDeg * rad
        return Offset(start.x + sin(a) * length, start.y + cos(a) * length)
    }

    val dobokLight = Color(0xFFFFFFFF)
    val dobokMid = Color(0xFFE7EEF6)
    val dobokShade = Color(0xFFCBD5E1)
    val dobokOutline = Color(0xFF334155)
    val skinTone = Color(0xFFE8BFA0)
    val hairColor = Color(0xFF1E293B)

    drawOval(
        color = Color(0x380B1528),
        topLeft = Offset(centerX - unit * 0.95f, groundY - unit * 0.14f),
        size = Size(unit * 1.9f, unit * 0.28f),
    )

    withTransform({
        if (mirror) {
            scale(scaleX = -1f, scaleY = 1f, pivot = Offset(size.width * 0.5f, size.height * 0.5f))
        }
    }) {
        // Draw target pad & dashed strike path behind the striking limb
        if (!isThumbnail && guideSpec != null) {
            drawTargetPadAndGuides(
                hip = hip,
                unit = unit,
                spec = guideSpec,
                isImpacting = pose.impactPoint != null,
                cycleT = cycleT,
            )
        }

        val torsoRad = pose.torsoLean * rad
        val shoulder = Offset(
            x = hip.x + sin(torsoRad) * unit * 1.02f,
            y = hip.y - cos(torsoRad) * unit * 1.02f,
        )
        val headCenter = Offset(
            x = shoulder.x + sin(torsoRad) * unit * 0.42f + pose.headOffsetX * (unit * 0.04f),
            y = shoulder.y - cos(torsoRad) * unit * 0.42f,
        )

        val upperLegLen = unit * 0.86f
        val lowerLegLen = unit * 0.82f
        val upperArmLen = unit * 0.60f
        val lowerArmLen = unit * 0.54f

        val rearKnee = limbEnd(hip, upperLegLen, pose.rearUpperLeg)
        val rearFoot = limbEnd(rearKnee, lowerLegLen, pose.rearLowerLeg)
        val leadKnee = limbEnd(hip, upperLegLen, pose.leadUpperLeg)
        val leadFoot = limbEnd(leadKnee, lowerLegLen, pose.leadLowerLeg)

        val rearElbow = limbEnd(shoulder, upperArmLen, pose.rearUpperArm)
        val rearHand = limbEnd(rearElbow, lowerArmLen, pose.rearLowerArm)
        val leadElbow = limbEnd(shoulder, upperArmLen, pose.leadUpperArm)
        val leadHand = limbEnd(leadElbow, lowerArmLen, pose.leadLowerArm)

        if (pose.trailArc && !isThumbnail) {
            drawArc(
                color = KineticCobalt.copy(alpha = 0.28f),
                startAngle = -55f,
                sweepAngle = 115f,
                useCenter = false,
                topLeft = Offset(hip.x - unit * 0.7f, hip.y - unit * 1.6f),
                size = Size(unit * 2.9f, unit * 2.6f),
                style = Stroke(width = unit * 0.14f, cap = StrokeCap.Round),
            )
            drawArc(
                color = CrimsonStrike.copy(alpha = 0.34f),
                startAngle = -38f,
                sweepAngle = 72f,
                useCenter = false,
                topLeft = Offset(hip.x - unit * 0.55f, hip.y - unit * 1.45f),
                size = Size(unit * 2.6f, unit * 2.3f),
                style = Stroke(width = unit * 0.06f, cap = StrokeCap.Round),
            )
        }

        drawDobokLimb(shoulder, rearElbow, unit * 0.26f, dobokShade, dobokOutline)
        drawDobokLimb(rearElbow, rearHand, unit * 0.22f, dobokShade, dobokOutline)
        drawCircle(skinTone, radius = unit * 0.12f, center = rearHand)

        drawDobokLimb(hip, rearKnee, unit * 0.34f, dobokMid, dobokOutline)
        drawDobokLimb(rearKnee, rearFoot, unit * 0.27f, dobokMid, dobokOutline)
        drawFoot(rearFoot, unit * 0.16f, skinTone, angleDeg = pose.rearLowerLeg)

        val beltTailColor = if (beltColor == Color(0xFFF8FAFC) || beltColor == Color(0xFFF1F5F9)) {
            Color(0xFFCBD5E1)
        } else beltColor
        val tail1 = Path().apply {
            moveTo(hip.x - unit * 0.08f, hip.y)
            quadraticTo(
                hip.x - unit * (0.28f + pose.beltFlutter * 0.008f),
                hip.y + unit * 0.36f,
                hip.x - unit * (0.48f + pose.beltFlutter * 0.015f),
                hip.y + unit * (0.62f - pose.beltFlutter * 0.006f),
            )
        }
        val tail2 = Path().apply {
            moveTo(hip.x + unit * 0.04f, hip.y + unit * 0.02f)
            quadraticTo(
                hip.x - unit * (0.14f + pose.beltFlutter * 0.006f),
                hip.y + unit * 0.44f,
                hip.x - unit * (0.28f + pose.beltFlutter * 0.012f),
                hip.y + unit * (0.72f - pose.beltFlutter * 0.005f),
            )
        }
        drawPath(tail1, color = beltTailColor, style = Stroke(width = unit * 0.11f, cap = StrokeCap.Round))
        drawPath(tail2, color = beltTailColor, style = Stroke(width = unit * 0.10f, cap = StrokeCap.Round))

        drawDobokTorso(hip, shoulder, unit, dobokLight, dobokMid, dobokOutline, beltColor)

        drawCircle(skinTone, radius = unit * 0.30f, center = headCenter)
        drawArc(
            color = hairColor,
            startAngle = 165f,
            sweepAngle = 210f,
            useCenter = true,
            topLeft = Offset(headCenter.x - unit * 0.31f, headCenter.y - unit * 0.33f),
            size = Size(unit * 0.62f, unit * 0.56f),
        )
        drawCircle(hairColor, radius = unit * 0.11f, center = Offset(headCenter.x - unit * 0.25f, headCenter.y - unit * 0.18f))

        drawDobokLimb(hip, leadKnee, unit * 0.36f, dobokLight, dobokOutline)
        drawDobokLimb(leadKnee, leadFoot, unit * 0.29f, dobokLight, dobokOutline)
        drawFoot(leadFoot, unit * 0.17f, skinTone, angleDeg = pose.leadLowerLeg)

        drawDobokLimb(shoulder, leadElbow, unit * 0.27f, dobokLight, dobokOutline)
        drawDobokLimb(leadElbow, leadHand, unit * 0.23f, dobokLight, dobokOutline)
        drawCircle(skinTone, radius = unit * 0.125f, center = leadHand)
        drawCircle(dobokOutline.copy(alpha = 0.45f), radius = unit * 0.125f, center = leadHand, style = Stroke(width = 1.5f))

        // Crisp impact burst ring when guides are off
        if (!isThumbnail && guideSpec == null && pose.impactPoint != null) {
            val burstCenter = Offset(
                x = hip.x + pose.impactPoint.x * unit * 3.1f,
                y = hip.y + pose.impactPoint.y * unit * 2.5f,
            )
            drawCircle(color = CrimsonStrike.copy(alpha = 0.22f), radius = unit * 0.44f, center = burstCenter)
            drawCircle(color = CrimsonStrike, radius = unit * 0.28f, center = burstCenter, style = Stroke(width = 3.5f))
            drawCircle(color = Color.White, radius = unit * 0.10f, center = burstCenter)
        }
    }
}

private fun DrawScope.drawDobokLimb(start: Offset, end: Offset, thickness: Float, fill: Color, outline: Color) {
    drawLine(
        color = outline.copy(alpha = 0.55f),
        start = start,
        end = end,
        strokeWidth = thickness + 4f,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = fill,
        start = start,
        end = end,
        strokeWidth = thickness,
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawFoot(ankle: Offset, radius: Float, skinTone: Color, angleDeg: Float) {
    val rad = (angleDeg * PI / 180.0).toFloat()
    val toe = Offset(ankle.x + sin(rad) * radius * 1.15f, ankle.y + cos(rad) * radius * 0.65f)
    drawLine(color = skinTone, start = ankle, end = toe, strokeWidth = radius * 1.05f, cap = StrokeCap.Round)
    drawLine(
        color = Color(0xFF9C6F52).copy(alpha = 0.45f),
        start = ankle,
        end = toe,
        strokeWidth = radius * 1.05f,
        cap = StrokeCap.Round,
        alpha = 0.25f,
    )
}

private fun DrawScope.drawDobokTorso(
    hip: Offset,
    shoulder: Offset,
    unit: Float,
    fillLight: Color,
    fillShade: Color,
    outline: Color,
    beltColor: Color,
) {
    val dx = shoulder.x - hip.x
    val dy = shoulder.y - hip.y
    val len = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val nx = -dy / len
    val ny = dx / len

    val halfShoulder = unit * 0.36f
    val halfHip = unit * 0.29f

    val path = Path().apply {
        moveTo(shoulder.x + nx * halfShoulder, shoulder.y + ny * halfShoulder)
        lineTo(shoulder.x - nx * halfShoulder, shoulder.y - ny * halfShoulder)
        lineTo(hip.x - nx * halfHip, hip.y - ny * halfHip)
        lineTo(hip.x + nx * halfHip, hip.y + ny * halfHip)
        close()
    }
    drawPath(path, brush = Brush.linearGradient(listOf(fillLight, fillShade), start = shoulder, end = hip))
    drawPath(path, color = outline.copy(alpha = 0.55f), style = Stroke(width = 2.5f, join = StrokeJoin.Round))

    val collarColor = if (beltColor == BeltBlack) Color(0xFF0F172A) else Color(0xFF334155)
    val collar = Path().apply {
        moveTo(shoulder.x - nx * unit * 0.16f, shoulder.y - ny * unit * 0.16f)
        lineTo(hip.x + dx * 0.45f, hip.y + dy * 0.45f)
        lineTo(shoulder.x + nx * unit * 0.16f, shoulder.y + ny * unit * 0.16f)
    }
    drawPath(collar, color = collarColor, style = Stroke(width = unit * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round))

    drawLine(
        color = beltColor,
        start = Offset(hip.x - nx * halfHip * 1.08f, hip.y - ny * halfHip * 1.08f),
        end = Offset(hip.x + nx * halfHip * 1.08f, hip.y + ny * halfHip * 1.08f),
        strokeWidth = unit * 0.16f,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = outline.copy(alpha = 0.4f),
        start = Offset(hip.x - nx * halfHip * 1.08f, hip.y - ny * halfHip * 1.08f),
        end = Offset(hip.x + nx * halfHip * 1.08f, hip.y + ny * halfHip * 1.08f),
        strokeWidth = unit * 0.16f,
        cap = StrokeCap.Round,
        alpha = 0.15f,
    )
    drawRoundRect(
        color = beltColor,
        topLeft = Offset(hip.x - unit * 0.11f, hip.y - unit * 0.09f),
        size = Size(unit * 0.22f, unit * 0.18f),
        cornerRadius = CornerRadius(4f, 4f),
    )
}
