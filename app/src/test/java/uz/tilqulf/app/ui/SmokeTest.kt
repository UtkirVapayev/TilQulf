package uz.tilqulf.app.ui

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import uz.tilqulf.app.core.MiniGame
import uz.tilqulf.app.data.StoryRepository

/**
 * Ekranlar ochilishini tekshiradigan “tutun” testlari (Robolectric — emulyatorsiz, JVM da).
 * Har bir test toza ilova holatidan boshlanadi.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class SmokeTest {
    /** Yoʻriqnoma oʻtilgan holat — testlar bosh sahifadan boshlanadi. */
    @get:Rule(order = 0)
    val onboarded = object : ExternalResource() {
        override fun before() {
            ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("settings", Context.MODE_PRIVATE)
                .edit().putBoolean("onboarded", true).commit()
        }
    }

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<MainActivity>()

    private fun click(text: String, substring: Boolean = false) {
        val node = rule.onAllNodesWithText(text, substring = substring)[0]
        runCatching { node.performScrollTo() }
        node.performClick()
        rule.waitForIdle()
    }

    private fun shown(text: String, substring: Boolean = true) {
        rule.onAllNodesWithText(text, substring = substring)[0].assertExists()
    }

    @Test
    fun homeShowsMainBlocks() {
        shown("NowEnglish")
        shown("Kunlik vazifalar")
        shown("Qayerdan boshlaymiz?")
        shown("Boʻlimlar")
        assertTrue(rule.onAllNodesWithText("IELTS", substring = true).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun startFromZeroOpensCourseMap() {
        click("Noldan boshlash", substring = true)
        shown("Kurs xaritasi: 0 → C2")
    }

    @Test
    fun placementTestStarts() {
        click("Darajamni aniqlash testi", substring = true)
        shown("Darajani aniqlash")
    }

    @Test
    fun grammar() {
        click("Grammatika")
        shown("Grammatika: 0 → C2")
    }

    @Test
    fun stories() {
        click("Hikoyalar")
        shown("Hikoyalar A1 → B2")
        val first = StoryRepository(ApplicationProvider.getApplicationContext()).book.stories.first()
        click(first.title)
        click("Tushunish savollariga oʻtish", substring = true)
        shown("Tushunish savollari")
    }

    @Test
    fun pronunciation() {
        click("Talaffuz")
        click("✍️ Diktant")
        shown("Gap 1 /")
    }

    @Test
    fun shadowing() {
        click("Talaffuz")
        click("🎙️ Shadowing")
        shown("Tinglang")
    }

    @Test
    fun gamesWithoutLearnedWords() {
        click("Mini oʻyinlar")
        shown("Mini oʻyinlar")
        click(MiniGame.entries.first().title, substring = true)
        rule.mainClock.advanceTimeBy(2_000)
        shown(MiniGame.entries.first().title)
    }

    @Test
    fun diagnostics() {
        click("Diagnostika")
        shown("Diagnostika va hisobot")
        click("Testni boshlash")
        shown("1/4")
    }

    @Test
    fun freePractice() {
        click("Erkin mashq")
        shown("Erkin mashq")
    }

    @Test
    fun achievements() {
        click("Nishonlar")
        shown("Nishonlar")
        shown("Vazifachi")
    }

    @Test
    fun scheduleAndSettings() {
        click("Jadval")
        shown("Qulfda nimalar boʻladi", substring = true)
        shown("Qulfda Grammatika ham")
        shown("♾️ Cheksiz")
        shown("Ekranni mahkamlash")
        shown("Qulfda Diktant ham")
        assertTrue(rule.onAllNodesWithText("Gemini", substring = true).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun settingsTab() {
        rule.onNodeWithText("Sozlamalar").performClick()
        rule.waitForIdle()
        shown("Ruxsatlar")
        shown("Zaxira nusxa saqlash")
        shown("Kunlik eslatma")
        shown("Talaffuz tezligi")
        click("Batafsil")
        shown("Qulf qoʻriqchisi")
    }

    @Test
    fun duel() {
        click("Duel")
        shown("Doʻstingiz bilan bellashing")
        click("⚔️ Boshlash")
        shown("Telefonni", substring = true)
        click("✅ Tayyorman")
        shown("1/10", substring = true)
    }

    @Test
    fun widgetBuilds() {
        assertNotNull(WordWidget.build(ApplicationProvider.getApplicationContext()))
    }
}

/** Birinchi ochilish: yoʻriqnoma koʻrinadi va oxirigacha oʻtiladi. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class OnboardingSmokeTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun wizardRunsToHome() {
        rule.onAllNodesWithText("Xush kelibsiz", substring = true)[0].assertExists()
        rule.onNodeWithText("Keyingi").performScrollTo().performClick()
        rule.onNodeWithText("Noldan boshlash").performClick()
        rule.onNodeWithText("Keyingi").performScrollTo().performClick()
        rule.onNodeWithText("Keyingi").performScrollTo().performClick() // maqsad
        rule.onNodeWithText("Keyingi").performScrollTo().performClick() // jadval
        rule.onAllNodesWithText("Ruxsatlar")[0].assertExists()
        rule.onNodeWithText("✅ Boshlash").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onAllNodesWithText("Kurs xaritasi", substring = true)[0].assertExists()
    }
}

/** Qulf ekrani: qulf holatida ochiladi va tanlov/dars koʻrinadi. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class LockSmokeTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private fun lockNow() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ctx.getSharedPreferences("lock", Context.MODE_PRIVATE).edit()
            .putBoolean("locked", true).putLong("started_at", System.currentTimeMillis()).commit()
    }

    @Test
    fun lockShowsChoiceAndLesson() {
        lockNow()
        ActivityScenario.launch(LockActivity::class.java).use {
            rule.waitForIdle()
            rule.onAllNodesWithText("Bugungi vazifani tanlang")[0].assertIsDisplayed()
            rule.onAllNodesWithText("📘 Kurs darsi")[0].performClick()
            rule.waitForIdle()
            rule.onAllNodesWithText("Favqulodda", substring = true)[0].assertExists()
        }
    }

    @Test
    fun lockGameMode() {
        lockNow()
        ActivityScenario.launch(LockActivity::class.java).use {
            rule.waitForIdle()
            rule.onAllNodesWithText("🎮 Mini oʻyin")[0].performClick()
            rule.waitForIdle()
            rule.onAllNodesWithText("Oʻyinni tanlang", substring = true)[0].assertExists()
        }
    }
}
