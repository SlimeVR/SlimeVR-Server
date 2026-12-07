package dev.slimevr.solarxr.rpc

import dev.slimevr.config.Settings
import dev.slimevr.config.SettingsActions
import dev.slimevr.config.TapDetectionConfig
import dev.slimevr.solarxr.SolarXRBridge
import dev.slimevr.solarxr.SolarXRBridgeBehaviour
import dev.slimevr.tapdetection.TapDetectionActions
import dev.slimevr.tapdetection.TapDetectionManager
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import solarxr_protocol.datatypes.BodyPart
import solarxr_protocol.datatypes.TrackerActionMethod
import solarxr_protocol.rpc.ChangeTrackerActionSettingsRequest
import solarxr_protocol.rpc.TrackerActionSettings
import solarxr_protocol.rpc.TrackerActionSettingsRequest
import solarxr_protocol.rpc.TrackerActionSettingsResponse
import solarxr_protocol.rpc.TrackerActionSetupModeRequest

internal fun buildTapDetectionSettingsResponse(config: TapDetectionConfig) = TrackerActionSettingsResponse(
	fullResetAction = TrackerActionSettings(
		enabled = config.fullResetEnabled,
		delay = config.fullResetDelay,
		bodyPart = config.fullResetBodyPart ?: BodyPart.NONE,
		method = TrackerActionMethod.TAP,
		taps = config.fullResetTaps.toUByte(),
	),
	yawResetAction = TrackerActionSettings(
		enabled = config.yawResetEnabled,
		delay = config.yawResetDelay,
		bodyPart = config.yawResetBodyPart ?: BodyPart.NONE,
		method = TrackerActionMethod.TAP,
		taps = config.yawResetTaps.toUByte(),
	),
	mountingResetAction = TrackerActionSettings(
		enabled = config.mountingResetEnabled,
		delay = config.mountingResetDelay,
		bodyPart = config.mountingResetBodyPart ?: BodyPart.NONE,
		method = TrackerActionMethod.TAP,
		taps = config.mountingResetTaps.toUByte(),
	),
	tapsTrackersOverThreshold = config.numberTrackersOverThreshold.toUByte(),
)

class TapDetectionBehaviour(
	private val settings: Settings,
	private val tapDetectionManager: TapDetectionManager,
) : SolarXRBridgeBehaviour {
	override fun observe(receiver: SolarXRBridge) {
		// Send config
		receiver.onRpc<TrackerActionSettingsRequest> { _, txId ->
			receiver.sendRpc(buildTapDetectionSettingsResponse(settings.context.state.value.data.tapDetectionConfig), txId)
		}.launchIn(receiver.context.scope)

		// Push config changes, including profile switches
		settings.context.state
			.map { buildTapDetectionSettingsResponse(it.data.tapDetectionConfig) }
			.distinctUntilChanged()
			.drop(1)
			.onEach(receiver::sendRpc)
			.launchIn(receiver.context.scope)

		// Receive config
		receiver.rpcDispatcher.on<ChangeTrackerActionSettingsRequest> { req ->
			settings.context.dispatch(
				SettingsActions.Update {
					copy(
						tapDetectionConfig = TapDetectionConfig(
							yawResetDelay = req.yawResetAction?.delay ?: 0f,
							fullResetDelay = req.fullResetAction?.delay ?: 0f,
							mountingResetDelay = req.mountingResetAction?.delay ?: 0f,
							yawResetEnabled = req.yawResetAction?.enabled == true,
							fullResetEnabled = req.fullResetAction?.enabled == true,
							mountingResetEnabled = req.mountingResetAction?.enabled == true,
							yawResetTaps = req.yawResetAction?.taps?.toInt() ?: 2,
							fullResetTaps = req.fullResetAction?.taps?.toInt() ?: 2,
							mountingResetTaps = req.mountingResetAction?.taps?.toInt() ?: 2,
							yawResetBodyPart = req.yawResetAction?.bodyPart,
							fullResetBodyPart = req.fullResetAction?.bodyPart,
							mountingResetBodyPart = req.mountingResetAction?.bodyPart,
							numberTrackersOverThreshold = req.tapsTrackersOverThreshold?.toInt() ?: 1,
						),
					)
				},
			)
		}.launchIn(receiver.context.scope)

		// Setup Mode (tap/button press to assign)
		receiver.rpcDispatcher.on<TrackerActionSetupModeRequest> { req ->
			tapDetectionManager.context.dispatch(TapDetectionActions.SetSetupMode(req.setupMode == true))
		}.launchIn(receiver.context.scope)
	}
}
