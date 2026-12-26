package dev.slimevr.hid

import dev.slimevr.AppContextProvider
import dev.slimevr.VRServerActions
import dev.slimevr.logging.AppLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.channels.SendChannel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import solarxr_protocol.data_feed.dongle_data.DongleStatus
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

val HID_POLL_INTERVAL = 3.seconds
const val HID_READ_BUFFER_SIZE = 64
const val HID_READ_TIMEOUT_MS = 100
const val HID_STALL_READS = 100
val HID_HELLO_INTERVAL = 500.milliseconds
val HID_LEGACY_WINDOW = 1.seconds

private data class ActiveReceiver(val job: Job, val receiver: HIDReceiver)

fun runHidManager(appContext: AppContextProvider, transport: HidTransport, scope: CoroutineScope): Job {
	val active = mutableMapOf<String, ActiveReceiver>()

	return scope.launch {
		try {
			while (isActive) {
				val directTrackersEnabled = appContext.config.settings.context.state.value.data.hidConfig.trackersOverHid
				val found = try {
					transport.enumerate(directTrackersEnabled)
				} catch (e: Exception) {
					AppLogger.hid.error(e, "HID enumeration failed")
					emptyMap()
				}

				val toRemove = (active.keys - found.keys) +
					active.entries.filter { !it.value.job.isActive }.map { it.key }
				for (key in toRemove) {
					val entry = active.remove(key) ?: continue
					entry.job.cancelAndJoin()
					AppLogger.hid.info("HID device removed: $key")
				}

				for ((key, descriptor) in found) {
					if (key in active) continue

					val connection = try {
						transport.open(descriptor)
					} catch (e: Exception) {
						AppLogger.hid.error(e, "Failed to open HID device: $key")
						null
					}
					if (connection == null) {
						AppLogger.hid.warn("Failed to open HID device: $key")
						continue
					}

					val serial = descriptor.serialNumber ?: key
					val isDirect = isCompatibleHidTracker(descriptor.vendorId, descriptor.productId)
					AppLogger.hid.info("HID device detected: $serial")

					val deviceJob = SupervisorJob(scope.coroutineContext[Job])
					val deviceScope = CoroutineScope(scope.coroutineContext + deviceJob)

					val receiver = appContext.server.context.state.value.dongles.values
						.find { it.context.state.value.serialNumber == serial }
						?: run {
							val id = appContext.server.nextHandle()
							val created = HIDReceiver.create(
								id = id,
								serialNumber = serial,
								isDirect = isDirect,
								appContext = appContext,
								scope = scope,
							)
							appContext.server.context.dispatch(VRServerActions.NewDongle(id, created))
							created
						}
					receiver.context.dispatch(HIDReceiverActions.SetStatus(DongleStatus.CONNECTED))

					// Device is already open, so the body must start even if the scope is cancelled
					// first: readDevice's finally is what closes it
					deviceScope.launch(start = CoroutineStart.UNDISPATCHED) {
						// A direct tracker legitimately goes quiet while it sleeps, so it gets no watchdog
						readDevice(connection, receiver, if (isDirect) null else HID_STALL_READS)
					}
					deviceJob.complete()

					active[key] = ActiveReceiver(deviceJob, receiver)
				}

				val wake = transport.wakeSignal
				if (wake == null) {
					delay(HID_POLL_INTERVAL)
				} else {
					withTimeoutOrNull(HID_POLL_INTERVAL) { wake.receive() }
				}
			}
		} finally {
			// Stop every in-flight native read before the transport tears its backend down, so we
			// never call hid_exit() while another thread is still inside hid_read()/hid_close().
			withContext(NonCancellable) {
				for ((job) in active.values) job.cancelAndJoin()
				transport.shutdown()
			}
		}
	}
}

private suspend fun readDevice(connection: HidConnection, receiver: HIDReceiver, stallReads: Int?) {
	try {
		coroutineScope {
			val frames = Channel<ByteArray>()
			launch { handleFrames(connection, receiver, frames) }
			readFrames(connection, receiver, stallReads, frames)
			coroutineContext.cancelChildren()
		}
	} finally {
		withContext(NonCancellable) {
			connection.close()
			receiver.onDisconnected()
		}
	}
}

private suspend fun readFrames(connection: HidConnection, receiver: HIDReceiver, stallReads: Int?, frames: SendChannel<ByteArray>) {
	val buffer = ByteArray(HID_READ_BUFFER_SIZE)
	var emptyReads = 0

	while (currentCoroutineContext().isActive) {
		val read = try {
			connection.read(buffer, HID_READ_TIMEOUT_MS)
		} catch (e: CancellationException) {
			throw e
		} catch (_: Exception) {
			// A throwing read means the same thing as a negative one: the device is gone
			-1
		}
		when {
			// The transport gave up on the device, so let the manager reopen it
			read < 0 -> {
				AppLogger.hid.info("HID read failed for ${receiver.context.state.value.serialNumber}, reopening")
				return
			}

			read > 0 -> {
				emptyReads = 0
				frames.send(buffer.copyOf(read))
			}

			// A timeout with no data: the read already blocked, so just go again, unless the
			// device has been silent long enough to count as wedged
			else -> {
				emptyReads++
				if (stallReads != null && emptyReads >= stallReads) {
					AppLogger.hid.info("No HID data from ${receiver.context.state.value.serialNumber}, reopening")
					return
				}
			}
		}
	}
}

private suspend fun handleFrames(connection: HidConnection, receiver: HIDReceiver, frames: ReceiveChannel<ByteArray>) = coroutineScope {
	var seq = 0
	suspend fun send(command: ByteArray) = sendHidCommand(connection, command, (seq++).toUByte())

	val hello = launch {
		while (isActive) {
			send(encodeHelloDongle())
			delay(HID_HELLO_INTERVAL)
		}
	}
	val dongleInfo = awaitDongleInfo(frames)
	hello.cancelAndJoin()

	val protocol = dongleInfo?.let { minOf(HID_PROTOCOL_V3, it.protocolVersion) } ?: HID_PROTOCOL_LEGACY
	AppLogger.hid.info("Device ${receiver.context.state.value.serialNumber} set to protocol v$protocol")
	receiver.observeProtocol(protocol)
	launch { for (command in receiver.commands) send(command) }
	if (dongleInfo != null) receiver.packetEvents.emit(dongleInfo)
	for (frame in frames) handleFrame(receiver, protocol, frame)
}

/**
 * Returns the basic dongle info that picks v3, or null for v2. A v2 device frame settles
 * v2 unless basic dongle info follows within [HID_LEGACY_WINDOW], as a v3 dongle sends v2 until
 * it gets hello. Every other frame is skipped.
 */
private suspend fun awaitDongleInfo(frames: ReceiveChannel<ByteArray>): HIDDongleInfo.BasicDongleInfo? {
	for (frame in frames) {
		val dongleInfo = basicDongleInfo(frame)
		if (dongleInfo != null) return dongleInfo
		if (isLegacyDeviceFrame(frame)) break
	}
	return withTimeoutOrNull(HID_LEGACY_WINDOW) { frames.receiveAsFlow().mapNotNull(::basicDongleInfo).first() }
}

private fun basicDongleInfo(frame: ByteArray) = parseHIDBundleV3(frame).filterIsInstance<HIDDongleInfo.BasicDongleInfo>().firstOrNull()

/** v2 register (255), which only a dongle on v2 sends. */
private fun isLegacyDeviceFrame(frame: ByteArray): Boolean {
	for (i in 0..3) {
		val id = frame.getOrNull(i * 16)?.toUByte()?.toInt() ?: return false
		if (id == HIDPacketIdLegacy.REGISTER.id) {
			// Just in case, check packet padding
			if (readLE64Unsigned(frame, i * 16 + 8) == 0L) {
				return true
			}
		}
		if (id > 7) {
			// Not sure if legacy packet or something else
			return false
		}
	}
	return false
}

private suspend fun handleFrame(receiver: HIDReceiver, protocol: Int, frame: ByteArray) {
	val packets = if (protocol >= HID_PROTOCOL_V3) parseHIDBundleV3(frame) else parseLegacyHIDPackets(frame)
	for (packet in packets) receiver.packetEvents.emit(packet)
}
