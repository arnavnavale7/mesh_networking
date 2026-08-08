package com.meshaid.mesh.service

import com.meshaid.mesh.routing.MeshRouter
import com.meshaid.transport.api.Transport

/**
 * A simple singleton bridge for passing Hilt-injected dependencies from
 * [com.meshaid.app.MainActivity] into [MeshService].
 *
 * Background: [MeshService] is not yet annotated with @AndroidEntryPoint, so
 * Hilt cannot inject directly into it. MainActivity (which IS an @AndroidEntryPoint)
 * sets these fields immediately before calling startForegroundService(), and MeshService
 * reads them in onStartCommand → startMesh().
 *
 * Both fields are @Volatile to ensure the service thread sees the values written by
 * the main thread without stale CPU-cache reads.
 *
 * This object lives in the :mesh module so that both :app and :mesh can reference it
 * without creating a circular dependency (:app → :mesh is the correct direction).
 */
object MeshServiceBridge {
    @Volatile var meshRouter: MeshRouter? = null
    @Volatile var transports: List<Transport> = emptyList()
}
