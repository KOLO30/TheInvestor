package com.example.myapplication.legal

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class NicknameTest {

    @Test
    fun acceptsNormalNickname() {
        assertNull(Nickname.validate("Kasia_99"))
        assertNull(Nickname.validate("Żółw Inwestor"))
    }

    @Test
    fun rejectsTooShortOrInvalidCharacters() {
        assertNotNull(Nickname.validate("ab"))
        assertNotNull(Nickname.validate("abc$!"))
    }

    @Test
    fun lengthBoundaries() {
        assertNotNull(Nickname.validate("ab"))
        assertNull(Nickname.validate("abc"))
        assertNull(Nickname.validate("a".repeat(20)))
        assertNotNull(Nickname.validate("a".repeat(21)))
    }

    @Test
    fun rejectsProfanityEvenWhenDisguised() {
        assertNotNull(Nickname.validate("kurwa"))
        assertNotNull(Nickname.validate("k.u.r.w.4"))
        assertNotNull(Nickname.validate("Admin"))
    }
}
