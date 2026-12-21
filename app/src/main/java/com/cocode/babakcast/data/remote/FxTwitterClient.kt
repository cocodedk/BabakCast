package com.cocode.babakcast.data.remote

import android.util.Log
import com.cocode.babakcast.data.model.TweetMedia
import com.cocode.babakcast.data.model.TweetMediaResult
import com.cocode.babakcast.util.AppError
import com.cocode.babakcast.util.AppErrorException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reads a public X post (its text and every photo, video and GIF) through the fxtwitter API,
 * since X's own syndication endpoint now refuses the app.
 */
@Singleton
class FxTwitterClient @Inject constructor(
    private val okHttpClient: OkHttpClient
) {
    suspend fun fetchTweetMedia(tweetId: String): Result<TweetMediaResult> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder().url("$STATUS_ENDPOINT$tweetId").get().build()
            okHttpClient.newCall(request).execute().use { response ->
                val body = response.body?.string()
                if (!response.isSuccessful || body == null) {
                    return@withContext Result.failure(
                        AppErrorException(AppError.XPostUnavailable(), "fxtwitter returned ${response.code}")
                    )
                }
                val result = parseStatus(body)
                Log.d(TAG, "Fetched ${result.media.size} media items for tweet $tweetId")
                Result.success(result)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch tweet $tweetId", e)
            Result.failure(e)
        }
    }

    companion object {
        private const val TAG = "FxTwitterClient"
        private const val STATUS_ENDPOINT = "https://api.fxtwitter.com/status/"
        private const val TYPE_PHOTO = "photo"
        private const val TYPE_VIDEO = "video"
        private const val TYPE_GIF = "gif"
        private val json = Json { ignoreUnknownKeys = true }

        /**
         * Parses an fxtwitter status reply. A reply that is not valid JSON, or holds no post,
         * ends as an [AppErrorException] with [AppError.XPostUnavailable].
         */
        fun parseStatus(jsonString: String): TweetMediaResult =
            try {
                parseUnchecked(jsonString)
            } catch (e: Exception) {
                throw AppErrorException(AppError.XPostUnavailable(), "Could not read the fxtwitter reply: ${e.message}", e)
            }

        private fun parseUnchecked(jsonString: String): TweetMediaResult {
            val tweet = json.parseToJsonElement(jsonString).jsonObject["tweet"]!!.jsonObject
            val text = tweet.string("text") ?: ""
            val all = (tweet["media"] as? JsonObject)?.get("all") as? JsonArray
                ?: return TweetMediaResult(text, emptyList())
            return TweetMediaResult(text, all.mapNotNull { toMedia(it.jsonObject) })
        }

        private fun toMedia(item: JsonObject): TweetMedia? {
            val url = item.string("url")
            val thumbnail = item.string("thumbnail_url")
            return when (item.string("type")) {
                TYPE_PHOTO -> url?.let { TweetMedia.Photo(url = it, originalUrl = it.substringBefore('?')) }
                TYPE_VIDEO -> TweetMedia.Video(url = url, thumbnailUrl = thumbnail)
                TYPE_GIF -> TweetMedia.AnimatedGif(url = url, thumbnailUrl = thumbnail)
                else -> null
            }
        }

        private fun JsonObject.string(key: String): String? = get(key)?.jsonPrimitive?.contentOrNull
    }
}
