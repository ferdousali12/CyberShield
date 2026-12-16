package com.example.cybershield.ui.password

import java.security.SecureRandom
import java.util.Collections

private const val uppercase = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
private const val lowercase = "abcdefghijklmnopqrstuvwxyz"
private const val digits = "0123456789"
private const val symbols = "!@#$%^&*()_+-=[]{}|;:,.<>?"
private const val passphraseSuffixLength = 12

private val random = SecureRandom()
private val whitespace = Regex("\\s+")
private val passphraseWord = Regex("\\p{L}[\\p{L}\\p{M}]*")

internal fun parsePassphraseWords(input: String): List<String> =
    input.trim().split(whitespace).filter(String::isNotEmpty)

internal fun areValidPassphraseWords(words: List<String>): Boolean =
    words.size in 2..6 && words.all { it.length <= 24 && passphraseWord.matches(it) }

internal fun generatePassphrase(words: List<String>): String {
    require(areValidPassphraseWords(words))
    val suffix = generateSecurePassword(
        passphraseSuffixLength, upper = true, lower = true, nums = true, syms = false
    )
    return words.joinToString("-") + "-" + suffix
}

fun generateSecurePassword(length: Int, upper: Boolean, lower: Boolean, nums: Boolean, syms: Boolean): String {
    val characterSets = buildList {
        if (upper) add(uppercase)
        if (lower) add(lowercase)
        if (nums) add(digits)
        if (syms) add(symbols)
    }
    require(characterSets.isNotEmpty() && length >= characterSets.size)

    val pool = characterSets.joinToString("")
    val characters = characterSets.mapTo(mutableListOf()) { it[random.nextInt(it.length)] }
    repeat(length - characters.size) {
        characters.add(pool[random.nextInt(pool.length)])
    }
    Collections.shuffle(characters, random)
    return characters.joinToString("")
}
