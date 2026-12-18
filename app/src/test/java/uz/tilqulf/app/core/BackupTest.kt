package uz.tilqulf.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupTest {
    @Test
    fun roundTrip() {
        val data = mapOf(
            "course" to mapOf("s:A1-core-1-1" to 3, "placed" to true),
            "progress" to mapOf("hello" to "1|2.5\t3\nx\\y", "big" to 1_700_000_000_000L, "f" to 0.95f),
            "settings" to mapOf("times" to setOf("08:00", "20:30"), "empty" to emptySet<String>()),
        )
        val text = Backup.encode(data)
        assertEquals(data, Backup.decode(text))
    }

    @Test
    fun rejectsGarbage() {
        assertNull(Backup.decode("hello"))
        assertNull(Backup.decode(Backup.HEADER + "\ncourse\tx\ti\tabc"))
        assertNull(Backup.decode(Backup.HEADER + "\nbad line"))
    }
}
