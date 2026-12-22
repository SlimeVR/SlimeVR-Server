package dev.slimevr.hid.behaviours.v3

import dev.slimevr.AppContextProvider
import dev.slimevr.hid.HIDButton
import dev.slimevr.hid.HIDDataLegacy
import dev.slimevr.hid.HIDReceiver
import dev.slimevr.hid.HIDReceiverBehaviour
import dev.slimevr.hid.HIDRotationButtonLegacy
import solarxr_protocol.datatypes.TrackerActionMethod

class HIDButtonV3Behaviour(private val appContext: AppContextProvider) : HIDReceiverBehaviour {
	private val lastLegacyButton = mutableMapOf<Int, Int>()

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

		receiver.packetEvents.on<HIDDataLegacy> { onLegacyButton(receiver, it.hidId, it.button) }
			.launchIn(receiver.context.scope)
		receiver.packetEvents.on<HIDRotationButtonLegacy> { onLegacyButton(receiver, it.hidId, it.button) }
			.launchIn(receiver.context.scope)
	}

	// Legacy packets 6/7 repeat the button state, so only a newly set bit fires the action
	private suspend fun onLegacyButton(receiver: HIDReceiver, hidId: Int, button: Int) {
		val fired = (button and (lastLegacyButton[hidId] ?: 0).inv()) and LEGACY_BUTTON_ACTION_MASK != 0
		lastLegacyButton[hidId] = button
		if (!fired) return
		val tracker = receiver.getTracker(hidId, 0) ?: return
		appContext.trackerActionManager.actionTriggered(
			tracker.context.state.value.id,
			"HIDButtonV3",
			TrackerActionMethod.BUTTON,
		)
	}

	companion object {
		private const val LEGACY_BUTTON_ACTION_MASK = 0b11
	}
}
