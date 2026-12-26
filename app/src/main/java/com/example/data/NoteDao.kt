package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE isTrashed = 0 AND isHidden = 0 ORDER BY isPinned DESC, updatedAt DESC")
    fun getActiveNotesFlow(): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE isTrashed = 0 AND isHidden = 1 ORDER BY isPinned DESC, updatedAt DESC")
    fun getHiddenNotesFlow(): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE isTrashed = 1 ORDER BY trashedAt DESC, updatedAt DESC")
    fun getTrashedNotesFlow(): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE isTrashed = 0 ORDER BY isPinned DESC, updatedAt DESC")
    fun getAllNotesFlow(): Flow<List<Note>>

    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    suspend fun getAllNotesList(): List<Note>

    @Query("SELECT * FROM notes WHERE isTrashed = 0 AND isHidden = 0 AND (title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%' OR tags LIKE '%' || :query || '%' OR folder LIKE '%' || :query || '%') ORDER BY isPinned DESC, updatedAt DESC")
    fun searchActiveNotesFlow(query: String): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE isTrashed = 0 AND isHidden = 1 AND (title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%' OR tags LIKE '%' || :query || '%' OR folder LIKE '%' || :query || '%') ORDER BY isPinned DESC, updatedAt DESC")
    fun searchHiddenNotesFlow(query: String): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE isTrashed = 0 AND (title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%' OR tags LIKE '%' || :query || '%' OR folder LIKE '%' || :query || '%') ORDER BY isPinned DESC, updatedAt DESC")
    fun searchAllNotesFlow(query: String): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE id = :id")
    fun getNoteByIdFlow(id: Long): Flow<Note?>

    @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
    suspend fun getNoteById(id: Long): Note?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: Note): Long

    @Update
    suspend fun update(note: Note)

    @Delete
    suspend fun delete(note: Note)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM notes WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("UPDATE notes SET isHidden = :isHidden, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setHidden(id: Long, isHidden: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE notes SET isHidden = :isHidden, updatedAt = :updatedAt WHERE id IN (:ids)")
    suspend fun setHiddenForIds(ids: List<Long>, isHidden: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE notes SET isPinned = :isPinned WHERE id = :id")
    suspend fun setPinned(id: Long, isPinned: Boolean)

    @Query("UPDATE notes SET isPinned = :isPinned WHERE id IN (:ids)")
    suspend fun setPinnedForIds(ids: List<Long>, isPinned: Boolean)

    @Query("UPDATE notes SET title = :newTitle, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateTitle(id: Long, newTitle: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE notes SET folder = :folder, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateFolder(id: Long, folder: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE notes SET folder = :folder, updatedAt = :updatedAt WHERE id IN (:ids)")
    suspend fun updateFolderForIds(ids: List<Long>, folder: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE notes SET tags = :tags, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateTags(id: Long, tags: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE notes SET folder = :folder, tags = :tags, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateFolderAndTags(id: Long, folder: String, tags: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE notes SET folder = :newFolderName WHERE folder = :oldFolderName")
    suspend fun renameFolder(oldFolderName: String, newFolderName: String)

    @Query("UPDATE notes SET isTrashed = 1, trashedAt = :trashedAt, isPinned = 0 WHERE id IN (:ids)")
    suspend fun moveToTrash(ids: List<Long>, trashedAt: Long = System.currentTimeMillis())

    @Query("UPDATE notes SET isTrashed = 0, trashedAt = NULL, updatedAt = :updatedAt WHERE id IN (:ids)")
    suspend fun restoreFromTrash(ids: List<Long>, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM notes WHERE isTrashed = 1")
    suspend fun emptyTrash()

    @Query("DELETE FROM notes WHERE isTrashed = 1 AND trashedAt IS NOT NULL AND trashedAt < :cutoffTimestamp")
    suspend fun purgeExpiredTrash(cutoffTimestamp: Long)

    @Query("UPDATE notes SET wordGoal = :wordGoal WHERE id = :id")
    suspend fun updateWordGoal(id: Long, wordGoal: Int)

    @Query("UPDATE notes SET lastReadPage = :pageIndex WHERE id = :id")
    suspend fun updateLastReadPage(id: Long, pageIndex: Int)

    @Query("UPDATE notes SET bookmarkedPages = :bookmarkedPages WHERE id = :id")
    suspend fun updateBookmarkedPages(id: Long, bookmarkedPages: String)

    // Note revision history (snapshots)
    @Query("SELECT * FROM note_revisions WHERE noteId = :noteId ORDER BY createdAt DESC")
    fun getRevisionsForNoteFlow(noteId: Long): Flow<List<NoteRevision>>

    @Query("SELECT * FROM note_revisions WHERE noteId = :noteId ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatestRevisionForNote(noteId: Long): NoteRevision?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRevision(revision: NoteRevision): Long

    @Query("DELETE FROM note_revisions WHERE id = :revisionId")
    suspend fun deleteRevisionById(revisionId: Long)

    @Query("DELETE FROM note_revisions WHERE noteId = :noteId")
    suspend fun deleteRevisionsForNote(noteId: Long)

    @Query("DELETE FROM note_revisions WHERE noteId IN (:noteIds)")
    suspend fun deleteRevisionsForNotes(noteIds: List<Long>)

    @Query("DELETE FROM note_revisions WHERE noteId NOT IN (SELECT id FROM notes)")
    suspend fun deleteOrphanedRevisions()

    @Query(
        "DELETE FROM note_revisions WHERE noteId = :noteId AND id NOT IN " +
            "(SELECT id FROM note_revisions WHERE noteId = :noteId ORDER BY createdAt DESC LIMIT :keepCount)"
    )
    suspend fun trimOldRevisions(noteId: Long, keepCount: Int = 30)
}
