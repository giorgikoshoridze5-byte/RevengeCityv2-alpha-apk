package com.example.data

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

@Entity(tableName = "save_slots")
data class SaveSlotEntity(
    @PrimaryKey val slotId: Int, // 0 = AutoSave, 1..3 = Manual Slots
    val slotName: String,
    val districtName: String,
    val cash: Int,
    val score: Int,
    val health: Float,
    val armor: Float,
    val posX: Float,
    val posZ: Float,
    val weaponId: String,
    val outfitId: String,
    val chassisId: String,
    val engineId: String,
    val suspensionId: String,
    val tireId: String,
    val aeroId: String,
    val unlockedIdsCsv: String,
    val completedMissionsCsv: String,
    val topSpeedKmh: Int,
    val stuntScore: Int,
    val savedAtMs: Long
)

@Entity(tableName = "leaderboard_entries")
data class LeaderboardEntryEntity(
    @PrimaryKey val playerTag: String,
    val isLocalPlayer: Boolean,
    val totalScore: Int,
    val topSpeedKmh: Int,
    val stuntScore: Int,
    val missionsCleared: Int,
    val districtTag: String,
    val updatedAtMs: Long
)

@Dao
interface GameSaveDao {
    @Query("SELECT * FROM save_slots ORDER BY slotId ASC")
    fun observeSaveSlots(): Flow<List<SaveSlotEntity>>

    @Query("SELECT * FROM save_slots WHERE slotId = :slotId LIMIT 1")
    suspend fun getSaveSlot(slotId: Int): SaveSlotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSaveSlot(slot: SaveSlotEntity)

    @Query("DELETE FROM save_slots WHERE slotId = :slotId")
    suspend fun deleteSaveSlot(slotId: Int)
}

@Dao
interface LeaderboardDao {
    @Query("SELECT * FROM leaderboard_entries ORDER BY totalScore DESC")
    fun observeLeaderboard(): Flow<List<LeaderboardEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: LeaderboardEntryEntity)

    @Query("SELECT COUNT(*) FROM leaderboard_entries")
    suspend fun getCount(): Int
}

@Database(
    entities = [SaveSlotEntity::class, LeaderboardEntryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class GameDatabase : RoomDatabase() {
    abstract fun saveDao(): GameSaveDao
    abstract fun leaderboardDao(): LeaderboardDao

    companion object {
        @Volatile
        private var INSTANCE: GameDatabase? = null

        fun getInstance(context: Context): GameDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GameDatabase::class.java,
                    "revenge_city_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class GameRepository(private val db: GameDatabase) {
    val saveSlots: Flow<List<SaveSlotEntity>> = db.saveDao().observeSaveSlots()
    val leaderboard: Flow<List<LeaderboardEntryEntity>> = db.leaderboardDao().observeLeaderboard()

    suspend fun ensureSeededLeaderboard() {
        if (db.leaderboardDao().getCount() == 0) {
            val now = System.currentTimeMillis()
            val seeds = listOf(
                LeaderboardEntryEntity("Vance_Syndicate", false, 9400, 218, 3200, 3, "Industrial Foundry", now - 3600_000L),
                LeaderboardEntryEntity("Elena_ViperGT", false, 7250, 204, 2450, 2, "Harbor Docks", now - 7200_000L),
                LeaderboardEntryEntity("Marcus_Broker", false, 5100, 178, 1400, 2, "Neon Downtown", now - 10800_000L),
                LeaderboardEntryEntity("Kai_Redwood", false, 3400, 162, 1100, 1, "Redwood Heights", now - 14400_000L),
                LeaderboardEntryEntity("Vex (You)", true, 0, 0, 0, 0, "Neon Downtown", now)
            )
            seeds.forEach { db.leaderboardDao().upsertEntry(it) }
        }
    }

    suspend fun saveGame(slot: SaveSlotEntity) {
        db.saveDao().upsertSaveSlot(slot)
    }

    suspend fun loadSlot(slotId: Int): SaveSlotEntity? = db.saveDao().getSaveSlot(slotId)

    suspend fun deleteSlot(slotId: Int) = db.saveDao().deleteSaveSlot(slotId)

    suspend fun updatePlayerLeaderboard(
        totalScore: Int,
        topSpeedKmh: Int,
        stuntScore: Int,
        missionsCleared: Int,
        districtName: String
    ) {
        db.leaderboardDao().upsertEntry(
            LeaderboardEntryEntity(
                playerTag = "Vex (You)",
                isLocalPlayer = true,
                totalScore = totalScore,
                topSpeedKmh = topSpeedKmh,
                stuntScore = stuntScore,
                missionsCleared = missionsCleared,
                districtTag = districtName,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }
}
