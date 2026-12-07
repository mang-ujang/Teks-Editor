package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(entities = [Note::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "text_editor_notes.db"
                )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // Pre-populate with a welcome note explaining features
                        CoroutineScope(Dispatchers.IO).launch {
                            val dao = getDatabase(context).noteDao()
                            val welcomeNote = Note(
                                title = "Selamat Datang di Text Editor",
                                content = """
Selamat datang di aplikasi Text Editor offline-first!

Aplikasi ini dirancang untuk memberikan pengalaman menulis dan membaca teks yang bersih, cepat, dan nyaman.

Fitur Unggulan:
1. Catatan Bersih & Cepat: Tulis catatan, ide, atau dokumen tanpa gangguan.
2. Mode Baca / Flip Book: Buka catatan dalam tampilan e-book halaman per halaman dengan sekali klik layar!
3. Cari & Ganti (Find & Replace): Memudahkan pengeditan teks panjang secara presisi.
4. Statistik Teks: Pantau jumlah kata, karakter, dan estimasi waktu baca secara instan.
5. Sembunyikan Catatan: Simpan catatan pribadi Anda dengan aman dalam daftar tersembunyi.
6. Ukuran Font & Tema: Sesuaikan ukuran font dan beralih antara Mode Terang dan Gelap.
7. Auto-save: Perubahan Anda otomatis tersimpan saat Anda berpindah layar.

Cobalah membuat catatan baru dengan menekan tombol (+) di pojok kanan bawah!
                                """.trimIndent(),
                                isPinned = true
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
