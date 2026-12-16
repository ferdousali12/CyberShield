package com.example.cybershield.ui.password

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordGeneratorTest {
    @Test
    fun passphrasePreservesTheWordsAndAddsRandomCharacters() {
        val words = parsePassphraseWords("  coffee   river ")
        val result = generatePassphrase(words)

        assertEquals(listOf("coffee", "river"), words)
        assertTrue(result.startsWith("coffee-river-"))
        val suffix = result.substringAfterLast('-')
        assertEquals(12, suffix.length)
        assertTrue(suffix.any(Char::isUpperCase))
        assertTrue(suffix.any(Char::isLowerCase))
        assertTrue(suffix.any(Char::isDigit))
    }

    @Test
    fun passphraseAcceptsWordsAndRejectsAnInvalidWordCountOrCharacters() {
        assertTrue(areValidPassphraseWords(parsePassphraseWords("café دریا")))
        assertFalse(areValidPassphraseWords(parsePassphraseWords("coffee")))
        assertFalse(areValidPassphraseWords(parsePassphraseWords("coffee river42")))
        assertFalse(areValidPassphraseWords(parsePassphraseWords("one two three four five six seven")))
        assertFalse(areValidPassphraseWords(listOf("a".repeat(25), "river")))
    }

    @Test
    fun randomPasswordContainsEverySelectedCharacterType() {
        val password = generateSecurePassword(16, upper = true, lower = true, nums = true, syms = true)

        assertEquals(16, password.length)
        assertTrue(password.any(Char::isUpperCase))
        assertTrue(password.any(Char::isLowerCase))
        assertTrue(password.any(Char::isDigit))
        assertTrue(password.any { !it.isLetterOrDigit() })
    }
}
