package com.example.comarleyaetheraudio

import com.example.comarleyaetheraudio.data.local.util.CoverCacheManager
import org.junit.Assert.*
import org.junit.Test

class ThumbnailIdentityTest {
    @Test fun cacheIsVersionedAndPrivate() {
        val key = CoverCacheManager.Key("content://provider/music/artist", 445, 1024)
        val file = key.filename()
        assertTrue(CoverCacheManager.owned.matches(file))
        assertFalse(file.contains("artist"))
        assertEquals(file, key.copy().filename())
        assertNotEquals(file, key.copy(size = 446).filename())
        assertNotEquals(file, key.copy(modified = 1025).filename())
        assertNotEquals(file, key.copy(source = "content://other").filename())
    }
    @Test fun retentionNeverIncludesMusicBackupsOrInstaller() {
        listOf("cover_7.mp3", "cover_v2_.jpg", "cover_7.jpg.sfe", "playlist.jpg", "soundflow-4.apk",
            "../cover_0.jpg", "cover_-1.jpg.bak").forEach { assertFalse(CoverCacheManager.owned.matches(it)) }
        assertTrue(CoverCacheManager.owned.matches("cover_100.jpg"))
    }
}
