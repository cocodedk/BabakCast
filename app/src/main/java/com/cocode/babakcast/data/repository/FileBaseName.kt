package com.cocode.babakcast.data.repository

import com.cocode.babakcast.util.takeWhole

/** Turns a video title into a safe file base name, the same one yt-dlp will write. */
internal object FileBaseName {
    const val MAX_LENGTH = 80
    private val PATH_CHARACTERS = Regex("[\\\\/:*?\"<>|]")
    private val SPACE_RUNS = Regex("\\s+")

    fun from(title: String): String {
        return title
            .replace(PATH_CHARACTERS, " ")
            .replace(SPACE_RUNS, " ")
            .trim()
            .takeWhole(MAX_LENGTH)
    }
}
