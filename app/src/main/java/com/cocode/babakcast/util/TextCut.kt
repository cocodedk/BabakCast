package com.cocode.babakcast.util

/**
 * At most [max] chars, never ending on half an emoji: a lone surrogate turns into "?"
 * in file names (yt-dlp, WhatsApp) and into a broken glyph in shared text.
 */
fun String.takeWhole(max: Int): String {
    val cut = take(max)
    return if (cut.lastOrNull()?.isHighSurrogate() == true) cut.dropLast(1) else cut
}
