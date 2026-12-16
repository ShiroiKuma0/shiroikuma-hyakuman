package shiroikuma.hyakumanshunkan.seek

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker
import java.nio.ByteBuffer
import java.nio.FloatBuffer
import shiroikuma.hyakumanshunkan.diag.Diag

/** A face of a photo: its frame as shares of the upright picture (left, top, right, bottom), and its fingerprint ([Teach.pack]); empty where it could not be made. */
class FacePrint(val x0: Float, val y0: Float, val x1: Float, val y1: Float, val print: ByteArray)

/**
 * Reads the faces of the people in a picture: YuNet finds them with their eyes, nose and mouth,
 * SFace makes each a fingerprint that tells one person from another (both run by ONNX Runtime),
 * and MediaPipe's Face Landmarker says of each how far its lids are down and how much it smiles.
 * All on the phone, from the app's own assets. MediaPipe asks for Android 9: below it smiles and
 * eyes are not read, the rest is.
 */
object FaceReader {
    private var finder: OrtSession? = null
    private var recogniser: OrtSession? = null
    private var reader: FaceLandmarker? = null
    private var readerTried = false

    /** Set when the faces could not be found at all: photos are then read without them. */
    @Volatile var failed = false
        private set

    /** What was read of the faces of one picture: what they show (null where smiles and eyes cannot be read), and each face with its fingerprint. */
    class Read(val faces: FaceRead?, val prints: List<FacePrint>)

    private fun load(context: Context): Boolean {
        if (finder != null) return true
        if (failed) return false
        return try {
            val options = OrtSession.SessionOptions().apply { setIntraOpNumThreads(2) }
            finder = OrtEnvironment.getEnvironment().createSession(context.assets.open("yunet.onnx").use { it.readBytes() }, options)
            recogniser = runCatching { OrtEnvironment.getEnvironment().createSession(context.assets.open("sface.onnx").use { it.readBytes() }, options) }
                .onFailure { Diag.work(context, "face recogniser not loaded: ${it.javaClass.simpleName} ${it.message}") }.getOrNull()
            true
        } catch (e: Throwable) {
            failed = true
            Diag.work(context, "faces not loaded: ${e.javaClass.simpleName} ${e.message}")
            false
        }
    }

    private fun landmarker(context: Context): FaceLandmarker? {
        if (readerTried) return reader
        readerTried = true
        if (android.os.Build.VERSION.SDK_INT < 28) return null
        reader = runCatching {
            val model = context.assets.open("face-landmarker.task").use { it.readBytes() }
            val options = FaceLandmarker.FaceLandmarkerOptions.builder()
                .setBaseOptions(BaseOptions.builder().setModelAssetBuffer(ByteBuffer.allocateDirect(model.size).apply { put(model); rewind() }).build())
                .setRunningMode(RunningMode.IMAGE).setNumFaces(1).setOutputFaceBlendshapes(true).build()
            FaceLandmarker.createFromOptions(context, options)
        }.onFailure { Diag.work(context, "face landmarker not loaded: ${it.javaClass.simpleName} ${it.message}") }.getOrNull()
        return reader
    }

    /** What the faces in [upright] show, and their fingerprints; null where the faces cannot be read at all. */
    @Synchronized fun read(context: Context, upright: Bitmap): Read? {
        if (!load(context)) return null
        val shapes = landmarker(context)
        return try {
            var seen = 0
            var closed = 0
            var smiles = 0f
            val prints = ArrayList<FacePrint>()
            find(upright).forEach { box ->
                val w = box.x1 - box.x0
                val h = box.y1 - box.y0
                if (w < Faces.SMALLEST_PRINT) return@forEach
                // Any face but a tiny one can be named; only a large one is read for its smile and eyes, and counts as a face.
                val print = recogniser?.let { r -> if (box.points.size == 10) runCatching { fingerprint(r, upright, box.points) }.getOrNull() else null } ?: ByteArray(0)
                prints += FacePrint(box.x0 / upright.width, box.y0 / upright.height, box.x1 / upright.width, box.y1 / upright.height, print)
                if (w < Faces.SMALLEST) return@forEach
                seen++
                if (shapes == null) return@forEach
                // The face with room around it, as the landmarker was taught.
                val x0 = (box.x0 - 0.35f * w).toInt().coerceIn(0, upright.width - 1)
                val y0 = (box.y0 - 0.35f * h).toInt().coerceIn(0, upright.height - 1)
                val x1 = (box.x1 + 0.35f * w).toInt().coerceIn(x0 + 1, upright.width)
                val y1 = (box.y1 + 0.35f * h).toInt().coerceIn(y0 + 1, upright.height)
                var face = Bitmap.createBitmap(upright, x0, y0, x1 - x0, y1 - y0)
                if (face.width < 256) face = Bitmap.createScaledBitmap(face, 256, (256L * face.height / face.width).toInt().coerceAtLeast(1), true)
                val blend = shapes.detect(BitmapImageBuilder(face).build()).faceBlendshapes()
                if (!blend.isPresent || blend.get().isEmpty()) return@forEach
                var left = 0f; var right = 0f; var smile = 0f
                blend.get()[0].forEach { c ->
                    when (c.categoryName()) {
                        "eyeBlinkLeft" -> left = c.score()
                        "eyeBlinkRight" -> right = c.score()
                        "mouthSmileLeft", "mouthSmileRight" -> smile += c.score() / 2f
                    }
                }
                if (Faces.closed(left, right, smile)) closed++
                smiles += smile
            }
            Read(if (shapes != null) FaceRead(seen, closed, if (seen > 0) smiles / seen else 0f) else null, prints)
        } catch (e: Throwable) {
            if (!failed) { failed = true; Diag.work(context, "faces failed: ${e.javaClass.simpleName} ${e.message}") }
            null
        }
    }

    /** The fingerprint of the face whose five points in [picture] are [points]: the face turned upright into SFace's square, then read. */
    private fun fingerprint(session: OrtSession, picture: Bitmap, points: FloatArray): ByteArray {
        val m = Align.transform(points)
        val side = Align.SIDE
        val square = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        Canvas(square).drawBitmap(picture, Matrix().apply { setValues(floatArrayOf(m[0], m[1], m[2], m[3], m[4], m[5], 0f, 0f, 1f)) }, Paint(Paint.FILTER_BITMAP_FLAG))
        val px = IntArray(side * side)
        square.getPixels(px, 0, side, 0, 0, side, side)
        square.recycle()
        // Red, green, blue, each from 0 to 255, as OpenCV hands it over.
        val area = side * side
        val values = FloatBuffer.allocate(3 * area)
        for (channel in 0 until 3) {
            val shift = 16 - 8 * channel
            for (i in 0 until area) values.put(channel * area + i, ((px[i] shr shift) and 255).toFloat())
        }
        return OnnxTensor.createTensor(OrtEnvironment.getEnvironment(), values, longArrayOf(1, 3, side.toLong(), side.toLong())).use { tensor ->
            session.run(mapOf(session.inputNames.first() to tensor)).use { result ->
                @Suppress("UNCHECKED_CAST")
                Teach.pack((result[0].value as Array<FloatArray>)[0])
            }
        }
    }

    /** The faces in [picture], in its own points, each with its five points. */
    private fun find(picture: Bitmap): List<Faces.Box> {
        val side = Faces.SIDE
        val scale = minOf(side.toFloat() / picture.width, side.toFloat() / picture.height)
        val w = (picture.width * scale).toInt().coerceIn(1, side)
        val h = (picture.height * scale).toInt().coerceIn(1, side)
        val small = Bitmap.createScaledBitmap(picture, w, h, true)
        val points = IntArray(w * h)
        small.getPixels(points, 0, w, 0, 0, w, h)
        if (small !== picture) small.recycle()
        // Blue, green, red, each from 0 to 255; what the picture does not fill stays black.
        val values = FloatBuffer.allocate(3 * side * side)
        for (channel in 0 until 3) {
            val shift = 8 * channel
            for (y in 0 until h) for (x in 0 until w) values.put(channel * side * side + y * side + x, ((points[y * w + x] shr shift) and 255).toFloat())
        }
        val session = finder!!
        return OnnxTensor.createTensor(OrtEnvironment.getEnvironment(), values, longArrayOf(1, 3, side.toLong(), side.toLong())).use { tensor ->
            session.run(mapOf(session.inputNames.first() to tensor)).use { result ->
                @Suppress("UNCHECKED_CAST")
                fun flat(name: String): FloatArray {
                    val rows = (result.get(name).get().value as Array<Array<FloatArray>>)[0]
                    val width = rows[0].size
                    return FloatArray(rows.size * width) { rows[it / width][it % width] }
                }
                Faces.boxes(
                    listOf(flat("cls_8"), flat("cls_16"), flat("cls_32")), listOf(flat("obj_8"), flat("obj_16"), flat("obj_32")),
                    listOf(flat("bbox_8"), flat("bbox_16"), flat("bbox_32")), scale, listOf(flat("kps_8"), flat("kps_16"), flat("kps_32")),
                )
            }
        }
    }
}
