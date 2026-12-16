package shiroikuma.hyakumanshunkan.seek

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import java.nio.FloatBuffer
import shiroikuma.hyakumanshunkan.diag.Diag

/**
 * Finds the things of a photo for the search — the 80 classes of COCO: YOLOX-Nano run by ONNX
 * Runtime, on the phone, from the app's own assets. Nothing leaves the phone.
 */
object Finder {
    private const val MODEL = "yolox-nano.onnx"
    private var session: OrtSession? = null
    private var input = "images"

    /** Set when the finder could not be loaded or run: photos are then read without things. */
    @Volatile var failed = false
        private set

    @Synchronized private fun session(context: Context): OrtSession? {
        session?.let { return it }
        if (failed) return null
        return try {
            val bytes = context.assets.open(MODEL).use { it.readBytes() }
            OrtEnvironment.getEnvironment().createSession(bytes, OrtSession.SessionOptions().apply { setIntraOpNumThreads(2) }).also {
                session = it
                input = it.inputNames.firstOrNull() ?: input
            }
        } catch (e: Throwable) {
            failed = true
            Diag.work(context, "finder not loaded: ${e.javaClass.simpleName} ${e.message}")
            null
        }
    }

    /** The classes the finder is sure of in [rgb], an upright picture of [width] × [height]; null where it cannot be run. */
    fun things(context: Context, rgb: IntArray, width: Int, height: Int): IntArray? {
        val session = session(context) ?: return null
        return try {
            val box = Things.letterbox(rgb, width, height)
            val area = Things.SIDE * Things.SIDE
            val values = FloatBuffer.allocate(3 * area)
            // The finder was taught on blue, green, red, each from 0 to 255.
            for (channel in 0 until 3) {
                val shift = 8 * channel
                for (i in 0 until area) values.put(channel * area + i, ((box[i] shr shift) and 255).toFloat())
            }
            OnnxTensor.createTensor(OrtEnvironment.getEnvironment(), values, longArrayOf(1, 3, Things.SIDE.toLong(), Things.SIDE.toLong())).use { tensor ->
                session.run(mapOf(input to tensor)).use { result ->
                    @Suppress("UNCHECKED_CAST")
                    Things.of((result[0].value as Array<Array<FloatArray>>)[0])
                }
            }
        } catch (e: Throwable) {
            if (!failed) { failed = true; Diag.work(context, "finder failed: ${e.javaClass.simpleName} ${e.message}") }
            null
        }
    }
}
