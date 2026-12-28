package dev.rpkbuilder

import android.content.Context
import java.io.File

/**
 * Embedded Node.js Mobile bridge.
 * Runs one Node instance on a dedicated worker thread; Node's event loop owns that thread.
 */
internal object NodeMobileRuntime {
    init {
        System.loadLibrary("node")
        System.loadLibrary("rpkbuilder_node")
    }

    private external fun startNode(arguments: Array<String>): Int

    fun runProbe(context: Context, onResult: (Result<Unit>) -> Unit) {
        val script = File(context.filesDir, "node-probe.js")
        context.assets.open("node-probe.js").use { input ->
            script.outputStream().use { output -> input.copyTo(output) }
        }
        Thread {
            val result = runCatching {
                val exitCode = startNode(arrayOf("node", script.absolutePath))
                check(exitCode == 0) { "Node.js probe exited with code $exitCode" }
            }
            onResult(result)
        }.apply {
            name = "rpkbuilder-node-probe"
            start()
        }
    }
}
