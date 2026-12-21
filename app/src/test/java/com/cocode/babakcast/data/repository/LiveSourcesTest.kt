package com.cocode.babakcast.data.repository

import com.cocode.babakcast.util.Platform
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit

/**
 * Live check that every download source still answers, with the app's own yt-dlp options.
 * Skipped unless LIVE_SOURCES=1; runs a desktop yt-dlp (YT_DLP, default "yt-dlp") with
 * --simulate, so nothing is downloaded. Run locally: YouTube blocks GitHub's servers.
 */
class LiveSourcesTest {

    @Before
    fun onlyWhenAskedFor() {
        assumeTrue("set $ENABLE_ENV=1 to run", System.getenv(ENABLE_ENV) == "1")
    }

    @Test fun youtubeVideo() = assertReachable("https://www.youtube.com/watch?v=jNQXAC9IVRw", Platform.YOUTUBE)
    @Test fun youtubeShort() = assertReachable("https://www.youtube.com/shorts/tPEE9ZwTmy0", Platform.YOUTUBE)
    @Test fun xPost() = assertReachable("https://x.com/shrmodelx/status/2134627991992836322", Platform.X)
    @Test fun instagramReel() = assertReachable("https://www.instagram.com/reel/Chunk8-jurw/", Platform.INSTAGRAM)
    @Test fun instagramPost() = assertReachable("https://www.instagram.com/p/BQ0eAlwhDrw/", Platform.INSTAGRAM)
    @Test fun linkedinPost() = assertReachable(
        "https://www.linkedin.com/posts/the-mathworks_2_what-is-mathworks-cloud-center-activity-7151241570371948544-4Gu7",
        Platform.LINKEDIN
    )

    private fun assertReachable(url: String, platform: Platform) {
        val appArgs = MediaRepository.buildDownloadRequest(url, platform, OUTPUT_PATH).buildCommand()
        val command = listOf(System.getenv(BINARY_ENV) ?: DEFAULT_BINARY, SIMULATE) + appArgs
        // Sources fail now and then (LinkedIn does); the app retries too, so one pass in ATTEMPTS is enough.
        val outputs = (1..ATTEMPTS).map { run(command) ?: return }
        throw AssertionError("$platform $url did not answer in $ATTEMPTS attempts:\n${outputs.last()}")
    }

    /** Runs [command]; null when it succeeded, otherwise its output. */
    private fun run(command: List<String>): String? {
        val process = ProcessBuilder(command).redirectErrorStream(true).start()
        val finished = process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        if (!finished) process.destroyForcibly()
        val output = process.inputStream.bufferedReader().readText()
        return if (finished && process.exitValue() == 0) null else output
    }

    private companion object {
        const val ENABLE_ENV = "LIVE_SOURCES"
        const val BINARY_ENV = "YT_DLP"
        const val DEFAULT_BINARY = "yt-dlp"
        const val SIMULATE = "--simulate"
        const val OUTPUT_PATH = "/tmp/babakcast-live-check.mp4"
        const val TIMEOUT_SECONDS = 120L
        const val ATTEMPTS = 3
    }
}
