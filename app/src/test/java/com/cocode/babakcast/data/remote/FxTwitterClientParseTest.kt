package com.cocode.babakcast.data.remote

import com.cocode.babakcast.data.model.TweetMedia
import com.cocode.babakcast.util.AppError
import com.cocode.babakcast.util.AppErrorException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Tests [FxTwitterClient.parseStatus] on replies shaped like api.fxtwitter.com's. */
class FxTwitterClientParseTest {

    private fun status(text: String, media: String) =
        """{"code":200,"message":"OK","tweet":{"text":"$text"$media}}"""

    @Test
    fun photo_keepsUrlAndQueryFreeOriginal() {
        val body = status(
            "Best photo ever",
            ""","media":{"all":[{"type":"photo","id":"1","url":"https://pbs.twimg.com/media/BhxWutnCEAAtEQ6.jpg?name=orig","width":1024,"height":575}]}"""
        )

        val result = FxTwitterClient.parseStatus(body)

        assertEquals("Best photo ever", result.text)
        val photo = result.media.single() as TweetMedia.Photo
        assertEquals("https://pbs.twimg.com/media/BhxWutnCEAAtEQ6.jpg?name=orig", photo.url)
        assertEquals("https://pbs.twimg.com/media/BhxWutnCEAAtEQ6.jpg", photo.originalUrl)
    }

    @Test
    fun videoAndGif_takeMp4UrlAndThumbnail() {
        val body = status(
            "Give up 😏",
            ""","media":{"all":[""" +
                """{"type":"video","url":"https://video.twimg.com/v.mp4","thumbnail_url":"https://pbs.twimg.com/v.jpg","format":"video/mp4"},""" +
                """{"type":"gif","url":"https://video.twimg.com/g.mp4","thumbnail_url":"https://pbs.twimg.com/g.jpg"}]}"""
        )

        val result = FxTwitterClient.parseStatus(body)

        assertEquals("Give up 😏", result.text)
        assertEquals(TweetMedia.Video("https://video.twimg.com/v.mp4", "https://pbs.twimg.com/v.jpg"), result.media[0])
        assertEquals(TweetMedia.AnimatedGif("https://video.twimg.com/g.mp4", "https://pbs.twimg.com/g.jpg"), result.media[1])
    }

    @Test
    fun textOnlyPost_hasNoMedia() {
        val result = FxTwitterClient.parseStatus(status("just setting up my twttr", ""))

        assertEquals("just setting up my twttr", result.text)
        assertTrue(result.media.isEmpty())
    }

    @Test
    fun unknownTypeAndPhotoWithoutUrl_areSkipped() {
        val body = status("x", ""","media":{"all":[{"type":"mosaic","url":"u"},{"type":"photo"}]}""")

        assertTrue(FxTwitterClient.parseStatus(body).media.isEmpty())
    }

    private fun assertUnavailable(body: String) {
        try {
            FxTwitterClient.parseStatus(body)
            fail("expected XPostUnavailable")
        } catch (e: AppErrorException) {
            assertTrue(e.error is AppError.XPostUnavailable)
        }
    }

    @Test
    fun invalidJson_isXPostUnavailable() = assertUnavailable("<html>Not found</html>")

    @Test
    fun notFoundReply_isXPostUnavailable() = assertUnavailable("""{"code":404,"message":"NOT_FOUND","tweet":null}""")

    @Test
    fun mediaNotAnObject_isXPostUnavailable() = assertUnavailable(status("Hi", ""","media":"oops""""))
}
