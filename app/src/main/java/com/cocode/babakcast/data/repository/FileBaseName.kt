package com.cocode.babakcast.data.repository

/** Turns a video title into a safe file base name, the same one yt-dlp will write. */
internal object FileBaseName {
    const val MAX_LENGTH = 80
    private val PATH_CHARACTERS = Regex("[\\\\/:*?\"<>|]")
    private val SPACE_RUNS = Regex("\\s+")

    fun from(title: String): String {
        val cut = title
            .replace(PATH_CHARACTERS, " ")
            .replace(SPACE_RUNS, " ")
            .trim()
            .take(MAX_LENGTH)
        // Half an emoji (a lone surrogate) is written by yt-dlp as "?", so the file
        // would land under a name the app does not look for.
        return if (cut.lastOrNull()?.isHighSurrogate() == true) cut.dropLast(1) else cut
    }
}
