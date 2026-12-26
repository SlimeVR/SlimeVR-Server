package dev.slimevr.hid.behaviours.v3

import dev.slimevr.device.DeviceActions
import dev.slimevr.hid.HIDDeviceInfoV3
import dev.slimevr.hid.HIDPacketIdV3
import dev.slimevr.hid.HIDReceiver
import dev.slimevr.hid.HIDReceiverActions
import dev.slimevr.hid.HIDReceiverBehaviour
import dev.slimevr.hid.HIDTrackerListEntry
import dev.slimevr.hid.HIDTrackerListStatus
import dev.slimevr.hid.HID_ALL_TRACKERS
import dev.slimevr.hid.encodeHelloTracker
import dev.slimevr.logging.AppLogger
import solarxr_protocol.datatypes.DeviceOrigin
import solarxr_protocol.datatypes.TrackerStatus

private fun helloTrackerKey(hwid: String) = HIDPacketIdV3.HELLO_TRACKER to hwid

class HIDTrackerListBehaviour : HIDReceiverBehaviour {
	override fun observe(receiver: HIDReceiver) {
		receiver.packetEvents.on<HIDTrackerListEntry> { packet ->
			if (packet.hidId == HID_ALL_TRACKERS) {
				receiver.cancelCommand(helloTrackerKey(packet.hwid))
				receiver.appContext.server.context.state.value.devices.values
					.find { it.context.state.value.macAddress == packet.hwid && it.context.state.value.origin == DeviceOrigin.HID }
					?.context?.dispatch(DeviceActions.Update { copy(status = TrackerStatus.DISCONNECTED) })
				receiver.context.dispatch(HIDReceiverActions.DeviceUnregistered(packet.hwid))
				AppLogger.hid.info("Unpaired HID device ${packet.hwid}")
				return@on
			}

			if (packet.status == HIDTrackerListStatus.DISCONNECTED) {
				receiver.cancelCommand(helloTrackerKey(packet.hwid))
				return@on
			}

			receiver.sendCommandUntil(
				key = helloTrackerKey(packet.hwid),
				confirmation = HIDDeviceInfoV3::class,
				isConfirmed = { it.hidId == packet.hidId },
				encode = { encodeHelloTracker(packet.hidId) },
			)
		}.launchIn(receiver.context.scope)
	}
}
