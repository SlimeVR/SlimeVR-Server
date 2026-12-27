package dev.slimevr.hid.behaviours.v3

import dev.slimevr.hid.HIDAccelerationV3
import dev.slimevr.hid.HIDButton
import dev.slimevr.hid.HIDDataLegacy
import dev.slimevr.hid.HIDDeviceStateV3
import dev.slimevr.hid.HIDMagnetometerV3
import dev.slimevr.hid.HIDReceiver
import dev.slimevr.hid.HIDReceiverBehaviour
import dev.slimevr.hid.HIDRotationBatteryLegacy
import dev.slimevr.hid.HIDRotationButtonLegacy
import dev.slimevr.hid.HIDRotationLegacy
import dev.slimevr.hid.HIDRotationMagLegacy
import dev.slimevr.hid.HIDRotationV3
import dev.slimevr.hid.HIDRuntimeLegacy
import dev.slimevr.hid.HIDStatusLegacy
import dev.slimevr.hid.HIDTimeout
import dev.slimevr.hid.HID_TIME_UNKNOWN
import dev.slimevr.hid.behaviours.HidSleepTimers

class HIDSleepV3Behaviour : HIDReceiverBehaviour {
	private var timers: HidSleepTimers? = null

	override fun observe(receiver: HIDReceiver) {
		val timers = HidSleepTimers(receiver).also { this.timers = it }

		receiver.packetEvents.on<HIDTimeout> { packet ->
			timers.onPacket(packet.hidId)
			if (packet.msUntilTimeout == HID_TIME_UNKNOWN) {
				timers.clearSleepDeadline(packet.hidId)
			} else {
				timers.setSleepDeadline(packet.hidId, packet.msUntilTimeout)
			}
		}.launchIn(receiver.context.scope)

		receiver.packetEvents.on<HIDRotationV3> { timers.onPacket(it.hidId) }.launchIn(receiver.context.scope)
		receiver.packetEvents.on<HIDAccelerationV3> { timers.onPacket(it.hidId) }.launchIn(receiver.context.scope)
		receiver.packetEvents.on<HIDMagnetometerV3> { timers.onPacket(it.hidId) }.launchIn(receiver.context.scope)
		receiver.packetEvents.on<HIDDeviceStateV3> { timers.onPacket(it.hidId) }.launchIn(receiver.context.scope)
		receiver.packetEvents.on<HIDButton> { timers.onPacket(it.hidId) }.launchIn(receiver.context.scope)

		// Legacy packets 6/7 carry a 16-bit millisecond timeout: 0 = no hint, 65535 = never sleep.
		fun applyLegacyTimeout(hidId: Int, timeoutMs: Int) = when (timeoutMs) {
			0 -> Unit
			65535 -> timers.clearSleepDeadline(hidId)
			else -> timers.setSleepDeadline(hidId, timeoutMs.toLong())
		}

		receiver.packetEvents.on<HIDRotationLegacy> { timers.onPacket(it.hidId) }.launchIn(receiver.context.scope)
		receiver.packetEvents.on<HIDRotationBatteryLegacy> { timers.onPacket(it.hidId) }.launchIn(receiver.context.scope)
		receiver.packetEvents.on<HIDStatusLegacy> { timers.onPacket(it.hidId) }.launchIn(receiver.context.scope)
		receiver.packetEvents.on<HIDRotationMagLegacy> { timers.onPacket(it.hidId) }.launchIn(receiver.context.scope)
		receiver.packetEvents.on<HIDRuntimeLegacy> { timers.onPacket(it.hidId) }.launchIn(receiver.context.scope)
		receiver.packetEvents.on<HIDDataLegacy> { timers.onPacket(it.hidId) }.launchIn(receiver.context.scope)
		receiver.packetEvents.on<HIDRotationButtonLegacy> { timers.onPacket(it.hidId) }.launchIn(receiver.context.scope)
		receiver.packetEvents.on<HIDDataLegacy> { applyLegacyTimeout(it.hidId, it.timeout) }.launchIn(receiver.context.scope)
		receiver.packetEvents.on<HIDRotationButtonLegacy> { applyLegacyTimeout(it.hidId, it.timeout) }.launchIn(receiver.context.scope)
	}

	override fun onDisconnect() {
		timers?.stop()
	}
}
