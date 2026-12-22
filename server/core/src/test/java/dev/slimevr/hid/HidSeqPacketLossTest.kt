package dev.slimevr.hid

import dev.slimevr.hid.behaviours.v3.seqPacketsLost
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HidSeqPacketLossTest {
	@Test
	fun firstPacketLosesNothing() {
		assertEquals(0, seqPacketsLost(null, 42))
	}

	@Test
	fun consecutiveSeqLosesNothing() {
		assertEquals(0, seqPacketsLost(10, 11))
	}

	@Test
	fun gapCountsMissingSeqs() {
		assertEquals(4, seqPacketsLost(10, 15))
	}

	@Test
	fun wrapThroughZeroLosesNothing() {
		assertEquals(0, seqPacketsLost(255, 0))
		assertEquals(0, seqPacketsLost(0, 1))
	}

	@Test
	fun gapAcrossWrap() {
		assertEquals(2, seqPacketsLost(254, 1))
	}

	@Test
	fun jumpToZeroIsRestart() {
		assertEquals(0, seqPacketsLost(120, 0))
		assertEquals(0, seqPacketsLost(250, 0))
	}

	@Test
	fun repeatIsIgnored() {
		assertNull(seqPacketsLost(10, 10))
	}

	@Test
	fun lateArrivalIsIgnored() {
		assertNull(seqPacketsLost(10, 9))
		assertNull(seqPacketsLost(2, 250))
	}
}
