package com.linkdeck.android.core.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayOutputStream

class DnsCnameMessageTest {
    @Test
    fun compressedCnameAnswerIsDecoded() {
        val response = response("example.com", "alias.example.com")
        assertEquals(listOf("alias.example.com"), DnsCnameMessage.canonicalNames(response, "example.com"))
    }

    @Test
    fun responseQuestionMustMatchTheRequestedHost() {
        assertThrows(IllegalArgumentException::class.java) {
            DnsCnameMessage.canonicalNames(response("example.com", "alias.example.com"), "other.example")
        }
    }

    @Test
    fun pointerCyclesAndTruncatedRecordsAreRejected() {
        val cycle = byteArrayOf(0, 0, 0x81.toByte(), 0x80.toByte(), 0, 1, 0, 0, 0, 0, 0, 0, 0xc0.toByte(), 12, 0, 5, 0, 1)
        assertThrows(IllegalArgumentException::class.java) { DnsCnameMessage.canonicalNames(cycle, "example.com") }
        val valid = response("example.com", "alias.example.com")
        assertThrows(IllegalArgumentException::class.java) { DnsCnameMessage.canonicalNames(valid.copyOf(valid.size - 1), "example.com") }
    }

    @Test
    fun unrelatedAnswerDoesNotBecomeTheRequestedHostsAlias() {
        val response = response("example.com", "alias.example.com", owner = "other.example.com")
        assertEquals(emptyList<String>(), DnsCnameMessage.canonicalNames(response, "example.com"))
    }

    @Test
    fun failedDnsResponsesAreNotReportedAsDirectResolution() {
        val response = DnsCnameMessage.query("example.com").apply { this[2] = 0x81.toByte(); this[3] = 0x83.toByte() }
        assertThrows(IllegalArgumentException::class.java) { DnsCnameMessage.canonicalNames(response, "example.com") }
    }

    @Test
    fun querySupportsInternationalNamesAndRejectsOversizedLabels() {
        assertEquals(DnsCnameMessage.query("xn--bcher-kva.example").toList(), DnsCnameMessage.query("bücher.example").toList())
        assertThrows(IllegalArgumentException::class.java) { DnsCnameMessage.query("a".repeat(64) + ".example") }
    }

    private fun response(host: String, target: String, owner: String? = null): ByteArray {
        val question = DnsCnameMessage.query(host).apply { this[2] = 0x81.toByte(); this[3] = 0x80.toByte(); this[7] = 1 }
        val targetName = name(target)
        return ByteArrayOutputStream().apply {
            write(question)
            write(owner?.let(::name) ?: byteArrayOf(0xc0.toByte(), 12))
            write(byteArrayOf(0, 5, 0, 1, 0, 0, 0, 60, 0, targetName.size.toByte()))
            write(targetName)
        }.toByteArray()
    }

    private fun name(host: String): ByteArray = ByteArrayOutputStream().apply {
        for (label in host.split('.')) { write(label.length); write(label.toByteArray(Charsets.US_ASCII)) }
        write(0)
    }.toByteArray()
}
