package sf

import java.io.File
import kotlin.math.*

object Lab {
    external fun run(mode: Int, input: IntArray, output: IntArray): Long
    private fun fuzzy(data: IntArray, result: IntArray) {
        val n = data[0]
        var off = n + 1
        val row = IntArray(33)
        for (index in result.indices) {
            val m = data[off++]
            if (abs(m - n) > 2) result[index] = 3 else {
                for (j in 0..m) row[j] = j
                for (i in 1..n) {
                    var diagonal = row[0]
                    row[0] = i
                    var best = i
                    for (j in 1..m) {
                        val old = row[j]
                        row[j] = min(1 + min(old, row[j-1]), diagonal + if (data[i] == data[off+j-1]) 0 else 1)
                        best = min(best, row[j])
                        diagonal = old
                    }
                    if (best > 2) break
                }
                result[index] = min(3, row[m])
            }
            off += m
        }
    }
    private fun peaks(input: IntArray, result: IntArray) {
        for (block in result.indices) {
            var peak = 0
            for (i in block * 256 until min(input.size, (block + 1) * 256)) {
                val x = input[i]
                peak = max(peak, if (x == Int.MIN_VALUE) Int.MAX_VALUE else abs(x))
            }
            result[block] = peak
        }
    }
    private fun frame(size: Int): IntArray {
        val words = listOf("esmeralda", "esmerlda", "esmeraldas", "esmeralla", "esmeralda", "primavera",
            "invierno", "verano", "primaveras", "estación", "esmerala", "regreso", "retorno", "esmeralda🌙")
            .map { it.codePoints().toArray() }
        val data = IntArray(12*(size+1))
        var at = 0
        for (i in 0..size) {
            val word = words[i%words.size]
            data[at++] = word.size
            for (c in word) data[at++] = c
        }
        return data.copyOf(at)
    }
    private fun measure(mode: Int, input: IntArray, count: Int) {
        val a = IntArray(count)
        val b = IntArray(count)
        val timing = Array(4){LongArray(31)}
        for (i in -15..30) {
            val t = LongArray(4)
            fun kotlinPass() {
                val start = System.nanoTime()
                if (mode == 1) fuzzy(input,a) else peaks(input,a)
                t[0] = System.nanoTime()-start
            }
            fun rustPass() {
                val start = System.nanoTime()
                t[1] = run(mode,input,b)
                t[2] = System.nanoTime()-start
            }
            if (i % 2 == 0) { kotlinPass(); rustPass() } else { rustPass(); kotlinPass() }
            check(t[1] >= 0 && a.contentEquals(b)) { "JNI mismatch $mode / $count" }
            val start = System.nanoTime()
            check(run(0,input,b) >= 0)
            t[3] = System.nanoTime()-start
            if (i>=0) for (j in timing.indices) timing[j][i]=t[j]
        }
        val rt = Runtime.getRuntime()
        val rss = runCatching { File("/proc/self/status").readLines().first { it.startsWith("VmHWM:") }.filter { it.isDigit() } }.getOrDefault("")
        val prefix = "$mode,${input.size},$count,${4*(input.size+count)},${rt.totalMemory()-rt.freeMemory()},$rss,${a.contentHashCode()}"
        println(prefix + timing.joinToString("") { it.sort(); ",${it[15]},${it[29]}" })
    }
    @JvmStatic fun main(args: Array<String>) {
        System.load(args.single())
        check(run(1,intArrayOf(4,1),IntArray(1)) < 0)
        val random = java.util.Random(43)
        repeat(300) {
            val data = IntArray(1024)
            var pos = 0
            repeat(25) {
                val len = 1+random.nextInt(32)
                data[pos++] = len
                repeat(len){data[pos++] = random.nextInt(5)+97}
            }
            val a=IntArray(24)
            val b=IntArray(24)
            fuzzy(data,a)
            check(run(1,data.copyOf(pos),b)>=0 && a.contentEquals(b))
        }
        println("mode,ints,outputs,buffer_B,heapUsed_B,vmHwm_KiB,hash,kt50_ns,kt95_ns,core50_ns,core95_ns,jni50_ns,jni95_ns,transport50_ns,transport95_ns")
        for (n in intArrayOf(1,1000,10000,50000)) measure(1,frame(n),n)
        for (n in intArrayOf(48000,480000,1440000)) measure(2,IntArray(n){random.nextInt(65536)-32768},(n+255)/256)
    }
}
