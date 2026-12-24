package com.ayoub.baclimits.data

import org.json.JSONArray
import org.json.JSONObject

// ==================== v3.0 EXAM / REVIEW / INSIGHTS / FORMULA MODELS ====================

data class ExamItemMeta(
    val index: Int,
    val seed: String,
    val technique: String,
    val subPattern: String,
    val difficulty: Int,
    val points: Double,
    val fullLimitLatex: String,
    val answerLatex: String
)

data class ExamModeInfo(
    val mode: String,
    val questionCount: Int,
    val durationSec: Int,
    val label: String
)

data class ExamPaper(
    val examId: String,
    val mode: String,
    val chapter: String,
    val date: String?,
    val title: String,
    val questionCount: Int,
    val durationSec: Int,
    val pointsTotal: Double,
    val items: List<ExamItemMeta>,
    val exercises: List<ExerciseData>,
    val modes: Map<String, ExamModeInfo> = emptyMap()
)

data class ExamAnswer(
    val index: Int,
    val isCorrect: Boolean,
    val elapsedSec: Double,
    val solutionViewed: Boolean = false
)

data class ExamTechniqueScore(
    val technique: String,
    val correct: Int,
    val total: Int,
    val pointsEarned: Double,
    val pointsTotal: Double,
    val pct: Int
)

data class ExamMistake(
    val subPattern: String,
    val technique: String,
    val missed: Int,
    val difficulty: Int,
    val answerLatex: String,
    val fullLimitLatex: String,
    val seed: String
)

data class ExamSummary(
    val examId: String,
    val mode: String,
    val chapter: String,
    val scoreOutOf20: Double,
    val scorePct: Int,
    val earnedPoints: Double,
    val totalPoints: Double,
    val correctCount: Int,
    val questionCount: Int,
    val answeredCount: Int,
    val accuracyPct: Int,
    val totalTimeSec: Double,
    val gradeCode: String,
    val gradeLabel: String,
    val verdict: String,
    val passed: Boolean,
    val perTechnique: List<ExamTechniqueScore>,
    val weakestTechnique: String?,
    val mistakes: List<ExamMistake>
)

data class ReviewItem(
    val kind: String,
    val technique: String,
    val subPattern: String,
    val masteryPct: Int,
    val overdueHours: Double,
    val priority: Double,
    val reasonCode: String,
    val suggestedDifficulty: Int
) {
    val reasonText: String
        get() = when (reasonCode) {
            "overdue_weak" -> "Overdue review — low mastery"
            "overdue" -> "Spaced-repetition review due now"
            "recent_mistake" -> "Recent mistake on this pattern"
            "weak_technique" -> "Weak technique — reinforce it"
            else -> "Review recommended"
        }
}

data class WeakTechnique(
    val technique: String,
    val masteryPct: Int,
    val recentErrors: Int
)

data class ReviewPlan(
    val chapter: String,
    val dueCount: Int,
    val queueCount: Int,
    val nextReviewInHours: Double?,
    val summary: String,
    val weakestTechnique: String?,
    val items: List<ReviewItem>,
    val weakTechniques: List<WeakTechnique>
)

data class MistakeHit(
    val subPattern: String,
    val technique: String,
    val missed: Int,
    val attempts: Int,
    val missRatePct: Int
)

data class ToolConfusion(
    val expectedTool: String,
    val chosenTool: String,
    val hits: Int
)

data class OrderConfusion(
    val firstTool: String,
    val secondTool: String,
    val hits: Int
)

data class MistakeAutopsy(
    val chapter: String,
    val topMistakes: List<MistakeHit>,
    val toolConfusions: List<ToolConfusion>,
    val orderConfusions: List<OrderConfusion>,
    val headline: String
)

data class Achievement(
    val id: String,
    val title: String,
    val desc: String,
    val icon: String,
    val unlocked: Boolean,
    val current: Int,
    val target: Int,
    val progressPct: Int
)

data class Insights(
    val xp: Int,
    val level: Int,
    val rank: String,
    val xpIntoLevel: Int,
    val xpPerLevel: Int,
    val xpToNext: Int,
    val levelProgressPct: Int,
    val achievementsUnlocked: Int,
    val achievementsTotal: Int,
    val achievements: List<Achievement>,
    val prescription: String,
    val attemptedTechniques: Int,
    val masteredTechniques: Int
)

data class FormulaItem(
    val id: String,
    val chapter: String,
    val category: String,
    val title: String,
    val latex: String,
    val note: String
)

object ExamJsonParser {

    private fun optString(obj: JSONObject, key: String, fallback: String = ""): String {
        if (!obj.has(key) || obj.isNull(key)) return fallback
        val s = obj.optString(key, fallback)
        return if (s == "null") fallback else s
    }

    private fun optDoubleOrNull(obj: JSONObject, key: String): Double? {
        if (!obj.has(key) || obj.isNull(key)) return null
        val d = obj.optDouble(key, Double.NaN)
        return if (d.isNaN()) null else d
    }

    private fun parseLocalized(obj: JSONObject?, key: String): String {
        val o = if (obj == null || obj.isNull(key)) null else obj.optJSONObject(key)
        return if (o == null) "" else optString(o, "fr", optString(o, "ar"))
    }

    fun parseExamPaper(obj: JSONObject, parseExercise: (JSONObject) -> ExerciseData): ExamPaper {
        val items = mutableListOf<ExamItemMeta>()
        val itemsArr = obj.optJSONArray("items") ?: JSONArray()
        for (i in 0 until itemsArr.length()) {
            val it = itemsArr.optJSONObject(i) ?: continue
            items.add(
                ExamItemMeta(
                    index = it.optInt("index", i),
                    seed = optString(it, "seed"),
                    technique = optString(it, "technique"),
                    subPattern = optString(it, "sub_pattern"),
                    difficulty = it.optInt("difficulty", 1),
                    points = it.optDouble("points", 2.0),
                    fullLimitLatex = optString(it, "full_limit_latex"),
                    answerLatex = optString(it, "answer_latex")
                )
            )
        }
        val exercises = mutableListOf<ExerciseData>()
        val exArr = obj.optJSONArray("exercises") ?: JSONArray()
        for (i in 0 until exArr.length()) {
            val exObj = exArr.optJSONObject(i) ?: continue
            exercises.add(parseExercise(exObj))
        }
        val modes = mutableMapOf<String, ExamModeInfo>()
        val modesObj = if (obj.isNull("modes")) null else obj.optJSONObject("modes")
        modesObj?.keys()?.forEach { key ->
            val m = modesObj.optJSONObject(key) ?: return@forEach
            modes[key] = ExamModeInfo(
                mode = key,
                questionCount = m.optInt("question_count", 5),
                durationSec = m.optInt("duration_sec", 600),
                label = optString(m, "label")
            )
        }
        val dateVal = if (obj.isNull("date")) null else optString(obj, "date").takeIf { it.isNotBlank() }
        return ExamPaper(
            examId = optString(obj, "exam_id"),
            mode = optString(obj, "mode", "bac_blanc"),
            chapter = optString(obj, "chapter", "limits"),
            date = dateVal,
            title = optString(obj, "title_fr", optString(obj, "title_ar")),
            questionCount = obj.optInt("question_count", items.size),
            durationSec = obj.optInt("duration_sec", 1200),
            pointsTotal = obj.optDouble("points_total", 20.0),
            items = items,
            exercises = exercises,
            modes = modes
        )
    }

    fun parseExamSummary(obj: JSONObject): ExamSummary {
        val perTech = mutableListOf<ExamTechniqueScore>()
        val ptArr = obj.optJSONArray("per_technique") ?: JSONArray()
        for (i in 0 until ptArr.length()) {
            val t = ptArr.optJSONObject(i) ?: continue
            perTech.add(
                ExamTechniqueScore(
                    technique = optString(t, "technique"),
                    correct = t.optInt("correct", 0),
                    total = t.optInt("total", 0),
                    pointsEarned = t.optDouble("points_earned", 0.0),
                    pointsTotal = t.optDouble("points_total", 0.0),
                    pct = t.optInt("pct", 0)
                )
            )
        }
        val mistakes = mutableListOf<ExamMistake>()
        val mArr = obj.optJSONArray("mistakes") ?: JSONArray()
        for (i in 0 until mArr.length()) {
            val m = mArr.optJSONObject(i) ?: continue
            mistakes.add(
                ExamMistake(
                    subPattern = optString(m, "sub_pattern"),
                    technique = optString(m, "technique"),
                    missed = m.optInt("missed", 1),
                    difficulty = m.optInt("difficulty", 1),
                    answerLatex = optString(m, "answer_latex"),
                    fullLimitLatex = optString(m, "full_limit_latex"),
                    seed = optString(m, "seed")
                )
            )
        }
        return ExamSummary(
            examId = optString(obj, "exam_id"),
            mode = optString(obj, "mode", "bac_blanc"),
            chapter = optString(obj, "chapter", "limits"),
            scoreOutOf20 = obj.optDouble("score_out_of_20", 0.0),
            scorePct = obj.optInt("score_pct", 0),
            earnedPoints = obj.optDouble("earned_points", 0.0),
            totalPoints = obj.optDouble("total_points", 20.0),
            correctCount = obj.optInt("correct_count", 0),
            questionCount = obj.optInt("question_count", 0),
            answeredCount = obj.optInt("answered_count", 0),
            accuracyPct = obj.optInt("accuracy_pct", 0),
            totalTimeSec = obj.optDouble("total_time_sec", 0.0),
            gradeCode = optString(obj, "grade_code", "insufficient"),
            gradeLabel = optString(obj, "grade_label"),
            verdict = parseLocalized(obj, "verdict_ar").ifBlank { parseLocalized(obj, "verdict_fr") },
            passed = obj.optBoolean("passed", false),
            perTechnique = perTech,
            weakestTechnique = if (obj.isNull("weakest_technique")) null else optString(obj, "weakest_technique").takeIf { it.isNotBlank() },
            mistakes = mistakes
        )
    }

    fun parseReviewPlan(obj: JSONObject): ReviewPlan {
        val items = mutableListOf<ReviewItem>()
        val arr = obj.optJSONArray("items") ?: JSONArray()
        for (i in 0 until arr.length()) {
            val it = arr.optJSONObject(i) ?: continue
            items.add(
                ReviewItem(
                    kind = optString(it, "kind", "technique"),
                    technique = optString(it, "technique"),
                    subPattern = optString(it, "sub_pattern"),
                    masteryPct = it.optInt("mastery_pct", 0),
                    overdueHours = it.optDouble("overdue_hours", 0.0),
                    priority = it.optDouble("priority", 0.0),
                    reasonCode = optString(it, "reason_code", "weak_technique"),
                    suggestedDifficulty = it.optInt("suggested_difficulty", 1)
                )
            )
        }
        val weak = mutableListOf<WeakTechnique>()
        val wArr = obj.optJSONArray("weak_techniques") ?: JSONArray()
        for (i in 0 until wArr.length()) {
            val w = wArr.optJSONObject(i) ?: continue
            weak.add(
                WeakTechnique(
                    technique = optString(w, "technique"),
                    masteryPct = w.optInt("mastery_pct", 0),
                    recentErrors = w.optInt("recent_errors", 0)
                )
            )
        }
        return ReviewPlan(
            chapter = optString(obj, "chapter", "limits"),
            dueCount = obj.optInt("due_count", 0),
            queueCount = obj.optInt("queue_count", items.size),
            nextReviewInHours = optDoubleOrNull(obj, "next_review_in_hours"),
            summary = parseLocalized(obj, "summary_ar").ifBlank { parseLocalized(obj, "summary_fr") },
            weakestTechnique = if (obj.isNull("weakest_technique")) null else optString(obj, "weakest_technique").takeIf { it.isNotBlank() },
            items = items,
            weakTechniques = weak
        )
    }

    fun parseAutopsy(obj: JSONObject): MistakeAutopsy {
        val mistakes = mutableListOf<MistakeHit>()
        val mArr = obj.optJSONArray("top_mistakes") ?: JSONArray()
        for (i in 0 until mArr.length()) {
            val m = mArr.optJSONObject(i) ?: continue
            mistakes.add(
                MistakeHit(
                    subPattern = optString(m, "sub_pattern"),
                    technique = optString(m, "technique"),
                    missed = m.optInt("missed", 0),
                    attempts = m.optInt("attempts", 0),
                    missRatePct = m.optInt("miss_rate_pct", 0)
                )
            )
        }
        val tools = mutableListOf<ToolConfusion>()
        val tArr = obj.optJSONArray("tool_confusions") ?: JSONArray()
        for (i in 0 until tArr.length()) {
            val t = tArr.optJSONObject(i) ?: continue
            tools.add(
                ToolConfusion(
                    expectedTool = optString(t, "expected_tool"),
                    chosenTool = optString(t, "chosen_tool"),
                    hits = t.optInt("hits", 0)
                )
            )
        }
        val orders = mutableListOf<OrderConfusion>()
        val oArr = obj.optJSONArray("order_confusions") ?: JSONArray()
        for (i in 0 until oArr.length()) {
            val o = oArr.optJSONObject(i) ?: continue
            orders.add(
                OrderConfusion(
                    firstTool = optString(o, "first_tool"),
                    secondTool = optString(o, "second_tool"),
                    hits = o.optInt("hits", 0)
                )
            )
        }
        return MistakeAutopsy(
            chapter = optString(obj, "chapter", "limits"),
            topMistakes = mistakes,
            toolConfusions = tools,
            orderConfusions = orders,
            headline = parseLocalized(obj, "headline_ar").ifBlank { parseLocalized(obj, "headline_fr") }
        )
    }

    fun parseInsights(obj: JSONObject): Insights {
        val achievements = mutableListOf<Achievement>()
        val aArr = obj.optJSONArray("achievements") ?: JSONArray()
        for (i in 0 until aArr.length()) {
            val a = aArr.optJSONObject(i) ?: continue
            achievements.add(
                Achievement(
                    id = optString(a, "id"),
                    title = optString(a, "title"),
                    desc = optString(a, "desc"),
                    icon = optString(a, "icon"),
                    unlocked = a.optBoolean("unlocked", false),
                    current = a.optInt("current", 0),
                    target = a.optInt("target", 0),
                    progressPct = a.optInt("progress_pct", 0)
                )
            )
        }
        return Insights(
            xp = obj.optInt("xp", 0),
            level = obj.optInt("level", 1),
            rank = optString(obj, "rank", "Rookie"),
            xpIntoLevel = obj.optInt("xp_into_level", 0),
            xpPerLevel = obj.optInt("xp_per_level", 200),
            xpToNext = obj.optInt("xp_to_next", 200),
            levelProgressPct = obj.optInt("level_progress_pct", 0),
            achievementsUnlocked = obj.optInt("achievements_unlocked", 0),
            achievementsTotal = obj.optInt("achievements_total", achievements.size),
            achievements = achievements,
            prescription = optString(obj, "prescription"),
            attemptedTechniques = obj.optInt("attempted_techniques", 0),
            masteredTechniques = obj.optInt("mastered_techniques", 0)
        )
    }

    fun parseFormulaSheet(obj: JSONObject): List<FormulaItem> {
        val out = mutableListOf<FormulaItem>()
        val arr = obj.optJSONArray("formulas") ?: JSONArray()
        for (i in 0 until arr.length()) {
            val f = arr.optJSONObject(i) ?: continue
            out.add(
                FormulaItem(
                    id = optString(f, "id"),
                    chapter = optString(f, "chapter", "limits"),
                    category = optString(f, "category"),
                    title = optString(f, "title"),
                    latex = optString(f, "latex"),
                    note = optString(f, "note")
                )
            )
        }
        return out
    }
}
