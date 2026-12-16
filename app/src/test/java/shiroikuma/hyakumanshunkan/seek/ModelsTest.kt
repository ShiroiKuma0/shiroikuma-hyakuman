package shiroikuma.hyakumanshunkan.seek

import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The models the app carries take and give what the code expects of them. */
class ModelsTest {
    private fun session(name: String): OrtSession = OrtEnvironment.getEnvironment().createSession(File("src/main/assets/$name").readBytes(), OrtSession.SessionOptions())

    private fun shapes(s: OrtSession, out: Boolean) = (if (out) s.outputInfo else s.inputInfo).mapValues { (it.value.info as ai.onnxruntime.TensorInfo).shape.toList() }

    @Test fun shapes() {
        listOf("yunet.onnx", "sface.onnx", "dinov2-small-int8.onnx", "yolox-nano.onnx").forEach { name ->
            session(name).use { println("$name in ${shapes(it, false)} out ${shapes(it, true)}") }
        }
        session("yunet.onnx").use { s -> assertTrue(s.outputNames.containsAll(listOf("kps_8", "kps_16", "kps_32"))) }
        session("sface.onnx").use { s -> assertEquals(listOf(1L, 3L, 112L, 112L), shapes(s, false).values.first()); assertEquals(128L, shapes(s, true).values.first().last()) }
    }
}
