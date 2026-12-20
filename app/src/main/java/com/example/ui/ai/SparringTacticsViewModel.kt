package com.example.ui.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class CounterAttackPlay(
    val name: String,
    val koreanName: String,
    val trigger: String,
    val sequence: String,
    val scoringPoints: String,
    val timingTip: String,
    val riskLevel: String,
)

data class SparringGameplan(
    val gameplanTitle: String,
    val summary: String,
    val keyDangerToAvoid: String,
    val ringControlTip: String,
    val counters: List<CounterAttackPlay>,
)

sealed interface TacticsUiState {
    data object Idle : TacticsUiState
    data object Loading : TacticsUiState
    data class Success(val plan: SparringGameplan) : TacticsUiState
    data class Error(val message: String) : TacticsUiState
}

enum class OpponentStance(val label: String, val detail: String) {
    ORTHODOX("Orthodox", "Left leg forward"),
    SOUTHPAW("Southpaw", "Right leg forward"),
    SWITCH("Switch Stance", "Alternates leads"),
    LOW_GUARD("Low Guard", "Hands low, head hunter"),
}

enum class SparringStyle(val label: String, val detail: String) {
    COUNTER_KICKER("Counter Kicker", "Waits to time your attack"),
    PRESSURE("Pressure Fighter", "Marches forward relentlessly"),
    POINT_SNIPER("Tall Point-Sniper", "Uses long lead-leg reach"),
    SPIN_SPECIALIST("Spinning Specialist", "Back & hook kick threats"),
    CUT_KICK("Cut-Kick Spam", "Disrupts entries with side kick"),
    CLINCH("Close-Range Clinch", "Jams kicks & scores punch"),
}

enum class AthleteMatchup(val label: String) {
    MATCHING("Same Stance & Height"),
    SHORTER("Shorter / Faster"),
    TALLER("Taller / Longer Reach"),
    OPEN_STANCE("Open Stance (Opposite)"),
}

class SparringTacticsViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<TacticsUiState>(TacticsUiState.Idle)
    val uiState: StateFlow<TacticsUiState> = _uiState.asStateFlow()

    private val tacticSchema = Schema.obj(
        properties = mapOf(
            "gameplanTitle" to Schema.string(description = "Short punchy title for the sparring gameplan"),
            "summary" to Schema.string(description = "2 sentence strategic overview tailored to the opponent stance and style"),
            "keyDangerToAvoid" to Schema.string(description = "The single biggest trap or scoring threat to avoid"),
            "ringControlTip" to Schema.string(description = "Practical footwork, distance, and angle advice for the ring"),
            "counters" to Schema.array(
                description = "3 to 4 high-percentage Taekwondo counter-attack plays",
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "English counter technique or combo name"),
                        "koreanName" to Schema.string(description = "Romanized Korean Taekwondo name"),
                        "trigger" to Schema.string(description = "Exact opponent tell or attack that triggers this counter"),
                        "sequence" to Schema.string(description = "Step-by-step execution sequence in 1-2 short sentences"),
                        "scoringPoints" to Schema.string(description = "WT point value such as '+2 Body', '+3 Head', '+4 Spin Body', or '+5 Spin Head'"),
                        "timingTip" to Schema.string(description = "Short coaching cue on timing or exit angle"),
                        "riskLevel" to Schema.enumeration(
                            values = listOf("Low", "Medium", "High"),
                            description = "Risk level of executing this counter",
                        ),
                    ),
                ),
            ),
        ),
    )

    private val systemPrompt = content {
        text(
            "You are an elite Olympic World Taekwondo (WT) head sparring coach. " +
                "Generate concise, legal WT-rules counter-attack tactics based strictly on the opponent's stance, style, matchup, and any custom notes. " +
                "Be practical, concrete, and authentic with Taekwondo terminology (e.g., Dollyo Chagi, Dwit Chagi, Yeop Chagi, Cut Kick, Ap Chagi, Nare Chagi, Gam-jeom awareness). " +
                "Return exactly 3 or 4 distinct counter plays."
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = tacticSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt,
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt,
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun generateGameplan(
        opponentStance: OpponentStance,
        sparringStyle: SparringStyle,
        matchup: AthleteMatchup,
        athleteBeltName: String,
        notes: String,
    ) {
        val cleanNotes = notes.trim().take(240)
        val prompt = buildString {
            appendLine("Design a World Taekwondo sparring counter-attack gameplan:")
            appendLine("- My rank: $athleteBeltName")
            appendLine("- Opponent stance: ${opponentStance.label} (${opponentStance.detail})")
            appendLine("- Opponent style: ${sparringStyle.label} (${sparringStyle.detail})")
            appendLine("- Stance/reach matchup: ${matchup.label}")
            if (cleanNotes.isNotBlank()) {
                appendLine("- Extra match notes: $cleanNotes")
            }
            appendLine("Provide actionable, realistic counters suitable for an athlete at this level.")
        }

        viewModelScope.launch {
            _uiState.value = TacticsUiState.Loading
            try {
                val rawJson = runWithFallback { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                        }
                    }
                    buffer.toString()
                }
                if (rawJson.isBlank()) {
                    _uiState.value = TacticsUiState.Error("Gemini returned an empty tactic plan. Please try again.")
                    return@launch
                }

                val parsed = parseGameplan(rawJson)
                _uiState.value = TacticsUiState.Success(parsed)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Tactic generation timed out after fallback", e)
                _uiState.value = TacticsUiState.Error("Generation timed out. Check your connection and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate sparring tactics", e)
                _uiState.value = TacticsUiState.Error(
                    e.localizedMessage ?: "Unable to generate sparring tactics right now."
                )
            }
        }
    }

    private fun parseGameplan(rawJson: String): SparringGameplan {
        val root = JSONObject(rawJson)
        val countersArr = root.getJSONArray("counters")
        val counters = buildList {
            for (i in 0 until countersArr.length()) {
                val obj = countersArr.getJSONObject(i)
                add(
                    CounterAttackPlay(
                        name = obj.getString("name"),
                        koreanName = obj.optString("koreanName", ""),
                        trigger = obj.getString("trigger"),
                        sequence = obj.getString("sequence"),
                        scoringPoints = obj.optString("scoringPoints", "+2 Body"),
                        timingTip = obj.optString("timingTip", ""),
                        riskLevel = obj.optString("riskLevel", "Medium"),
                    )
                )
            }
        }
        return SparringGameplan(
            gameplanTitle = root.getString("gameplanTitle"),
            summary = root.getString("summary"),
            keyDangerToAvoid = root.getString("keyDangerToAvoid"),
            ringControlTip = root.getString("ringControlTip"),
            counters = counters,
        )
    }

    fun reset() {
        _uiState.value = TacticsUiState.Idle
    }

    private companion object {
        const val TAG = "SparringTacticsVM"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L

        val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded",
        )
    }
}
