package dev.slimevr.bvh

import dev.slimevr.config.ConfigStorage
import dev.slimevr.logging.AppLogger
import dev.slimevr.skeleton.Skeleton
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

private suspend fun resolveBvhPath(storage: ConfigStorage, path: String): String? {
	if (path.lowercase().endsWith(".bvh")) return path
	if (!storage.ensureDirectory(path)) {
		AppLogger.bvh.error("Failed to create recording directory \"${storage.displayPath(path)}\"")
		return null
	}

	var index = 1
	while (true) {
		val candidate = "$path/BVH-Recording${index++}.bvh"
		if (!storage.exists(candidate)) return candidate
	}
}

// Skeleton.DEFAULT_HZ should be a multiple of this to have the most accuracy,
// but this doesn't guarantee the recording will be this exact framerate
// (actually a bit lower, and then we mark the average frame time)
private const val RECORDING_HZ = 125
class BVHRecordingBehaviour(
	private val skeleton: Skeleton,
	private val storage: ConfigStorage,
) : BVHBehaviourType {
	override fun observe(receiver: BVHManager) {
		var stream: BvhStream? = null

		receiver.context.state
			.distinctUntilChanged { old, new -> old.recording == new.recording && old.recordingPath == new.recordingPath }
			.onEach {
				if (it.recording && stream == null) {
					val resolvedPath = resolveBvhPath(storage, it.recordingPath ?: return@onEach)
					if (resolvedPath == null) {
						receiver.context.dispatch(BVHActions.StopRecording)
						return@onEach
					}
					try {
						AppLogger.bvh.info("Opening BVH recording at ${storage.displayPath(resolvedPath)}")
						stream = BvhStream(storage.openTextFile(resolvedPath)).also { stream ->
							val tPose = skeleton.tPose
							stream.writeHeader(tPose)
							stream.writeFrame(tPose)
						}
					} catch (e: Exception) {
						AppLogger.bvh.error(e, "Failed to start BVH recording")
						receiver.context.dispatch(BVHActions.StopRecording)
					}
				} else if (!it.recording && stream != null) {
					try {
						AppLogger.bvh.info("Finalizing BVH recording")
						stream?.close()
					} catch (e: Exception) {
						AppLogger.bvh.error(e, "Failed to finalize BVH recording")
					} finally {
						stream = null
					}
				}
			}.launchIn(receiver.context.scope)

		// Skeleton is at 500hz, but we want to record at a lower hz.
		val hzDivider = skeleton.hz / RECORDING_HZ
		var index = hzDivider
		skeleton.computed.onEach { computedSkeleton ->
			try {
				stream?.let {
					if (index >= hzDivider) {
						it.writeFrame(computedSkeleton)
						index = 0
					} else {
						index++
					}
				}
			} catch (e: Exception) {
				AppLogger.bvh.error(e, "Failed to write BVH frame")
				receiver.context.dispatch(BVHActions.StopRecording)
			}
		}.launchIn(receiver.context.scope)
	}
}
