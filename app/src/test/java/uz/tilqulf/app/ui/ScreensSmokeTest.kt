package uz.tilqulf.app.ui

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import uz.tilqulf.app.core.Certificate
import uz.tilqulf.app.data.CertStore

/** Alohida ekranlar (kurs marshrutlari orqali). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreensSmokeTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun examStarts() {
        rule.setContent { TilQulfTheme { CourseHost("exam:A1", onRoute = {}, onExit = {}) } }
        rule.onAllNodesWithText("Sertifikat imtihoni", substring = true)[0].assertExists()
        rule.onNodeWithText("Boshlash").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onAllNodesWithText("Savol 1/20", substring = true)[0].assertExists()
    }

    @Test
    fun certificateShows() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        CertStore(ctx).save(Certificate("A2", "Test", 18, 20, 20_000))
        rule.setContent { TilQulfTheme { CourseHost("cert:A2", onRoute = {}, onExit = {}) } }
        rule.onAllNodesWithText("Ulashish", substring = true)[0].assertExists()
        rule.onAllNodesWithText("NE-A2-", substring = true)[0].assertExists()
    }

    @Test
    fun mapShowsExamCard() {
        rule.setContent { TilQulfTheme { CourseHost("map", onRoute = {}, onExit = {}) } }
        rule.onAllNodesWithText("A1 yakuniy imtihoni")[0].assertExists()
    }
}
