package dev.slimevr.hid

fun reduce(state: HIDReceiverState, action: HIDReceiverActions): HIDReceiverState = when (action) {
	is HIDReceiverActions.DeviceRegistered -> state.copy(
		devices = state.devices +
			(
					action.hidId to HIDTrackerDeviceRecord(
						hidId = action.hidId,
						address = action.address,
						deviceId = action.deviceId,
						trackerSensors = emptyMap(),
					)
			),
	)

	is HIDReceiverActions.TrackerRegistered -> {
		val existing = state.devices[action.hidId] ?: return state
		state.copy(devices = state.devices + (action.hidId to existing.copy(trackerSensors = existing.trackerSensors + (action.sensorId to action.trackerId))))
	}

	is HIDReceiverActions.DeviceUnregistered -> state.copy(
		devices = state.devices.filterValues { it.address != action.address },
	)

	is HIDReceiverActions.SetStatus -> state.copy(status = action.status)

	is HIDReceiverActions.SetProtocolVersion -> state.copy(protocolVersion = action.version)

	is HIDReceiverActions.SetCustomName -> state.copy(customName = action.customName)

	is HIDReceiverActions.UpdateDongleInfo -> action.transform(state)
}
