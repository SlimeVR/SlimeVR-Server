package dev.slimevr.tracker.behaviours

import dev.slimevr.config.DevicesConfig
import dev.slimevr.config.DevicesConfigActions
import dev.slimevr.config.TrackerConfig
import dev.slimevr.tracker.Tracker
import dev.slimevr.tracker.TrackerBehaviour
import dev.slimevr.tracker.TrackerState
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import solarxr_protocol.datatypes.MagnetometerStatus
import solarxr_protocol.datatypes.MountingMethod

class TrackerConfigBehaviour(
	private val devices: DevicesConfig,
	private val hardwareId: String,
) : TrackerBehaviour {
	override fun observe(receiver: Tracker) {
		receiver.context.state
			.distinctUntilChangedBy {
				val saveMountingReset = receiver.settings.context.state.value.data.resetsConfig.saveMountingReset
				val headingAlignment = if (saveMountingReset) it.sessionCalibration.headingAlignment else null
				it.bodyPart to it.customName to it.mountingOrientation to it.magStatus to headingAlignment to it.boneOffsets
			}
			.drop(1)
			.onEach { state ->
				devices.context.dispatch(DevicesConfigActions.UpdateTracker(hardwareId) { applyStateToConfig(this, state, receiver.settings.context.state.value.data.resetsConfig.saveMountingReset) })
			}
			.launchIn(receiver.context.scope)
	}

	companion object {
		fun restoreFromConfig(state: TrackerState, config: TrackerConfig, saveMountingReset: Boolean): TrackerState = state.copy(
			bodyPart = config.bodyPart,
			customName = config.customName ?: state.customName,
			lastMountingMethod = if (saveMountingReset && config.mountingResetOrientation != null) MountingMethod.POSE else MountingMethod.MANUAL,
			mountingOrientation = config.mountingOrientation,
			sessionCalibration = if (saveMountingReset && config.mountingResetOrientation != null) {
				// Use mounting reset
				state.sessionCalibration.copy(headingAlignment = config.mountingResetOrientation)
			} else {
				// Use manual mounting
				state.sessionCalibration.copy(headingAlignment = config.mountingOrientation)
			},
			forceManualMounting = config.forceManualMounting,
			magStatus = when (config.magEnabled) {
				true -> MagnetometerStatus.ENABLED
				false -> MagnetometerStatus.DISABLED
				null -> state.magStatus
			},
			boneOffsets = state.boneOffsets + config.boneOffsets,
		)

		private fun applyStateToConfig(config: TrackerConfig, state: TrackerState, saveMountingReset: Boolean) = config.copy(
			bodyPart = state.bodyPart,
			customName = state.customName,
			mountingOrientation = state.mountingOrientation,
			mountingResetOrientation = if (saveMountingReset && state.lastMountingMethod != MountingMethod.MANUAL) state.sessionCalibration.headingAlignment else null,
			forceManualMounting = state.forceManualMounting,
			magEnabled = when (state.magStatus) {
				MagnetometerStatus.ENABLED -> true
				MagnetometerStatus.DISABLED -> false
				MagnetometerStatus.NOT_SUPPORTED -> config.magEnabled
			},
			boneOffsets = state.boneOffsets,
		)
	}
}
