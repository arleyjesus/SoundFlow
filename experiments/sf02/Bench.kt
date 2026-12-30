package sf

import com.example.comarleyaetheraudio.domain.library.*

fun main() {
    check(Lab.available)
    check(Lab.run(1, intArrayOf(1, 65, 1, -1), IntArray(1)) < 0)
    println("n,mode,index_ms,heap_delta_kib,p50_ms,p95_ms,samples,checksum")
    for (size in listOf(1000,10000,50000)) bench(size)
}

private fun bench(size: Int) {
    val rt = Runtime.getRuntime()
    fun heap(): Long { System.gc(); return rt.totalMemory() - rt.freeMemory() }
    val before = heap()
    val start = System.nanoTime()
    val index = SearchIndex(size) { i ->
        SearchDocument(when (i) {
            0 -> "Páramo"
            1 -> "X".repeat(480) + " Horizonte"
            else -> "Pulso ${i.toString(36)} del valle"
        }, "Trío ${i % 519}", "Reflejos ${i % 233}")
    }
    val build = (System.nanoTime() - start) / 1e6
    val delta = (heap() - before) / 1024
    val queries = listOf("páramo", "paraMo", "paráno", "horizont", "trío", "reflejos", "pvlso", "𐐷ab", "zzzzz", "valle")
    val reference = queries.map { index.find(it, SearchField.ALL, SearchMode.KOTLIN).positions }
    check(reference[0].first() == 0 && reference[2].contains(0) && reference[3].contains(1))
    for (mode in SearchMode.entries) {
        val samples = mutableListOf<Double>()
        var hash = 0
        repeat(4) { run ->
            queries.forEachIndexed { i, text ->
                val t = System.nanoTime()
                val result = index.find(text, SearchField.ALL, mode)
                val elapsed = (System.nanoTime() - t) / 1e6
                if (run > 0) samples.add(elapsed)
                check(result.mode == mode)
                if (mode != SearchMode.LITERAL) check(result.positions == reference[i])
                hash = 31 * hash + result.positions.hashCode()
            }
        }
        samples.sort()
        println("$size,$mode,$build,$delta,${samples[14]},${samples[28]},${samples.size},$hash")
    }
}
