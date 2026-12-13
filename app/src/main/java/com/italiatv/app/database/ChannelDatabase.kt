package com.italiatv.app.database

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "channels")
data class ChannelEntity(
    @PrimaryKey val id: String,
    val position: Int,
    val number: Int?,
    val name: String,
    /** Id delle categorie racchiusi tra barre, es. "|rai|news|". */
    val categories: String,
    val logo: String?,
    val streamCount: Int,
)

@Entity(tableName = "streams", primaryKeys = ["channelId", "priority"])
data class StreamEntity(
    val channelId: String,
    val priority: Int,
    val url: String,
    val userAgent: String?,
    val referrer: String?,
)

@Entity(tableName = "categories")
data class CategoryEntity(@PrimaryKey val id: String, val position: Int, val name: String)

@Entity(tableName = "programmes", primaryKeys = ["channelId", "start"])
data class ProgrammeEntity(
    val channelId: String,
    val start: Long,
    val stop: Long,
    val title: String,
    val description: String?,
)

@Dao
abstract class ChannelDao {
    @Query("SELECT * FROM channels ORDER BY position")
    abstract fun channels(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM categories ORDER BY position")
    abstract fun categories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM streams WHERE channelId = :channelId ORDER BY priority")
    abstract suspend fun streams(channelId: String): List<StreamEntity>

    @Query("SELECT * FROM programmes WHERE stop > :time ORDER BY start")
    abstract fun programmesFrom(time: Long): Flow<List<ProgrammeEntity>>

    @Query("DELETE FROM programmes") protected abstract suspend fun clearProgrammes()
    @Insert protected abstract suspend fun insertProgrammes(items: List<ProgrammeEntity>)

    @Transaction
    open suspend fun replaceProgrammes(items: List<ProgrammeEntity>) {
        clearProgrammes()
        insertProgrammes(items)
    }

    @Query("DELETE FROM channels") protected abstract suspend fun clearChannels()
    @Query("DELETE FROM streams") protected abstract suspend fun clearStreams()
    @Query("DELETE FROM categories") protected abstract suspend fun clearCategories()
    @Insert protected abstract suspend fun insertChannels(items: List<ChannelEntity>)
    @Insert protected abstract suspend fun insertStreams(items: List<StreamEntity>)
    @Insert protected abstract suspend fun insertCategories(items: List<CategoryEntity>)

    @Transaction
    open suspend fun replace(c: List<ChannelEntity>, s: List<StreamEntity>, k: List<CategoryEntity>) {
        clearChannels(); clearStreams(); clearCategories()
        insertChannels(c); insertStreams(s); insertCategories(k)
    }
}

@Database(entities = [ChannelEntity::class, StreamEntity::class, CategoryEntity::class, ProgrammeEntity::class], version = 2, exportSchema = false)
abstract class ChannelDatabase : RoomDatabase() {
    abstract fun dao(): ChannelDao

    companion object {
        @Volatile private var instance: ChannelDatabase? = null

        fun get(context: Context) = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, ChannelDatabase::class.java, "channels.db")
                .fallbackToDestructiveMigration().build().also { instance = it }
        }
    }
}
