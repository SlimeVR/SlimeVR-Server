package dev.slimevr.skeleton.inputprocessors

import dev.slimevr.skeleton.InputSkeleton
import dev.slimevr.skeleton.ResettableSkeletonProcessor
import dev.slimevr.skeleton.SkeletonInputProcessor
import io.github.axisangles.ktmath.EulerAngles
import io.github.axisangles.ktmath.EulerOrder
import io.github.axisangles.ktmath.Quaternion
import io.github.axisangles.ktmath.Vector3
import solarxr_protocol.datatypes.BodyPart
import solarxr_protocol.rpc.ResetType
import kotlin.math.exp
import kotlin.ranges.coerceIn
import kotlin.text.compareTo
import kotlin.text.toFloat

/**
 * Simulates hair chain rotation compounding across hair joints
 */
class HairChainInputProcessor : SkeletonInputProcessor {
	/**
	 * First element is the BodyPart whose BoneInput is not actively receiving data.
	 *
	 * Second element contains a set of BodyParts whose rotation should be used as a fallback prioritized from first to last.
	 * First active bone will be prioritized. If none are active, the last bone is used.
	 */
	private val hairToSources = arrayOf(
		BodyPart.HAIR_CENTER_1 to arrayOf(BodyPart.HAIR_CENTER_2,
			BodyPart.HAIR_CENTER_3, BodyPart.HAIR_CENTER_4, BodyPart.HAIR_CENTER_5,
			BodyPart.HAIR_CENTER_6, BodyPart.HEAD),

		BodyPart.HAIR_CENTER_2 to arrayOf(BodyPart.HAIR_CENTER_1,
			BodyPart.HAIR_CENTER_3, BodyPart.HAIR_CENTER_4, BodyPart.HAIR_CENTER_5,
			BodyPart.HAIR_CENTER_6, BodyPart.HEAD),

		BodyPart.HAIR_CENTER_3 to arrayOf(BodyPart.HAIR_CENTER_2, BodyPart.HAIR_CENTER_4,
			BodyPart.HAIR_CENTER_5, BodyPart.HAIR_CENTER_6,
			BodyPart.HAIR_CENTER_1, BodyPart.HEAD),

		BodyPart.HAIR_CENTER_4 to arrayOf(BodyPart.HAIR_CENTER_3, BodyPart.HAIR_CENTER_5,
			BodyPart.HAIR_CENTER_6, BodyPart.HAIR_CENTER_2,
			BodyPart.HAIR_CENTER_1, BodyPart.HEAD),

		BodyPart.HAIR_CENTER_5 to arrayOf(BodyPart.HAIR_CENTER_4, BodyPart.HAIR_CENTER_6,
			BodyPart.HAIR_CENTER_3, BodyPart.HAIR_CENTER_2,
			BodyPart.HAIR_CENTER_1, BodyPart.HEAD),

		BodyPart.HAIR_CENTER_6 to arrayOf(BodyPart.HAIR_CENTER_5, BodyPart.HAIR_CENTER_4,
			BodyPart.HAIR_CENTER_3, BodyPart.HAIR_CENTER_2,
			BodyPart.HAIR_CENTER_1, BodyPart.HEAD),

		BodyPart.HAIR_LEFT_1 to arrayOf(BodyPart.HAIR_LEFT_2,
			BodyPart.HAIR_LEFT_3, BodyPart.HAIR_LEFT_4, BodyPart.HAIR_LEFT_5,
			BodyPart.HAIR_LEFT_6, BodyPart.HEAD),

		BodyPart.HAIR_LEFT_2 to arrayOf(BodyPart.HAIR_LEFT_1,
			BodyPart.HAIR_LEFT_3, BodyPart.HAIR_LEFT_4, BodyPart.HAIR_LEFT_5,
			BodyPart.HAIR_LEFT_6, BodyPart.HEAD),

		BodyPart.HAIR_LEFT_3 to arrayOf(BodyPart.HAIR_LEFT_2, BodyPart.HAIR_LEFT_4,
			BodyPart.HAIR_LEFT_5, BodyPart.HAIR_LEFT_6,
			BodyPart.HAIR_LEFT_1, BodyPart.HEAD),

		BodyPart.HAIR_LEFT_4 to arrayOf(BodyPart.HAIR_LEFT_3, BodyPart.HAIR_LEFT_5,
			BodyPart.HAIR_LEFT_6, BodyPart.HAIR_LEFT_2,
			BodyPart.HAIR_LEFT_1, BodyPart.HEAD),

		BodyPart.HAIR_LEFT_5 to arrayOf(BodyPart.HAIR_LEFT_4, BodyPart.HAIR_LEFT_6,
			BodyPart.HAIR_LEFT_3, BodyPart.HAIR_LEFT_2,
			BodyPart.HAIR_LEFT_1, BodyPart.HEAD),

		BodyPart.HAIR_LEFT_6 to arrayOf(BodyPart.HAIR_LEFT_5, BodyPart.HAIR_LEFT_4,
			BodyPart.HAIR_LEFT_3, BodyPart.HAIR_LEFT_2,
			BodyPart.HAIR_LEFT_1, BodyPart.HEAD),

		BodyPart.HAIR_RIGHT_1 to arrayOf(BodyPart.HAIR_RIGHT_2,
			BodyPart.HAIR_RIGHT_3, BodyPart.HAIR_RIGHT_4, BodyPart.HAIR_RIGHT_5,
			BodyPart.HAIR_RIGHT_6, BodyPart.HEAD),

		BodyPart.HAIR_RIGHT_2 to arrayOf(BodyPart.HAIR_RIGHT_1,
			BodyPart.HAIR_RIGHT_3, BodyPart.HAIR_RIGHT_4, BodyPart.HAIR_RIGHT_5,
			BodyPart.HAIR_RIGHT_6, BodyPart.HEAD),

		BodyPart.HAIR_RIGHT_3 to arrayOf(BodyPart.HAIR_RIGHT_2, BodyPart.HAIR_RIGHT_4,
			BodyPart.HAIR_RIGHT_5, BodyPart.HAIR_RIGHT_6,
			BodyPart.HAIR_RIGHT_1, BodyPart.HEAD),

		BodyPart.HAIR_RIGHT_4 to arrayOf(BodyPart.HAIR_RIGHT_3, BodyPart.HAIR_RIGHT_5,
			BodyPart.HAIR_RIGHT_6, BodyPart.HAIR_RIGHT_2,
			BodyPart.HAIR_RIGHT_1, BodyPart.HEAD),

		BodyPart.HAIR_RIGHT_5 to arrayOf(BodyPart.HAIR_RIGHT_4, BodyPart.HAIR_RIGHT_6,
			BodyPart.HAIR_RIGHT_3, BodyPart.HAIR_RIGHT_2,
			BodyPart.HAIR_RIGHT_1, BodyPart.HEAD),

		BodyPart.HAIR_RIGHT_6 to arrayOf(BodyPart.HAIR_RIGHT_5, BodyPart.HAIR_RIGHT_4,
			BodyPart.HAIR_RIGHT_3, BodyPart.HAIR_RIGHT_2,
			BodyPart.HAIR_RIGHT_1, BodyPart.HEAD),
		)

	override fun process(mutableInputSkeleton: InputSkeleton, skeletonHeight: Float) {
		for ((bodyPart, sources) in hairToSources) {
			val bone = mutableInputSkeleton[bodyPart] ?: continue
			if (bone.isRotationActive) continue

			val closestActiveBoneOrLast = sources.firstNotNullOfOrNull { part ->
				mutableInputSkeleton[part]?.takeIf { it.isRotationActive }
			} ?: mutableInputSkeleton[sources.last()] ?: continue

			mutableInputSkeleton[bodyPart] = bone.copy(rotation = closestActiveBoneOrLast.rotation)
		}
	}
}





