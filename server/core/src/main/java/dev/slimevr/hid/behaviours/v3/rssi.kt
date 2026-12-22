package dev.slimevr.hid.behaviours.v3

import dev.slimevr.device.DeviceActions
import dev.slimevr.hid.HIDDataLegacy
import dev.slimevr.hid.HIDReceiver
import dev.slimevr.hid.HIDReceiverBehaviour
import dev.slimevr.hid.HIDRotationBatteryLegacy
import dev.slimevr.hid.HIDRotationButtonLegacy
import dev.slimevr.hid.HIDRssi
import dev.slimevr.hid.HIDStatusLegacy

class HIDRssiBehaviour : HIDReceiverBehaviour {
	override fun observe(receiver: HIDReceiver) {
		receiver.packetEvents.on<HIDRssi> { onRssi(receiver, it.hidId, it.rssi) }.launchIn(receiver.context.scope)

		receiver.packetEvents.on<HIDRotationBatteryLegacy> { onRssi(receiver, it.hidId, it.rssi) }.launchIn(receiver.context.scope)
		receiver.packetEvents.on<HIDStatusLegacy> { onRssi(receiver, it.hidId, it.rssi) }.launchIn(receiver.context.scope)
		receiver.packetEvents.on<HIDDataLegacy> { onRssi(receiver, it.hidId, it.rssi) }.launchIn(receiver.context.scope)
		receiver.packetEvents.on<HIDRotationButtonLegacy> { onRssi(receiver, it.hidId, it.rssi) }.launchIn(receiver.context.scope)
	}

	private fun onRssi(receiver: HIDReceiver, hidId: Int, rssi: Int) {
		val device = receiver.getDevice(hidId) ?: return
		device.context.dispatch(DeviceActions.Update { copy(signalStrength = rssi) })
		device.recordRssi(rssi)
	}
}
