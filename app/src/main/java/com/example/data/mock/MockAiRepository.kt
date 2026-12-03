package com.example.data.mock

import androidx.annotation.StringRes
import com.example.R

enum class InsightIconType {
    TARGET,
    CHART,
    BOLT
}

data class WeeklyInsight(
    val iconType: InsightIconType,
    @StringRes val messageRes: Int
)

sealed class SessionAdviceTemplate {
    data class Perfect(val subject: String) : SessionAdviceTemplate()
    data class Great(val subject: String, val distractions: Int) : SessionAdviceTemplate()
    data class NeedsStrict(val subject: String, val distractions: Int) : SessionAdviceTemplate()
}

data class InterceptEvaluation(
    val isStudyRelated: Boolean,
    @StringRes val feedbackRes: Int
)

/**
 * Abstraction for AI features in Focus.
 * V1 uses [MockAiRepository] with canned/rule-based responses.
 * V2 can swap in Gemini or Claude implementations without touching UI screens.
 */
interface AiRepository {
    fun getSessionAdvice(subject: String, focusMinutes: Int, distractions: Int): SessionAdviceTemplate
    fun getWeeklyInsights(weekOffset: Int): List<WeeklyInsight>
    fun getBlockQuoteResIds(): List<Int>
    fun evaluateWatchIntent(subject: String, userQuery: String): InterceptEvaluation
}

class MockAiRepository : AiRepository {

    private val studyKeywords = listOf(
        "lecture", "study", "tutorial", "course", "exam", "revision", "notes",
        "physics", "math", "chemistry", "biology", "class", "lesson", "problem",
        "solved", "mit", "khan", "নোট", "লেকচার", "পড়া", "ক্লাস", "পদার্থ", "গণিত", "রসায়ন"
    )

    private val distractionKeywords = listOf(
        "game", "gaming", "movie", "trailer", "shorts", "reels", "meme",
        "comedy", "vlog", "song", "music", "prank", "anime", "match", "highlights",
        "গেম", "মুভি", "গান", "শর্টস", "নাটক"
    )

    override fun getSessionAdvice(
        subject: String,
        focusMinutes: Int,
        distractions: Int
    ): SessionAdviceTemplate {
        return when {
            distractions == 0 -> SessionAdviceTemplate.Perfect(subject)
            distractions <= 4 -> SessionAdviceTemplate.Great(subject, distractions)
            else -> SessionAdviceTemplate.NeedsStrict(subject, distractions)
        }
    }

    override fun getWeeklyInsights(weekOffset: Int): List<WeeklyInsight> {
        return if (weekOffset == 0) {
            listOf(
                WeeklyInsight(InsightIconType.TARGET, R.string.insight_1),
                WeeklyInsight(InsightIconType.CHART, R.string.insight_2),
                WeeklyInsight(InsightIconType.BOLT, R.string.insight_3)
            )
        } else {
            listOf(
                WeeklyInsight(InsightIconType.TARGET, R.string.insight_last_1),
                WeeklyInsight(InsightIconType.CHART, R.string.insight_last_2),
                WeeklyInsight(InsightIconType.BOLT, R.string.insight_last_3)
            )
        }
    }

    override fun getBlockQuoteResIds(): List<Int> = listOf(
        R.string.block_quote_1,
        R.string.block_quote_2,
        R.string.block_quote_3
    )

    override fun evaluateWatchIntent(subject: String, userQuery: String): InterceptEvaluation {
        val normalized = userQuery.trim().lowercase()
        if (normalized.isEmpty()) {
            return InterceptEvaluation(
                isStudyRelated = true,
                feedbackRes = R.string.ai_study_approved
            )
        }
        val matchesDistraction = distractionKeywords.any { normalized.contains(it) }
        val matchesStudy = studyKeywords.any { normalized.contains(it) } ||
            normalized.contains(subject.lowercase())

        return if (matchesDistraction && !matchesStudy) {
            InterceptEvaluation(
                isStudyRelated = false,
                feedbackRes = R.string.ai_study_blocked
            )
        } else {
            InterceptEvaluation(
                isStudyRelated = true,
                feedbackRes = R.string.ai_study_approved
            )
        }
    }
}
