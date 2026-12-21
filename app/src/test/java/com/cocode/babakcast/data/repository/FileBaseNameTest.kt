package com.cocode.babakcast.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class FileBaseNameTest {

    @Test
    fun neverEndsOnHalfAnEmoji() {
        val title = "a".repeat(FileBaseName.MAX_LENGTH - 1) + "👇 tail"
        val name = FileBaseName.from(title)
        assertFalse(name.last().isHighSurrogate())
        assertEquals("a".repeat(FileBaseName.MAX_LENGTH - 1), name)
    }

    @Test
    fun keepsAWholeEmojiThatFits() {
        val title = "a".repeat(FileBaseName.MAX_LENGTH - 2) + "👇 tail"
        assertEquals("a".repeat(FileBaseName.MAX_LENGTH - 2) + "👇", FileBaseName.from(title))
    }

    @Test
    fun replacesPathCharactersAndSquashesSpace() {
        assertEquals("a b c", FileBaseName.from("  a/b?  c "))
    }

    @Test
    fun blankTitleGivesEmptyName() {
        assertEquals("", FileBaseName.from("   "))
    }
}
