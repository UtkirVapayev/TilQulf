package uz.tilqulf.app.core

import kotlin.math.ceil

/**
 * Daraja yakunidagi nazorat imtihoni: lugʻat, grammatika, tinglash va oʻqish savollari (shu darajadan).
 * [PASS] (80%) va undan yuqori natija — sertifikat.
 */
object Checkpoint {
    const val PASS = 0.8
    private val PLAN = listOf(Skill.VOCABULARY to 8, Skill.GRAMMAR to 6, Skill.LISTENING to 3, Skill.READING to 3)

    fun questions(bank: DiagnosticBank, level: String): List<DiagQuestion> =
        PLAN.flatMap { (skill, n) -> if (level in bank.levels(skill)) bank.questions(skill, level, n) else emptyList() }

    fun need(total: Int): Int = ceil(total * PASS - 1e-9).toInt()

    fun passed(correct: Int, total: Int): Boolean = total > 0 && correct >= need(total)
}

class CheckpointSession(val level: String, val questions: List<DiagQuestion>) {
    private var index = 0
    var correct = 0
        private set
    private val perSkill = mutableMapOf<Skill, Pair<Int, Int>>()

    val total: Int get() = questions.size
    val position: Int get() = index
    val current: DiagQuestion? get() = questions.getOrNull(index)
    val isFinished: Boolean get() = index >= questions.size
    val passed: Boolean get() = isFinished && Checkpoint.passed(correct, total)

    /** Koʻnikma → (toʻgʻri, jami). */
    val breakdown: Map<Skill, Pair<Int, Int>> get() = perSkill.toMap()

    fun answer(option: String): Boolean {
        val q = current ?: return false
        val ok = option == q.answer
        if (ok) correct++
        val (c, t) = perSkill[q.skill] ?: (0 to 0)
        perSkill[q.skill] = (c + if (ok) 1 else 0) to (t + 1)
        index++
        return ok
    }
}

/** Sertifikat: daraja, ism, natija va sana (epoch kun). */
data class Certificate(val level: String, val name: String, val correct: Int, val total: Int, val day: Long) {
    val percent: Int get() = if (total == 0) 0 else Math.round(correct * 100f / total)

    /** Tekshirish kodi: sertifikat maʼlumotlaridan olinadi (qoʻlda oʻzgartirilganini aniqlash uchun). */
    val code: String get() = "NE-$level-" + Integer.toHexString((encode().hashCode() and 0x7fffffff) % 0xFFFFF).uppercase().padStart(5, '0')

    fun encode(): String = listOf(level, name.replace("|", " ").replace(";", " "), correct, total, day).joinToString("|")

    companion object {
        fun decode(s: String?): Certificate? {
            val p = s?.split('|') ?: return null
            if (p.size != 5) return null
            return Certificate(p[0], p[1], p[2].toIntOrNull() ?: return null, p[3].toIntOrNull() ?: return null, p[4].toLongOrNull() ?: return null)
        }
    }
}
