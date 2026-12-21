package com.cocode.babakcast.util

import org.junit.Assert.assertEquals
import org.junit.Test

class TextCutTest {

    @Test
    fun dropsHalfAnEmojiAtTheCut() {
        assertEquals("ab", "ab👇c".takeWhole(3))
    }

    @Test
    fun keepsAWholeEmojiThatFits() {
        assertEquals("ab👇", "ab👇c".takeWhole(4))
    }

    @Test
    fun shortTextIsUnchanged() {
        assertEquals("ab", "ab".takeWhole(10))
    }
}
