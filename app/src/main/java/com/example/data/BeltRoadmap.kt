package com.example.data

enum class BeltMilestoneType {
    TRAINING_DAYS,
    POOMSAE_FORM,
    TECHNIQUE_FOCUS,
    PROMOTION_EXAM,
}

data class BeltMilestone(
    val id: String,
    val type: BeltMilestoneType,
    val title: String,
    val detail: String,
    val progressLabel: String,
    val progressFraction: Float,
    val isCompleted: Boolean,
    val actionLabel: String?,
)

enum class BeltRankStatus(val label: String) {
    MASTERED("MASTERED"),
    ACTIVE("ACTIVE"),
    IN_PROGRESS("IN PROGRESS"),
    UPCOMING("UPCOMING"),
}

data class BeltRoadmapNode(
    val belt: BeltProgram,
    val shortCode: String,
    val poomsae: PoomsaePattern,
    val exam: BeltPromotionExam,
    val completedDays: Int,
    val totalDays: Int,
    val daysFraction: Float,
    val daysPoints: Float,
    val poomsaePracticed: Boolean,
    val poomsaePoints: Float,
    val examPassed: Boolean,
    val examBestScore: Int?,
    val examPoints: Float,
    val overallPercent: Int,
    val status: BeltRankStatus,
    val isActiveBelt: Boolean,
    val coreSkillsSummary: String,
    val estimatedWeeks: String,
    val milestones: List<BeltMilestone>,
)

data class BeltRoadmapSummary(
    val nodes: List<BeltRoadmapNode>,
    val overallJourneyPercent: Int,
    val masteredCount: Int,
    val activeNodeIndex: Int,
    val totalDaysCompleted: Int,
    val totalDaysAllBelts: Int,
    val examsPassedCount: Int,
    val poomsaePracticedCount: Int,
)

object BeltRoadmapBuilder {

    const val WEIGHT_DAYS = 0.60f
    const val WEIGHT_EXAM = 0.25f
    const val WEIGHT_POOMSAE = 0.15f

    private val shortCodes = mapOf(
        "white" to "W",
        "yellow" to "Y",
        "green" to "G",
        "blue" to "B",
        "red" to "R",
        "black" to "BK",
    )

    private val coreSkillsByBelt = mapOf(
        "white" to "Walking Stance, Low & High Blocks, Straight Punch & Ap Chagi",
        "yellow" to "Roundhouse Kick (Dollyo Chagi), Middle Block & Hip Pivot",
        "green" to "Side Kick (Yeop Chagi), Knife-Hand Strike & Front Stance",
        "blue" to "Crescent Kick (Bandal Chagi), Hook Punch & Combo Chains",
        "red" to "Spinning Back Kick (Dwi Chagi), Back Stance & HIIT Power",
        "black" to "Axe Kick (Naeryo Chagi), Double Side Kick & Koryo Mastery",
    )

    private val estimatedWeeksByBelt = mapOf(
        "white" to "3 wks",
        "yellow" to "3 wks",
        "green" to "4 wks",
        "blue" to "4 wks",
        "red" to "4 wks",
        "black" to "5 wks",
    )

    fun build(
        activeBeltId: String,
        progressMap: Map<String, DayProgressDoc>,
        examResults: Map<String, BeltExamResultDoc>,
        workoutLogs: List<WorkoutLogDoc>,
    ): BeltRoadmapSummary {
        val nodes = TaekwondoCatalog.belts.map { belt ->
            val poomsae = PoomsaeCatalog.patternForBelt(belt.id)
            val exam = BeltExamCatalog.examForBelt(belt.id)
            val beltDocs = progressMap.values.filter { it.beltId == belt.id }
            val completedDays = beltDocs.count { it.progressPercent >= 100L }
            val daysFraction = if (belt.totalDays > 0) {
                (beltDocs.sumOf { it.progressPercent.coerceIn(0L, 100L).toInt() } /
                    (belt.totalDays * 100f)).coerceIn(0f, 1f)
            } else 0f

            val poomsaePracticed = workoutLogs.any { log ->
                val titleLower = log.sessionTitle.lowercase()
                log.beltId == belt.id && (
                    titleLower.contains("poomsae") ||
                        titleLower.contains(poomsae.title.lowercase().substringBefore("·").trim()) ||
                        titleLower.contains("koryo") ||
                        titleLower.contains("kibon")
                    )
            }

            val examResult = examResults[belt.id]
            val examPassed = examResult?.passed == true
            val examBestScore = examResult?.combinedScorePercent
            val examFraction = when {
                examPassed -> 1f
                examBestScore != null -> (examBestScore.toFloat() / exam.passingScorePercent.coerceAtLeast(1)).coerceIn(0f, 0.9f)
                else -> 0f
            }

            val daysPoints = daysFraction * WEIGHT_DAYS * 100f
            val examPoints = examFraction * WEIGHT_EXAM * 100f
            val poomsaePoints = (if (poomsaePracticed) 1f else 0f) * WEIGHT_POOMSAE * 100f
            val overallPercent = (daysPoints + examPoints + poomsaePoints).toInt().coerceIn(0, 100)

            val isActive = belt.id == activeBeltId
            val status = when {
                overallPercent >= 100 || (completedDays >= belt.totalDays && examPassed) -> BeltRankStatus.MASTERED
                isActive -> BeltRankStatus.ACTIVE
                overallPercent > 0 || completedDays > 0 || examResult != null -> BeltRankStatus.IN_PROGRESS
                else -> BeltRankStatus.UPCOMING
            }

            val coreSkillDesc = coreSkillsByBelt[belt.id] ?: belt.description
            val daysThresholdMet = completedDays >= belt.totalDays
            val techniqueReady = daysFraction >= 0.5f || examPassed

            val milestones = listOf(
                BeltMilestone(
                    id = "${belt.id}_days",
                    type = BeltMilestoneType.TRAINING_DAYS,
                    title = "Complete ${belt.totalDays}-Day Training Plan",
                    detail = "${belt.exercisesPerDay} exercises/day · ${belt.dayDurationMinutes}m avg session",
                    progressLabel = "$completedDays/${belt.totalDays} days",
                    progressFraction = daysFraction,
                    isCompleted = daysThresholdMet,
                    actionLabel = if (daysThresholdMet) "Review" else "Train",
                ),
                BeltMilestone(
                    id = "${belt.id}_poomsae",
                    type = BeltMilestoneType.POOMSAE_FORM,
                    title = "Form: ${poomsae.title}",
                    detail = "${poomsae.koreanName} · ${poomsae.moves.size} moves · ${poomsae.trigramMeaning}",
                    progressLabel = if (poomsaePracticed) "Practiced" else "${poomsae.moves.size} moves",
                    progressFraction = if (poomsaePracticed) 1f else 0f,
                    isCompleted = poomsaePracticed,
                    actionLabel = if (poomsaePracticed) "Replay" else "Practice",
                ),
                BeltMilestone(
                    id = "${belt.id}_skills",
                    type = BeltMilestoneType.TECHNIQUE_FOCUS,
                    title = "Core Technique Mastery",
                    detail = coreSkillDesc,
                    progressLabel = when {
                        techniqueReady -> "Unlocked"
                        else -> "${(daysFraction * 200f).toInt().coerceIn(0, 99)}% to check"
                    },
                    progressFraction = (daysFraction * 2f).coerceIn(0f, 1f),
                    isCompleted = techniqueReady,
                    actionLabel = null,
                ),
                BeltMilestone(
                    id = "${belt.id}_exam",
                    type = BeltMilestoneType.PROMOTION_EXAM,
                    title = "Pass Promotion Exam (${exam.passingScorePercent}%+)",
                    detail = "${exam.questions.size} timed Qs + ${exam.techniques.size} 3D checklist skills",
                    progressLabel = when {
                        examPassed -> "Passed ${examBestScore ?: 100}%"
                        examBestScore != null -> "Best $examBestScore%"
                        else -> "Required"
                    },
                    progressFraction = examFraction,
                    isCompleted = examPassed,
                    actionLabel = if (examPassed) "Retake" else "Start Exam",
                ),
            )

            BeltRoadmapNode(
                belt = belt,
                shortCode = shortCodes[belt.id] ?: belt.name.take(1).uppercase(),
                poomsae = poomsae,
                exam = exam,
                completedDays = completedDays,
                totalDays = belt.totalDays,
                daysFraction = daysFraction,
                daysPoints = daysPoints,
                poomsaePracticed = poomsaePracticed,
                poomsaePoints = poomsaePoints,
                examPassed = examPassed,
                examBestScore = examBestScore,
                examPoints = examPoints,
                overallPercent = overallPercent,
                status = status,
                isActiveBelt = isActive,
                coreSkillsSummary = coreSkillDesc,
                estimatedWeeks = estimatedWeeksByBelt[belt.id] ?: "3 wks",
                milestones = milestones,
            )
        }

        val overallJourney = if (nodes.isNotEmpty()) {
            (nodes.sumOf { it.overallPercent } / nodes.size.toFloat()).toInt().coerceIn(0, 100)
        } else 0

        val activeIdx = nodes.indexOfFirst { it.isActiveBelt }.takeIf { it >= 0 } ?: 0

        return BeltRoadmapSummary(
            nodes = nodes,
            overallJourneyPercent = overallJourney,
            masteredCount = nodes.count { it.status == BeltRankStatus.MASTERED },
            activeNodeIndex = activeIdx,
            totalDaysCompleted = nodes.sumOf { it.completedDays },
            totalDaysAllBelts = nodes.sumOf { it.totalDays },
            examsPassedCount = nodes.count { it.examPassed },
            poomsaePracticedCount = nodes.count { it.poomsaePracticed },
        )
    }
}
