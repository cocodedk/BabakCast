package com.cocode.babakcast.data.repository

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient

private const val LATEST_RELEASE = "https://api.github.com/repos/cocodedk/BabakCast/releases/latest"
private const val TIMEOUT_MS = 10_000L
private const val MAX_ANSWER = 1L * 1024 * 1024
private val GITHUB_API = UrlPolicy { it.isHttps && it.host == "api.github.com" }
private val RELEASE_TAG = Regex("""v(\d{1,9}(?:\.\d{1,9}){1,3})""")

/** The version of BabakCast's latest GitHub release, such as "1.0.99". Blocking; throws when there is no usable answer. */
internal fun latestAppVersion(
    client: OkHttpClient,
    url: String = LATEST_RELEASE,
    policy: UrlPolicy = GITHUB_API
): String {
    val answer = YtDlpTransport(client, policy).get(url, TIMEOUT_MS) { it.readLimited(MAX_ANSWER) }
    val tag = Json.parseToJsonElement(answer).jsonObject["tag_name"]?.jsonPrimitive?.contentOrNull
    return RELEASE_TAG.matchEntire(tag.orEmpty())?.groupValues?.get(1)
        ?: throw IOException("Not a BabakCast release: $tag")
}

/** The version to tell the user about: [latest] when it is newer than both [installed] and the one they [dismissed]. */
internal fun versionToAnnounce(latest: String?, installed: String, dismissed: String?): String? =
    latest?.takeIf {
        YtDlpVersion.compare(it, installed) > 0 && (dismissed == null || YtDlpVersion.compare(it, dismissed) > 0)
    }

/**
 * Knows whether a newer BabakCast is out. Only the github flavor is [enabled]: it asks GitHub at
 * most once a day. F-Droid tells its own users about updates. Nothing is downloaded or installed.
 */
class AppUpdateRepository(
    private val store: DataStore<Preferences>,
    private val installed: String,
    private val enabled: Boolean,
    private val fetchLatest: () -> String,
    private val today: () -> Long = { System.currentTimeMillis() / YoutubeDLReady.MILLIS_PER_DAY }
) {
    /** The newer version to show, or null when there is nothing to say. */
    val newVersion: Flow<String?> = store.data.map {
        if (enabled) versionToAnnounce(it[LATEST], installed, it[DISMISSED]) else null
    }

    /** Best effort: a failed check is silent and is tried again at the next start. */
    suspend fun checkIfDue() {
        try {
            if (!shouldRefreshAtStart(enabled, store.data.first()[LAST_CHECK_DAY] ?: 0L, today())) return
            val latest = withContext(Dispatchers.IO) { fetchLatest() }
            store.edit {
                it[LATEST] = latest
                it[LAST_CHECK_DAY] = today()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "app update check failed", e)
        }
    }

    /** Hides the notice until a version newer than [version] is out. */
    suspend fun dismiss(version: String) {
        store.edit { it[DISMISSED] = version }
    }

    private companion object {
        const val TAG = "AppUpdateRepository"
        val LATEST = stringPreferencesKey("latest_version")
        val DISMISSED = stringPreferencesKey("dismissed_version")
        val LAST_CHECK_DAY = longPreferencesKey("last_check_day")
    }
}
