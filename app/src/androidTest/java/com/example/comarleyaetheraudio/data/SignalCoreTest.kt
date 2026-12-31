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
