package uz.tilqulf.app.data

import android.content.Context
import uz.tilqulf.app.core.MiniGame

/** Mini oʻyinlar boʻyicha shaxsiy rekordlar va oʻyinlar soni. */
class MiniGameStore(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("minigames", Context.MODE_PRIVATE)

    fun best(g: MiniGame): Int = sp.getInt("best_${g.id}", 0)
    fun plays(g: MiniGame): Int = sp.getInt("plays_${g.id}", 0)

    /** Natijani saqlaydi; yangi rekord boʻlsa true. */
    fun record(g: MiniGame, score: Int): Boolean {
        val isRecord = score > best(g)
        val e = sp.edit().putInt("plays_${g.id}", plays(g) + 1)
        if (isRecord) e.putInt("best_${g.id}", score)
        e.apply()
        return isRecord && score > 0
    }
}
