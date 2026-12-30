package sf

/** Narrow JNI surface. No song, URI, Context or retained native pointer crosses this boundary. */
internal object Lab {
    val available: Boolean by lazy {
        try {
            System.loadLibrary("sflab")
            true
        } catch (_: LinkageError) { false }
          catch (_: SecurityException) { false }
    }
    external fun run(mode: Int, input: IntArray, output: IntArray): Long
}
