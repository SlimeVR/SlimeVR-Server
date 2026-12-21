package dev.slimevr.hid.behaviours.v3

import dev.slimevr.hid.HIDDongleInfo
import dev.slimevr.hid.HIDReceiver
import dev.slimevr.hid.HIDReceiverActions
import dev.slimevr.hid.HIDReceiverBehaviour
import dev.slimevr.hid.encodeHelloDongle
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

class HIDDongleInfoBehaviour : HIDReceiverBehaviour {
	override fun observe(receiver: HIDReceiver) {

		receiver.context.scope.launch {
			while (isActive) {
				delay(10.seconds)
				receiver.sendCommand(encodeHelloDongle(sendAll = false))
			}
		}

		receiver.packetEvents.on<HIDDongleInfo> { packet ->
			receiver.context.dispatch(
				HIDReceiverActions.UpdateDongleInfo {
					when (packet) {
						is HIDDongleInfo.BasicDongleInfo -> copy(hardwareAddress = packet.hwid, hardwareRevision = packet.hardwareRevision.toString())
						is HIDDongleInfo.Model -> copy(model = packet.value)
						is HIDDongleInfo.Manufacturer -> copy(manufacturer = packet.value)
						is HIDDongleInfo.FirmwareVersion -> copy(firmwareVersion = packet.value)
						is HIDDongleInfo.FirmwareDate -> copy(firmwareDate = packet.value)
						is HIDDongleInfo.CustomHardwareType -> copy(boardType = packet.value)
					}
				},
			)
		}.launchIn(receiver.context.scope)
	}
}
