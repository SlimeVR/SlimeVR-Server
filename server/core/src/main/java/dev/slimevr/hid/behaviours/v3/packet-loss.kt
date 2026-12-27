package dev.slimevr.hid.behaviours.v3

import dev.slimevr.hid.HIDReceiver
import dev.slimevr.hid.HIDReceiverBehaviour
import dev.slimevr.hid.HIDSeqPacket
import dev.slimevr.hid.HIDTrackerListEntry
import dev.slimevr.hid.HIDTrackerPacket

/** How far behind the last seq a packet can be and still count as late rather than as a jump forward */
private const val SEQ_LATE_WINDOW = 32

/**
 * How many air packets went missing between [previous] and [seq].
 *
 * The tracker gives each air packet a seq from 0 to 255 that wraps around. Returns:
 * - null when [seq] equals [previous]: another packet from the same air packet, or a resend
 * - null when [seq] is a little behind [previous]: a late mesh retransmit
 * - 0 when [seq] is 0: the tracker rebooted, or the seq wrapped from 255
 * - otherwise the number of seqs skipped
 */
internal fun seqPacketsLost(previous: Int?, seq: Int): Int? {
	if (previous == null) return 0
	val step = (seq - previous) and 0xFF
	if (step == 0 || step > 256 - SEQ_LATE_WINDOW) return null
	if (seq == 0) return 0
	return step - 1
}

class HIDPacketLossBehaviour : HIDReceiverBehaviour {
	private val lastSeq = mutableMapOf<Int, Int>()

	override fun observe(receiver: HIDReceiver) {
		receiver.packetEvents.on<HIDSeqPacket> { packet ->
			if (packet !is HIDTrackerPacket || packet is HIDTrackerListEntry) return@on
			val hidId = packet.hidId

			val lost = seqPacketsLost(lastSeq[hidId], packet.seq) ?: return@on
			lastSeq[hidId] = packet.seq

			receiver.getDevice(hidId)?.recordPacketStats(received = 1, lost = lost)
		}.launchIn(receiver.context.scope)
	}

	override fun onDisconnect() {
		lastSeq.clear()
	}
}
