package dev.slimevr.desktop.ipc

import dev.slimevr.AppContextProvider
import dev.slimevr.CURRENT_PLATFORM
import dev.slimevr.Platform
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

const val SOLARXR_SOCKET_NAME = "SlimeVRRpc"

// Frames larger than this are refused: nothing in either protocol comes close
internal const val MAX_FRAME_SIZE = 256 * 1024

suspend fun createIpcServers(appContext: AppContextProvider) = coroutineScope {
	when (CURRENT_PLATFORM) {
		Platform.LINUX -> {
			// For Linux, we want to use abstract sockets, as they are nice
			// to get around sandboxing issues (e.g. Steam runs applications inside
			// pressure-vessel to provide consistent versions of system libraries for
			// native applications, so stuff like the host's $XDG_RUNTIME_DIR cannot be
			// accessed inside the container)
			// See https://gitlab.steamos.cloud/steamrt/steam-runtime-tools/-/blob/main/docs/shared-paths.md?ref_type=heads
			launch { createUnixSolarXRSocket(appContext, true) }
			// Create a non-abstract socket too for the sake of convenience, since
			// some libraries do not support abstract sockets
			launch { createUnixSolarXRSocket(appContext, false) }
		}

		Platform.WINDOWS, Platform.OSX -> launch { createUnixSolarXRSocket(appContext, false) }

		else -> Unit
	}
}
