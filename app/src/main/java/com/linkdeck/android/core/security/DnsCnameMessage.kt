package com.linkdeck.android.core.security

import java.io.ByteArrayOutputStream
import java.net.IDN
import java.util.Locale

internal object DnsCnameMessage {
    fun query(host: String): ByteArray {
        val name = asciiHost(host)
        require(name.length <= 253) { "DNS name is too long" }
        return ByteArrayOutputStream().apply {
            write(byteArrayOf(0, 0, 1, 0, 0, 1, 0, 0, 0, 0, 0, 0))
            for (label in name.split('.')) {
                require(label.length in 1..63) { "Invalid DNS label" }
                write(label.length)
                write(label.toByteArray(Charsets.US_ASCII))
            }
            write(byteArrayOf(0, 0, 5, 0, 1))
        }.toByteArray()
    }

    fun canonicalNames(message: ByteArray, host: String): List<String> {
        require(message.size in 12..65535) { "Invalid DNS message length" }
        val flags = word(message, 2)
        require(word(message, 0) == 0 && flags and 0x8000 != 0 && flags and 0x7800 == 0) { "Invalid DNS response" }
        require(flags and 0x020f == 0) { "DNS response failed or was truncated" }
        require(word(message, 4) == 1) { "Unexpected DNS question count" }
        val expected = asciiHost(host)
        val question = name(message, 12)
        require(question.first == expected && word(message, question.second) == 5 &&
            word(message, question.second + 2) == 1) { "DNS question does not match" }
        var offset = question.second + 4
        val aliases = mutableMapOf<String, String>()
        repeat(word(message, 6)) {
            val owner = name(message, offset)
            offset = owner.second
            val type = word(message, offset)
            val dnsClass = word(message, offset + 2)
            val length = word(message, offset + 8)
            offset += 10
            require(length <= message.size - offset) { "Truncated DNS record" }
            if (type == 5 && dnsClass == 1) {
                val target = name(message, offset)
                require(target.second == offset + length) { "Invalid CNAME record length" }
                require(aliases.put(owner.first, target.first) in listOf(null, target.first)) { "Conflicting CNAME records" }
            }
            offset += length
        }
        val chain = mutableListOf<String>()
        val visited = mutableSetOf(expected)
        var current = expected
        while (current in aliases) {
            current = aliases.getValue(current)
            require(visited.add(current) && chain.size < 16) { "DNS CNAME cycle or excessive chain" }
            chain.add(current)
        }
        return chain
    }

    private fun name(message: ByteArray, start: Int): Pair<String, Int> {
        var offset = start
        var end = -1
        val labels = mutableListOf<String>()
        val visited = mutableSetOf<Int>()
        while (true) {
            require(offset in message.indices && visited.add(offset) && visited.size <= 128) { "Invalid DNS name pointer" }
            val size = message[offset].toInt() and 0xff
            if (size == 0) return labels.joinToString(".").lowercase(Locale.ROOT) to if (end == -1) offset + 1 else end
            if (size and 0xc0 == 0xc0) {
                require(offset + 1 < message.size) { "Truncated DNS pointer" }
                if (end == -1) end = offset + 2
                offset = ((size and 0x3f) shl 8) or (message[offset + 1].toInt() and 0xff)
            } else {
                require(size in 1..63 && size <= message.size - offset - 1) { "Invalid DNS label length" }
                val label = message.copyOfRange(offset + 1, offset + 1 + size)
                require(label.all { it.toInt() in 33..126 }) { "Invalid DNS label characters" }
                labels.add(String(label, Charsets.US_ASCII))
                require(labels.sumOf { it.length + 1 } <= 254) { "DNS name is too long" }
                offset += size + 1
            }
        }
    }

    private fun word(message: ByteArray, offset: Int): Int {
        require(offset >= 0 && offset + 1 < message.size) { "Truncated DNS field" }
        return ((message[offset].toInt() and 0xff) shl 8) or (message[offset + 1].toInt() and 0xff)
    }

    private fun asciiHost(host: String) = IDN.toASCII(host.trimEnd('.'), IDN.USE_STD3_ASCII_RULES).lowercase(Locale.ROOT)
}
