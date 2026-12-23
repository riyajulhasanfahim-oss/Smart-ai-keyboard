package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "clipboard_items")
data class ClipboardItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val text: String,
    val pinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface ClipboardDao {
    @Query("SELECT * FROM clipboard_items ORDER BY pinned DESC, createdAt DESC LIMIT 50")
    fun observeAll(): Flow<List<ClipboardItem>>

    @Query("SELECT * FROM clipboard_items ORDER BY pinned DESC, createdAt DESC LIMIT 25")
    suspend fun getRecentOnce(): List<ClipboardItem>

    @Query("SELECT * FROM clipboard_items WHERE text = :text LIMIT 1")
    suspend fun findByText(text: String): ClipboardItem?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ClipboardItem): Long

    @Query("UPDATE clipboard_items SET pinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("UPDATE clipboard_items SET createdAt = :timestamp WHERE id = :id")
    suspend fun updateTimestamp(id: Long, timestamp: Long)

    @Query("DELETE FROM clipboard_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM clipboard_items WHERE pinned = 0")
    suspend fun clearUnpinned()

    @Query("DELETE FROM clipboard_items")
    suspend fun clearAll()
}

@Database(entities = [ClipboardItem::class], version = 1, exportSchema = false)
abstract class ClipboardDatabase : RoomDatabase() {
    abstract fun clipboardDao(): ClipboardDao

    companion object {
        @Volatile
        private var instance: ClipboardDatabase? = null

        fun getInstance(context: Context): ClipboardDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ClipboardDatabase::class.java,
                    "smart_ai_keyboard_clipboard.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}

class ClipboardRepository(private val dao: ClipboardDao) {
    val items: Flow<List<ClipboardItem>> = dao.observeAll()

    suspend fun getRecentOnce(): List<ClipboardItem> = dao.getRecentOnce()

    suspend fun recordClip(raw: String) {
        val text = raw.trim()
        if (text.isEmpty() || text.length > 2000) return
        val existing = dao.findByText(text)
        if (existing != null) {
            dao.updateTimestamp(existing.id, System.currentTimeMillis())
        } else {
            dao.insert(ClipboardItem(text = text))
        }
    }

    suspend fun togglePin(item: ClipboardItem) {
        dao.setPinned(item.id, !item.pinned)
    }

    suspend fun delete(id: Long) {
        dao.deleteById(id)
    }

    suspend fun clearUnpinned() {
        dao.clearUnpinned()
    }

    suspend fun clearAll() {
        dao.clearAll()
    }
}
