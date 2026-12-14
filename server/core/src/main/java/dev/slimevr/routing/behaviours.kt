package dev.slimevr.routing

import dev.slimevr.AppContextProvider
import dev.slimevr.util.allContextStates
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

class BoneRoutingBasicBehaviour(private val appContext: AppContextProvider) : BoneRoutingBehaviour {
	@OptIn(ExperimentalCoroutinesApi::class)
	override fun observe(receiver: BoneRoutingManager) {
		val server = appContext.server
		val settings = appContext.config.settings
		val skeleton = appContext.skeleton

		combine(
			settings.context.state.map { it.data.boneRoutingConfig }.distinctUntilChanged(),
			outputStatesFlow(appContext),
			skeleton.context.state.distinctUntilChanged { old, new -> old.paused == new.paused }.map { it.paused },
			::Triple,
		)
			.onEach { (config, outputStates, _) ->
				if (!config.automatic) {
					receiver.context.dispatch(
						BoneRoutingActions.SetRoutes(
							effectiveRoutes(config.manualRoutes.orEmpty(), outputStates),
						),
					)
				}
			}
			.flatMapLatest { (config, outputStates, trackingPaused) ->
				if (!config.automatic || trackingPaused) return@flatMapLatest emptyFlow()

				// Tracker state emits on every rotation packet, but only bodyPart/status matter here.
				// Dedup per tracker first, or combine gets resumed once per packet per tracker.
				allContextStates(server.context.state, { it.trackers.values }) { tracker ->
					tracker.context.state.distinctUntilChanged { a, b -> a.bodyPart == b.bodyPart && a.status == b.status }
				}
					.map(::trackedBodyParts)
					.distinctUntilChanged()
					.map { fineBodyParts -> Triple(config, outputStates, fineBodyParts) }
			}
			.onEach { (config, outputStates, fineBodyParts) ->
				val candidates = determineCandidateBones(fineBodyParts)
				receiver.context.dispatch(
					BoneRoutingActions.SetRoutes(
						effectiveRoutes(
							computeAutomaticRoutes(candidates, outputStates) + overrideRoutes(config),
							outputStates,
						),
					),
				)
			}
			.launchIn(receiver.context.scope)
	}
}
