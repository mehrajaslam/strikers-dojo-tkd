package com.example.data

import java.util.Calendar
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Local persisted personal bests and study mastery for advanced dojo features.
 */
data class AdvancedDojoStats(
    val bestReactionMs: Int = 0,
    val bestComboStreak: Int = 0,
    val totalReactionDrills: Int = 0,
    val masteredTermIds: Set<String> = emptySet(),
    val bestPeakG: Float = 0f,
    val bestStrikeSpeedKmh: Float = 0f,
    val bestPowerScore: Int = 0,
    val totalBagStrikes: Int = 0,
)

/**
 * WT-style sparring timer & electronic scoreboard presets.
 */
data class SparringPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val roundSeconds: Int,
    val restSeconds: Int,
    val totalRounds: Int,
)

object SparringPresets {
    val presets: List<SparringPreset> = listOf(
        SparringPreset(
            id = "wt_senior",
            title = "WT Senior",
            subtitle = "3 × 2:00 · 1m rest",
            roundSeconds = 120,
            restSeconds = 60,
            totalRounds = 3,
        ),
        SparringPreset(
            id = "wt_cadet",
            title = "Cadet / Junior",
            subtitle = "3 × 1:30 · 45s rest",
            roundSeconds = 90,
            restSeconds = 45,
            totalRounds = 3,
        ),
        SparringPreset(
            id = "heavy_bag",
            title = "Heavy Bag",
            subtitle = "3 × 3:00 · 1m rest",
            roundSeconds = 180,
            restSeconds = 60,
            totalRounds = 3,
        ),
        SparringPreset(
            id = "bag_hiit",
            title = "Bag HIIT",
            subtitle = "5 × 2:00 · 30s rest",
            roundSeconds = 120,
            restSeconds = 30,
            totalRounds = 5,
        ),
        SparringPreset(
            id = "blitz",
            title = "Blitz HIIT",
            subtitle = "5 × 1:00 · 30s rest",
            roundSeconds = 60,
            restSeconds = 30,
            totalRounds = 5,
        ),
        SparringPreset(
            id = "sparring_sprint",
            title = "Quick Round",
            subtitle = "2 × 0:45 · 20s rest",
            roundSeconds = 45,
            restSeconds = 20,
            totalRounds = 2,
        ),
    )
}

/**
 * Reaction drill mode definitions for the interactive Reflex Strike Coach.
 */
enum class ReactionMode(val label: String, val subtitle: String, val categories: Set<ExerciseCategory>) {
    KICKS("Kicks Only", "Fast snapping & power kicks", setOf(ExerciseCategory.KICKS)),
    COMBAT("Hands & Kicks", "Full striking exchange", setOf(ExerciseCategory.KICKS, ExerciseCategory.PUNCHES, ExerciseCategory.STRIKES)),
    DEFENSE("Counter & Block", "Blocks plus quick counters", setOf(ExerciseCategory.BLOCKS, ExerciseCategory.KICKS, ExerciseCategory.PUNCHES)),
    ALL("Black Belt Mix", "Complete reactive curriculum", ExerciseCategory.entries.toSet()),
}

enum class ReactionPace(val label: String, val minDelayMs: Int, val maxDelayMs: Int, val windowMs: Int) {
    EASY("Easy", 1900, 2900, 2600),
    PRO("Pro", 1250, 2150, 1950),
    CHAMP("Champ", 850, 1550, 1450),
}

/**
 * Achievement badges unlocked automatically from real local training history.
 */
data class DojoBadge(
    val id: String,
    val title: String,
    val subtitle: String,
    val progressLabel: String,
    val progressFraction: Float,
    val unlocked: Boolean,
    val accentHex: Long,
)

data class HeatmapDayCell(
    val epochDay: Long,
    val label: String,
    val sessions: Int,
    val minutes: Int,
    val calories: Int,
    val intensityLevel: Int, // 0..4
)

data class WeeklyVolumePoint(
    val dayShort: String,
    val minutes: Int,
    val calories: Int,
    val isToday: Boolean,
)

data class CategoryMasteryPoint(
    val category: ExerciseCategory,
    val scoreFraction: Float, // 0f..1f
    val label: String,
)

data class DojoAnalyticsSnapshot(
    val heatmapCells: List<HeatmapDayCell>,
    val weeklyVolume: List<WeeklyVolumePoint>,
    val masteryPoints: List<CategoryMasteryPoint>,
    val badges: List<DojoBadge>,
    val totalCaloriesBurned: Int,
    val totalReps: Int,
    val totalSessions: Int,
    val activeDaysLast30: Int,
    val averageSessionMinutes: Int,
    val unlockedBadgesCount: Int,
    val todayMinutes: Int,
)

object DojoAnalyticsEngine {
    private const val MILLIS_PER_DAY = 86_400_000L

    fun estimateLogCalories(log: WorkoutLogDoc): Int {
        val mins = (log.durationSeconds.coerceAtLeast(15L) / 60f)
        val met = when {
            log.sessionTitle.contains("Sparring", ignoreCase = true) -> 9.2f
            log.sessionTitle.contains("Reflex", ignoreCase = true) -> 8.8f
            log.sessionTitle.contains("Exam", ignoreCase = true) -> 6.5f
            log.sessionTitle.contains("Poomsae", ignoreCase = true) -> 6.8f
            else -> 7.4f
        }
        return (mins * (met * 70f * 3.5f / 200f)).roundToInt().coerceAtLeast(2)
    }

    fun build(
        profile: UserProfile?,
        progressMap: Map<String, DayProgressDoc>,
        workoutLogs: List<WorkoutLogDoc>,
        examResults: Map<String, BeltExamResultDoc>,
        advancedStats: AdvancedDojoStats,
        nowMillis: Long = System.currentTimeMillis(),
    ): DojoAnalyticsSnapshot {
        val todayEpochDay = localEpochDay(nowMillis)
        val logsByEpochDay = mutableMapOf<Long, MutableList<WorkoutLogDoc>>()
        var totalCalories = 0
        var totalReps = 0

        workoutLogs.forEach { log ->
            val ts = log.createdAt?.toDate()?.time ?: nowMillis
            val dayKey = localEpochDay(ts)
            logsByEpochDay.getOrPut(dayKey) { mutableListOf() }.add(log)
            totalCalories += estimateLogCalories(log)
            totalReps += log.repsCompleted.toInt()
        }

        // 12 weeks (84 days) ending today
        val totalDays = 84
        val startEpoch = todayEpochDay - (totalDays - 1)
        val monthNames = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val cal = Calendar.getInstance()
        val heatmapCells = (0 until totalDays).map { offset ->
            val epoch = startEpoch + offset
            val dayLogs = logsByEpochDay[epoch].orEmpty()
            val mins = dayLogs.sumOf { (it.durationSeconds / 60L).toInt().coerceAtLeast(if (dayLogs.isNotEmpty()) 1 else 0) }
            val kcal = dayLogs.sumOf { estimateLogCalories(it) }
            val intensity = when {
                dayLogs.isEmpty() -> 0
                mins < 10 -> 1
                mins < 20 -> 2
                mins < 35 -> 3
                else -> 4
            }
            cal.timeInMillis = epoch * MILLIS_PER_DAY + (12 * 3600_000L)
            val label = "${monthNames[cal.get(Calendar.MONTH)]} ${cal.get(Calendar.DAY_OF_MONTH)}"
            HeatmapDayCell(
                epochDay = epoch,
                label = label,
                sessions = dayLogs.size,
                minutes = mins,
                calories = kcal,
                intensityLevel = intensity,
            )
        }

        // Last 7 days volume
        val weekdayShort = arrayOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        val weeklyVolume = (6 downTo 0).map { back ->
            val epoch = todayEpochDay - back
            val dayLogs = logsByEpochDay[epoch].orEmpty()
            val mins = dayLogs.sumOf { (it.durationSeconds / 60L).toInt().coerceAtLeast(1) }
            val kcal = dayLogs.sumOf { estimateLogCalories(it) }
            cal.timeInMillis = epoch * MILLIS_PER_DAY + (12 * 3600_000L)
            WeeklyVolumePoint(
                dayShort = weekdayShort[cal.get(Calendar.DAY_OF_WEEK) - 1],
                minutes = mins,
                calories = kcal,
                isToday = back == 0,
            )
        }

        val todayMinutes = weeklyVolume.lastOrNull()?.minutes ?: 0
        val activeDaysLast30 = heatmapCells.takeLast(30).count { it.sessions > 0 }
        val avgSessionMinutes = if (workoutLogs.isNotEmpty()) {
            (workoutLogs.sumOf { it.durationSeconds } / 60.0 / workoutLogs.size).roundToInt().coerceAtLeast(1)
        } else 0

        // Mastery radar scores derived cleanly from completed belt days, logs, exams & drills
        val completedDays = progressMap.values.count { it.progressPercent >= 100L }
        val passedExams = examResults.values.count { it.passed }
        val poomsaeLogs = workoutLogs.count { it.sessionTitle.contains("Poomsae", ignoreCase = true) }
        val sparringLogs = workoutLogs.count { it.sessionTitle.contains("Sparring", ignoreCase = true) }
        val reflexLogs = max(advancedStats.totalReactionDrills, workoutLogs.count { it.sessionTitle.contains("Reflex", ignoreCase = true) })

        val baseRatio = (completedDays / 18f).coerceIn(0.08f, 1f)
        fun scoreFor(category: ExerciseCategory): Float {
            val raw = when (category) {
                ExerciseCategory.KICKS -> baseRatio * 0.72f + (totalReps / 600f) * 0.18f + (reflexLogs * 0.08f)
                ExerciseCategory.PUNCHES -> baseRatio * 0.65f + (sparringLogs * 0.14f) + (totalReps / 800f) * 0.2f
                ExerciseCategory.BLOCKS -> baseRatio * 0.62f + (poomsaeLogs * 0.12f) + (passedExams * 0.16f)
                ExerciseCategory.STRIKES -> baseRatio * 0.58f + (passedExams * 0.15f) + (reflexLogs * 0.1f)
                ExerciseCategory.STANCES -> (poomsaeLogs * 0.18f) + (completedDays / 24f) * 0.55f + (passedExams * 0.15f)
                ExerciseCategory.STRETCH -> (activeDaysLast30 / 12f) * 0.65f + baseRatio * 0.35f
            }
            return raw.coerceIn(if (workoutLogs.isEmpty() && completedDays == 0) 0.12f else 0.18f, 1f)
        }

        val masteryPoints = ExerciseCategory.entries.map { cat ->
            val frac = scoreFor(cat)
            CategoryMasteryPoint(
                category = cat,
                scoreFraction = frac,
                label = "${(frac * 100).roundToInt()}%",
            )
        }

        val streakDays = (profile?.streakDays ?: 0L).toInt()
        val masteredTerms = advancedStats.masteredTermIds.size
        val badges = listOf(
            DojoBadge(
                id = "first_kihap",
                title = "First Ki-Hap",
                subtitle = "Log your first dojo session",
                progressLabel = "${workoutLogs.size.coerceAtMost(1)}/1",
                progressFraction = (workoutLogs.size / 1f).coerceIn(0f, 1f),
                unlocked = workoutLogs.isNotEmpty(),
                accentHex = 0xFF0EA5E9,
            ),
            DojoBadge(
                id = "streak_7",
                title = "7-Day Warrior",
                subtitle = "Hold a 7-day training streak",
                progressLabel = "${streakDays.coerceAtMost(7)}/7d",
                progressFraction = (streakDays / 7f).coerceIn(0f, 1f),
                unlocked = streakDays >= 7,
                accentHex = 0xFFE11D48,
            ),
            DojoBadge(
                id = "reps_500",
                title = "Iron Kicker",
                subtitle = "Complete 500 total reps",
                progressLabel = "${totalReps.coerceAtMost(500)}/500",
                progressFraction = (totalReps / 500f).coerceIn(0f, 1f),
                unlocked = totalReps >= 500,
                accentHex = 0xFFF59E0B,
            ),
            DojoBadge(
                id = "exam_pass",
                title = "Rank Scholar",
                subtitle = "Pass a belt promotion exam",
                progressLabel = "${passedExams.coerceAtMost(1)}/1",
                progressFraction = (passedExams / 1f).coerceIn(0f, 1f),
                unlocked = passedExams >= 1,
                accentHex = 0xFF10B981,
            ),
            DojoBadge(
                id = "poomsae_3",
                title = "Form Master",
                subtitle = "Complete 3 Poomsae runs",
                progressLabel = "${poomsaeLogs.coerceAtMost(3)}/3",
                progressFraction = (poomsaeLogs / 3f).coerceIn(0f, 1f),
                unlocked = poomsaeLogs >= 3,
                accentHex = 0xFF8B5CF6,
            ),
            DojoBadge(
                id = "sparring_3",
                title = "Ring Fighter",
                subtitle = "Finish 3 sparring matches",
                progressLabel = "${sparringLogs.coerceAtMost(3)}/3",
                progressFraction = (sparringLogs / 3f).coerceIn(0f, 1f),
                unlocked = sparringLogs >= 3,
                accentHex = 0xFFEF4444,
            ),
            DojoBadge(
                id = "burn_1000",
                title = "Furnace Burn",
                subtitle = "Burn 1,000 estimated kcal",
                progressLabel = "${totalCalories.coerceAtMost(1000)}/1000",
                progressFraction = (totalCalories / 1000f).coerceIn(0f, 1f),
                unlocked = totalCalories >= 1000,
                accentHex = 0xFFF97316,
            ),
            DojoBadge(
                id = "korean_10",
                title = "Dojang Voice",
                subtitle = "Master 10 Korean terms",
                progressLabel = "${masteredTerms.coerceAtMost(10)}/10",
                progressFraction = (masteredTerms / 10f).coerceIn(0f, 1f),
                unlocked = masteredTerms >= 10,
                accentHex = 0xFF06B6D4,
            ),
        )

        return DojoAnalyticsSnapshot(
            heatmapCells = heatmapCells,
            weeklyVolume = weeklyVolume,
            masteryPoints = masteryPoints,
            badges = badges,
            totalCaloriesBurned = totalCalories,
            totalReps = totalReps,
            totalSessions = workoutLogs.size,
            activeDaysLast30 = activeDaysLast30,
            averageSessionMinutes = avgSessionMinutes,
            unlockedBadgesCount = badges.count { it.unlocked },
            todayMinutes = todayMinutes,
        )
    }

    private fun localEpochDay(millis: Long): Long {
        val offset = Calendar.getInstance().timeZone.getOffset(millis)
        return (millis + offset) / MILLIS_PER_DAY
    }
}

/**
 * Interactive Korean Taekwondo terminology flashcards and audio quiz items.
 */
enum class KoreanTermCategory(val label: String) {
    COMMANDS("Commands"),
    NUMBERS("Numbers 1–10"),
    TECHNIQUES("Techniques"),
    TENETS("5 Tenets"),
}

data class KoreanTerm(
    val id: String,
    val category: KoreanTermCategory,
    val romanized: String,
    val hangul: String,
    val english: String,
    val pronunciationTip: String,
    val usageNote: String,
)

object KoreanTermCatalog {
    val terms: List<KoreanTerm> = listOf(
        // Commands
        KoreanTerm("cmd_charyeot", KoreanTermCategory.COMMANDS, "Charyeot", "차렷", "Attention", "chah-ryut", "Feet together, fists at sides, eyes forward."),
        KoreanTerm("cmd_gyeongnye", KoreanTermCategory.COMMANDS, "Gyeongnye", "경례", "Bow", "kyung-neh", "Respectful 45° bow toward flags or instructor."),
        KoreanTerm("cmd_junbi", KoreanTermCategory.COMMANDS, "Junbi", "준비", "Ready Stance", "joon-bee", "Step left foot out, exhale while lowering fists."),
        KoreanTerm("cmd_sijak", KoreanTermCategory.COMMANDS, "Sijak", "시작", "Begin / Start", "shee-jahk", "Referee command to begin a match or Poomsae."),
        KoreanTerm("cmd_geuman", KoreanTermCategory.COMMANDS, "Geuman", "그만", "Stop / Finish", "goo-mahn", "Freeze immediately on final motion and exhale."),
        KoreanTerm("cmd_baro", KoreanTermCategory.COMMANDS, "Baro", "바로", "Return to Ready", "bah-roh", "Recover cleanly back to the starting Junbi stance."),
        KoreanTerm("cmd_kalyeo", KoreanTermCategory.COMMANDS, "Kalyeo", "갈려", "Break (Sparring)", "kahl-yuh", "Stop exchange temporarily in WT sparring."),
        KoreanTerm("cmd_gyesok", KoreanTermCategory.COMMANDS, "Gyesok", "계속", "Continue", "geh-sohk", "Resume sparring after a pause or penalty."),
        KoreanTerm("cmd_kihap", KoreanTermCategory.COMMANDS, "Ki-hap", "기합", "Spirit Shout", "kee-hahp", "Sharp exhale from the diaphragm on power strikes."),
        // Numbers 1-10
        KoreanTerm("num_1", KoreanTermCategory.NUMBERS, "Hana", "하나", "One (1)", "hah-nah", "First count in drills and warm-ups."),
        KoreanTerm("num_2", KoreanTermCategory.NUMBERS, "Dul", "둘", "Two (2)", "dool", "Second count in drills."),
        KoreanTerm("num_3", KoreanTermCategory.NUMBERS, "Set", "셋", "Three (3)", "set", "Third count in drills."),
        KoreanTerm("num_4", KoreanTermCategory.NUMBERS, "Net", "넷", "Four (4)", "net", "Fourth count in drills."),
        KoreanTerm("num_5", KoreanTermCategory.NUMBERS, "Daseot", "다섯", "Five (5)", "dah-sut", "Fifth count in drills."),
        KoreanTerm("num_6", KoreanTermCategory.NUMBERS, "Yeoseot", "여섯", "Six (6)", "yuh-sut", "Sixth count in drills."),
        KoreanTerm("num_7", KoreanTermCategory.NUMBERS, "Ilgop", "일곱", "Seven (7)", "eel-gohp", "Seventh count in drills."),
        KoreanTerm("num_8", KoreanTermCategory.NUMBERS, "Yeodeol", "여덟", "Eight (8)", "yuh-duhl", "Eighth count in drills."),
        KoreanTerm("num_9", KoreanTermCategory.NUMBERS, "Ahop", "아홉", "Nine (9)", "ah-hohp", "Ninth count in drills."),
        KoreanTerm("num_10", KoreanTermCategory.NUMBERS, "Yeol", "열", "Ten (10)", "yuhl", "Final count — shout Ki-hap on ten!"),
        // Techniques
        KoreanTerm("tech_ap_chagi", KoreanTermCategory.TECHNIQUES, "Ap Chagi", "앞차기", "Front Kick", "ahp chah-gee", "Snap the ball of the foot straight to the target."),
        KoreanTerm("tech_dollyo", KoreanTermCategory.TECHNIQUES, "Dollyo Chagi", "돌려차기", "Roundhouse Kick", "dohl-yuh chah-gee", "Pivot supporting foot 180° and strike with instep."),
        KoreanTerm("tech_yeop", KoreanTermCategory.TECHNIQUES, "Yeop Chagi", "옆차기", "Side Kick", "yup chah-gee", "Chamber high and drive the blade/heel straight out."),
        KoreanTerm("tech_dwit", KoreanTermCategory.TECHNIQUES, "Dwit Chagi", "뒷차기", "Back Kick", "dweet chah-gee", "Look over shoulder first, piston heel backward."),
        KoreanTerm("tech_naeryo", KoreanTermCategory.TECHNIQUES, "Naeryo Chagi", "내려차기", "Axe Kick", "neh-ryuh chah-gee", "Raise straight leg past head and drop heel sharply."),
        KoreanTerm("tech_arae_makgi", KoreanTermCategory.TECHNIQUES, "Arae Makgi", "아래막기", "Low Block", "ah-reh mahk-gee", "Chamber at opposite shoulder, snap down over knee."),
        KoreanTerm("tech_olgul_makgi", KoreanTermCategory.TECHNIQUES, "Olgul Makgi", "얼굴막기", "High Block", "ohl-gool mahk-gee", "Angle forearm sharply above forehead to deflect strikes."),
        KoreanTerm("tech_momtong_makgi", KoreanTermCategory.TECHNIQUES, "Momtong Makgi", "몸통막기", "Middle Block", "mohm-tohng mahk-gee", "Defend solar plexus zone with tight wrist rotation."),
        KoreanTerm("tech_sonnal", KoreanTermCategory.TECHNIQUES, "Sonnal Chigi", "손날치기", "Knife-Hand Strike", "sohn-nahl chee-gee", "Strike sharply with outer edge of open tensed hand."),
        // 5 Tenets
        KoreanTerm("tenet_yeui", KoreanTermCategory.TENETS, "Ye-ui", "예의", "Courtesy", "yeh-ee", "Respect instructors, training partners, and yourself."),
        KoreanTerm("tenet_yeomchi", KoreanTermCategory.TENETS, "Yeom-chi", "염치", "Integrity", "yuhm-chee", "Distinguish right from wrong with honest effort."),
        KoreanTerm("tenet_innae", KoreanTermCategory.TENETS, "In-nae", "인내", "Perseverance", "een-neh", "Keep pushing through tough drills and rank plateaus."),
        KoreanTerm("tenet_geukgi", KoreanTermCategory.TENETS, "Geuk-gi", "극기", "Self-Control", "gook-gee", "Master your emotions and power in every exchange."),
        KoreanTerm("tenet_baekjeol", KoreanTermCategory.TENETS, "Baek-jeol Bul-gul", "백절불굴", "Indomitable Spirit", "behk-juhl bool-gool", "Never surrender regardless of obstacle or score."),
    )

    fun byCategory(category: KoreanTermCategory?): List<KoreanTerm> =
        if (category == null) terms else terms.filter { it.category == category }
}
