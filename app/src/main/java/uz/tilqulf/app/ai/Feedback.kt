package uz.tilqulf.app.ai

import com.fasterxml.jackson.annotation.JsonPropertyDescription

data class CriterionScore(
    @get:JsonPropertyDescription("Criterion name exactly as given in the instructions, in English")
    val name: String,
    @get:JsonPropertyDescription("Band score from 0 to 9 in steps of 0.5")
    val band: Double,
    @get:JsonPropertyDescription("2-4 sentences in Uzbek (Latin script) justifying the band with reference to the public IELTS band descriptors")
    val comment: String,
)

data class Correction(
    @get:JsonPropertyDescription("The exact original fragment from the candidate's text")
    val original: String,
    @get:JsonPropertyDescription("The corrected or improved English version")
    val corrected: String,
    @get:JsonPropertyDescription("Short explanation in Uzbek (Latin script) of the rule or why the new version is better")
    val explanation: String,
)

data class WritingFeedback(
    val criteria: List<CriterionScore>,
    @get:JsonPropertyDescription("Overall band: the mean of the four criteria rounded to the nearest 0.5")
    val overallBand: Double,
    @get:JsonPropertyDescription("2-3 sentence overall summary in Uzbek (Latin script)")
    val summary: String,
    @get:JsonPropertyDescription("2-4 concrete strengths, in Uzbek")
    val strengths: List<String>,
    @get:JsonPropertyDescription("3-6 concrete, prioritised actions to reach a higher band, in Uzbek")
    val improvements: List<String>,
    @get:JsonPropertyDescription("Up to 12 most important grammar, spelling, word-choice or punctuation corrections")
    val corrections: List<Correction>,
    @get:JsonPropertyDescription("Up to 8 vocabulary upgrades: a plain phrase from the text and a more precise, band 8-9 alternative")
    val vocabularyUpgrades: List<Correction>,
    @get:JsonPropertyDescription("The candidate's response rewritten at band 9 level, keeping their main ideas and structure")
    val improvedVersion: String,
)

data class BetterAnswer(
    val question: String,
    @get:JsonPropertyDescription("A natural band 8-9 version of the candidate's answer, keeping their ideas")
    val improvedAnswer: String,
)

data class SpeakingFeedback(
    @get:JsonPropertyDescription("Exactly three criteria: Fluency and Coherence, Lexical Resource, Grammatical Range and Accuracy")
    val criteria: List<CriterionScore>,
    @get:JsonPropertyDescription("Estimated overall band from these three criteria (mean rounded to the nearest 0.5). Pronunciation is not included")
    val overallBand: Double,
    @get:JsonPropertyDescription("2-3 sentence overall summary in Uzbek (Latin script)")
    val summary: String,
    val strengths: List<String>,
    @get:JsonPropertyDescription("3-6 concrete, prioritised actions to reach a higher band, in Uzbek")
    val improvements: List<String>,
    @get:JsonPropertyDescription("Up to 10 most important grammar or word-choice corrections from the transcript")
    val corrections: List<Correction>,
    @get:JsonPropertyDescription("Band 8-9 versions of 3-4 of the candidate's weakest answers")
    val betterAnswers: List<BetterAnswer>,
)

/** Foydalanuvchiga koʻrsatiladigan (oʻzbekcha) xato. */
class GradingException(message: String, cause: Throwable? = null) : Exception(message, cause)
