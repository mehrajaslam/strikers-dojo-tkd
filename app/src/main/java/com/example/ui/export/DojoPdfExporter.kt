package com.example.ui.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.BeltRankStatus
import com.example.data.BeltRoadmapNode
import com.example.data.BeltRoadmapSummary
import com.example.data.UserProfile
import com.example.data.WorkoutLogDoc
import com.example.data.formatDurationColon
import com.example.data.formatDurationCompact
import com.example.ui.screens.ShareableWorkoutSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DojoPdfReportData(
    val athleteName: String,
    val activeBeltName: String,
    val activeBeltColorHex: Long,
    val streakDays: Int,
    val totalMinutesTrained: Long,
    val totalExercisesCompleted: Long,
    val roadmapSummary: BeltRoadmapSummary,
    val workoutLogs: List<WorkoutLogDoc>,
    val featuredSummary: ShareableWorkoutSummary? = null,
) {
    companion object {
        fun fromState(
            profile: UserProfile?,
            activeBeltName: String,
            activeBeltColorHex: Long,
            roadmapSummary: BeltRoadmapSummary,
            workoutLogs: List<WorkoutLogDoc>,
            featuredSummary: ShareableWorkoutSummary? = null,
        ): DojoPdfReportData = DojoPdfReportData(
            athleteName = profile?.displayName?.ifBlank { "Dojo Athlete" } ?: "Dojo Athlete",
            activeBeltName = activeBeltName,
            activeBeltColorHex = activeBeltColorHex,
            streakDays = (profile?.streakDays ?: 0L).toInt(),
            totalMinutesTrained = profile?.totalMinutesTrained ?: 0L,
            totalExercisesCompleted = profile?.totalExercisesCompleted ?: 0L,
            roadmapSummary = roadmapSummary,
            workoutLogs = workoutLogs,
            featuredSummary = featuredSummary,
        )
    }
}

object DojoPdfExporter {

    // Standard A4 portrait at 72 DPI
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 32f
    private const val CONTENT_W = PAGE_W - MARGIN * 2f

    // Brand palette (matches Theme.kt / Color.kt)
    private val COLOR_NAVY = Color.rgb(11, 21, 40)
    private val COLOR_SLATE = Color.rgb(21, 34, 56)
    private val COLOR_COBALT = Color.rgb(14, 165, 233)
    private val COLOR_CRIMSON = Color.rgb(225, 29, 72)
    private val COLOR_GOLD = Color.rgb(245, 158, 11)
    private val COLOR_EMERALD = Color.rgb(16, 185, 129)
    private val COLOR_SURFACE = Color.rgb(248, 250, 252)
    private val COLOR_CARD = Color.rgb(255, 255, 255)
    private val COLOR_BORDER = Color.rgb(214, 224, 236)
    private val COLOR_TEXT_DARK = Color.rgb(11, 21, 40)
    private val COLOR_TEXT_MUTED = Color.rgb(82, 99, 122)

    suspend fun generateAndShareReport(
        context: Context,
        report: DojoPdfReportData,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val file = writePdfToCache(context, report)
            withContext(Dispatchers.Main) {
                sharePdfFile(context, file, report)
            }
            file
        }.onFailure { err ->
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    context,
                    "Could not export PDF: ${err.message ?: "Unknown error"}",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    fun writePdfToCache(context: Context, report: DojoPdfReportData): File {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        // Clean old generated reports to keep cache tidy
        reportsDir.listFiles()?.forEach { old ->
            if (old.isFile && old.name.endsWith(".pdf")) {
                old.delete()
            }
        }
        val safeDate = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val outFile = File(reportsDir, "Strikers_Dojo_Report_$safeDate.pdf")

        val pdf = PdfDocument()
        try {
            // Page 1: Header + Workout Summary + Belt Progression Chart + Recent Sessions
            val page1Info = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create()
            val page1 = pdf.startPage(page1Info)
            drawPageOne(page1.canvas, report)
            pdf.finishPage(page1)

            // Page 2: Detailed Rank-by-Rank Belt Roadmap & Milestone Requirements
            val page2Info = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 2).create()
            val page2 = pdf.startPage(page2Info)
            drawPageTwo(page2.canvas, report)
            pdf.finishPage(page2)

            FileOutputStream(outFile).use { stream ->
                pdf.writeTo(stream)
            }
        } finally {
            pdf.close()
        }
        return outFile
    }

    private fun sharePdfFile(context: Context, file: File, report: DojoPdfReportData) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val title = report.featuredSummary?.title?.let { "Strikers Dojo PDF · $it" }
            ?: "Strikers Dojo Tkd · Progress & Belt Roadmap"
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(
                Intent.EXTRA_TEXT,
                "Attached is my Strikers Dojo Tkd training summary and belt progression roadmap PDF report.",
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, "Export PDF Report").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    }

    private fun drawPageOne(canvas: Canvas, report: DojoPdfReportData) {
        val bgPaint = paintFill(COLOR_SURFACE)
        canvas.drawRect(0f, 0f, PAGE_W.toFloat(), PAGE_H.toFloat(), bgPaint)

        val dateLabel = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date())

        // 1. Hero Header Band
        val headerH = 122f
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, PAGE_W.toFloat(), headerH,
                intArrayOf(COLOR_NAVY, COLOR_SLATE, Color.rgb(14, 42, 71)),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, PAGE_W.toFloat(), headerH, headerPaint)
        // Accent bottom strip
        val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, PAGE_W.toFloat(), 0f,
                intArrayOf(COLOR_COBALT, COLOR_GOLD, COLOR_CRIMSON),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, headerH - 4f, PAGE_W.toFloat(), headerH, stripePaint)

        // Taegeuk badge
        drawTaegeukBadge(canvas, cx = MARGIN + 22f, cy = 44f, radius = 19f)

        canvas.drawText(
            "STRIKERS DOJO TKD",
            MARGIN + 52f,
            39f,
            paintText(Color.WHITE, 12f, bold = true),
        )
        canvas.drawText(
            "Workout Summary & Belt Roadmap Report",
            MARGIN + 52f,
            62f,
            paintText(Color.WHITE, 18f, bold = true),
        )
        canvas.drawText(
            "Athlete: ${report.athleteName}  ·  Active Rank: ${report.activeBeltName}  ·  $dateLabel",
            MARGIN + 52f,
            84f,
            paintText(Color.rgb(203, 213, 225), 10.5f, bold = false),
        )

        // Overall Journey Pill on top right
        val journeyRect = RectF(PAGE_W - MARGIN - 110f, 24f, PAGE_W - MARGIN, 96f)
        canvas.drawRoundRect(journeyRect, 14f, 14f, paintFill(Color.argb(65, 14, 165, 233)))
        canvas.drawRoundRect(journeyRect, 14f, 14f, paintStroke(COLOR_COBALT, 1.2f))
        drawCenteredText(
            canvas,
            "${report.roadmapSummary.overallJourneyPercent}%",
            journeyRect.centerX(),
            journeyRect.top + 38f,
            paintText(Color.WHITE, 23f, bold = true, mono = true),
        )
        drawCenteredText(
            canvas,
            "BLACK BELT JOURNEY",
            journeyRect.centerX(),
            journeyRect.top + 55f,
            paintText(Color.rgb(186, 230, 253), 7.2f, bold = true),
        )

        var y = headerH + 20f

        // 2. Featured Completed Workout Summary Card (if exported from a completed session)
        val featured = report.featuredSummary
        if (featured != null) {
            val cardH = 122f
            val cardRect = RectF(MARGIN, y, PAGE_W - MARGIN, y + cardH)
            canvas.drawRoundRect(cardRect, 14f, 14f, paintFill(COLOR_CARD))
            canvas.drawRoundRect(cardRect, 14f, 14f, paintStroke(COLOR_CRIMSON, 1.4f))

            // Left accent bar
            canvas.drawRoundRect(
                RectF(MARGIN, y, MARGIN + 6f, y + cardH),
                4f, 4f,
                paintFill(COLOR_CRIMSON),
            )

            canvas.drawText(
                "FEATURED COMPLETED SESSION",
                MARGIN + 18f,
                y + 22f,
                paintText(COLOR_CRIMSON, 8.5f, bold = true),
            )
            canvas.drawText(
                featured.title.take(42),
                MARGIN + 18f,
                y + 44f,
                paintText(COLOR_TEXT_DARK, 16f, bold = true),
            )
            canvas.drawText(
                "${featured.beltName}  ·  ${featured.subtitle}",
                MARGIN + 18f,
                y + 60f,
                paintText(COLOR_TEXT_MUTED, 10f),
            )

            val statY = y + 72f
            val statW = (CONTENT_W - 36f - 24f) / 4f
            val stats = listOf(
                Triple("DURATION", formatDurationColon(featured.durationSeconds), COLOR_COBALT),
                Triple("MOVES", "${featured.exercisesCompleted}", COLOR_TEXT_DARK),
                Triple("REPS", "${featured.repsCompleted}", COLOR_EMERALD),
                Triple(
                    "EST. BURN",
                    if (featured.estimatedCalories > 0) "~${featured.estimatedCalories} kcal" else "—",
                    COLOR_GOLD,
                ),
            )
            stats.forEachIndexed { idx, (label, value, color) ->
                val sx = MARGIN + 18f + idx * (statW + 8f)
                val sr = RectF(sx, statY, sx + statW, statY + 38f)
                canvas.drawRoundRect(sr, 8f, 8f, paintFill(COLOR_SURFACE))
                canvas.drawText(label, sx + 8f, statY + 13f, paintText(COLOR_TEXT_MUTED, 7f, bold = true))
                canvas.drawText(value, sx + 8f, statY + 29f, paintText(color, 12f, bold = true, mono = true))
            }

            y += cardH + 16f
        }

        // 3. Overall Training KPI Strip (4 tiles)
        val kpiGap = 10f
        val kpiW = (CONTENT_W - kpiGap * 3f) / 4f
        val kpiH = 62f
        val kpis = listOf(
            Triple("STREAK", "${report.streakDays}d", COLOR_CRIMSON),
            Triple("MINUTES TRAINED", "${report.totalMinutesTrained}m", COLOR_COBALT),
            Triple("EXERCISES DONE", "${report.totalExercisesCompleted}", COLOR_GOLD),
            Triple(
                "DAYS COMPLETED",
                "${report.roadmapSummary.totalDaysCompleted}/${report.roadmapSummary.totalDaysAllBelts}",
                COLOR_EMERALD,
            ),
        )
        kpis.forEachIndexed { i, (label, value, accent) ->
            val left = MARGIN + i * (kpiW + kpiGap)
            val rect = RectF(left, y, left + kpiW, y + kpiH)
            canvas.drawRoundRect(rect, 12f, 12f, paintFill(COLOR_CARD))
            canvas.drawRoundRect(rect, 12f, 12f, paintStroke(COLOR_BORDER, 1f))
            // Top accent pill
            canvas.drawRoundRect(
                RectF(left + 12f, y + 10f, left + 34f, y + 14f),
                2f, 2f,
                paintFill(accent),
            )
            canvas.drawText(value, left + 12f, y + 36f, paintText(COLOR_TEXT_DARK, 17f, bold = true, mono = true))
            canvas.drawText(label, left + 12f, y + 51f, paintText(COLOR_TEXT_MUTED, 7.2f, bold = true))
        }
        y += kpiH + 18f

        // 4. Belt Progression Bar Chart Card
        val chartCardH = 228f
        val chartRect = RectF(MARGIN, y, PAGE_W - MARGIN, y + chartCardH)
        canvas.drawRoundRect(chartRect, 16f, 16f, paintFill(COLOR_NAVY))
        canvas.drawText(
            "BELT PROGRESSION GRAPH  (WHITE → BLACK I)",
            MARGIN + 18f,
            y + 24f,
            paintText(COLOR_COBALT, 8.8f, bold = true),
        )
        canvas.drawText(
            "${report.roadmapSummary.masteredCount}/6 Mastered  ·  ${report.roadmapSummary.examsPassedCount}/6 Exams Passed  ·  ${report.roadmapSummary.poomsaePracticedCount}/6 Forms Done",
            MARGIN + 18f,
            y + 40f,
            paintText(Color.rgb(180, 194, 212), 9f),
        )

        val plotLeft = MARGIN + 44f
        val plotRight = PAGE_W - MARGIN - 20f
        val plotTop = y + 60f
        val plotBottom = y + chartCardH - 42f
        val plotW = plotRight - plotLeft
        val plotH = plotBottom - plotTop

        // Gridlines + axis ticks
        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
            pathEffect = DashPathEffect(floatArrayOf(4f, 4f), 0f)
        }
        listOf(0, 25, 50, 75, 100).forEach { tick ->
            val ty = plotBottom - (tick / 100f) * plotH
            dashPaint.color = if (tick == 75) Color.argb(130, 245, 158, 11) else Color.argb(45, 255, 255, 255)
            canvas.drawLine(plotLeft, ty, plotRight, ty, dashPaint)
            canvas.drawText(
                "$tick%",
                MARGIN + 14f,
                ty + 3f,
                paintText(Color.rgb(148, 163, 184), 7.8f, mono = true),
            )
        }

        // Belt Bars
        val nodes = report.roadmapSummary.nodes
        val slotW = if (nodes.isNotEmpty()) plotW / nodes.size else plotW
        val barW = (slotW * 0.52f).coerceAtMost(42f)
        nodes.forEachIndexed { idx, node ->
            val cx = plotLeft + slotW * idx + slotW / 2f
            val bx = cx - barW / 2f
            val trackRect = RectF(bx, plotTop, bx + barW, plotBottom)
            canvas.drawRoundRect(trackRect, 7f, 7f, paintFill(Color.argb(28, 255, 255, 255)))

            val frac = (node.overallPercent / 100f).coerceIn(0f, 1f)
            val fillH = (frac * plotH).coerceAtLeast(if (node.overallPercent > 0) 5f else 0f)
            val fillColor = beltAccentColor(node.belt.accentColorHex)
            if (fillH > 0f) {
                val fillTop = plotBottom - fillH
                val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        bx, fillTop, bx, plotBottom,
                        intArrayOf(fillColor, Color.argb(145, Color.red(fillColor), Color.green(fillColor), Color.blue(fillColor))),
                        null,
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRoundRect(RectF(bx, fillTop, bx + barW, plotBottom), 7f, 7f, barPaint)
            }

            // Percentage above bar
            drawCenteredText(
                canvas,
                "${node.overallPercent}%",
                cx,
                (plotBottom - fillH - 5f).coerceAtLeast(plotTop - 2f),
                paintText(Color.WHITE, 9f, bold = true, mono = true),
            )

            // Belt swatch & label under X axis
            val swatchRect = RectF(cx - 12f, plotBottom + 8f, cx + 12f, plotBottom + 14f)
            canvas.drawRoundRect(swatchRect, 3f, 3f, paintFill(beltAccentColor(node.belt.beltColorHex)))
            canvas.drawRoundRect(swatchRect, 3f, 3f, paintStroke(Color.argb(120, 255, 255, 255), 0.7f))

            drawCenteredText(
                canvas,
                node.belt.name.replace(" Belt", "").replace(" I", ""),
                cx,
                plotBottom + 27f,
                paintText(Color.rgb(226, 232, 240), 8.2f, bold = node.isActiveBelt),
            )
        }

        // Legend at bottom of chart card
        val legendY = y + chartCardH - 12f
        drawLegendDot(canvas, MARGIN + 18f, legendY - 3f, COLOR_COBALT, "60% Training Days")
        drawLegendDot(canvas, MARGIN + 130f, legendY - 3f, COLOR_GOLD, "25% Promotion Exam (75% line)")
        drawLegendDot(canvas, MARGIN + 292f, legendY - 3f, COLOR_EMERALD, "15% Poomsae Form")

        y += chartCardH + 18f

        // 5. Recent Sessions Table
        canvas.drawText(
            "RECENT WORKOUT HISTORY",
            MARGIN,
            y + 12f,
            paintText(COLOR_TEXT_DARK, 11f, bold = true),
        )
        y += 20f

        val maxRows = ((PAGE_H - 46f - y - 26f) / 26f).toInt().coerceIn(0, 7)
        val tableHeaderRect = RectF(MARGIN, y, PAGE_W - MARGIN, y + 24f)
        canvas.drawRoundRect(tableHeaderRect, 6f, 6f, paintFill(Color.rgb(226, 232, 240)))
        canvas.drawText("SESSION", MARGIN + 10f, y + 15.5f, paintText(COLOR_TEXT_DARK, 8f, bold = true))
        canvas.drawText("BELT", MARGIN + 280f, y + 15.5f, paintText(COLOR_TEXT_DARK, 8f, bold = true))
        canvas.drawText("REPS", MARGIN + 380f, y + 15.5f, paintText(COLOR_TEXT_DARK, 8f, bold = true))
        canvas.drawText("DURATION", MARGIN + 448f, y + 15.5f, paintText(COLOR_TEXT_DARK, 8f, bold = true))
        y += 26f

        val visibleLogs = report.workoutLogs.take(maxRows)
        if (visibleLogs.isEmpty()) {
            val emptyRect = RectF(MARGIN, y, PAGE_W - MARGIN, y + 36f)
            canvas.drawRoundRect(emptyRect, 8f, 8f, paintFill(COLOR_CARD))
            canvas.drawRoundRect(emptyRect, 8f, 8f, paintStroke(COLOR_BORDER, 0.8f))
            drawCenteredText(
                canvas,
                "Complete your first workout or custom routine to populate session history.",
                emptyRect.centerX(),
                emptyRect.centerY() + 3f,
                paintText(COLOR_TEXT_MUTED, 9.2f),
            )
        } else {
            visibleLogs.forEachIndexed { idx, log ->
                val rowBg = if (idx % 2 == 0) COLOR_CARD else Color.rgb(244, 247, 251)
                val rowRect = RectF(MARGIN, y, PAGE_W - MARGIN, y + 24f)
                canvas.drawRect(rowRect, paintFill(rowBg))
                canvas.drawLine(MARGIN, y + 24f, PAGE_W - MARGIN, y + 24f, paintStroke(COLOR_BORDER, 0.5f))

                canvas.drawText(
                    log.sessionTitle.take(40),
                    MARGIN + 10f,
                    y + 15.5f,
                    paintText(COLOR_TEXT_DARK, 8.8f, bold = true),
                )
                canvas.drawText(
                    log.beltId.replaceFirstChar { it.uppercase() },
                    MARGIN + 280f,
                    y + 15.5f,
                    paintText(COLOR_TEXT_MUTED, 8.5f),
                )
                canvas.drawText(
                    "${log.repsCompleted}",
                    MARGIN + 380f,
                    y + 15.5f,
                    paintText(COLOR_TEXT_DARK, 8.5f, mono = true),
                )
                canvas.drawText(
                    formatDurationCompact(log.durationSeconds.toInt()),
                    MARGIN + 448f,
                    y + 15.5f,
                    paintText(COLOR_COBALT, 8.5f, bold = true, mono = true),
                )
                y += 24f
            }
        }

        drawFooter(canvas, "Strikers Dojo Tkd  ·  Offline Local Device Report  ·  Page 1 of 2")
    }

    private fun drawPageTwo(canvas: Canvas, report: DojoPdfReportData) {
        canvas.drawRect(0f, 0f, PAGE_W.toFloat(), PAGE_H.toFloat(), paintFill(COLOR_SURFACE))

        // Compact header band
        val headerH = 74f
        canvas.drawRect(0f, 0f, PAGE_W.toFloat(), headerH, paintFill(COLOR_NAVY))
        canvas.drawRect(0f, headerH - 3f, PAGE_W.toFloat(), headerH, paintFill(COLOR_GOLD))
        drawTaegeukBadge(canvas, cx = MARGIN + 15f, cy = 36f, radius = 14f)
        canvas.drawText(
            "BELT ROADMAP & MILESTONE REQUIREMENTS",
            MARGIN + 38f,
            34f,
            paintText(Color.WHITE, 14f, bold = true),
        )
        canvas.drawText(
            "${report.athleteName}  ·  ${report.roadmapSummary.overallJourneyPercent}% Overall Progress toward Black I Belt",
            MARGIN + 38f,
            51f,
            paintText(Color.rgb(203, 213, 225), 9.5f),
        )

        var y = headerH + 18f
        val cardGap = 11f
        val availableH = PAGE_H - y - 40f - cardGap * 5f
        val cardH = (availableH / 6f).coerceIn(96f, 114f)

        report.roadmapSummary.nodes.forEach { node ->
            drawBeltMilestoneCard(canvas, node, MARGIN, y, CONTENT_W, cardH)
            y += cardH + cardGap
        }

        drawFooter(canvas, "Strikers Dojo Tkd  ·  Complete all milestones to master each rank  ·  Page 2 of 2")
    }

    private fun drawBeltMilestoneCard(
        canvas: Canvas,
        node: BeltRoadmapNode,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
    ) {
        val accent = beltAccentColor(node.belt.accentColorHex)
        val statusColor = when (node.status) {
            BeltRankStatus.MASTERED -> COLOR_EMERALD
            BeltRankStatus.ACTIVE -> COLOR_CRIMSON
            BeltRankStatus.IN_PROGRESS -> accent
            BeltRankStatus.UPCOMING -> COLOR_TEXT_MUTED
        }

        val card = RectF(left, top, left + width, top + height)
        canvas.drawRoundRect(card, 12f, 12f, paintFill(COLOR_CARD))
        canvas.drawRoundRect(
            card, 12f, 12f,
            paintStroke(if (node.isActiveBelt) accent else COLOR_BORDER, if (node.isActiveBelt) 1.5f else 0.9f),
        )
        // Left color stripe
        canvas.drawRoundRect(RectF(left, top, left + 6f, top + height), 3f, 3f, paintFill(accent))

        // Swatch + Title + Status Badge + %
        val swatch = RectF(left + 16f, top + 14f, left + 38f, top + 24f)
        canvas.drawRoundRect(swatch, 3f, 3f, paintFill(beltAccentColor(node.belt.beltColorHex)))
        canvas.drawRoundRect(swatch, 3f, 3f, paintStroke(COLOR_TEXT_MUTED, 0.8f))

        canvas.drawText(
            node.belt.name,
            left + 46f,
            top + 23f,
            paintText(COLOR_TEXT_DARK, 12.5f, bold = true),
        )
        canvas.drawText(
            "${node.belt.rankLabel}  ·  ${node.poomsae.title}",
            left + 46f,
            top + 35f,
            paintText(COLOR_TEXT_MUTED, 8.2f),
        )

        // Status badge pill
        val statusText = node.status.label
        val sPaint = paintText(statusColor, 7f, bold = true)
        val sw = sPaint.measureText(statusText) + 12f
        val sRect = RectF(left + width - 66f - sw, top + 12f, left + width - 66f, top + 26f)
        canvas.drawRoundRect(sRect, 7f, 7f, paintFill(Color.argb(30, Color.red(statusColor), Color.green(statusColor), Color.blue(statusColor))))
        drawCenteredText(canvas, statusText, sRect.centerX(), sRect.centerY() + 2.5f, sPaint)

        // Percentage top right
        canvas.drawText(
            "${node.overallPercent}%",
            left + width - 54f,
            top + 25f,
            paintText(statusColor, 14f, bold = true, mono = true),
        )

        // Progress bar + weighted breakdown
        val barTop = top + 43f
        val barW = width - 32f
        canvas.drawRoundRect(RectF(left + 16f, barTop, left + 16f + barW, barTop + 6f), 3f, 3f, paintFill(Color.rgb(226, 232, 240)))
        val dW = (node.daysPoints / 100f).coerceIn(0f, 1f) * barW
        val eW = (node.examPoints / 100f).coerceIn(0f, 1f) * barW
        val pW = (node.poomsaePoints / 100f).coerceIn(0f, 1f) * barW
        var cursor = left + 16f
        if (dW > 0f) {
            canvas.drawRect(cursor, barTop, cursor + dW, barTop + 6f, paintFill(COLOR_COBALT))
            cursor += dW
        }
        if (eW > 0f) {
            canvas.drawRect(cursor, barTop, cursor + eW, barTop + 6f, paintFill(COLOR_GOLD))
            cursor += eW
        }
        if (pW > 0f) {
            canvas.drawRect(cursor, barTop, cursor + pW, barTop + 6f, paintFill(COLOR_EMERALD))
        }

        // 2x2 Milestone checklist grid
        val colW = (width - 36f) / 2f
        node.milestones.take(4).forEachIndexed { idx, milestone ->
            val col = idx % 2
            val row = idx / 2
            val mx = left + 16f + col * (colW + 6f)
            val my = top + 60f + row * 22f

            val dotColor = if (milestone.isCompleted) COLOR_EMERALD else COLOR_TEXT_MUTED
            if (milestone.isCompleted) {
                canvas.drawCircle(mx + 5f, my + 2f, 5f, paintFill(COLOR_EMERALD))
                val checkPaint = paintStroke(Color.WHITE, 1.3f)
                canvas.drawLine(mx + 2.6f, my + 2.1f, mx + 4.4f, my + 3.9f, checkPaint)
                canvas.drawLine(mx + 4.4f, my + 3.9f, mx + 7.5f, my + 0.4f, checkPaint)
            } else {
                canvas.drawCircle(mx + 5f, my + 2f, 4.5f, paintStroke(dotColor, 1f))
            }

            canvas.drawText(
                milestone.title.take(36),
                mx + 14f,
                my + 1.5f,
                paintText(if (milestone.isCompleted) COLOR_TEXT_DARK else COLOR_TEXT_DARK, 7.8f, bold = true),
            )
            canvas.drawText(
                milestone.progressLabel,
                mx + 14f,
                my + 10.5f,
                paintText(dotColor, 7f, bold = false, mono = true),
            )
        }
    }

    private fun drawTaegeukBadge(canvas: Canvas, cx: Float, cy: Float, radius: Float) {
        val oval = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
        canvas.drawArc(oval, 180f, 180f, true, paintFill(COLOR_CRIMSON))
        canvas.drawArc(oval, 0f, 180f, true, paintFill(COLOR_COBALT))
        canvas.drawCircle(cx - radius * 0.5f, cy, radius * 0.5f, paintFill(COLOR_CRIMSON))
        canvas.drawCircle(cx + radius * 0.5f, cy, radius * 0.5f, paintFill(COLOR_COBALT))
        canvas.drawCircle(cx, cy, radius, paintStroke(Color.WHITE, 1.5f))
    }

    private fun drawLegendDot(canvas: Canvas, x: Float, y: Float, color: Int, text: String) {
        canvas.drawCircle(x + 3.5f, y, 3.5f, paintFill(color))
        canvas.drawText(text, x + 11f, y + 3f, paintText(Color.rgb(203, 213, 225), 7.6f))
    }

    private fun drawFooter(canvas: Canvas, text: String) {
        canvas.drawLine(MARGIN, PAGE_H - 30f, PAGE_W - MARGIN, PAGE_H - 30f, paintStroke(COLOR_BORDER, 0.7f))
        drawCenteredText(
            canvas,
            text,
            PAGE_W / 2f,
            PAGE_H - 16f,
            paintText(COLOR_TEXT_MUTED, 8f),
        )
    }

    private fun drawCenteredText(canvas: Canvas, text: String, cx: Float, baselineY: Float, paint: Paint) {
        val w = paint.measureText(text)
        canvas.drawText(text, cx - w / 2f, baselineY, paint)
    }

    private fun beltAccentColor(hex: Long): Int = (hex and 0xFFFFFFFFL).toInt()

    private fun paintFill(color: Int): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        this.color = color
    }

    private fun paintStroke(color: Int, width: Float): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = width
        this.color = color
        strokeCap = Paint.Cap.ROUND
    }

    private fun paintText(
        color: Int,
        size: Float,
        bold: Boolean = false,
        mono: Boolean = false,
    ): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        typeface = when {
            mono && bold -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            mono -> Typeface.MONOSPACE
            bold -> Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            else -> Typeface.DEFAULT
        }
    }
}
