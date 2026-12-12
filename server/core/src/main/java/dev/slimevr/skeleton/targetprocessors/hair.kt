package dev.slimevr.skeleton.targetprocessors

import dev.slimevr.skeleton.ComputedSkeleton
import dev.slimevr.skeleton.IKTargets
import dev.slimevr.skeleton.InputSkeleton
import dev.slimevr.skeleton.Skeleton
import dev.slimevr.skeleton.SkeletonTargetProcessor
import io.github.axisangles.ktmath.Vector3
import solarxr_protocol.datatypes.BodyPart

/**
 * Adds hair bones as IK goals with zero position targets.
 */
class HairTargetProcessor(val skeleton: Skeleton) : SkeletonTargetProcessor {
	override fun process(mutableIkTargets: IKTargets, inputSkeleton: InputSkeleton, fk: ComputedSkeleton, floorLevel: Float) {
		mutableIkTargets[BodyPart.HAIR_CENTER_1] = Vector3.ZERO
		mutableIkTargets[BodyPart.HAIR_CENTER_2] = Vector3.ZERO
		mutableIkTargets[BodyPart.HAIR_CENTER_3] = Vector3.ZERO
		mutableIkTargets[BodyPart.HAIR_CENTER_4] = Vector3.ZERO
		mutableIkTargets[BodyPart.HAIR_CENTER_5] = Vector3.ZERO
		mutableIkTargets[BodyPart.HAIR_CENTER_6] = Vector3.ZERO

		mutableIkTargets[BodyPart.HAIR_LEFT_1] = Vector3.ZERO
		mutableIkTargets[BodyPart.HAIR_LEFT_2] = Vector3.ZERO
		mutableIkTargets[BodyPart.HAIR_LEFT_3] = Vector3.ZERO
		mutableIkTargets[BodyPart.HAIR_LEFT_4] = Vector3.ZERO
		mutableIkTargets[BodyPart.HAIR_LEFT_5] = Vector3.ZERO
		mutableIkTargets[BodyPart.HAIR_LEFT_6] = Vector3.ZERO

		mutableIkTargets[BodyPart.HAIR_RIGHT_1] = Vector3.ZERO
		mutableIkTargets[BodyPart.HAIR_RIGHT_2] = Vector3.ZERO
		mutableIkTargets[BodyPart.HAIR_RIGHT_3] = Vector3.ZERO
		mutableIkTargets[BodyPart.HAIR_RIGHT_4] = Vector3.ZERO
		mutableIkTargets[BodyPart.HAIR_RIGHT_5] = Vector3.ZERO
		mutableIkTargets[BodyPart.HAIR_RIGHT_6] = Vector3.ZERO
	}
}
