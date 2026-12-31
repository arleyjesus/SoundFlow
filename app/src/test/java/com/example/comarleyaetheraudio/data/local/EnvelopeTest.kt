package com.example.comarleyaetheraudio.data.local

import org.junit.Assert.*
import org.junit.Test

class EnvelopeTest {
    @Test fun authenticatedBeforePreview() {
        val plain = "Colección de prueba".toByteArray()
        val pass = "frase sintética de prueba"
        val file = CollectionEnvelope.seal(plain, pass)
        assertArrayEquals(plain, CollectionEnvelope.open(file, pass))
        assertFalse(file.contentEquals(CollectionEnvelope.seal(plain, pass)))
        assertTrue(runCatching { CollectionEnvelope.open(file, pass + "X") }.isFailure)
        file[file.lastIndex] = (file.last().toInt() xor 1).toByte()
        assertTrue(runCatching { CollectionEnvelope.open(file, pass) }.isFailure)
        assertTrue(runCatching { CollectionEnvelope.open(file.copyOf(4), pass) }.isFailure)
    }
}
