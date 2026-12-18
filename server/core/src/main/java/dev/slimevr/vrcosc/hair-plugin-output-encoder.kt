package dev.slimevr.vrcosc

import com.jme3.math.FastMath
import dev.slimevr.osc.OscArg
import dev.slimevr.osc.OscContent
import dev.slimevr.osc.OscMessage
import dev.slimevr.skeleton.BoneState
import io.github.axisangles.ktmath.EulerOrder
import io.github.axisangles.ktmath.Quaternion
import io.github.axisangles.ktmath.Vector3
import solarxr_protocol.datatypes.BodyPart
import kotlin.math.sqrt

private const val MAXIMUM_ABSOLUTE_HAIR_RANGE = 90

internal fun buildHairMessages(bones: Map<BodyPart, BoneState>): List<OscContent> {
	val messages = mutableListOf<OscContent>()

	val head = bones[BodyPart.HEAD]
	val chest = bones[BodyPart.UPPER_CHEST]

	val centerHair1 = bones[BodyPart.HAIR_CENTER_1]
	val centerHair2 = bones[BodyPart.HAIR_CENTER_2]
	val centerHair3 = bones[BodyPart.HAIR_CENTER_3]
	val centerHair4 = bones[BodyPart.HAIR_CENTER_4]
	val centerHair5 = bones[BodyPart.HAIR_CENTER_5]
	val centerHair6 = bones[BodyPart.HAIR_CENTER_6]

	val leftHair1 = bones[BodyPart.HAIR_LEFT_1]
	val leftHair2 = bones[BodyPart.HAIR_LEFT_2]
	val leftHair3 = bones[BodyPart.HAIR_LEFT_3]
	val leftHair4 = bones[BodyPart.HAIR_LEFT_4]
	val leftHair5 = bones[BodyPart.HAIR_LEFT_5]
	val leftHair6 = bones[BodyPart.HAIR_LEFT_6]

	val rightHair1 = bones[BodyPart.HAIR_RIGHT_1]
	val rightHair2 = bones[BodyPart.HAIR_RIGHT_2]
	val rightHair3 = bones[BodyPart.HAIR_RIGHT_3]
	val rightHair4 = bones[BodyPart.HAIR_RIGHT_4]
	val rightHair5 = bones[BodyPart.HAIR_RIGHT_5]
	val rightHair6 = bones[BodyPart.HAIR_RIGHT_6]

	processHair(chest, head ,"Head", messages, HairAxis.Y);

	processHair(head, centerHair1,"Hair_Center", messages,HairAxis.XZ);
	// processHair(head, centerHair2, "Hair_Center_2",messages,HairAxis.XZ);
	// processHair(head, centerHair3, "Hair_Center_3", messages,HairAxis.XZ);
	// processHair(head, centerHair4, "Hair_Center_4",messages,HairAxis.XZ);
	// processHair(head, centerHair5, "Hair_Center_5",messages,HairAxis.XZ);
	// processHair(head, centerHair6, "Hair_Center_6",messages,HairAxis.XZ);

	processHair(head, leftHair1, "Hair_Left", messages,HairAxis.XZ);
	// processHair(head, leftHair2, "Hair_Left_2",messages,HairAxis.XZ);
	// processHair(head, leftHair3, "Hair_Left_3",messages,HairAxis.XZ);
	// processHair(head, leftHair4, "Hair_Left_4",messages,HairAxis.XZ);
	// processHair(head, leftHair5, "Hair_Left_5",messages,HairAxis.XZ);
	// processHair(head, leftHair6, "Hair_Left_6",messages,HairAxis.XZ);

	processHair(head, rightHair1,"Hair_Right", messages,HairAxis.XZ);
	// processHair(head, rightHair2,"Hair_Right_2", messages,HairAxis.XZ);
	// processHair(head, rightHair3,"Hair_Right_3",messages,HairAxis.XZ);
	// processHair(head, rightHair4,"Hair_Right_4",messages,HairAxis.XZ);
	// processHair(head, rightHair5,"Hair_Right_5", messages,HairAxis.XZ);
	// processHair(head, rightHair6,"Hair_Right_6",messages,HairAxis.XZ);

	return messages
}
private enum class HairAxis {
	XZ, Y
}
private fun processHair(
	head: BoneState?,
	hair: BoneState?,
	path: String,
	messages: MutableList<OscContent>,
	axisSent: HairAxis
) {
	if(head != null){
	val headRot = head.rotation
	if(hair != null) {
		val hairRot = hair.rotation
		var baseRelative = (headRot.inv() * hairRot).unit()

		if (axisSent == HairAxis.XZ) {
			val yawLength = sqrt(
				baseRelative.w * baseRelative.w +
					baseRelative.y * baseRelative.y
			)

			if (yawLength > 0.00001f) {
				val yaw = Quaternion(
					baseRelative.w / yawLength,
					0f,
					baseRelative.y / yawLength,
					0f
				)

				baseRelative = (yaw.inv() * baseRelative).unit()
			}
		}
		val baseEuler = baseRelative.toEulerAngles(EulerOrder.XYZ)
		val basePitch = baseEuler.x * FastMath.RAD_TO_DEG
		val baseRoll = baseEuler.z * FastMath.RAD_TO_DEG
		val baseYaw = baseEuler.y * FastMath.RAD_TO_DEG

		val hairPitchValue =
			(basePitch / MAXIMUM_ABSOLUTE_HAIR_RANGE).coerceIn(-1f, 1f) * -1
		val hairRollValue =
			(baseRoll / MAXIMUM_ABSOLUTE_HAIR_RANGE).coerceIn(-1f, 1f)
		val hairYawValue = (baseYaw / MAXIMUM_ABSOLUTE_HAIR_RANGE).coerceIn(-1f, 1f)

		if(axisSent == HairAxis.XZ) {
			messages.addAll(
				listOf(
					OscContent.Message(
						OscMessage(
							"/avatar/parameters/" + path + "_X",
							listOf(OscArg.Float(hairPitchValue))
						)
					),
					OscContent.Message(
						OscMessage(
							"/avatar/parameters/" + path + "_Z",
							listOf(OscArg.Float(hairRollValue))
						)
					),
				),
			)
		}
			if(axisSent == HairAxis.Y) {
				messages.addAll(
					listOf(
						OscContent.Message(
							OscMessage(
								"/avatar/parameters/" + path + "_Y",
								listOf(OscArg.Float(hairYawValue))
							)
						),
					),
				)
			}
	}
	}
}



