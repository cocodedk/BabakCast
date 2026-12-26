package com.cocode.babakcast.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AppUpdateRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private var latest: () -> String = { "1.0.100" }
    private var day = 20_000L
    private var requests = 0

    private val store by lazy {
        PreferenceDataStoreFactory.create { File(folder.root, "app_update.preferences_pb") }
    }

    private fun updates(enabled: Boolean = true) =
        AppUpdateRepository(store, "1.0.99", enabled, { requests++; latest() }, { day })

    @Test
    fun aVersionIsAnnouncedOnlyWhenItIsNewer_comparedAsNumbers() {
        assertEquals("1.0.100", versionToAnnounce("1.0.100", installed = "1.0.99", dismissed = null))
        assertEquals("1.1.0", versionToAnnounce("1.1.0", installed = "1.0.100", dismissed = null))
        assertNull(versionToAnnounce("1.0.99", installed = "1.0.99", dismissed = null))
        assertNull(versionToAnnounce("1.0.99", installed = "1.0.100", dismissed = null))
        assertNull(versionToAnnounce(null, installed = "1.0.99", dismissed = null))
    }

    @Test
    fun aDismissedVersionStaysAway_untilAnEvenNewerOne() = runBlocking {
        val updates = updates()
        updates.checkIfDue()
        assertEquals("1.0.100", updates.newVersion.first())

        updates.dismiss("1.0.100")
        assertNull(updates.newVersion.first())

        latest = { "1.0.101" }
        day++
        updates.checkIfDue()
        assertEquals("1.0.101", updates.newVersion.first())
    }

    @Test
    fun itAsksOnceADay() = runBlocking {
        val updates = updates()
        updates.checkIfDue()
        updates.checkIfDue()
        assertEquals(1, requests)

        day++
        updates.checkIfDue()
        assertEquals(2, requests)
    }

    @Test
    fun aFailedCheckIsSilent_keepsWhatWasKnown_andIsTriedAgainTheSameDay() = runBlocking {
        val updates = updates()
        updates.checkIfDue()
        day++
        latest = { throw IOException("offline") }
        updates.checkIfDue()
        assertEquals("1.0.100", updates.newVersion.first())

        updates.checkIfDue()
        assertEquals(3, requests)
    }

    @Test
    fun aCancelledCheckIsNotSwallowed() {
        latest = { throw CancellationException("closed") }
        assertThrows(CancellationException::class.java) { runBlocking { updates().checkIfDue() } }
    }

    @Test
    fun theFdroidFlavorNeverAsks_andShowsNothing() = runBlocking {
        updates(enabled = true).checkIfDue()
        val fdroid = updates(enabled = false)
        day++
        fdroid.checkIfDue()
        assertEquals(1, requests)
        assertNull(fdroid.newVersion.first())
    }

    @Test
    fun theVersionIsReadFromTheReleaseTag() {
        assertEquals("1.0.100", ask("""{"tag_name":"v1.0.100","body":"notes"}"""))
    }

    @Test
    fun anAnswerWithoutAUsableTag_isAnError() {
        for (body in listOf("{}", """{"tag_name":"nightly"}""", """{"tag_name":"v1.0.1-beta"}""", "not json", "[]")) {
            assertTrue("must refuse $body", runCatching { ask(body) }.isFailure)
        }
        assertTrue(runCatching { ask("", code = 403) }.isFailure)
    }

    @Test
    fun onlyGitHubsApiOverHttps_isAsked() {
        for (url in listOf("http://api.github.com/x", "https://github.com/x", "https://evil.example/x")) {
            assertThrows(IOException::class.java) { latestAppVersion(OkHttpClient(), url) }
        }
    }

    private fun ask(body: String, code: Int = 200): String = MockWebServer().use { server ->
        server.enqueue(MockResponse().setResponseCode(code).setBody(body))
        val url = server.url("/latest").toString()
        latestAppVersion(OkHttpClient(), url, UrlPolicy { it == url.toHttpUrl() })
    }
}
