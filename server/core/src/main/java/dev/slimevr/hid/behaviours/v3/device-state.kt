package dev.slimevr.hid.behaviours.v3

import dev.slimevr.device.DeviceActions
import dev.slimevr.hid.HIDDeviceStateV3
import dev.slimevr.hid.HIDReceiver
import dev.slimevr.hid.HIDReceiverBehaviour
import dev.slimevr.hid.HIDRotationBatteryLegacy
import dev.slimevr.hid.HIDRuntimeLegacy
import dev.slimevr.hid.HIDStatusLegacy
import dev.slimevr.hid.HID_TIME_UNKNOWN
import dev.slimevr.tracker.TrackerActions

class HIDDeviceStateBehaviour : HIDReceiverBehaviour {
	override fun observe(receiver: HIDReceiver) {
		receiver.packetEvents.on<HIDDeviceStateV3> { packet ->
			receiver.getDevice(packet.hidId)?.context?.dispatch(
				DeviceActions.Update {
					copy(
						batteryLevel = packet.batteryLevel,
						batteryVoltage = packet.batteryVoltage,
						batteryRemainingRuntime = if (packet.runtimeSeconds == HID_TIME_UNKNOWN) {
							batteryRemainingRuntime
						} else {
							packet.runtimeSeconds * 1000
						},
					)
				},
			)
			val sensorTemp = packet.sensorTemp
			if (sensorTemp != null) {
				receiver.getTrackers(packet.hidId).forEach { it.context.dispatch(TrackerActions.Update { copy(imuTemp = sensorTemp) }) }
			}
		}.launchIn(receiver.context.scope)

		receiver.packetEvents.on<HIDRotationBatteryLegacy> { packet ->
			receiver.getDevice(packet.hidId)?.context?.dispatch(
				DeviceActions.Update { copy(batteryLevel = packet.batteryLevel, batteryVoltage = packet.batteryVoltage) },
			)
			receiver.getTracker(packet.hidId, 0)?.context?.dispatch(TrackerActions.Update { copy(imuTemp = packet.sensorTemp) })
		}.launchIn(receiver.context.scope)

		receiver.packetEvents.on<HIDRuntimeLegacy> { packet ->
			// -1: not yet known (keep existing value); 0: N/A (e.g. charging)
			if (packet.runtime >= 0) {
				receiver.getDevice(packet.hidId)?.context?.dispatch(
					DeviceActions.Update { copy(batteryRemainingRuntime = packet.runtime) },
				)
			}
		}.launchIn(receiver.context.scope)

		receiver.packetEvents.on<HIDStatusLegacy> { packet ->
			if (receiver.getTracker(packet.hidId, 0) == null) return@on
			receiver.getDevice(packet.hidId)?.context?.dispatch(DeviceActions.Update { copy(status = packet.status) })
		}.launchIn(receiver.context.scope)
	}
}
