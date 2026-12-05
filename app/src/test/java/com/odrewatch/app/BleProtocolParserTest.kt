package com.odrewatch.app

import com.odrewatch.app.ble.BleCommandBuilder
import com.odrewatch.app.ble.BleConstants
import com.odrewatch.app.ble.BleProtocolParser
import com.odrewatch.app.ble.HexUtils
import com.odrewatch.app.ble.ParsedBleEvent
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class BleProtocolParserTest {

    @Test
    fun parseHexStringHandlesSpacesAndPrefixes() {
        val parsed = HexUtils.parseHexString("0xAA 55 01 ff")
        assertNotNull(parsed)
        assertArrayEquals(
            byteArrayOf(0xAA.toByte(), 0x55, 0x01, 0xFF.toByte()),
            parsed
        )
    }

    @Test
    fun buildSyncTimePacketStartsWithFrameHeader() {
        val cal = Calendar.getInstance()
        val pkt = BleCommandBuilder.buildSyncTimePacket(cal)
        assertEquals(0xAA.toByte(), pkt[0])
        assertEquals(0x55.toByte(), pkt[1])
        assertEquals(0x01.toByte(), pkt[2])
        assertEquals(14, pkt.size)
    }

    @Test
    fun parseHealthSnapshotFromF0080002() {
        // AA 55 20 09 [steps=5000 LE] [cal=250 LE] [hr=78] [sleep=420 LE] [checksum]
        val payload = byteArrayOf(
            0xAA.toByte(), 0x55, 0x20, 0x09,
            0x88.toByte(), 0x13, 0x00, 0x00, // 5000 steps
            0xFA.toByte(), 0x00,             // 250 kcal
            78,                              // 78 bpm
            0xA4.toByte(), 0x01,             // 420 min
            0x00
        )
        val event = BleProtocolParser.parse(BleConstants.CHAR_HEALTH_NOTIFY_RX, payload)
        assertTrue(event is ParsedBleEvent.HealthUpdate)
        val health = event as ParsedBleEvent.HealthUpdate
        assertEquals(5000, health.steps)
        assertEquals(250, health.caloriesKcal)
        assertEquals(78, health.heartRateBpm)
        assertEquals(420, health.sleepMinutes)
    }

    @Test
    fun parseJieliOtaAckFrom0xAE02() {
        val ack = byteArrayOf(0xFE.toByte(), 0xDC.toByte(), 0x00, 0x03, 0x00)
        val event = BleProtocolParser.parse(BleConstants.CHAR_JIELI_OTA_NOTIFY_RX, ack)
        assertTrue(event is ParsedBleEvent.OtaAck)
        val ota = event as ParsedBleEvent.OtaAck
        assertTrue(ota.accepted)
        assertEquals(3, ota.sequence)
    }
}
