package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BodyTargetZone
import com.example.data.TargetStrikeArc
import com.example.data.TargetZoneType
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.DojoEmerald
import com.example.ui.theme.DojoNavy
import com.example.ui.theme.DojoNavyDeep
import com.example.ui.theme.KineticCobalt
import com.example.ui.theme.MonoFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private data class Vec3(val x: Float, val y: Float, val z: Float)

private data class ProjectedPoint(
    val sx: Float,
    val sy: Float,
    val z: Float,
    val scale: Float,
)

private sealed class RenderItem(val depth: Float) {
    class Capsule(
        depth: Float,
        val a: ProjectedPoint,
        val b: ProjectedPoint,
        val radiusA: Float,
        val radiusB: Float,
        val baseColor: Color,
        val rimColor: Color,
        val shade: Float,
        val outlineColor: Color? = null,
    ) : RenderItem(depth)

    class Sphere(
        depth: Float,
        val center: ProjectedPoint,
        val radius: Float,
        val baseColor: Color,
        val highlightColor: Color,
        val shade: Float,
        val isHead: Boolean = false,
        val showHeadgear: Boolean = false,
    ) : RenderItem(depth)

    class QuadPlate(
        depth: Float,
        val corners: List<ProjectedPoint>,
        val fill: Color,
        val stroke: Color,
        val strokeWidth: Float = 1.6f,
    ) : RenderItem(depth)

    class ZoneHotspot(
        depth: Float,
        val zone: BodyTargetZone,
        val center: ProjectedPoint,
        val screenRadius: Float,
        val isSelected: Boolean,
    ) : RenderItem(depth)
}

fun zoneAccentColor(type: TargetZoneType): Color = when (type) {
    TargetZoneType.SCORING -> KineticCobalt
    TargetZoneType.VULNERABILITY -> ChampionshipGold
    TargetZoneType.CAUTION -> CrimsonStrike
}

@Composable
fun BodyTargetMap3DCanvas(
    zones: List<BodyTargetZone>,
    selectedZoneId: String?,
    yawDeg: Float,
    pitchDeg: Float,
    zoom: Float,
    showHoguOverlay: Boolean,
    useRedHogu: Boolean,
    onOrbitDelta: (dxDeg: Float, dyDeg: Float) -> Unit,
    onDragStart: () -> Unit,
    onSelectZone: (BodyTargetZone) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val hitRadiusPx = with(density) { 28.dp.toPx() }

    val transition = rememberInfiniteTransition(label = "body_map_3d")
    val pulsePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse",
    )
    val breathePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "breathe",
    )
    val arcProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "strike_arc",
    )

    val latestZones by rememberUpdatedState(zones)
    val latestYaw by rememberUpdatedState(yawDeg)
    val latestPitch by rememberUpdatedState(pitchDeg)
    val latestZoom by rememberUpdatedState(zoom)
    val latestOnSelect by rememberUpdatedState(onSelectZone)
    val latestOnOrbit by rememberUpdatedState(onOrbitDelta)
    val latestOnDragStart by rememberUpdatedState(onDragStart)

    val canvasSizeHolder = remember { intArrayOf(0, 0) }
    val selectedZone = remember(zones, selectedZoneId) {
        zones.firstOrNull { it.id == selectedZoneId }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF13284A), DojoNavy, DojoNavyDeep),
                )
            )
            .border(
                width = 1.dp,
                color = KineticCobalt.copy(alpha = 0.28f),
                shape = RoundedCornerShape(24.dp),
            )
            .testTag("body_target_3d_canvas"),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { size: IntSize ->
                    canvasSizeHolder[0] = size.width
                    canvasSizeHolder[1] = size.height
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { latestOnDragStart() },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            latestOnOrbit(dragAmount.x * 0.55f, dragAmount.y * 0.35f)
                        },
                    )
                }
                .pointerInput(hitRadiusPx) {
                    detectTapGestures { tapOffset ->
                        val w = canvasSizeHolder[0].toFloat()
                        val h = canvasSizeHolder[1].toFloat()
                        if (w <= 1f || h <= 1f) return@detectTapGestures

                        val best = findTappedZone(
                            tap = tapOffset,
                            zones = latestZones,
                            width = w,
                            height = h,
                            yawDeg = latestYaw,
                            pitchDeg = latestPitch,
                            zoom = latestZoom,
                            maxHitRadiusPx = hitRadiusPx,
                        )
                        if (best != null) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            latestOnSelect(best)
                        }
                    }
                },
        ) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.515f
            val unitScale = min(w, h) * 0.43f * zoom
            val camDist = 3.25f

            val yawRad = Math.toRadians(yawDeg.toDouble()).toFloat()
            val pitchRad = Math.toRadians(pitchDeg.toDouble()).toFloat()
            val breatheY = sin(breathePhase) * 0.011f

            fun rot(v: Vec3): Vec3 {
                val cyw = cos(yawRad)
                val syw = sin(yawRad)
                val rx = v.x * cyw + v.z * syw
                val rz = -v.x * syw + v.z * cyw

                val cp = cos(pitchRad)
                val sp = sin(pitchRad)
                val ry = v.y * cp - rz * sp
                val fz = v.y * sp + rz * cp
                return Vec3(rx, ry, fz)
            }

            fun proj(v: Vec3, applyBreath: Boolean = true): ProjectedPoint {
                val vv = if (applyBreath && v.y > -0.7f) Vec3(v.x, v.y + breatheY, v.z) else v
                val r = rot(vv)
                val perspective = camDist / max(0.85f, camDist - r.z)
                val sx = cx + r.x * unitScale * perspective
                val sy = cy - r.y * unitScale * perspective
                return ProjectedPoint(sx = sx, sy = sy, z = r.z, scale = perspective)
            }

            // 1. Subtle background ambient aura & HUD horizon grid
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(KineticCobalt.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(cx, cy - unitScale * 0.08f),
                    radius = unitScale * 1.4f,
                ),
                center = Offset(cx, cy - unitScale * 0.08f),
                radius = unitScale * 1.4f,
            )

            // 2. Holographic WT Octagon Mat Floor
            drawOctagonArena(
                proj = { v -> proj(v, applyBreath = false) },
                breatheOffset = 0f,
                unitScale = unitScale,
                selectedColor = selectedZone?.let { zoneAccentColor(it.type) } ?: KineticCobalt,
                pulsePhase = pulsePhase,
            )

            // 3. Build depth-sorted 3D fighter + Hogu + zones
            val items = mutableListOf<RenderItem>()

            // Anatomical colors
            val dobokBase = Color(0xFFDCE6F4)
            val dobokShade = Color(0xFF9FB4D1)
            val skinBase = Color(0xFFE7B89A)
            val hoguBlue = Color(0xFF1D4ED8)
            val hoguRed = Color(0xFFB91C1C)
            val hoguBase = if (useRedHogu) hoguRed else hoguBlue
            val hoguHighlight = if (useRedHogu) Color(0xFFFCA5A5) else Color(0xFF7DD3FC)
            val beltColor = Color(0xFF0F172A)
            val gloveColor = Color(0xFFF8FAFC)

            fun addCapsule(
                a: Vec3,
                b: Vec3,
                rA: Float,
                rB: Float,
                baseColor: Color,
                rimColor: Color = Color.White,
                outlineColor: Color? = Color(0x33060C18),
                applyBreath: Boolean = true,
            ) {
                val pa = proj(a, applyBreath)
                val pb = proj(b, applyBreath)
                val midZ = (pa.z + pb.z) * 0.5f
                val ra = rot(a)
                val rb = rot(b)
                val mid = Vec3((ra.x + rb.x) * 0.5f, (ra.y + rb.y) * 0.5f, (ra.z + rb.z) * 0.5f)
                val shade = (0.58f + (mid.z * 0.5f + mid.y * 0.25f) * 0.42f).coerceIn(0.42f, 1.08f)
                items.add(
                    RenderItem.Capsule(
                        depth = midZ,
                        a = pa,
                        b = pb,
                        radiusA = rA * unitScale * pa.scale,
                        radiusB = rB * unitScale * pb.scale,
                        baseColor = baseColor,
                        rimColor = rimColor,
                        shade = shade,
                        outlineColor = outlineColor,
                    )
                )
            }

            fun addSphere(
                p: Vec3,
                r: Float,
                baseColor: Color,
                highlightColor: Color = Color.White,
                isHead: Boolean = false,
                showHeadgear: Boolean = false,
                applyBreath: Boolean = true,
            ) {
                val pp = proj(p, applyBreath)
                val rp = rot(p)
                val shade = (0.62f + rp.z * 0.45f).coerceIn(0.45f, 1.08f)
                items.add(
                    RenderItem.Sphere(
                        depth = pp.z,
                        center = pp,
                        radius = r * unitScale * pp.scale,
                        baseColor = baseColor,
                        highlightColor = highlightColor,
                        shade = shade,
                        isHead = isHead,
                        showHeadgear = showHeadgear,
                    )
                )
            }

            // Key skeletal joints (subtle athletic fighting guard stance)
            val lAnkle = Vec3(-0.145f, -0.90f, 0.055f)
            val rAnkle = Vec3(0.155f, -0.90f, -0.065f)
            val lKnee = Vec3(-0.150f, -0.50f, 0.075f)
            val rKnee = Vec3(0.150f, -0.50f, -0.020f)
            val lHip = Vec3(-0.115f, -0.11f, 0.015f)
            val rHip = Vec3(0.115f, -0.11f, -0.015f)

            val lShoulder = Vec3(-0.225f, 0.495f, 0.02f)
            val rShoulder = Vec3(0.225f, 0.495f, -0.015f)
            val lElbow = Vec3(-0.285f, 0.21f, 0.095f)
            val rElbow = Vec3(0.275f, 0.23f, 0.070f)
            val lHand = Vec3(-0.175f, 0.36f, 0.235f)
            val rHand = Vec3(0.185f, 0.39f, 0.205f)

            // Feet
            addCapsule(lAnkle, Vec3(-0.155f, -0.945f, 0.195f), 0.048f, 0.042f, skinBase, applyBreath = false)
            addCapsule(rAnkle, Vec3(0.170f, -0.945f, 0.070f), 0.048f, 0.042f, skinBase, applyBreath = false)

            // Legs (Dobok pants)
            addCapsule(lHip, lKnee, 0.092f, 0.074f, dobokBase, applyBreath = true)
            addCapsule(lKnee, lAnkle, 0.072f, 0.056f, dobokShade.copy(alpha = 0.98f), applyBreath = false)
            addCapsule(rHip, rKnee, 0.092f, 0.074f, dobokBase, applyBreath = true)
            addCapsule(rKnee, rAnkle, 0.072f, 0.056f, dobokShade.copy(alpha = 0.98f), applyBreath = false)

            // Pelvis & waist
            addCapsule(Vec3(-0.135f, -0.095f, 0f), Vec3(0.135f, -0.095f, 0f), 0.125f, 0.125f, dobokBase)
            addCapsule(Vec3(0f, -0.08f, 0f), Vec3(0f, 0.10f, 0f), 0.155f, 0.148f, dobokBase)

            // Torso chest volume
            addCapsule(Vec3(0f, 0.08f, 0.005f), Vec3(0f, 0.43f, 0.01f), 0.152f, 0.188f, dobokBase)
            // Broad shoulder bar
            addCapsule(lShoulder, rShoulder, 0.086f, 0.086f, dobokBase)

            // Black belt around waist + knotted tails in front
            val beltSegs = 12
            for (i in 0 until beltSegs) {
                val a0 = (i.toFloat() / beltSegs) * 2f * PI.toFloat()
                val a1 = ((i + 1).toFloat() / beltSegs) * 2f * PI.toFloat()
                val rx = 0.172f
                val rz = 0.136f
                addCapsule(
                    Vec3(sin(a0) * rx, 0.025f, cos(a0) * rz),
                    Vec3(sin(a1) * rx, 0.025f, cos(a1) * rz),
                    0.028f,
                    0.028f,
                    beltColor,
                    rimColor = Color(0xFF475569),
                    outlineColor = null,
                )
            }
            addCapsule(Vec3(0f, 0.025f, 0.145f), Vec3(-0.055f, -0.15f, 0.175f), 0.022f, 0.016f, beltColor, outlineColor = null)
            addCapsule(Vec3(0f, 0.025f, 0.145f), Vec3(0.055f, -0.16f, 0.170f), 0.022f, 0.016f, beltColor, outlineColor = null)

            // Translucent WT Electronic Hogu Chest Protector panels
            if (showHoguOverlay) {
                val hoguTopY = 0.475f
                val hoguBotY = 0.055f
                val panelCols = 10
                for (i in 0 until panelCols) {
                    // Wrap front + sides + partial rear wrap, leaving narrow dorsal spine gap
                    val t0 = -132f + (i.toFloat() / panelCols) * 264f
                    val t1 = -132f + ((i + 1).toFloat() / panelCols) * 264f
                    val r0 = Math.toRadians(t0.toDouble()).toFloat()
                    val r1 = Math.toRadians(t1.toDouble()).toFloat()

                    val rxTop = 0.214f
                    val rzTop = 0.168f
                    val rxBot = 0.194f
                    val rzBot = 0.154f

                    val p0 = proj(Vec3(sin(r0) * rxTop, hoguTopY, cos(r0) * rzTop))
                    val p1 = proj(Vec3(sin(r1) * rxTop, hoguTopY, cos(r1) * rzTop))
                    val p2 = proj(Vec3(sin(r1) * rxBot, hoguBotY, cos(r1) * rzBot))
                    val p3 = proj(Vec3(sin(r0) * rxBot, hoguBotY, cos(r0) * rzBot))

                    val midZ = (p0.z + p1.z + p2.z + p3.z) * 0.25f
                    val fillAlpha = if (midZ >= 0f) 0.56f else 0.34f
                    items.add(
                        RenderItem.QuadPlate(
                            depth = midZ + 0.02f,
                            corners = listOf(p0, p1, p2, p3),
                            fill = hoguBase.copy(alpha = fillAlpha),
                            stroke = hoguHighlight.copy(alpha = 0.52f),
                            strokeWidth = 1.15f,
                        )
                    )
                }
                // Hogu shoulder straps
                addCapsule(Vec3(-0.145f, 0.48f, 0.11f), Vec3(-0.125f, 0.545f, -0.09f), 0.032f, 0.032f, hoguBase.copy(alpha = 0.85f), outlineColor = null)
                addCapsule(Vec3(0.145f, 0.48f, 0.11f), Vec3(0.125f, 0.545f, -0.09f), 0.032f, 0.032f, hoguBase.copy(alpha = 0.85f), outlineColor = null)
            } else {
                // Traditional black V-neck collar (Y-collar)
                addCapsule(Vec3(-0.085f, 0.535f, 0.11f), Vec3(0f, 0.305f, 0.172f), 0.020f, 0.018f, beltColor, outlineColor = null)
                addCapsule(Vec3(0.085f, 0.535f, 0.11f), Vec3(0f, 0.305f, 0.172f), 0.020f, 0.018f, beltColor, outlineColor = null)
            }

            // Arms in high WT guard stance
            addCapsule(lShoulder, lElbow, 0.068f, 0.056f, dobokBase)
            addCapsule(lElbow, lHand, 0.054f, 0.044f, dobokBase)
            addSphere(lHand, 0.052f, gloveColor, highlightColor = Color.White)

            addCapsule(rShoulder, rElbow, 0.068f, 0.056f, dobokBase)
            addCapsule(rElbow, rHand, 0.054f, 0.044f, dobokBase)
            addSphere(rHand, 0.052f, gloveColor, highlightColor = Color.White)

            // Neck & Head (with translucent headgear outline when Hogu overlay is active)
            addCapsule(Vec3(0f, 0.53f, 0.01f), Vec3(0f, 0.65f, 0.02f), 0.058f, 0.054f, skinBase, outlineColor = null)
            addSphere(
                p = Vec3(0f, 0.77f, 0.02f),
                r = 0.145f,
                baseColor = skinBase,
                highlightColor = Color(0xFFFFE5D4),
                isHead = true,
                showHeadgear = showHoguOverlay,
            )

            // Target Zones (always depth-sorted alongside mannequin)
            zones.forEach { zone ->
                val zp = proj(Vec3(zone.x, zone.y, zone.z))
                items.add(
                    RenderItem.ZoneHotspot(
                        depth = zp.z + 0.06f,
                        zone = zone,
                        center = zp,
                        screenRadius = max(14f, zone.radius * unitScale * zp.scale),
                        isSelected = zone.id == selectedZoneId,
                    )
                )
            }

            // Sort back-to-front (ascending z)
            items.sortBy { it.depth }

            // Draw sorted primitives
            items.forEach { item ->
                when (item) {
                    is RenderItem.Capsule -> drawShadedCapsule(item)
                    is RenderItem.Sphere -> drawShadedSphere(item, if (useRedHogu) hoguRed else hoguBlue)
                    is RenderItem.QuadPlate -> drawQuadPlate(item)
                    is RenderItem.ZoneHotspot -> drawZoneHotspot(item, pulsePhase)
                }
            }

            // 4. Animated optimal kick trajectory arc swooping into the selected zone
            if (selectedZone != null) {
                drawStrikeTrajectoryArc(
                    zone = selectedZone,
                    proj = { v -> proj(v) },
                    progress = arcProgress,
                    unitScale = unitScale,
                )
            }

            // 5. Crisp floating annotation tag inside canvas for the selected zone
            if (selectedZone != null) {
                val zp = proj(Vec3(selectedZone.x, selectedZone.y, selectedZone.z))
                val accent = zoneAccentColor(selectedZone.type)
                // Draw subtle leader dot & ring
                drawCircle(
                    color = accent.copy(alpha = 0.9f),
                    radius = 5.5f,
                    center = Offset(zp.sx, zp.sy),
                )
                drawCircle(
                    color = Color.White,
                    radius = 2.4f,
                    center = Offset(zp.sx, zp.sy),
                )
            }
        }

        // Top-left live angle + status pill
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = DojoNavyDeep.copy(alpha = 0.72f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp),
        ) {
            val normalizedYaw = (((yawDeg % 360f) + 540f) % 360f - 180f).toInt()
            val facingLabel = when {
                normalizedYaw in -35..35 -> "FRONT"
                normalizedYaw in 36..125 -> "RIGHT FLANK"
                normalizedYaw in -125..-36 -> "LEFT FLANK"
                else -> "BACK"
            }
            Text(
                text = "$facingLabel · ${normalizedYaw}°",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                ),
                color = Color(0xFFBAE6FD),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }

        // Subtle drag hint pill at top-right
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = DojoNavyDeep.copy(alpha = 0.65f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp),
        ) {
            Text(
                text = "Drag to orbit · Tap zone",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color(0xFFCBD5E1),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }

        // Selected zone compact pill anchored cleanly at bottom-center of canvas
        selectedZone?.let { zone ->
            val accent = zoneAccentColor(zone.type)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = DojoNavyDeep.copy(alpha = 0.86f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(999.dp)),
            ) {
                Text(
                    text = "${zone.name}  •  ${zone.pointsBadge}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.2.sp,
                    ),
                    color = accent,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}

private fun DrawScope.drawOctagonArena(
    proj: (Vec3) -> ProjectedPoint,
    breatheOffset: Float,
    unitScale: Float,
    selectedColor: Color,
    pulsePhase: Float,
) {
    val yFloor = -0.96f + breatheOffset
    // Shadow ellipse directly under fighter stance
    val shadowCenter = proj(Vec3(0f, yFloor, 0f))
    drawOval(
        color = Color(0x66020617),
        topLeft = Offset(shadowCenter.sx - unitScale * 0.42f, shadowCenter.sy - unitScale * 0.11f),
        size = Size(unitScale * 0.84f, unitScale * 0.22f),
    )

    // Outer octagon mat
    val outerR = 0.84f
    val innerR = 0.56f
    val outerPath = Path()
    val innerPath = Path()
    for (i in 0 until 8) {
        val a = Math.toRadians((i * 45.0 + 22.5)).toFloat()
        val po = proj(Vec3(sin(a) * outerR, yFloor, cos(a) * outerR))
        val pi = proj(Vec3(sin(a) * innerR, yFloor, cos(a) * innerR))
        if (i == 0) {
            outerPath.moveTo(po.sx, po.sy)
            innerPath.moveTo(pi.sx, pi.sy)
        } else {
            outerPath.lineTo(po.sx, po.sy)
            innerPath.lineTo(pi.sx, pi.sy)
        }
    }
    outerPath.close()
    innerPath.close()

    drawPath(outerPath, color = Color(0x331E3A8A))
    drawPath(outerPath, color = KineticCobalt.copy(alpha = 0.42f), style = Stroke(width = 2.0f))
    drawPath(innerPath, color = Color(0x280EA5E9))
    drawPath(innerPath, color = CrimsonStrike.copy(alpha = 0.42f), style = Stroke(width = 1.6f))

    // Expanding sonar ring on mat
    val waveR = 0.25f + pulsePhase * 0.56f
    val waveAlpha = (1f - pulsePhase) * 0.26f
    val wavePath = Path()
    for (i in 0..24) {
        val a = (i / 24f) * 2f * PI.toFloat()
        val pw = proj(Vec3(sin(a) * waveR, yFloor + 0.002f, cos(a) * waveR))
        if (i == 0) wavePath.moveTo(pw.sx, pw.sy) else wavePath.lineTo(pw.sx, pw.sy)
    }
    drawPath(wavePath, color = selectedColor.copy(alpha = waveAlpha), style = Stroke(width = 1.8f))

    // Radial compass crosshairs
    for (i in 0 until 4) {
        val a = Math.toRadians((i * 45.0)).toFloat()
        val p1 = proj(Vec3(sin(a) * outerR, yFloor, cos(a) * outerR))
        val p2 = proj(Vec3(-sin(a) * outerR, yFloor, -cos(a) * outerR))
        drawLine(
            color = Color(0x2E7DD3FC),
            start = Offset(p1.sx, p1.sy),
            end = Offset(p2.sx, p2.sy),
            strokeWidth = 1.1f,
        )
    }

    // Small front chevron indicator on mat
    val fTip = proj(Vec3(0f, yFloor, outerR + 0.08f))
    val fLeft = proj(Vec3(-0.08f, yFloor, outerR - 0.02f))
    val fRight = proj(Vec3(0.08f, yFloor, outerR - 0.02f))
    val chevron = Path().apply {
        moveTo(fLeft.sx, fLeft.sy)
        lineTo(fTip.sx, fTip.sy)
        lineTo(fRight.sx, fRight.sy)
    }
    drawPath(chevron, color = ChampionshipGold.copy(alpha = 0.8f), style = Stroke(width = 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawShadedCapsule(c: RenderItem.Capsule) {
    val start = Offset(c.a.sx, c.a.sy)
    val end = Offset(c.b.sx, c.b.sy)
    val width = (c.radiusA + c.radiusB)
    val shaded = shadeColor(c.baseColor, c.shade)

    // Subtle dark outer contour for crisp separation
    c.outlineColor?.let { outline ->
        drawLine(
            color = outline,
            start = start,
            end = end,
            strokeWidth = width + 2.6f,
            cap = StrokeCap.Round,
        )
    }

    // Main limb body
    drawLine(
        color = shaded,
        start = start,
        end = end,
        strokeWidth = width,
        cap = StrokeCap.Round,
    )

    // Soft specular highlight streak offset toward light source
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = max(1f, hypot(dx, dy))
    val nx = (-dy / len) * (width * 0.2f)
    val ny = (dx / len) * (width * 0.2f)
    drawLine(
        color = c.rimColor.copy(alpha = 0.22f),
        start = Offset(start.x + nx * 0.5f, start.y + ny * 0.5f),
        end = Offset(end.x + nx * 0.5f, end.y + ny * 0.5f),
        strokeWidth = width * 0.30f,
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawShadedSphere(s: RenderItem.Sphere, headgearBase: Color) {
    val center = Offset(s.center.sx, s.center.sy)
    val r = s.radius

    if (s.showHeadgear) {
        // Outer WT padded headgear shell
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(headgearBase.copy(alpha = 0.42f), headgearBase.copy(alpha = 0.22f)),
                center = Offset(center.x - r * 0.2f, center.y - r * 0.2f),
                radius = r * 1.25f,
            ),
            radius = r * 1.12f,
            center = center,
        )
        drawCircle(
            color = headgearBase.copy(alpha = 0.8f),
            radius = r * 1.12f,
            center = center,
            style = Stroke(width = 2.6f),
        )
    }

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(s.highlightColor, shadeColor(s.baseColor, s.shade), shadeColor(s.baseColor, s.shade * 0.65f)),
            center = Offset(center.x - r * 0.3f, center.y - r * 0.3f),
            radius = r * 1.3f,
        ),
        radius = r,
        center = center,
    )

    if (s.isHead) {
        drawCircle(
            color = Color(0x33060C18),
            radius = r,
            center = center,
            style = Stroke(width = 1.6f),
        )
    }
}

private fun DrawScope.drawQuadPlate(q: RenderItem.QuadPlate) {
    if (q.corners.size < 4) return
    val path = Path().apply {
        moveTo(q.corners[0].sx, q.corners[0].sy)
        lineTo(q.corners[1].sx, q.corners[1].sy)
        lineTo(q.corners[2].sx, q.corners[2].sy)
        lineTo(q.corners[3].sx, q.corners[3].sy)
        close()
    }
    drawPath(path, color = q.fill)
    drawPath(path, color = q.stroke, style = Stroke(width = q.strokeWidth))
}

private fun DrawScope.drawZoneHotspot(item: RenderItem.ZoneHotspot, pulsePhase: Float) {
    val accent = zoneAccentColor(item.zone.type)
    val c = Offset(item.center.sx, item.center.sy)
    val frontFactor = if (item.depth >= -0.05f) 1f else 0.45f
    val baseR = item.screenRadius * (if (item.isSelected) 1.18f else 0.90f)

    // Outer sonar ring
    val ringScale = if (item.isSelected) 1.0f + pulsePhase * 0.85f else 1.0f + pulsePhase * 0.45f
    val ringAlpha = (1f - pulsePhase) * (if (item.isSelected) 0.72f else 0.38f) * frontFactor
    drawCircle(
        color = accent.copy(alpha = ringAlpha),
        radius = baseR * ringScale,
        center = c,
        style = Stroke(width = if (item.isSelected) 3.0f else 1.8f),
    )

    // Soft glowing fill halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                accent.copy(alpha = (if (item.isSelected) 0.72f else 0.42f) * frontFactor),
                accent.copy(alpha = 0.05f * frontFactor),
            ),
            center = c,
            radius = baseR * 1.1f,
        ),
        radius = baseR * 1.1f,
        center = c,
    )

    // Core crisp target disc
    val coreR = baseR * (if (item.isSelected) 0.44f else 0.36f)
    drawCircle(
        color = accent.copy(alpha = 0.92f * frontFactor),
        radius = coreR,
        center = c,
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.92f * frontFactor),
        radius = coreR,
        center = c,
        style = Stroke(width = if (item.isSelected) 2.6f else 1.6f),
    )

    // Crosshair reticle ticks on the selected zone
    if (item.isSelected) {
        val inner = baseR * 0.65f
        val outer = baseR * 1.05f
        drawLine(Color.White.copy(alpha = 0.85f), Offset(c.x - outer, c.y), Offset(c.x - inner, c.y), strokeWidth = 2.0f)
        drawLine(Color.White.copy(alpha = 0.85f), Offset(c.x + inner, c.y), Offset(c.x + outer, c.y), strokeWidth = 2.0f)
        drawLine(Color.White.copy(alpha = 0.85f), Offset(c.x, c.y - outer), Offset(c.x, c.y - inner), strokeWidth = 2.0f)
        drawLine(Color.White.copy(alpha = 0.85f), Offset(c.x, c.y + inner), Offset(c.x, c.y + outer), strokeWidth = 2.0f)
    }

    // Subtle warning X inside CAUTION (Illegal) zones
    if (item.zone.type == TargetZoneType.CAUTION) {
        val xr = coreR * 0.55f
        drawLine(Color.White.copy(alpha = 0.9f * frontFactor), Offset(c.x - xr, c.y - xr), Offset(c.x + xr, c.y + xr), strokeWidth = 2.2f, cap = StrokeCap.Round)
        drawLine(Color.White.copy(alpha = 0.9f * frontFactor), Offset(c.x + xr, c.y - xr), Offset(c.x - xr, c.y + xr), strokeWidth = 2.2f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawStrikeTrajectoryArc(
    zone: BodyTargetZone,
    proj: (Vec3) -> ProjectedPoint,
    progress: Float,
    unitScale: Float,
) {
    val accent = zoneAccentColor(zone.type)
    if (zone.type == TargetZoneType.CAUTION) return // Don't suggest kicking illegal targets!

    val target = Vec3(zone.x, zone.y, zone.z)
    val (start, ctrl) = when (zone.strikeArc) {
        TargetStrikeArc.HEAD_SIDE_RIGHT -> Vec3(0.75f, -0.35f, 0.45f) to Vec3(0.68f, 0.65f, 0.36f)
        TargetStrikeArc.HEAD_SIDE_LEFT -> Vec3(-0.75f, -0.35f, 0.45f) to Vec3(-0.68f, 0.65f, 0.36f)
        TargetStrikeArc.HEAD_CROWN -> Vec3(0.08f, 0.05f, 0.72f) to Vec3(0.05f, 1.28f, 0.38f)
        TargetStrikeArc.BODY_STRAIGHT -> Vec3(0.0f, -0.45f, 0.85f) to Vec3(0.0f, 0.16f, 0.68f)
        TargetStrikeArc.BODY_HOOK_LEFT -> Vec3(-0.76f, -0.35f, 0.50f) to Vec3(-0.62f, 0.16f, 0.42f)
        TargetStrikeArc.BODY_HOOK_RIGHT -> Vec3(0.76f, -0.35f, 0.50f) to Vec3(0.62f, 0.16f, 0.42f)
        TargetStrikeArc.BACK_SPIN -> {
            val side = if (zone.x >= 0f) 1f else -1f
            Vec3(side * 0.65f, -0.32f, -0.58f) to Vec3(side * 0.62f, 0.25f, -0.46f)
        }
    }

    fun quadBezier(t: Float): Vec3 {
        val inv = 1f - t
        return Vec3(
            x = inv * inv * start.x + 2f * inv * t * ctrl.x + t * t * target.x,
            y = inv * inv * start.y + 2f * inv * t * ctrl.y + t * t * target.y,
            z = inv * inv * start.z + 2f * inv * t * ctrl.z + t * t * target.z,
        )
    }

    val path = Path()
    val steps = 28
    for (i in 0..steps) {
        val p = proj(quadBezier(i.toFloat() / steps))
        if (i == 0) path.moveTo(p.sx, p.sy) else path.lineTo(p.sx, p.sy)
    }
    drawPath(
        path = path,
        color = accent.copy(alpha = 0.52f),
        style = Stroke(
            width = 3.2f,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), phase = -progress * 48f),
        ),
    )

    // Animated comet head sliding along the optimal kick trajectory
    val headPos = proj(quadBezier(progress))
    val glowR = max(10f, unitScale * 0.065f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, accent.copy(alpha = 0.85f), Color.Transparent),
            center = Offset(headPos.sx, headPos.sy),
            radius = glowR,
        ),
        radius = glowR,
        center = Offset(headPos.sx, headPos.sy),
    )
}

private fun findTappedZone(
    tap: Offset,
    zones: List<BodyTargetZone>,
    width: Float,
    height: Float,
    yawDeg: Float,
    pitchDeg: Float,
    zoom: Float,
    maxHitRadiusPx: Float,
): BodyTargetZone? {
    val cx = width * 0.5f
    val cy = height * 0.515f
    val unitScale = min(width, height) * 0.43f * zoom
    val camDist = 3.25f

    val yawRad = Math.toRadians(yawDeg.toDouble()).toFloat()
    val pitchRad = Math.toRadians(pitchDeg.toDouble()).toFloat()
    val cyw = cos(yawRad)
    val syw = sin(yawRad)
    val cp = cos(pitchRad)
    val sp = sin(pitchRad)

    var bestZone: BodyTargetZone? = null
    var bestScore = Float.MAX_VALUE

    zones.forEach { zone ->
        val rx = zone.x * cyw + zone.z * syw
        val rz = -zone.x * syw + zone.z * cyw
        val ry = zone.y * cp - rz * sp
        val fz = zone.y * sp + rz * cp
        val persp = camDist / max(0.85f, camDist - fz)
        val sx = cx + rx * unitScale * persp
        val sy = cy - ry * unitScale * persp

        val dist = hypot(tap.x - sx, tap.y - sy)
        if (dist <= maxHitRadiusPx) {
            // Bias slightly toward front-facing zones when overlapping
            val depthPenalty = if (fz >= 0f) 0f else 14f
            val score = dist + depthPenalty
            if (score < bestScore) {
                bestScore = score
                bestZone = zone
            }
        }
    }
    return bestZone
}

private fun shadeColor(color: Color, factor: Float): Color {
    return Color(
        red = (color.red * factor).coerceIn(0f, 1f),
        green = (color.green * factor).coerceIn(0f, 1f),
        blue = (color.blue * factor).coerceIn(0f, 1f),
        alpha = color.alpha,
    )
}
