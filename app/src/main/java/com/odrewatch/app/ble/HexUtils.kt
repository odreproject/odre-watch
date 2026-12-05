package com.odrewatch.app.ble

object HexUtils {
    private val hexDigits = "0123456789ABCDEF".toCharArray()

    fun ByteArray.toHexString(separator: String = " "): String {
        if (isEmpty()) return ""
        val sb = StringBuilder(size * (2 + separator.length))
        for (i in indices) {
            val v = this[i].toInt() and 0xFF
            sb.append(hexDigits[v ushr 4])
            sb.append(hexDigits[v and 0x0F])
            if (separator.isNotEmpty() && i < lastIndex) {
                sb.append(separator)
            }
        }
        return sb.toString()
    }

    fun parseHexString(raw: String): ByteArray? {
        val cleaned = raw
            .replace("0x", "", ignoreCase = true)
            .replace("0X", "")
            .replace(Regex("[\\s,:-]+"), "")
            .trim()
        if (cleaned.isEmpty() || cleaned.length % 2 != 0) return null
        if (!cleaned.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) return null

        return ByteArray(cleaned.length / 2) { index ->
            val high = Character.digit(cleaned[index * 2], 16)
            val low = Character.digit(cleaned[index * 2 + 1], 16)
            ((high shl 4) or low).toByte()
        }
    }

    fun crc16Ccitt(data: ByteArray): Int {
        var crc = 0xFFFF
        for (byte in data) {
            crc = crc xor ((byte.toInt() and 0xFF) shl 8)
            repeat(8) {
                crc = if ((crc and 0x8000) != 0) {
                    (crc shl 1) xor 0x1021
                } else {
                    crc shl 1
                }
                crc = crc and 0xFFFF
            }
        }
        return crc
    }

    fun xorChecksum(data: ByteArray, start: Int = 0, endExclusive: Int = data.size): Byte {
        var acc = 0
        for (i in start until endExclusive.coerceAtMost(data.size)) {
            acc = acc xor (data[i].toInt() and 0xFF)
        }
        return (acc and 0xFF).toByte()
    }

    fun u16Le(bytes: ByteArray, offset: Int): Int {
        if (offset + 1 >= bytes.size) return 0
        return (bytes[offset].toInt() and 0xFF) or ((bytes[offset + 1].toInt() and 0xFF) shl 8)
    }

    fun u32Le(bytes: ByteArray, offset: Int): Int {
        if (offset + 3 >= bytes.size) return 0
        return (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 3].toInt() and 0xFF) shl 24)
    }
}
