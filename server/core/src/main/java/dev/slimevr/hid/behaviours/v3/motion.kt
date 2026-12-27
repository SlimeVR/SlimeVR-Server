package dev.slimevr.hid.behaviours.v3

import dev.slimevr.hid.HIDAccelerationV3
import dev.slimevr.hid.HIDMagnetometerV3
import dev.slimevr.hid.HIDReceiver
import dev.slimevr.hid.HIDReceiverBehaviour
import dev.slimevr.hid.HIDRotationBatteryLegacy
import dev.slimevr.hid.HIDRotationButtonLegacy
import dev.slimevr.hid.HIDRotationLegacy
import dev.slimevr.hid.HIDRotationMagLegacy
import dev.slimevr.hid.HIDRotationV3
import dev.slimevr.tracker.TrackerActions

class HIDMotionV3Behaviour : HIDReceiverBehaviour {
	override fun observe(receiver: HIDReceiver) {
		receiver.packetEvents.on<HIDRotationV3> { packet ->
			if (packet.sensorId == null) return@on
			receiver.getTracker(packet.hidId, packet.sensorId)?.context?.dispatch(TrackerActions.SetRotation(rotation = packet.rotation))
		}.launchIn(receiver.context.scope)

		receiver.packetEvents.on<HIDAccelerationV3> { packet ->
			if (packet.sensorId == null) return@on
			receiver.getTracker(packet.hidId, packet.sensorId)?.context?.dispatch(TrackerActions.SetRotation(acceleration = packet.acceleration))
		}.launchIn(receiver.context.scope)

		receiver.packetEvents.on<HIDMagnetometerV3> { packet ->
			if (packet.sensorId == null) return@on
			receiver.getTracker(packet.hidId, packet.sensorId)?.context?.dispatch(TrackerActions.SetRotation(magnetometer = packet.magnetometer))
		}.launchIn(receiver.context.scope)

		receiver.packetEvents.on<HIDRotationLegacy> { packet ->
			receiver.getTracker(packet.hidId, 0)?.context?.dispatch(TrackerActions.SetRotation(rotation = packet.rotation, acceleration = packet.acceleration))
		}.launchIn(receiver.context.scope)

		receiver.packetEvents.on<HIDRotationBatteryLegacy> { packet ->
			receiver.getTracker(packet.hidId, 0)?.context?.dispatch(TrackerActions.SetRotation(rotation = packet.rotation, acceleration = packet.acceleration))
		}.launchIn(receiver.context.scope)

		receiver.packetEvents.on<HIDRotationMagLegacy> { packet ->
			receiver.getTracker(packet.hidId, 0)?.context?.dispatch(TrackerActions.SetRotation(rotation = packet.rotation, magnetometer = packet.magnetometer))
		}.launchIn(receiver.context.scope)

		receiver.packetEvents.on<HIDRotationButtonLegacy> { packet ->
			receiver.getTracker(packet.hidId, 0)?.context?.dispatch(TrackerActions.SetRotation(rotation = packet.rotation, acceleration = packet.acceleration))
		}.launchIn(receiver.context.scope)
	}
}
