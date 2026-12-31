package com.example.comarleyaetheraudio.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.comarleyaetheraudio.data.local.dao.PlaylistDao
import com.example.comarleyaetheraudio.data.local.entity.FavoriteSongEntity
import com.example.comarleyaetheraudio.data.local.entity.FolderEntity
import com.example.comarleyaetheraudio.data.local.entity.PlaylistEntity
import com.example.comarleyaetheraudio.data.local.entity.PlaylistSongCrossRef
import com.example.comarleyaetheraudio.data.local.entity.SongEntity

@Database(
    entities = [
        SongEntity::class,
        FolderEntity::class,
        FavoriteSongEntity::class,
        PlaylistEntity::class,
        PlaylistSongCrossRef::class
    ],
    version = 4,
    exportSchema = true
)
abstract class MusicDatabase : RoomDatabase() {
    abstract fun musicDao(): MusicDao
    abstract fun playlistDao(): PlaylistDao

    companion object {
        @Volatile
        private var INSTANCE: MusicDatabase? = null

        fun getDatabase(context: Context): MusicDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context).also { INSTANCE = it }
            }
        }

        // Una version o identidad incompatible debe conservar los datos y
        // rechazar la apertura hasta disponer de una migracion verificada.
        // Los tests usan esta misma configuracion con un nombre aislado.
        internal fun buildDatabase(
            context: Context,
            name: String = "soundflow_database"
        ): MusicDatabase = Room.databaseBuilder(
            context.applicationContext,
            MusicDatabase::class.java,
            name
        ).addMigrations(orderMigration, chronologyMigration).build()

        // v2 had no explicit order. Preserve its insertion sequence in a stable column.
        private val orderMigration = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.query("SELECT identity_hash FROM room_master_table WHERE id=42").use {
                    check(it.moveToFirst() && it.getString(0) == "8d6f8d1b61feba0557d5222232fd70db") {
                        "Unknown SoundFlow v2 schema identity"
                    }
                }
                db.execSQL("ALTER TABLE playlist_song_cross_ref ADD COLUMN sortIndex INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE playlist_song_cross_ref SET sortIndex = rowid")
                // Room writes its new identity only after the entire migration chain.
                db.execSQL("UPDATE room_master_table SET identity_hash = 'ad5f71dbd44aac3ada721a787db01375' WHERE id=42")
            }
        }

        private val chronologyMigration = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.query("SELECT identity_hash FROM room_master_table WHERE id=42").use {
                    check(it.moveToFirst() && it.getString(0) == "ad5f71dbd44aac3ada721a787db01375") {
                        "Unknown SoundFlow v3 schema identity"
                    }
                }
                db.execSQL("ALTER TABLE songs ADD COLUMN addedAtMs INTEGER")
                db.execSQL("ALTER TABLE songs ADD COLUMN modifiedAtMs INTEGER")
                db.execSQL("ALTER TABLE songs ADD COLUMN legacyDateMs INTEGER")
                db.execSQL("CREATE INDEX index_songs_addedAtMs_legacyDateMs_id ON songs(addedAtMs, legacyDateMs, id)")
                db.execSQL("CREATE INDEX index_songs_folderUri ON songs(folderUri)")
            }
        }
    }
}
