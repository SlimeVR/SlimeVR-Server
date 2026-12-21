package dev.slimevr.hid.behaviours.v3

import dev.slimevr.AppContextProvider
import dev.slimevr.hid.HIDButton
import dev.slimevr.hid.HIDReceiver
import dev.slimevr.hid.HIDReceiverBehaviour
import solarxr_protocol.datatypes.TrackerActionMethod

class HIDButtonV3Behaviour(private val appContext: AppContextProvider) : HIDReceiverBehaviour {
	override fun observe(receiver: HIDReceiver) {
		receiver.packetEvents.on<HIDButton> { packet ->
			// TODO: probably handle a sensorId properly here. for glove sensor id 0 is the palm
			val tracker = receiver.getTracker(packet.hidId, 0) ?: return@on
			appContext.trackerActionManager.actionTriggered(
				tracker.context.state.value.id,
				"HIDButtonV3",
				TrackerActionMethod.BUTTON,
			)
		}.launchIn(receiver.context.scope)
	}
}
