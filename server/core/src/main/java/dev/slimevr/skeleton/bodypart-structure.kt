package dev.slimevr.skeleton

import solarxr_protocol.datatypes.BodyPart

val BODY_PART_HIERARCHY_MAP: BodyPartMap<Array<BodyPart>> = BodyPartMap(
	mapOf(
		BodyPart.HEAD to arrayOf(
			BodyPart.NECK,
			BodyPart.HAIR_CENTER_1,
			BodyPart.HAIR_LEFT_1,
			BodyPart.HAIR_RIGHT_1,
		),
		BodyPart.HAIR_CENTER_1 to arrayOf(BodyPart.HAIR_CENTER_2),
		BodyPart.HAIR_CENTER_2 to arrayOf(BodyPart.HAIR_CENTER_3),
		BodyPart.HAIR_CENTER_3 to arrayOf(BodyPart.HAIR_CENTER_4),
		BodyPart.HAIR_CENTER_4 to arrayOf(BodyPart.HAIR_CENTER_5),
		BodyPart.HAIR_CENTER_5 to arrayOf(BodyPart.HAIR_CENTER_6),
		BodyPart.HAIR_LEFT_1 to arrayOf(BodyPart.HAIR_LEFT_2),
		BodyPart.HAIR_LEFT_2 to arrayOf(BodyPart.HAIR_LEFT_3),
		BodyPart.HAIR_LEFT_3 to arrayOf(BodyPart.HAIR_LEFT_4),
		BodyPart.HAIR_LEFT_4 to arrayOf(BodyPart.HAIR_LEFT_5),
		BodyPart.HAIR_LEFT_5 to arrayOf(BodyPart.HAIR_LEFT_6),
		BodyPart.HAIR_RIGHT_1 to arrayOf(BodyPart.HAIR_RIGHT_2),
		BodyPart.HAIR_RIGHT_2 to arrayOf(BodyPart.HAIR_RIGHT_3),
		BodyPart.HAIR_RIGHT_3 to arrayOf(BodyPart.HAIR_RIGHT_4),
		BodyPart.HAIR_RIGHT_4 to arrayOf(BodyPart.HAIR_RIGHT_5),
		BodyPart.HAIR_RIGHT_5 to arrayOf(BodyPart.HAIR_RIGHT_6),
		BodyPart.NECK to arrayOf(BodyPart.UPPER_CHEST, BodyPart.LEFT_SHOULDER, BodyPart.RIGHT_SHOULDER),

		BodyPart.LEFT_SHOULDER to arrayOf(BodyPart.LEFT_UPPER_ARM),
		BodyPart.LEFT_UPPER_ARM to arrayOf(BodyPart.LEFT_LOWER_ARM),
		BodyPart.LEFT_LOWER_ARM to arrayOf(BodyPart.LEFT_HAND),

		BodyPart.LEFT_HAND to arrayOf(
			BodyPart.LEFT_THUMB_METACARPAL,
			BodyPart.LEFT_INDEX_PROXIMAL,
			BodyPart.LEFT_MIDDLE_PROXIMAL,
			BodyPart.LEFT_RING_PROXIMAL,
			BodyPart.LEFT_LITTLE_PROXIMAL,
		),
		BodyPart.LEFT_THUMB_METACARPAL to arrayOf(BodyPart.LEFT_THUMB_PROXIMAL),
		BodyPart.LEFT_THUMB_PROXIMAL to arrayOf(BodyPart.LEFT_THUMB_DISTAL),
		BodyPart.LEFT_INDEX_PROXIMAL to arrayOf(BodyPart.LEFT_INDEX_INTERMEDIATE),
		BodyPart.LEFT_INDEX_INTERMEDIATE to arrayOf(BodyPart.LEFT_INDEX_DISTAL),
		BodyPart.LEFT_MIDDLE_PROXIMAL to arrayOf(BodyPart.LEFT_MIDDLE_INTERMEDIATE),
		BodyPart.LEFT_MIDDLE_INTERMEDIATE to arrayOf(BodyPart.LEFT_MIDDLE_DISTAL),
		BodyPart.LEFT_RING_PROXIMAL to arrayOf(BodyPart.LEFT_RING_INTERMEDIATE),
		BodyPart.LEFT_RING_INTERMEDIATE to arrayOf(BodyPart.LEFT_RING_DISTAL),
		BodyPart.LEFT_LITTLE_PROXIMAL to arrayOf(BodyPart.LEFT_LITTLE_INTERMEDIATE),
		BodyPart.LEFT_LITTLE_INTERMEDIATE to arrayOf(BodyPart.LEFT_LITTLE_DISTAL),

		BodyPart.RIGHT_SHOULDER to arrayOf(BodyPart.RIGHT_UPPER_ARM),
		BodyPart.RIGHT_UPPER_ARM to arrayOf(BodyPart.RIGHT_LOWER_ARM),
		BodyPart.RIGHT_LOWER_ARM to arrayOf(BodyPart.RIGHT_HAND),

		BodyPart.RIGHT_HAND to arrayOf(
			BodyPart.RIGHT_THUMB_METACARPAL,
			BodyPart.RIGHT_INDEX_PROXIMAL,
			BodyPart.RIGHT_MIDDLE_PROXIMAL,
			BodyPart.RIGHT_RING_PROXIMAL,
			BodyPart.RIGHT_LITTLE_PROXIMAL,
		),
		BodyPart.RIGHT_THUMB_METACARPAL to arrayOf(BodyPart.RIGHT_THUMB_PROXIMAL),
		BodyPart.RIGHT_THUMB_PROXIMAL to arrayOf(BodyPart.RIGHT_THUMB_DISTAL),
		BodyPart.RIGHT_INDEX_PROXIMAL to arrayOf(BodyPart.RIGHT_INDEX_INTERMEDIATE),
		BodyPart.RIGHT_INDEX_INTERMEDIATE to arrayOf(BodyPart.RIGHT_INDEX_DISTAL),
		BodyPart.RIGHT_MIDDLE_PROXIMAL to arrayOf(BodyPart.RIGHT_MIDDLE_INTERMEDIATE),
		BodyPart.RIGHT_MIDDLE_INTERMEDIATE to arrayOf(BodyPart.RIGHT_MIDDLE_DISTAL),
		BodyPart.RIGHT_RING_PROXIMAL to arrayOf(BodyPart.RIGHT_RING_INTERMEDIATE),
		BodyPart.RIGHT_RING_INTERMEDIATE to arrayOf(BodyPart.RIGHT_RING_DISTAL),
		BodyPart.RIGHT_LITTLE_PROXIMAL to arrayOf(BodyPart.RIGHT_LITTLE_INTERMEDIATE),
		BodyPart.RIGHT_LITTLE_INTERMEDIATE to arrayOf(BodyPart.RIGHT_LITTLE_DISTAL),

		BodyPart.UPPER_CHEST to arrayOf(
			BodyPart.LEFT_BUST,
			BodyPart.RIGHT_BUST,
			BodyPart.LOWER_CHEST),

		BodyPart.LOWER_CHEST to arrayOf(BodyPart.UPPER_WAIST),
		BodyPart.UPPER_WAIST to arrayOf(BodyPart.LOWER_WAIST),
		BodyPart.LOWER_WAIST to arrayOf(BodyPart.HIP),
		BodyPart.HIP to arrayOf(
			BodyPart.LEFT_UPPER_LEG,
			BodyPart.RIGHT_UPPER_LEG,
			BodyPart.LEFT_POSTERIOR,
			BodyPart.RIGHT_POSTERIOR,
			BodyPart.TAIL,
			BodyPart.TAIL_1,
		),

		BodyPart.TAIL to arrayOf(BodyPart.TAIL_1),
		BodyPart.TAIL_1 to arrayOf(BodyPart.TAIL_2),
		BodyPart.TAIL_2 to arrayOf(BodyPart.TAIL_3),
		BodyPart.TAIL_3 to arrayOf(BodyPart.TAIL_4),
		BodyPart.TAIL_4 to arrayOf(BodyPart.TAIL_5),
		BodyPart.TAIL_5 to arrayOf(BodyPart.TAIL_6),
		BodyPart.LEFT_UPPER_LEG to arrayOf(BodyPart.LEFT_LOWER_LEG),
		BodyPart.LEFT_LOWER_LEG to arrayOf(BodyPart.LEFT_FOOT),

		BodyPart.RIGHT_UPPER_LEG to arrayOf(BodyPart.RIGHT_LOWER_LEG),
		BodyPart.RIGHT_LOWER_LEG to arrayOf(BodyPart.RIGHT_FOOT),

		BodyPart.LEFT_FOOT to arrayOf(
			BodyPart.LEFT_BIG_TOE,
			BodyPart.LEFT_INDEX_TOE,
			BodyPart.LEFT_MIDDLE_TOE,
			BodyPart.LEFT_RING_TOE,
			BodyPart.LEFT_LITTLE_TOE,
		),

		BodyPart.RIGHT_FOOT to arrayOf(
			BodyPart.RIGHT_BIG_TOE,
			BodyPart.RIGHT_INDEX_TOE,
			BodyPart.RIGHT_MIDDLE_TOE,
			BodyPart.RIGHT_RING_TOE,
			BodyPart.RIGHT_LITTLE_TOE,
		),
	),
)

private val BODY_PART_PARENTS: Array<BodyPart?> = arrayOfNulls<BodyPart>(BodyPart.entries.size).also { parents ->
	for ((parent, children) in BODY_PART_HIERARCHY_MAP) {
		for (child in children) parents[child.ordinal] = parent
	}
}

fun parentOf(bodyPart: BodyPart): BodyPart? = BODY_PART_PARENTS[bodyPart.ordinal]

inline fun BodyPart.findFirstParent(predicate: (BodyPart) -> Boolean): BodyPart? {
	var current = parentOf(this)
	while (current != null) {
		if (predicate(current)) return current
		current = parentOf(current)
	}
	return null
}

val headPartSet = setOf(BodyPart.HEAD)
fun highestBodyParts(bodyParts: Collection<BodyPart>): Set<BodyPart> {
	if (BodyPart.HEAD in bodyParts) return headPartSet

	// Construct boolean array once
	val bodyPartsPresent = BooleanArray(BodyPart.entries.size)
	for (bodyPart in bodyParts) bodyPartsPresent[bodyPart.ordinal] = true

	val result = bodyParts.toMutableSet()
	for (bodyPart in bodyParts) {
		var parent = parentOf(bodyPart)
		while (parent != null) {
			// Use the array here for performance
			if (bodyPartsPresent[parent.ordinal]) {
				result.remove(bodyPart)
				break
			}
			parent = parentOf(parent)
		}
	}
	return result
}

private fun buildHierarchy(root: BodyPart, onlyChildren: Boolean): Array<Pair<BodyPart?, BodyPart>> {
	val result = mutableListOf<Pair<BodyPart?, BodyPart>>()
	fun visit(parentBone: BodyPart?, bone: BodyPart, skipSelf: Boolean) {
		if (!skipSelf) result += parentBone to bone
		val children = BODY_PART_HIERARCHY_MAP[bone] ?: return
		for (child in children) visit(bone, child, false)
	}
	visit(null, root, onlyChildren)
	return result.toTypedArray()
}

// The hierarchy is constant, so every traversal of it is too. Derived once for the same reason
// BODY_PART_PARENTS is: walking it lazily per call cost a continuation and a Pair per bone, and
// FallbackProcessor asks for one per active bone per frame.
private val BODY_PART_HIERARCHIES: Array<Array<Pair<BodyPart?, BodyPart>>> =
	Array(ALL_BODY_PARTS.size * 2) { index -> buildHierarchy(ALL_BODY_PARTS[index / 2], index % 2 == 1) }

fun iterateBodyPartHierarchy(
	root: BodyPart = BodyPart.HEAD,
	onlyChildren: Boolean = false,
): Array<Pair<BodyPart?, BodyPart>> = BODY_PART_HIERARCHIES[root.ordinal * 2 + if (onlyChildren) 1 else 0]
