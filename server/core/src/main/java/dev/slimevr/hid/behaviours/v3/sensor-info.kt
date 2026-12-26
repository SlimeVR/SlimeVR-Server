package dev.slimevr.hid.behaviours.v3

import dev.slimevr.hid.HIDReceiver
import dev.slimevr.hid.HIDReceiverBehaviour
import dev.slimevr.hid.HIDSensorInfo
import dev.slimevr.hid.behaviours.ensureHidTracker
import dev.slimevr.tracker.TrackerActions
import solarxr_protocol.datatypes.BodyPart

class HIDSensorInfoBehaviour : HIDReceiverBehaviour {
	override fun observe(receiver: HIDReceiver) {
		receiver.packetEvents.on<HIDSensorInfo> { packet ->
			val device = receiver.getDevice(packet.hidId) ?: return@on
			val tracker = ensureHidTracker(receiver, packet.hidId, packet.sensorId, deviceId = device.context.state.value.id, packet.imuType) ?: return@on
			val bodyPart = packet.defaultBodyPosition.takeIf { it != 0 }?.let { BodyPart.fromValue(it.toUByte()) }
			tracker.context.dispatch(
				TrackerActions.Update {
					copy(
						imuType = packet.imuType,
						magStatus = packet.magStatus,
						completedRestCalibration = true,
						intendedBodyPart = intendedBodyPart,
						bodyPart = bodyPart ?: intendedBodyPart,
					)
				},
			)
		}.launchIn(receiver.context.scope)
	}
}
