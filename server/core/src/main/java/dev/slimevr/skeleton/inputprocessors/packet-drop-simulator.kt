package dev.slimevr.skeleton.inputprocessors

import dev.slimevr.skeleton.BodyPartMap
import dev.slimevr.skeleton.BoneInput
import dev.slimevr.skeleton.InputSkeleton
import dev.slimevr.skeleton.SkeletonInputProcessor
import dev.slimevr.skeleton.bodyPartMap
import kotlin.random.Random
import kotlin.time.ComparableTimeMark

/**
 * Used for simulating packet drop, leave commented for production.
 */
class PacketDropSimulatorInputProcessor(val randomPacketDrop: Float) : SkeletonInputProcessor {
	init {
		println("PacketDropSimulatorInputProcessor simulating ${randomPacketDrop * 100}% packet drop.")
	}

	val lastBone: BodyPartMap<BoneInput> = bodyPartMap()
	val lastPoseTime: BodyPartMap<ComparableTimeMark> = bodyPartMap()
	override fun process(mutableInputSkeleton: InputSkeleton, skeletonHeight: Float) {
		mutableInputSkeleton.forEach { (part, input) ->
			val isNewData = lastPoseTime[part] != mutableInputSkeleton[part]?.poseTime
			lastPoseTime[part] = mutableInputSkeleton[part]?.poseTime
			if (isNewData) {
				val dropPacket = Random.nextFloat() < randomPacketDrop
				if (!dropPacket) {
					lastBone[part] = input
				} else if (lastBone[part] != null) {
					mutableInputSkeleton[part] = lastBone[part]
				}
			} else if (lastBone[part] != null) {
				mutableInputSkeleton[part] = lastBone[part]
			}
		}
	}
}
