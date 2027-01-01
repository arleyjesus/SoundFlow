package com.example.comarleyaetheraudio.data
import androidx.test.platform.app.InstrumentationRegistry
import com.example.comarleyaetheraudio.data.local.util.SignalReader
import sf.SignalCore
import android.net.Uri
import org.junit.Test
import org.junit.Assert.*
import kotlinx.coroutines.runBlocking
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.*
class SignalCoreTest {
    @Test fun measureNativeBatchCost() {
        assertTrue(SignalCore.available)
        val frame = ShortArray(2048) { (it * 7).toShort() }
        val batch = ShortArray(32768) { frame[it % frame.size] }
        val output = FloatArray(35)
        val method = SignalCore::class.java.getDeclaredMethod("measure", ShortArray::class.java,
            Int::class.javaPrimitiveType, FloatArray::class.java).apply { isAccessible = true }
        val empty = ShortArray(0)
        fun baseline() = method.invoke(SignalCore, empty, 48000, output)
        assertEquals(-2, baseline())
        fun median(block: () -> Unit): Long {
            repeat(12) { block() }
            return List(51) {
                val start = System.nanoTime()
                block()
                System.nanoTime() - start
            }.sorted()[25]
        }
        val bound = median { repeat(100) { baseline() } } / 100
        val separate = median { repeat(16) { checkNotNull(SignalCore.inspect(frame, 48000)) } }
        val joined = median { checkNotNull(SignalCore.inspect(batch, 48000)) }
        android.util.Log.i("SFBench", "reflectionJniGuardNs=$bound individualNs=$separate batchNs=$joined")
        assertTrue(separate > 0 && joined > 0)
    }
    @Test fun nativeFramesAreCheckedAndSilenceIsFlat(){
        assertTrue(SignalCore.available)
        assertNull(SignalCore.inspect(ShortArray(2000),48000))
        assertNull(SignalCore.inspect(ShortArray(2048),0))
        assertTrue(requireNotNull(SignalCore.inspect(ShortArray(4096),44100)).all { it==0f })
        val samples=ShortArray(32768) { (16384 * sin(2*PI*it/32)).roundToInt().toShort() }
        val report=requireNotNull(SignalCore.inspect(samples,48000))
        assertEquals(1500f,report[2],0.01f)
        assertEquals(0.353553f,report[1],0.0001f)
    }
    @Test fun readsDecodedPcmFromLocalFixture() = runBlocking {
        val ctx=InstrumentationRegistry.getInstrumentation().targetContext
        val data=ByteBuffer.allocate(44+65536).order(ByteOrder.LITTLE_ENDIAN)
        fun text(s:String){data.put(s.toByteArray())}
        text("RIFF");data.putInt(65572);text("WAVEfmt ");data.putInt(16)
        data.putShort(1);data.putShort(1);data.putInt(48000);data.putInt(96000)
        data.putShort(2);data.putShort(16);text("data");data.putInt(65536)
        repeat(32768){data.putShort((16384*sin(2*PI*it/32)).roundToInt().toShort())}
        val file=java.io.File.createTempFile("pcm", ".wav",ctx.cacheDir)
        try{
            file.writeBytes(data.array())
            val report=requireNotNull(SignalReader.read(ctx, Uri.fromFile(file)))
            assertEquals(1500f,report.values[2],0.1f)
        }finally{file.delete()}
        Unit
    }
}
