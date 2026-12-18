package dev.slimevr.hid

import dev.slimevr.logging.AppLogger

private const val SERVER_TYPE_OFFICIAL = 1
const val HID_ALL_TRACKERS = 255

private fun frame(vararg bytes: Byte): ByteArray {
	val out = ByteArray(HID_REPORT_SIZE)
	bytes.forEachIndexed { index, value -> out[index] = value }
	return out
}

fun encodeServerHello(): ByteArray {
	val now = System.currentTimeMillis()
	return frame(
		0,
		HIDPacketIdV3.SERVER_HELLO.id.toByte(),
		HID_PROTOCOL_V3.toByte(),
		SERVER_TYPE_OFFICIAL.toByte(),
		1,
		(now and 0xFF).toByte(),                  // Byte 6: Server time, ms (LSB)
		((now ushr 8) and 0xFF).toByte(),         // Byte 7
		((now ushr 16) and 0xFF).toByte(),        // Byte 8
		((now ushr 24) and 0xFF).toByte(),        // Byte 9
		((now ushr 32) and 0xFF).toByte(),        // Byte 10
		((now ushr 40) and 0xFF).toByte(),        // Byte 11
		((now ushr 48) and 0xFF).toByte(),        // Byte 12
		((now ushr 56) and 0xFF).toByte(),        // Byte 13 (MSB)
	)
}

fun encodeTrackerHello(trackerId: Int): ByteArray {
	val now = System.currentTimeMillis()
	return frame(
		0,                               // Byte 0: Seq
		HIDPacketIdV3.TRACKER_HELLO.id.toByte(),  // Byte 1: 50
		trackerId.toByte(),                       // Byte 2: Tracker ID
		HID_PROTOCOL_V3.toByte(),                 // Byte 3: Protocol Version
		SERVER_TYPE_OFFICIAL.toByte(),            // Byte 4: Server Type
		1,                                        // Byte 5[1:1]: Send All Data
		(now and 0xFF).toByte(),                  // Byte 6: Server time, ms (LSB)
		((now ushr 8) and 0xFF).toByte(),         // Byte 7
		((now ushr 16) and 0xFF).toByte(),        // Byte 8
		((now ushr 24) and 0xFF).toByte(),        // Byte 9
		((now ushr 32) and 0xFF).toByte(),        // Byte 10
		((now ushr 40) and 0xFF).toByte(),        // Byte 11
		((now ushr 48) and 0xFF).toByte(),        // Byte 12
		((now ushr 56) and 0xFF).toByte(),        // Byte 13 (MSB)
	)
}

fun encodeClearPairing(trackerId: Int = HID_ALL_TRACKERS): ByteArray = frame(0, HIDPacketIdV3.CLEAR_PAIRING.id.toByte(), trackerId.toByte())

fun encodeSendTrackersList(): ByteArray = frame(0, HIDPacketIdV3.SEND_TRACKERS_LIST.id.toByte())

suspend fun sendHidCommand(connection: HidConnection, packet: ByteArray, seq: UByte) {
	val written = connection.write(packet.apply { set(0, seq.toByte()) })
	if (written < 0) AppLogger.hid.warn("HID command write failed (id ${packet.getOrNull(1)?.toInt()})")
}

