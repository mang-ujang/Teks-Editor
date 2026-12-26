package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(entities = [Note::class, NoteRevision::class], version = 5, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    db.execSQL("ALTER TABLE notes ADD COLUMN notePassword TEXT NOT NULL DEFAULT ''")
                } catch (_: Exception) {
                }
                try {
                    db.execSQL("ALTER TABLE notes ADD COLUMN fileLanguage TEXT NOT NULL DEFAULT 'text'")
                } catch (_: Exception) {
                }
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    db.execSQL("ALTER TABLE notes ADD COLUMN folder TEXT NOT NULL DEFAULT ''")
                } catch (_: Exception) {
                }
                try {
                    db.execSQL("ALTER TABLE notes ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
                } catch (_: Exception) {
                }
                try {
                    db.execSQL("ALTER TABLE notes ADD COLUMN isTrashed INTEGER NOT NULL DEFAULT 0")
                } catch (_: Exception) {
                }
                try {
                    db.execSQL("ALTER TABLE notes ADD COLUMN trashedAt INTEGER")
                } catch (_: Exception) {
                }
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    db.execSQL("ALTER TABLE notes ADD COLUMN wordGoal INTEGER NOT NULL DEFAULT 0")
                } catch (_: Exception) {
                }
                try {
                    db.execSQL("ALTER TABLE notes ADD COLUMN lastReadPage INTEGER NOT NULL DEFAULT 0")
                } catch (_: Exception) {
                }
                try {
                    db.execSQL("ALTER TABLE notes ADD COLUMN bookmarkedPages TEXT NOT NULL DEFAULT ''")
                } catch (_: Exception) {
                }
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `note_revisions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `noteId` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `label` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_note_revisions_noteId_createdAt` ON `note_revisions` (`noteId`, `createdAt`)"
                )
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "text_editor_notes.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                val dao = getDatabase(context).noteDao()
                                val welcomeNote = Note(
                                    title = "README.md",
                                    content = """
# Selamat Datang di Teks Editor

Aplikasi ini dirancang nyaman untuk menulis panjang, mengelola draf, membaca dalam **Mode Buku (Flip Book)**, sekaligus mendukung format **Markdown**, konfigurasi (**JSON, XML, YAML**), dan kode sumber secara *offline-first*.

## Fitur Utama
1. **Folder & Tag**: Kelompokkan draf, bab buku, dan catatan penting ke dalam folder serta label `#tag`.
2. **Pilih Banyak (Multi-Select)**: Tekan lama kartu catatan untuk memilih beberapa file sekaligus — pindahkan folder, beri tag, sematkan, atau hapus secara massal.
3. **Tong Sampah (30 Hari)**: Catatan yang dihapus disimpan aman di Sampah selama 30 hari sebelum terhapus permanen, sehingga mudah dipulihkan kembali.
4. **Mode Baca Buku & Tipografi Nyaman**: Nikmati pengalaman membaca dan menulis panjang dengan font serif *Lora* yang ramah mata.
5. **Backup & Restore Lokal (.zip)**: Cadangkan seluruh teks, folder, tag, dan catatan tersembunyi ke arsip `.zip` kapan saja.
                                    """.trimIndent(),
                                    isPinned = true,
                                    fileLanguage = FileLanguage.MARKDOWN.id,
                                    folder = "Panduan",
                                    tags = "panduan, draf"
                                )
                                dao.insert(welcomeNote)
                            }
                        }
                    })
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
