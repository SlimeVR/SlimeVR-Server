package dev.slimevr.vrcosc

import com.jme3.math.FastMath
import dev.slimevr.osc.OscArg
import dev.slimevr.osc.OscContent
import dev.slimevr.osc.OscMessage
import dev.slimevr.skeleton.BoneState
import io.github.axisangles.ktmath.EulerOrder
import solarxr_protocol.datatypes.BodyPart

private const val MAXIMUM_ABSOLUTE_HAIR_RANGE = 90

internal fun buildHairMessages(bones: Map<BodyPart, BoneState>): List<OscContent> {
	val messages = mutableListOf<OscContent>()

	val head = bones[BodyPart.HEAD] ?: return messages
	val chest = bones[BodyPart.UPPER_CHEST] ?: return messages

	val centerHair1 = bones[BodyPart.HAIR_CENTER_1] ?: return messages
	val centerHair2 = bones[BodyPart.HAIR_CENTER_2] ?: return messages
	val centerHair3 = bones[BodyPart.HAIR_CENTER_3] ?: return messages
	val centerHair4 = bones[BodyPart.HAIR_CENTER_4] ?: return messages
	val centerHair5 = bones[BodyPart.HAIR_CENTER_5] ?: return messages
	val centerHair6 = bones[BodyPart.HAIR_CENTER_6] ?: return messages

	val leftHair1 = bones[BodyPart.HAIR_LEFT_1] ?: return messages
	val leftHair2 = bones[BodyPart.HAIR_LEFT_2] ?: return messages
	val leftHair3 = bones[BodyPart.HAIR_LEFT_3] ?: return messages
	val leftHair4 = bones[BodyPart.HAIR_LEFT_4] ?: return messages
	val leftHair5 = bones[BodyPart.HAIR_LEFT_5] ?: return messages
	val leftHair6 = bones[BodyPart.HAIR_LEFT_6] ?: return messages

	val rightHair1 = bones[BodyPart.HAIR_RIGHT_1] ?: return messages
	val rightHair2 = bones[BodyPart.HAIR_RIGHT_2] ?: return messages
	val rightHair3 = bones[BodyPart.HAIR_RIGHT_3] ?: return messages
	val rightHair4 = bones[BodyPart.HAIR_RIGHT_4] ?: return messages
	val rightHair5 = bones[BodyPart.HAIR_RIGHT_5] ?: return messages
	val rightHair6 = bones[BodyPart.HAIR_RIGHT_6] ?: return messages

	processHair(chest, head ,"Head", messages);

	processHair(head, centerHair1 ,"Hair_Center", messages);
	processHair(head, centerHair2, "Hair_Center_2",messages);
	processHair(head, centerHair3, "Hair_Center_3", messages);
	processHair(head, centerHair4, "Hair_Center_4",messages);
	processHair(head, centerHair5, "Hair_Center_5",messages);
	processHair(head, centerHair6, "Hair_Center_6",messages);

	processHair(head, leftHair1, "Hair_Left", messages);
	processHair(head, leftHair2, "Hair_Left_2",messages);
	processHair(head, leftHair3, "Hair_Left_3",messages);
	processHair(head, leftHair4, "Hair_Left_4",messages);
	processHair(head, leftHair5, "Hair_Left_5",messages);
	processHair(head, leftHair6, "Hair_Left_6",messages);

	processHair(head, rightHair1,"Hair_Right", messages);
	processHair(head, rightHair2,"Hair_Right_2", messages);
	processHair(head, rightHair3,"Hair_Right_3",messages);
	processHair(head, rightHair4,"Hair_Right_4",messages);
	processHair(head, rightHair5,"Hair_Right_5", messages);
	processHair(head, rightHair6,"Hair_Right_6",messages);

	return messages
}

private fun processHair(
	head: BoneState,
	hair: BoneState,
	path: String,
	messages: MutableList<OscContent>,
) {
	val headRot = head.rotation
	val hairRot = hair.rotation
	val baseRelative = headRot.inv() * hairRot

	val baseEuler = baseRelative.toEulerAngles(EulerOrder.XYZ)
	val basePitch = baseEuler.x * FastMath.RAD_TO_DEG
	val baseRoll = baseEuler.z * FastMath.RAD_TO_DEG
	val baseYaw = baseEuler.y * FastMath.RAD_TO_DEG

	val hairPitchValue = (basePitch / MAXIMUM_ABSOLUTE_HAIR_RANGE).coerceIn(-1f, 1f)
	val hairRollValue = (baseRoll / MAXIMUM_ABSOLUTE_HAIR_RANGE).coerceIn(-1f, 1f)
	val hairYawValue = (baseYaw / MAXIMUM_ABSOLUTE_HAIR_RANGE).coerceIn(-1f, 1f)

	messages.addAll(
		listOf(
			OscContent.Message(OscMessage("/avatar/parameters/" + path + "_X", listOf(OscArg.Float(hairPitchValue)))),
			OscContent.Message(OscMessage("/avatar/parameters/" + path + "_Z", listOf(OscArg.Float(hairRollValue)))),
			OscContent.Message(OscMessage("/avatar/parameters/" + path + "_Y", listOf(OscArg.Float(hairYawValue)))),
		),
	)
}



