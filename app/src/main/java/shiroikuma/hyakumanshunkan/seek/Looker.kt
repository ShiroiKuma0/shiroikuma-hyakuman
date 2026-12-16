package shiroikuma.hyakumanshunkan.seek

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.graphics.Bitmap
import java.nio.FloatBuffer
import shiroikuma.hyakumanshunkan.diag.Diag

/**
 * What a photo looks like as a whole, for the tags that are taught by example: DINOv2 (ViT-S/14,
 * quantised to 8 bits) run by ONNX Runtime, on the phone, from the app's own assets. Two photos
 * of the same kind of scene come out pointing in nearly the same direction ([Teach.cos]).
 */
object Looker {
    /** The side of the square the model is shown. */
    const val SIDE = 224
    private const val MODEL = "dinov2-small-int8.onnx"
    private val MEAN = floatArrayOf(0.485f, 0.456f, 0.406f)
    private val SPREAD = floatArrayOf(0.229f, 0.224f, 0.225f)

    private var session: OrtSession? = null
    private var input = "pixel_values"

    /** Set when the model could not be loaded or run: photos are then read without it. */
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
            Diag.work(context, "scene model not loaded: ${e.javaClass.simpleName} ${e.message}")
            null
        }
    }

    /** The fingerprint of [upright] ([Teach.pack]); null where the model cannot be run. */
    fun look(context: Context, upright: Bitmap): ByteArray? {
        val session = session(context) ?: return null
        return try {
            val square = Bitmap.createScaledBitmap(upright, SIDE, SIDE, true)
            val rgb = IntArray(SIDE * SIDE)
            square.getPixels(rgb, 0, SIDE, 0, 0, SIDE, SIDE)
            if (square !== upright) square.recycle()
            val area = SIDE * SIDE
            val values = FloatBuffer.allocate(3 * area)
            for (channel in 0 until 3) {
                val shift = 16 - 8 * channel
                for (i in 0 until area) values.put(channel * area + i, (((rgb[i] shr shift) and 255) / 255f - MEAN[channel]) / SPREAD[channel])
            }
            OnnxTensor.createTensor(OrtEnvironment.getEnvironment(), values, longArrayOf(1, 3, SIDE.toLong(), SIDE.toLong())).use { tensor ->
                session.run(mapOf(input to tensor)).use { result ->
                    // The first of the model's answers stands for the whole picture.
                    @Suppress("UNCHECKED_CAST")
                    Teach.pack((result[0].value as Array<Array<FloatArray>>)[0][0])
                }
            }
        } catch (e: Throwable) {
            if (!failed) { failed = true; Diag.work(context, "scene model failed: ${e.javaClass.simpleName} ${e.message}") }
            null
        }
    }
}
