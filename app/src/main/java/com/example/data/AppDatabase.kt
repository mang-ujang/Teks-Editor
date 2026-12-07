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

@Database(entities = [Note::class], version = 2, exportSchema = false)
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

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "text_editor_notes.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                val dao = getDatabase(context).noteDao()
                                val welcomeNote = Note(
                                    title = "README.md",
                                    content = """
# Selamat Datang di Text Editor & Code Studio

Aplikasi ini mendukung penulisan catatan biasa, **Markdown**, file konfigurasi (**JSON, XML, YAML**), serta kode sumber (**HTML, CSS, JavaScript, Python, Kotlin, SQL**) secara *offline-first*.

## Fitur Utama
1. **Syntax Highlighting & Line Numbering**: Penomoran baris dan pewarnaan sintaks otomatis sesuai bahasa/format.
2. **Pencarian Global (Global Search)**: Mencari kata atau karakter ke seluruh dokumen yang pernah dibuat, termasuk file yang disembunyikan, lengkap dengan judul dan jumlah kecocokan.
3. **Backup & Restore Lokal (.zip)**: Simpan seluruh teks dan kode Anda ke dalam file arsip `.zip` dan pulihkan kapan saja.
4. **Buka & Ekspor File**: Buka langsung file `.txt`, `.md`, `.html`, `.css`, `.js`, `.py`, `.json`, `.xml`, `.yaml` dari penyimpanan perangkat.
5. **Auto-Save Real-Time**: Menyimpan perubahan otomatis setiap kali Anda mengetik maupun saat aplikasi berpindah ke latar belakang.
                                    """.trimIndent(),
                                    isPinned = true,
                                    fileLanguage = FileLanguage.MARKDOWN.id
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
